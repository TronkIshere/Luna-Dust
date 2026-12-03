//! Luna Dust asset program (ADR-13, docs/planning/phases/P14_PROGRAM_DESIGN.md).
//! Java stays authoritative for play; this program enforces custody and settlement of exported assets.
use anchor_lang::prelude::*;
use anchor_spl::associated_token::AssociatedToken;
use anchor_spl::token_interface::{self, Mint, TokenAccount, TokenInterface};

pub mod metaplex;

declare_id!("GkYNXmZ2NcS1t4bTtXoHbXsYWFRBjxWQF7KiWRWTqA56");

pub const VERSION: u8 = 1;
pub const MAX_NAME: usize = 32;
pub const MAX_URI: usize = 200;
pub const MIN_PRICE: u64 = 100;
pub const MAX_AMOUNT: u64 = 1_000_000_000;
pub const MAX_LISTING_SECONDS: i64 = 30 * 86_400;
pub const MAX_ORDER_SECONDS: i64 = 14 * 86_400;
const BPS: u128 = 10_000;

fn share(amount: u64, bps: u16) -> u64 { (amount as u128 * bps as u128 / BPS) as u64 }

#[allow(clippy::too_many_arguments)]
fn pay<'info>(program: &Interface<'info, TokenInterface>, from: &InterfaceAccount<'info, TokenAccount>, mint: &InterfaceAccount<'info, Mint>,
              to: &InterfaceAccount<'info, TokenAccount>, authority: AccountInfo<'info>, amount: u64, seeds: &[&[&[u8]]]) -> Result<()> {
    if amount == 0 { return Ok(()); }
    token_interface::transfer_checked(CpiContext::new_with_signer(program.key(), token_interface::TransferChecked {
        from: from.to_account_info(), mint: mint.to_account_info(), to: to.to_account_info(), authority }, seeds), amount, mint.decimals)
}

