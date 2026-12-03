//! Luna Dust asset program (ADR-13, docs/planning/phases/P14_PROGRAM_DESIGN.md).
//! Java stays authoritative for play; this program enforces custody and settlement of exported assets.
use anchor_lang::prelude::*;

pub mod metaplex;

declare_id!("GkYNXmZ2NcS1t4bTtXoHbXsYWFRBjxWQF7KiWRWTqA56");

pub const VERSION: u8 = 1;
pub const MAX_NAME: usize = 32;
pub const MAX_URI: usize = 200;

#[program]
pub mod luna_assets {
    use super::*;

    /// Creates the single Config (paused) and the equipment collection, whose update authority is the custody PDA.
    pub fn initialize(ctx: Context<Initialize>, args: ConfigArgs) -> Result<()> {
        let c = &mut ctx.accounts.config;
        c.admin = ctx.accounts.admin.key();
        c.apply(args)?;
        c.equipment_collection = ctx.accounts.equipment_collection.key();
        c.character_collection = ctx.accounts.character_collection.key();
        c.paused = true;
        c.version = VERSION;
        c.bump = ctx.bumps.config;
        c.custody_bump = ctx.bumps.custody;
        let a = &ctx.accounts;
        metaplex::create_collection(&a.equipment_collection, &a.custody, &a.admin.to_account_info(), &a.system_program.to_account_info(),
            &a.core_program, "Luna Dust Equipment", "https://raw.githubusercontent.com/TronkIshere/Luna-Dust/master/docs/chain/equipment.json",
            &[&[b"collection", b"equipment", &[ctx.bumps.equipment_collection]]])?;
        metaplex::create_collection(&a.character_collection, &a.custody, &a.admin.to_account_info(), &a.system_program.to_account_info(),
            &a.core_program, "Luna Dust Characters", "https://raw.githubusercontent.com/TronkIshere/Luna-Dust/master/docs/chain/characters.json",
            &[&[b"collection", b"character", &[ctx.bumps.character_collection]]])
    }

    /// Admin-only change of roles, mint and fees. The service key cannot call this.
    pub fn set_config(ctx: Context<AdminOnly>, args: ConfigArgs) -> Result<()> {
        ctx.accounts.config.apply(args)
    }

    /// Pause blocks issue, custody and purchase paths; exits (cancel, expire, retire) stay open.
    pub fn set_paused(ctx: Context<AdminOnly>, paused: bool) -> Result<()> {
        ctx.accounts.config.paused = paused;
        emit!(Paused { version: VERSION, paused });
        Ok(())
    }

    /// First export: creates the canonical asset PDA ["asset", item_key] once, owned by the linked wallet.
    pub fn export_item(ctx: Context<ExportItem>, op_id: [u8; 16], item_key: [u8; 32], name: String, uri: String, historical: u8) -> Result<()> {
        require!(!ctx.accounts.config.paused, LunaError::Paused);
        require!(name.len() <= MAX_NAME && uri.len() <= MAX_URI, LunaError::MetadataTooLong);
        let a = &ctx.accounts;
        let custody_seeds: &[&[u8]] = &[b"custody", &[a.config.custody_bump]];
        let asset_seeds: &[&[u8]] = &[b"asset", &item_key, &[ctx.bumps.asset]];
        metaplex::create_asset(&a.asset, &a.equipment_collection, &a.custody, &a.service.to_account_info(), &a.wallet,
            &a.system_program.to_account_info(), &a.core_program, &name, &uri, false, &[custody_seeds, asset_seeds])?;
        let r = &mut ctx.accounts.record;
        r.item_key = item_key;
        r.asset = ctx.accounts.asset.key();
        r.in_collection = true;
        r.state = ItemState::AtWallet;
        r.last_op = op_id;
        r.exports = 1;
        r.legacy = historical > 0;
        r.bump = ctx.bumps.record;
        emit!(ItemExported { version: VERSION, op_id, item_key, asset: r.asset, owner: ctx.accounts.wallet.key(), historical });
        Ok(())
    }