fn burn<'info>(program: &Interface<'info, TokenInterface>, from: &InterfaceAccount<'info, TokenAccount>, mint: &InterfaceAccount<'info, Mint>,
               authority: AccountInfo<'info>, amount: u64, seeds: &[&[&[u8]]]) -> Result<()> {
    if amount == 0 { return Ok(()); }
    token_interface::burn(CpiContext::new_with_signer(program.key(), token_interface::Burn {
        mint: mint.to_account_info(), from: from.to_account_info(), authority }, seeds), amount)
}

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

    // ------------------------------------------------------------ market escrow (design §4.3)

    /// Seller escrows an exported item at a fixed price. The asset moves to custody; one listing per asset.
    pub fn list_item(ctx: Context<ListItem>, price: u64, expires_at: i64) -> Result<()> {
        let a = &ctx.accounts;
        require!(!a.config.paused, LunaError::Paused);
        require!((MIN_PRICE..=MAX_AMOUNT).contains(&price), LunaError::BadAmount);
        let now = Clock::get()?.unix_timestamp;
        require!(expires_at > now && expires_at <= now + MAX_LISTING_SECONDS, LunaError::BadDeadline);
        require!(a.record.state == ItemState::AtWallet, LunaError::BadState);
        require_keys_eq!(metaplex::asset_owner(&a.asset)?, a.seller.key(), LunaError::NotHolder);
        let collection = a.record.in_collection.then_some(&*a.equipment_collection);
        metaplex::transfer(&a.asset, collection, &a.seller.to_account_info(), &a.seller.to_account_info(), &a.custody, &a.core_program, &[])?;
        let l = &mut ctx.accounts.listing;
        l.seller = ctx.accounts.seller.key();
        l.item_key = ctx.accounts.record.item_key;
        l.asset = ctx.accounts.asset.key();
        l.price = price;
        l.mint = ctx.accounts.config.allowed_mint;
        l.expires_at = expires_at;
        l.bump = ctx.bumps.listing;
        ctx.accounts.record.state = ItemState::Listed;
        emit!(Listed { version: VERSION, item_key: l.item_key, asset: l.asset, seller: l.seller, price, mint: l.mint, expires_at });
        Ok(())
    }

    /// Buyer signs once while the seller is offline. A stale quote (price or mint) fails before anything moves.
    pub fn buy(ctx: Context<Buy>, expected_price: u64, expected_mint: Pubkey) -> Result<()> {
        let a = &ctx.accounts;
        require!(!a.config.paused, LunaError::Paused);
        require!(a.listing.price == expected_price, LunaError::PriceMismatch);
        require!(a.listing.mint == expected_mint && a.listing.mint == a.config.allowed_mint, LunaError::MintNotAllowed);
        require!(Clock::get()?.unix_timestamp < a.listing.expires_at, LunaError::ListingExpired);
        let price = a.listing.price;
        let (royalty, treasury, burned) = (share(price, a.config.royalty_bps), share(price, a.config.treasury_bps), share(price, a.config.burn_bps));
        let seller_amount = price - royalty - treasury - burned;
        let buyer = a.buyer.to_account_info();
        pay(&a.token_program, &a.buyer_tokens, &a.mint, &a.seller_tokens, buyer.clone(), seller_amount, &[])?;
        pay(&a.token_program, &a.buyer_tokens, &a.mint, &a.royalty_tokens, buyer.clone(), royalty, &[])?;
        pay(&a.token_program, &a.buyer_tokens, &a.mint, &a.treasury_tokens, buyer.clone(), treasury, &[])?;
        burn(&a.token_program, &a.buyer_tokens, &a.mint, buyer.clone(), burned, &[])?;
        let collection = a.record.in_collection.then_some(&*a.equipment_collection);
        metaplex::transfer(&a.asset, collection, &buyer, &a.custody, &buyer, &a.core_program, &[&[b"custody", &[a.config.custody_bump]]])?;
        ctx.accounts.record.state = ItemState::AtWallet;
        let l = &ctx.accounts.listing;
        emit!(Sold { version: VERSION, item_key: l.item_key, asset: l.asset, seller: l.seller, buyer: ctx.accounts.buyer.key(),
            price, seller_amount, royalty, treasury, burned, mint: l.mint });
        Ok(())
    }

    /// Seller withdraws the listing; the asset returns to the seller.
    pub fn cancel_listing(ctx: Context<CloseListing>) -> Result<()> {
        require_keys_eq!(ctx.accounts.caller.key(), ctx.accounts.listing.seller, LunaError::NotSeller);
        close_listing(ctx, CloseReason::Cancel)
    }

    /// Anyone may close an expired listing; the asset can only go back to the recorded seller.
    pub fn expire_listing(ctx: Context<CloseListing>) -> Result<()> {
        require!(Clock::get()?.unix_timestamp >= ctx.accounts.listing.expires_at, LunaError::NotExpired);
        close_listing(ctx, CloseReason::Expire)
    }

    // ------------------------------------------------------------ funded orders (design §4.4)

    /// Funder escrows tLD for an off-chain order. Refunds only ever go to `funder_tokens`.
    pub fn fund_order(ctx: Context<FundOrder>, order_id: [u8; 16], amount: u64, deadline: i64) -> Result<()> {
        let a = &ctx.accounts;
        require!(!a.config.paused, LunaError::Paused);
        require!((1..=MAX_AMOUNT).contains(&amount), LunaError::BadAmount);
        let now = Clock::get()?.unix_timestamp;
        require!(deadline > now && deadline <= now + MAX_ORDER_SECONDS, LunaError::BadDeadline);
        pay(&a.token_program, &a.funder_tokens, &a.mint, &a.vault, a.funder.to_account_info(), amount, &[])?;
        let o = &mut ctx.accounts.order;
        o.order_id = order_id;
        o.funder = ctx.accounts.funder.key();
        o.refund = ctx.accounts.funder_tokens.key();
        o.mint = ctx.accounts.mint.key();
        o.amount = amount;
        o.deadline = deadline;
        o.state = OrderState::Funded;
        o.bump = ctx.bumps.order;
        emit!(OrderFunded { version: VERSION, order_id, funder: o.funder, amount, mint: o.mint, deadline });
        Ok(())
    }

    /// The service claims the order for a (wallet-free) supplier.
    pub fn accept_order(ctx: Context<ServiceOrder>, supplier: [u8; 32]) -> Result<()> {
        require!(!ctx.accounts.config.paused, LunaError::Paused);
        let o = &mut ctx.accounts.order;
        require!(o.state == OrderState::Funded, LunaError::BadState);
        require!(Clock::get()?.unix_timestamp < o.deadline, LunaError::ListingExpired);
        o.state = OrderState::Accepted;
        o.supplier = supplier;
        emit!(OrderAccepted { version: VERSION, order_id: o.order_id, supplier });
        Ok(())
    }

    /// Delivery attested by the service after the in-game delivery commit: supplier share to the game reserve
    /// (Java credits the supplier's ledger), fees to treasury, burn, then the vault and order close.
    pub fn settle_order(ctx: Context<SettleOrder>) -> Result<()> {
        let a = &ctx.accounts;
        require!(!a.config.paused, LunaError::Paused);
        require!(a.order.state == OrderState::Accepted, LunaError::BadState);
        require!(Clock::get()?.unix_timestamp < a.order.deadline, LunaError::ListingExpired);
        let amount = a.order.amount;
        let (treasury, burned) = (share(amount, a.config.order_treasury_bps), share(amount, a.config.order_burn_bps));
        let payout = amount - treasury - burned;
        let seeds: &[&[&[u8]]] = &[&[b"order", &a.order.order_id, &[a.order.bump]]];
        let authority = a.order.to_account_info();
        pay(&a.token_program, &a.vault, &a.mint, &a.reserve_tokens, authority.clone(), payout, seeds)?;
        pay(&a.token_program, &a.vault, &a.mint, &a.treasury_tokens, authority.clone(), treasury, seeds)?;
        burn(&a.token_program, &a.vault, &a.mint, authority.clone(), burned, seeds)?;
        close_vault(&a.token_program, &a.vault, &a.funder, authority, seeds)?;
        emit!(OrderSettled { version: VERSION, order_id: a.order.order_id, supplier: a.order.supplier, payout, treasury, burned });
        Ok(())
    }

    /// Funder cancels an order nobody accepted.
    pub fn cancel_order(ctx: Context<RefundOrder>) -> Result<()> {
        require_keys_eq!(ctx.accounts.caller.key(), ctx.accounts.order.funder, LunaError::NotSeller);
        require!(ctx.accounts.order.state == OrderState::Funded, LunaError::BadState);
        refund_order(ctx, CloseReason::Cancel)
    }

    /// Anyone may expire an order after its deadline; value returns only to the recorded refund account.
    pub fn expire_order(ctx: Context<RefundOrder>) -> Result<()> {
        require!(Clock::get()?.unix_timestamp >= ctx.accounts.order.deadline, LunaError::NotExpired);
        refund_order(ctx, CloseReason::Expire)
    }
}

fn close_listing(ctx: Context<CloseListing>, reason: CloseReason) -> Result<()> {
    let a = &ctx.accounts;
    let collection = a.record.in_collection.then_some(&*a.equipment_collection);
    metaplex::transfer(&a.asset, collection, &a.caller.to_account_info(), &a.custody, &a.seller, &a.core_program,
        &[&[b"custody", &[a.config.custody_bump]]])?;
    ctx.accounts.record.state = ItemState::AtWallet;
    let l = &ctx.accounts.listing;
    emit!(ListingClosed { version: VERSION, item_key: l.item_key, asset: l.asset, seller: l.seller, reason });
    Ok(())
}

fn close_vault<'info>(program: &Interface<'info, TokenInterface>, vault: &InterfaceAccount<'info, TokenAccount>, rent_to: &AccountInfo<'info>,
                      authority: AccountInfo<'info>, seeds: &[&[&[u8]]]) -> Result<()> {
    token_interface::close_account(CpiContext::new_with_signer(program.key(), token_interface::CloseAccount {
        account: vault.to_account_info(), destination: rent_to.clone(), authority }, seeds))
}

fn refund_order(ctx: Context<RefundOrder>, reason: CloseReason) -> Result<()> {
    let a = &ctx.accounts;
    let seeds: &[&[&[u8]]] = &[&[b"order", &a.order.order_id, &[a.order.bump]]];
    let authority = a.order.to_account_info();
    pay(&a.token_program, &a.vault, &a.mint, &a.refund_tokens, authority.clone(), a.vault.amount, seeds)?;
    close_vault(&a.token_program, &a.vault, &a.funder, authority, seeds)?;
    emit!(OrderClosed { version: VERSION, order_id: a.order.order_id, refunded: a.order.amount, reason });
    Ok(())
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

#[account]
#[derive(InitSpace)]
pub struct Listing {
    pub seller: Pubkey,
    pub item_key: [u8; 32],
    pub asset: Pubkey,
    pub price: u64,
    pub mint: Pubkey,
    pub expires_at: i64,
    pub bump: u8,
}

#[derive(AnchorSerialize, AnchorDeserialize, Clone, Copy, PartialEq, Eq, InitSpace)]
pub enum OrderState { Funded, Accepted }

#[account]
#[derive(InitSpace)]
pub struct Order {
    pub order_id: [u8; 16],
    pub funder: Pubkey,
    pub refund: Pubkey,
    pub mint: Pubkey,
    pub amount: u64,
    pub deadline: i64,
    pub state: OrderState,
    pub supplier: [u8; 32],
    pub bump: u8,
}

#[derive(AnchorSerialize, AnchorDeserialize, Clone, Copy, PartialEq, Eq)]
pub enum CloseReason { Cancel, Expire }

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

#[derive(Accounts)]
pub struct ListItem<'info> {
    #[account(mut)]
    pub seller: Signer<'info>,
    #[account(seeds = [b"config"], bump = config.bump, has_one = equipment_collection)]
    pub config: Account<'info, Config>,
    #[account(mut, seeds = [b"item", record.item_key.as_ref()], bump = record.bump, has_one = asset)]
    pub record: Account<'info, ItemRecord>,
    #[account(init, payer = seller, space = 8 + Listing::INIT_SPACE, seeds = [b"listing", asset.key().as_ref()], bump)]
    pub listing: Account<'info, Listing>,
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
    pub system_program: Program<'info, System>,
}