    /// Imports a P9 keypair asset that is at a wallet as the item's canonical asset (design §5).
    pub fn register_legacy(ctx: Context<RegisterLegacy>, op_id: [u8; 16], item_key: [u8; 32]) -> Result<()> {
        require!(!ctx.accounts.config.paused, LunaError::Paused);
        let owner = metaplex::asset_owner(&ctx.accounts.asset)?;
        let collection = metaplex::asset_collection(&ctx.accounts.asset)?;
        require!(collection.is_none() || collection == Some(ctx.accounts.config.equipment_collection), LunaError::WrongCollection);
        let r = &mut ctx.accounts.record;
        r.item_key = item_key;
        r.asset = ctx.accounts.asset.key();
        r.in_collection = collection.is_some();
        r.state = ItemState::AtWallet;
        r.last_op = op_id;
        r.legacy = true;
        r.bump = ctx.bumps.record;
        emit!(LegacyRegistered { version: VERSION, op_id, item_key, asset: r.asset, owner });
        Ok(())
    }

    /// The holder moves the asset into program custody for `dest_commitment` (sha256(account_id ‖ salt)).
    pub fn return_item(ctx: Context<ReturnItem>, op_id: [u8; 16], dest_commitment: [u8; 32]) -> Result<()> {
        require!(!ctx.accounts.config.paused, LunaError::Paused);
        let a = &ctx.accounts;
        require!(a.record.state == ItemState::AtWallet, LunaError::BadState);
        require_keys_eq!(metaplex::asset_owner(&a.asset)?, a.holder.key(), LunaError::NotHolder);
        metaplex::transfer(&a.asset, a.collection(), &a.holder.to_account_info(), &a.holder.to_account_info(), &a.custody, &a.core_program, &[])?;
        let r = &mut ctx.accounts.record;
        r.state = ItemState::InCustody;
        r.last_op = op_id;
        emit!(ItemReturned { version: VERSION, op_id, item_key: r.item_key, asset: r.asset, holder: ctx.accounts.holder.key(), dest_commitment });
        Ok(())
    }

    /// Re-export: releases the same asset from custody to the linked wallet. No new mint.
    pub fn release_item(ctx: Context<ServiceItem>, op_id: [u8; 16]) -> Result<()> {
        require!(!ctx.accounts.config.paused, LunaError::Paused);
        let a = &ctx.accounts;
        require!(a.record.state == ItemState::InCustody, LunaError::NotInCustody);
        require_keys_eq!(metaplex::asset_owner(&a.asset)?, a.custody.key(), LunaError::NotInCustody);
        metaplex::transfer(&a.asset, a.collection(), &a.service.to_account_info(), &a.custody, &a.wallet, &a.core_program,
            &[&[b"custody", &[a.config.custody_bump]]])?;
        let r = &mut ctx.accounts.record;
        r.state = ItemState::AtWallet;
        r.last_op = op_id;
        r.exports += 1;
        emit!(ItemReleased { version: VERSION, op_id, item_key: r.item_key, asset: r.asset, owner: ctx.accounts.wallet.key(), exports: r.exports });
        Ok(())
    }

    /// An asset of a known item that reached custody without `return_item` (a plain transfer) goes back to `wallet`
    /// on the operator's decision (Java quarantine). Service-signed; never applies to an item in custody or listed.
    pub fn recover_stray(ctx: Context<ServiceItem>, op_id: [u8; 16]) -> Result<()> {
        let a = &ctx.accounts;
        require!(a.record.state == ItemState::AtWallet, LunaError::BadState);
        require_keys_eq!(metaplex::asset_owner(&a.asset)?, a.custody.key(), LunaError::NotInCustody);
        metaplex::transfer(&a.asset, a.collection(), &a.service.to_account_info(), &a.custody, &a.wallet, &a.core_program,
            &[&[b"custody", &[a.config.custody_bump]]])?;
        let (item_key, asset, owner) = (a.record.item_key, a.record.asset, a.wallet.key());
        ctx.accounts.record.last_op = op_id;
        emit!(StrayRecovered { version: VERSION, op_id, item_key, asset, owner });
        Ok(())
    }

    /// Burns an asset held in custody. Admin role only; the record stays as `Retired` so the item key can never re-export.
    pub fn retire_item(ctx: Context<RetireItem>, op_id: [u8; 16]) -> Result<()> {
        let a = &ctx.accounts;
        require!(a.record.state == ItemState::InCustody, LunaError::NotInCustody);
        let collection = if a.record.in_collection { Some(&*a.equipment_collection) } else { None };
        metaplex::burn(&a.asset, collection, &a.admin.to_account_info(), &a.custody, &a.core_program, &[&[b"custody", &[a.config.custody_bump]]])?;
        let r = &mut ctx.accounts.record;
        r.state = ItemState::Retired;
        r.last_op = op_id;
        emit!(ItemRetired { version: VERSION, op_id, item_key: r.item_key, asset: r.asset });
        Ok(())
    }