#[derive(Accounts)]
pub struct Buy<'info> {
    #[account(mut)]
    pub buyer: Signer<'info>,
    #[account(seeds = [b"config"], bump = config.bump, has_one = equipment_collection)]
    pub config: Box<Account<'info, Config>>,
    #[account(mut, seeds = [b"item", listing.item_key.as_ref()], bump = record.bump, has_one = asset)]
    pub record: Box<Account<'info, ItemRecord>>,
    #[account(mut, seeds = [b"listing", asset.key().as_ref()], bump = listing.bump, has_one = asset, has_one = seller, has_one = mint, close = seller)]
    pub listing: Box<Account<'info, Listing>>,
    /// CHECK: matched by has_one.
    #[account(mut)]
    pub asset: UncheckedAccount<'info>,
    /// CHECK: matched by has_one; receives the listing rent.
    #[account(mut)]
    pub seller: UncheckedAccount<'info>,
    #[account(mut)]
    pub mint: Box<InterfaceAccount<'info, Mint>>,
    #[account(mut, token::mint = mint, token::authority = buyer, token::token_program = token_program)]
    pub buyer_tokens: Box<InterfaceAccount<'info, TokenAccount>>,
    #[account(init_if_needed, payer = buyer, associated_token::mint = mint, associated_token::authority = seller, associated_token::token_program = token_program)]
    pub seller_tokens: Box<InterfaceAccount<'info, TokenAccount>>,
    #[account(mut, associated_token::mint = mint, associated_token::authority = config.royalty, associated_token::token_program = token_program)]
    pub royalty_tokens: Box<InterfaceAccount<'info, TokenAccount>>,
    #[account(mut, associated_token::mint = mint, associated_token::authority = config.treasury, associated_token::token_program = token_program)]
    pub treasury_tokens: Box<InterfaceAccount<'info, TokenAccount>>,
    /// CHECK: PDA.
    #[account(seeds = [b"custody"], bump = config.custody_bump)]
    pub custody: UncheckedAccount<'info>,
    /// CHECK: matched by has_one.
    pub equipment_collection: UncheckedAccount<'info>,
    /// CHECK: address constraint.
    #[account(address = metaplex::CORE)]
    pub core_program: UncheckedAccount<'info>,
    pub token_program: Interface<'info, TokenInterface>,
    pub associated_token_program: Program<'info, AssociatedToken>,
    pub system_program: Program<'info, System>,
}

#[derive(Accounts)]
pub struct CloseListing<'info> {
    #[account(mut)]
    pub caller: Signer<'info>,
    #[account(seeds = [b"config"], bump = config.bump, has_one = equipment_collection)]
    pub config: Account<'info, Config>,
    #[account(mut, seeds = [b"item", listing.item_key.as_ref()], bump = record.bump, has_one = asset)]
    pub record: Account<'info, ItemRecord>,
    #[account(mut, seeds = [b"listing", asset.key().as_ref()], bump = listing.bump, has_one = asset, has_one = seller, close = seller)]
    pub listing: Account<'info, Listing>,
    /// CHECK: matched by has_one.
    #[account(mut)]
    pub asset: UncheckedAccount<'info>,
    /// CHECK: matched by has_one; receives the asset and the rent.
    #[account(mut)]
    pub seller: UncheckedAccount<'info>,
    /// CHECK: PDA.
    #[account(seeds = [b"custody"], bump = config.custody_bump)]
    pub custody: UncheckedAccount<'info>,
    /// CHECK: matched by has_one.
    pub equipment_collection: UncheckedAccount<'info>,
    /// CHECK: address constraint.
    #[account(address = metaplex::CORE)]
    pub core_program: UncheckedAccount<'info>,
}

#[derive(Accounts)]
#[instruction(order_id: [u8; 16])]
pub struct FundOrder<'info> {
    #[account(mut)]
    pub funder: Signer<'info>,
    #[account(seeds = [b"config"], bump = config.bump, constraint = config.allowed_mint == mint.key() @ LunaError::MintNotAllowed)]
    pub config: Box<Account<'info, Config>>,
    #[account(init, payer = funder, space = 8 + Order::INIT_SPACE, seeds = [b"order", order_id.as_ref()], bump)]
    pub order: Box<Account<'info, Order>>,
    pub mint: Box<InterfaceAccount<'info, Mint>>,
    #[account(mut, token::mint = mint, token::authority = funder, token::token_program = token_program)]
    pub funder_tokens: Box<InterfaceAccount<'info, TokenAccount>>,
    #[account(init, payer = funder, associated_token::mint = mint, associated_token::authority = order, associated_token::token_program = token_program)]
    pub vault: Box<InterfaceAccount<'info, TokenAccount>>,
    pub token_program: Interface<'info, TokenInterface>,
    pub associated_token_program: Program<'info, AssociatedToken>,
    pub system_program: Program<'info, System>,
}

#[derive(Accounts)]
pub struct ServiceOrder<'info> {
    pub service: Signer<'info>,
    #[account(seeds = [b"config"], bump = config.bump, has_one = service)]
    pub config: Account<'info, Config>,
    #[account(mut, seeds = [b"order", order.order_id.as_ref()], bump = order.bump)]
    pub order: Account<'info, Order>,
}