    /// Opt-in character record (design §6). The asset is frozen by the program: a living character's record cannot move.
    /// Playable rights stay in Java; the record grants no roster slot.
    pub fn enrol_character(ctx: Context<EnrolCharacter>, op_id: [u8; 16], character_key: [u8; 32], name: String, uri: String) -> Result<()> {
        require!(!ctx.accounts.config.paused, LunaError::Paused);
        require!(name.len() <= MAX_NAME && uri.len() <= MAX_URI, LunaError::MetadataTooLong);
        let a = &ctx.accounts;
        let custody_seeds: &[&[u8]] = &[b"custody", &[a.config.custody_bump]];
        let asset_seeds: &[&[u8]] = &[b"character-asset", &character_key, &[ctx.bumps.asset]];
        metaplex::create_asset(&a.asset, &a.character_collection, &a.custody, &a.service.to_account_info(), &a.wallet,
            &a.system_program.to_account_info(), &a.core_program, &name, &uri, true, &[custody_seeds, asset_seeds])?;
        let r = &mut ctx.accounts.record;
        r.character_key = character_key;
        r.asset = ctx.accounts.asset.key();
        r.state = CharacterState::Active;
        r.snapshot = 1;
        r.last_op = op_id;
        r.bump = ctx.bumps.record;
        emit!(CharacterEnrolled { version: VERSION, op_id, character_key, asset: r.asset, owner: ctx.accounts.wallet.key() });
        Ok(())
    }

    /// Approved snapshot: new metadata URI for a living character's record.
    pub fn snapshot_character(ctx: Context<CharacterUpdate>, op_id: [u8; 16], uri: String) -> Result<()> {
        require!(!ctx.accounts.config.paused, LunaError::Paused);
        require!(uri.len() <= MAX_URI, LunaError::MetadataTooLong);
        require!(ctx.accounts.record.state == CharacterState::Active, LunaError::BadState);
        let a = &ctx.accounts;
        metaplex::update_uri(&a.asset, &a.character_collection, &a.service.to_account_info(), &a.custody,
            &a.system_program.to_account_info(), &a.core_program, &uri, &[&[b"custody", &[a.config.custody_bump]]])?;
        let r = &mut ctx.accounts.record;
        r.snapshot += 1;
        r.last_op = op_id;
        emit!(CharacterSnapshot { version: VERSION, op_id, character_key: r.character_key, asset: r.asset, snapshot: r.snapshot });
        Ok(())
    }

    /// Death or retirement: memorial metadata, then the record thaws into a transferable memorial with no gameplay use.
    /// Final and idempotent; no instruction returns a record to Active. Not blocked by pause.
    pub fn retire_character(ctx: Context<CharacterUpdate>, op_id: [u8; 16], uri: String) -> Result<()> {
        if ctx.accounts.record.state == CharacterState::Retired { return Ok(()); }
        require!(uri.len() <= MAX_URI, LunaError::MetadataTooLong);
        let a = &ctx.accounts;
        let seeds: &[&[&[u8]]] = &[&[b"custody", &[a.config.custody_bump]]];
        metaplex::update_uri(&a.asset, &a.character_collection, &a.service.to_account_info(), &a.custody,
            &a.system_program.to_account_info(), &a.core_program, &uri, seeds)?;
        metaplex::set_frozen(&a.asset, &a.character_collection, &a.service.to_account_info(), &a.custody,
            &a.system_program.to_account_info(), &a.core_program, false, seeds)?;
        let r = &mut ctx.accounts.record;
        r.state = CharacterState::Retired;
        r.last_op = op_id;
        emit!(CharacterRetired { version: VERSION, op_id, character_key: r.character_key, asset: r.asset });
        Ok(())
    }
}

// ---------------------------------------------------------------- accounts

#[account]
#[derive(InitSpace)]
pub struct Config {
    pub admin: Pubkey,
    pub service: Pubkey,
    pub treasury: Pubkey,
    pub royalty: Pubkey,
    pub reserve: Pubkey,
    pub allowed_mint: Pubkey,
    pub equipment_collection: Pubkey,
    pub character_collection: Pubkey,
    pub royalty_bps: u16,
    pub treasury_bps: u16,
    pub burn_bps: u16,
    pub order_treasury_bps: u16,
    pub order_burn_bps: u16,
    pub paused: bool,
    pub version: u8,
    pub bump: u8,
    pub custody_bump: u8,
}