#[derive(Accounts)]
pub struct SettleOrder<'info> {
    pub service: Signer<'info>,
    #[account(seeds = [b"config"], bump = config.bump, has_one = service)]
    pub config: Box<Account<'info, Config>>,
    #[account(mut, seeds = [b"order", order.order_id.as_ref()], bump = order.bump, has_one = funder, has_one = mint, close = funder)]
    pub order: Box<Account<'info, Order>>,
    /// CHECK: matched by has_one; receives rent.
    #[account(mut)]
    pub funder: UncheckedAccount<'info>,
    #[account(mut)]
    pub mint: Box<InterfaceAccount<'info, Mint>>,
    #[account(mut, associated_token::mint = mint, associated_token::authority = order, associated_token::token_program = token_program)]
    pub vault: Box<InterfaceAccount<'info, TokenAccount>>,
    #[account(mut, associated_token::mint = mint, associated_token::authority = config.reserve, associated_token::token_program = token_program)]
    pub reserve_tokens: Box<InterfaceAccount<'info, TokenAccount>>,
    #[account(mut, associated_token::mint = mint, associated_token::authority = config.treasury, associated_token::token_program = token_program)]
    pub treasury_tokens: Box<InterfaceAccount<'info, TokenAccount>>,
    pub token_program: Interface<'info, TokenInterface>,
}

#[derive(Accounts)]
pub struct RefundOrder<'info> {
    pub caller: Signer<'info>,
    #[account(mut, seeds = [b"order", order.order_id.as_ref()], bump = order.bump, has_one = funder, has_one = mint, close = funder)]
    pub order: Box<Account<'info, Order>>,
    /// CHECK: matched by has_one; receives rent.
    #[account(mut)]
    pub funder: UncheckedAccount<'info>,
    pub mint: Box<InterfaceAccount<'info, Mint>>,
    #[account(mut, associated_token::mint = mint, associated_token::authority = order, associated_token::token_program = token_program)]
    pub vault: Box<InterfaceAccount<'info, TokenAccount>>,
    #[account(mut, address = order.refund)]
    pub refund_tokens: Box<InterfaceAccount<'info, TokenAccount>>,
    pub token_program: Interface<'info, TokenInterface>,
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

#[event] pub struct Listed { pub version: u8, pub item_key: [u8; 32], pub asset: Pubkey, pub seller: Pubkey, pub price: u64, pub mint: Pubkey, pub expires_at: i64 }
#[event] pub struct Sold { pub version: u8, pub item_key: [u8; 32], pub asset: Pubkey, pub seller: Pubkey, pub buyer: Pubkey, pub price: u64, pub seller_amount: u64, pub royalty: u64, pub treasury: u64, pub burned: u64, pub mint: Pubkey }
#[event] pub struct ListingClosed { pub version: u8, pub item_key: [u8; 32], pub asset: Pubkey, pub seller: Pubkey, pub reason: CloseReason }
#[event] pub struct OrderFunded { pub version: u8, pub order_id: [u8; 16], pub funder: Pubkey, pub amount: u64, pub mint: Pubkey, pub deadline: i64 }
#[event] pub struct OrderAccepted { pub version: u8, pub order_id: [u8; 16], pub supplier: [u8; 32] }
#[event] pub struct OrderSettled { pub version: u8, pub order_id: [u8; 16], pub supplier: [u8; 32], pub payout: u64, pub treasury: u64, pub burned: u64 }
#[event] pub struct OrderClosed { pub version: u8, pub order_id: [u8; 16], pub refunded: u64, pub reason: CloseReason }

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
    #[msg("Amount out of bounds")] BadAmount,
    #[msg("Deadline out of bounds")] BadDeadline,
    #[msg("Quoted price does not match the listing")] PriceMismatch,
    #[msg("Mint is not the supported mint")] MintNotAllowed,
    #[msg("Listing or order has expired")] ListingExpired,
    #[msg("Not yet expired")] NotExpired,
    #[msg("Only the seller or funder may do this")] NotSeller,
}