#[derive(AnchorSerialize, AnchorDeserialize, Clone)]
pub struct ConfigArgs {
    pub service: Pubkey,
    pub treasury: Pubkey,
    pub royalty: Pubkey,
    pub reserve: Pubkey,
    pub allowed_mint: Pubkey,
    pub royalty_bps: u16,
    pub treasury_bps: u16,
    pub burn_bps: u16,
    pub order_treasury_bps: u16,
    pub order_burn_bps: u16,
}

impl Config {
    fn apply(&mut self, a: ConfigArgs) -> Result<()> {
        require!(a.royalty_bps as u32 + a.treasury_bps as u32 + a.burn_bps as u32 <= 2_000, LunaError::FeeTooHigh);
        require!(a.order_treasury_bps as u32 + a.order_burn_bps as u32 <= 2_000, LunaError::FeeTooHigh);
        self.service = a.service;
        self.treasury = a.treasury;
        self.royalty = a.royalty;
        self.reserve = a.reserve;
        self.allowed_mint = a.allowed_mint;
        self.royalty_bps = a.royalty_bps;
        self.treasury_bps = a.treasury_bps;
        self.burn_bps = a.burn_bps;
        self.order_treasury_bps = a.order_treasury_bps;
        self.order_burn_bps = a.order_burn_bps;
        Ok(())
    }
}

#[derive(AnchorSerialize, AnchorDeserialize, Clone, Copy, PartialEq, Eq, InitSpace)]
pub enum ItemState { AtWallet, InCustody, Listed, Retired }

#[account]
#[derive(InitSpace)]
pub struct ItemRecord {
    pub item_key: [u8; 32],
    pub asset: Pubkey,
    pub in_collection: bool,
    pub state: ItemState,
    pub last_op: [u8; 16],
    pub exports: u32,
    pub legacy: bool,
    pub bump: u8,
}

#[derive(AnchorSerialize, AnchorDeserialize, Clone, Copy, PartialEq, Eq, InitSpace)]
pub enum CharacterState { Active, Retired }

#[account]
#[derive(InitSpace)]
pub struct CharacterRecord {
    pub character_key: [u8; 32],
    pub asset: Pubkey,
    pub state: CharacterState,
    pub snapshot: u32,
    pub last_op: [u8; 16],
    pub bump: u8,
}

// ---------------------------------------------------------------- contexts

#[derive(Accounts)]
pub struct Initialize<'info> {
    #[account(mut)]
    pub admin: Signer<'info>,
    #[account(init, payer = admin, space = 8 + Config::INIT_SPACE, seeds = [b"config"], bump)]
    pub config: Account<'info, Config>,
    /// CHECK: program custody PDA; owns custodied assets and is the collections' update authority.
    #[account(seeds = [b"custody"], bump)]
    pub custody: UncheckedAccount<'info>,
    /// CHECK: created by Core.
    #[account(mut, seeds = [b"collection", b"equipment"], bump)]
    pub equipment_collection: UncheckedAccount<'info>,
    /// CHECK: created by Core.
    #[account(mut, seeds = [b"collection", b"character"], bump)]
    pub character_collection: UncheckedAccount<'info>,
    /// CHECK: address constraint.
    #[account(address = metaplex::CORE)]
    pub core_program: UncheckedAccount<'info>,
    pub system_program: Program<'info, System>,
}

#[derive(Accounts)]
pub struct AdminOnly<'info> {
    pub admin: Signer<'info>,
    #[account(mut, seeds = [b"config"], bump = config.bump, has_one = admin)]
    pub config: Account<'info, Config>,
}

#[derive(Accounts)]
#[instruction(op_id: [u8; 16], item_key: [u8; 32])]
pub struct ExportItem<'info> {
    #[account(mut)]
    pub service: Signer<'info>,
    #[account(seeds = [b"config"], bump = config.bump, has_one = service, has_one = equipment_collection)]
    pub config: Account<'info, Config>,
    #[account(init, payer = service, space = 8 + ItemRecord::INIT_SPACE, seeds = [b"item", item_key.as_ref()], bump)]
    pub record: Account<'info, ItemRecord>,
    /// CHECK: canonical asset PDA, created by Core (fails if it already exists).
    #[account(mut, seeds = [b"asset", item_key.as_ref()], bump)]
    pub asset: UncheckedAccount<'info>,
    /// CHECK: the linked wallet receiving the asset.
    pub wallet: UncheckedAccount<'info>,
    /// CHECK: PDA.
    #[account(seeds = [b"custody"], bump = config.custody_bump)]
    pub custody: UncheckedAccount<'info>,
    /// CHECK: matched by has_one.
    #[account(mut)]
    pub equipment_collection: UncheckedAccount<'info>,
    /// CHECK: address constraint.
    #[account(address = metaplex::CORE)]
    pub core_program: UncheckedAccount<'info>,
    pub system_program: Program<'info, System>,
}

#[derive(Accounts)]
#[instruction(op_id: [u8; 16], item_key: [u8; 32])]
pub struct RegisterLegacy<'info> {
    #[account(mut)]
    pub service: Signer<'info>,
    #[account(seeds = [b"config"], bump = config.bump, has_one = service)]
    pub config: Account<'info, Config>,
    #[account(init, payer = service, space = 8 + ItemRecord::INIT_SPACE, seeds = [b"item", item_key.as_ref()], bump)]
    pub record: Account<'info, ItemRecord>,
    /// CHECK: verified as a Core asset in the handler.
    pub asset: UncheckedAccount<'info>,
    pub system_program: Program<'info, System>,
}

#[derive(Accounts)]
pub struct ReturnItem<'info> {
    #[account(mut)]
    pub holder: Signer<'info>,
    #[account(seeds = [b"config"], bump = config.bump, has_one = equipment_collection)]
    pub config: Account<'info, Config>,
    #[account(mut, seeds = [b"item", record.item_key.as_ref()], bump = record.bump, has_one = asset)]
    pub record: Account<'info, ItemRecord>,
    /// CHECK: matched by has_one; owner checked in the handler.
    #[account(mut)]
    pub asset: UncheckedAccount<'info>,
    /// CHECK: PDA.
    #[account(seeds = [b"custody"], bump = config.custody_bump)]
    pub custody: UncheckedAccount<'info>,
    /// CHECK: matched by has_one.
    pub equipment_collection: UncheckedAccount<'info>,
    /// CHECK: address constraint.
    #[account(address = metaplex::CORE)]
    pub core_program: UncheckedAccount<'info>,
}

impl<'info> ReturnItem<'info> {
    fn collection(&self) -> Option<&AccountInfo<'info>> { self.record.in_collection.then_some(&*self.equipment_collection) }
}

#[derive(Accounts)]
pub struct ServiceItem<'info> {
    #[account(mut)]
    pub service: Signer<'info>,
    #[account(seeds = [b"config"], bump = config.bump, has_one = service, has_one = equipment_collection)]
    pub config: Account<'info, Config>,
    #[account(mut, seeds = [b"item", record.item_key.as_ref()], bump = record.bump, has_one = asset)]
    pub record: Account<'info, ItemRecord>,
    /// CHECK: matched by has_one.
    #[account(mut)]
    pub asset: UncheckedAccount<'info>,
    /// CHECK: destination wallet.
    pub wallet: UncheckedAccount<'info>,
    /// CHECK: PDA.
    #[account(seeds = [b"custody"], bump = config.custody_bump)]
    pub custody: UncheckedAccount<'info>,
    /// CHECK: matched by has_one.
    pub equipment_collection: UncheckedAccount<'info>,
    /// CHECK: address constraint.
    #[account(address = metaplex::CORE)]
    pub core_program: UncheckedAccount<'info>,
}

impl<'info> ServiceItem<'info> {
    fn collection(&self) -> Option<&AccountInfo<'info>> { self.record.in_collection.then_some(&*self.equipment_collection) }
}

#[derive(Accounts)]
pub struct RetireItem<'info> {
    #[account(mut)]
    pub admin: Signer<'info>,
    #[account(seeds = [b"config"], bump = config.bump, has_one = admin, has_one = equipment_collection)]
    pub config: Account<'info, Config>,
    #[account(mut, seeds = [b"item", record.item_key.as_ref()], bump = record.bump, has_one = asset)]
    pub record: Account<'info, ItemRecord>,
    /// CHECK: matched by has_one.
    #[account(mut)]
    pub asset: UncheckedAccount<'info>,
    /// CHECK: PDA.
    #[account(seeds = [b"custody"], bump = config.custody_bump)]
    pub custody: UncheckedAccount<'info>,
    /// CHECK: matched by has_one.
    #[account(mut)]
    pub equipment_collection: UncheckedAccount<'info>,
    /// CHECK: address constraint.
    #[account(address = metaplex::CORE)]
    pub core_program: UncheckedAccount<'info>,
}

#[derive(Accounts)]
#[instruction(op_id: [u8; 16], character_key: [u8; 32])]
pub struct EnrolCharacter<'info> {
    #[account(mut)]
    pub service: Signer<'info>,
    #[account(seeds = [b"config"], bump = config.bump, has_one = service, has_one = character_collection)]
    pub config: Account<'info, Config>,
    #[account(init, payer = service, space = 8 + CharacterRecord::INIT_SPACE, seeds = [b"character", character_key.as_ref()], bump)]
    pub record: Account<'info, CharacterRecord>,
    /// CHECK: character asset PDA, created by Core.
    #[account(mut, seeds = [b"character-asset", character_key.as_ref()], bump)]
    pub asset: UncheckedAccount<'info>,
    /// CHECK: the account's linked wallet that holds the record.
    pub wallet: UncheckedAccount<'info>,
    /// CHECK: PDA.
    #[account(seeds = [b"custody"], bump = config.custody_bump)]
    pub custody: UncheckedAccount<'info>,
    /// CHECK: matched by has_one.
    #[account(mut)]
    pub character_collection: UncheckedAccount<'info>,
    /// CHECK: address constraint.
    #[account(address = metaplex::CORE)]
    pub core_program: UncheckedAccount<'info>,
    pub system_program: Program<'info, System>,
}

#[derive(Accounts)]
pub struct CharacterUpdate<'info> {
    #[account(mut)]
    pub service: Signer<'info>,
    #[account(seeds = [b"config"], bump = config.bump, has_one = service, has_one = character_collection)]
    pub config: Account<'info, Config>,
    #[account(mut, seeds = [b"character", record.character_key.as_ref()], bump = record.bump, has_one = asset)]
    pub record: Account<'info, CharacterRecord>,
    /// CHECK: matched by has_one.
    #[account(mut)]
    pub asset: UncheckedAccount<'info>,
    /// CHECK: PDA.
    #[account(seeds = [b"custody"], bump = config.custody_bump)]
    pub custody: UncheckedAccount<'info>,
    /// CHECK: matched by has_one.
    #[account(mut)]
    pub character_collection: UncheckedAccount<'info>,
    /// CHECK: address constraint.
    #[account(address = metaplex::CORE)]
    pub core_program: UncheckedAccount<'info>,
    pub system_program: Program<'info, System>,
}

// ---------------------------------------------------------------- events (all carry `version`)

#[event] pub struct Paused { pub version: u8, pub paused: bool }
#[event] pub struct ItemExported { pub version: u8, pub op_id: [u8; 16], pub item_key: [u8; 32], pub asset: Pubkey, pub owner: Pubkey, pub historical: u8 }
#[event] pub struct LegacyRegistered { pub version: u8, pub op_id: [u8; 16], pub item_key: [u8; 32], pub asset: Pubkey, pub owner: Pubkey }
#[event] pub struct ItemReturned { pub version: u8, pub op_id: [u8; 16], pub item_key: [u8; 32], pub asset: Pubkey, pub holder: Pubkey, pub dest_commitment: [u8; 32] }
#[event] pub struct ItemReleased { pub version: u8, pub op_id: [u8; 16], pub item_key: [u8; 32], pub asset: Pubkey, pub owner: Pubkey, pub exports: u32 }
#[event] pub struct StrayRecovered { pub version: u8, pub op_id: [u8; 16], pub item_key: [u8; 32], pub asset: Pubkey, pub owner: Pubkey }
#[event] pub struct ItemRetired { pub version: u8, pub op_id: [u8; 16], pub item_key: [u8; 32], pub asset: Pubkey }

#[event] pub struct CharacterEnrolled { pub version: u8, pub op_id: [u8; 16], pub character_key: [u8; 32], pub asset: Pubkey, pub owner: Pubkey }
#[event] pub struct CharacterSnapshot { pub version: u8, pub op_id: [u8; 16], pub character_key: [u8; 32], pub asset: Pubkey, pub snapshot: u32 }
#[event] pub struct CharacterRetired { pub version: u8, pub op_id: [u8; 16], pub character_key: [u8; 32], pub asset: Pubkey }

#[error_code]
pub enum LunaError {
    #[msg("Program is paused")] Paused,
    #[msg("Account is not a Core asset")] NotCoreAsset,
    #[msg("Signer does not hold the asset")] NotHolder,
    #[msg("Asset is not in program custody")] NotInCustody,
    #[msg("Item is not in a state that allows this action")] BadState,
    #[msg("Asset belongs to another collection")] WrongCollection,
    #[msg("Name or URI too long")] MetadataTooLong,
    #[msg("Fees exceed 20 %")] FeeTooHigh,
}
