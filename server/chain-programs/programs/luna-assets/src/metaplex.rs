//! Hand-encoded Metaplex Core CPI (same byte layout as `SolanaChainAdapter`; no mpl-core crate, so no Anchor version pin).
use anchor_lang::prelude::*;
use anchor_lang::solana_program::instruction::{AccountMeta, Instruction};
use anchor_lang::solana_program::program::invoke_signed;

pub const CORE: Pubkey = pubkey!("CoREENxT6tW1HoK8ypY1SxRMZTcVPm7R94rH4PZNhX7d");

const CREATE_COLLECTION_V1: u8 = 1;
const UPDATE_PLUGIN_V1: u8 = 6;
const BURN_V1: u8 = 12;
const TRANSFER_V1: u8 = 14;
const UPDATE_V1: u8 = 15;
const CREATE_V2: u8 = 20;
const PERMANENT_FREEZE: u8 = 5;

fn string(out: &mut Vec<u8>, s: &str) {
    out.extend_from_slice(&(s.len() as u32).to_le_bytes());
    out.extend_from_slice(s.as_bytes());
}

/// An optional Core account: absent accounts are passed as the Core program id.
fn opt(key: Option<Pubkey>, signer: bool, writable: bool) -> AccountMeta {
    match key {
        Some(k) if writable => AccountMeta::new(k, signer),
        Some(k) => AccountMeta::new_readonly(k, signer),
        None => AccountMeta::new_readonly(CORE, false),
    }
}

fn call(metas: Vec<AccountMeta>, data: Vec<u8>, infos: &[AccountInfo], seeds: &[&[&[u8]]]) -> Result<()> {
    invoke_signed(&Instruction { program_id: CORE, accounts: metas, data }, infos, seeds).map_err(Into::into)
}

/// Owner stored in a Core AssetV1 account (key byte 1, owner at 1..33).
pub fn asset_owner(asset: &AccountInfo) -> Result<Pubkey> {
    require_keys_eq!(*asset.owner, CORE, crate::LunaError::NotCoreAsset);
    let data = asset.try_borrow_data()?;
    require!(data.len() >= 33 && data[0] == 1, crate::LunaError::NotCoreAsset);
    Ok(Pubkey::try_from(&data[1..33]).unwrap())
}

/// Collection a Core asset belongs to (UpdateAuthority::Collection = 2), if any.
pub fn asset_collection(asset: &AccountInfo) -> Result<Option<Pubkey>> {
    let data = asset.try_borrow_data()?;
    require!(data.len() >= 34, crate::LunaError::NotCoreAsset);
    Ok(if data[33] == 2 && data.len() >= 66 { Some(Pubkey::try_from(&data[34..66]).unwrap()) } else { None })
}

pub fn create_collection<'a>(collection: &AccountInfo<'a>, update_authority: &AccountInfo<'a>, payer: &AccountInfo<'a>,
                             system: &AccountInfo<'a>, core: &AccountInfo<'a>, name: &str, uri: &str, seeds: &[&[&[u8]]]) -> Result<()> {
    let mut data = vec![CREATE_COLLECTION_V1];
    string(&mut data, name);
    string(&mut data, uri);
    data.push(0); // plugins: None
    call(vec![AccountMeta::new(collection.key(), true), AccountMeta::new_readonly(update_authority.key(), false),
              AccountMeta::new(payer.key(), true), AccountMeta::new_readonly(system.key(), false)],
         data, &[collection.clone(), update_authority.clone(), payer.clone(), system.clone(), core.clone()], seeds)
}

/// CreateV2 of an asset in `collection`, signed by the collection's update authority. `frozen` adds a
/// PermanentFreezeDelegate (authority: collection update authority) that starts frozen.
#[allow(clippy::too_many_arguments)]
pub fn create_asset<'a>(asset: &AccountInfo<'a>, collection: &AccountInfo<'a>, authority: &AccountInfo<'a>, payer: &AccountInfo<'a>,
                        owner: &AccountInfo<'a>, system: &AccountInfo<'a>, core: &AccountInfo<'a>, name: &str, uri: &str,
                        frozen: bool, seeds: &[&[&[u8]]]) -> Result<()> {
    let mut data = vec![CREATE_V2, 0];
    string(&mut data, name);
    string(&mut data, uri);
    if frozen {
        data.extend_from_slice(&[1, 1, 0, 0, 0, PERMANENT_FREEZE, 1, 0]); // Some([{PermanentFreeze{frozen:true}, authority: None}])
    } else {
        data.push(0);
    }
    data.push(0); // external plugin adapters: None
    call(vec![AccountMeta::new(asset.key(), true), AccountMeta::new(collection.key(), false),
              AccountMeta::new_readonly(authority.key(), true), AccountMeta::new(payer.key(), true),
              AccountMeta::new_readonly(owner.key(), false), opt(None, false, false),
              AccountMeta::new_readonly(system.key(), false), opt(None, false, false)],
         data, &[asset.clone(), collection.clone(), authority.clone(), payer.clone(), owner.clone(), system.clone(), core.clone()], seeds)
}

/// TransferV1 by the current owner (`authority`). `collection` must be given when the asset is in one.
#[allow(clippy::too_many_arguments)]
pub fn transfer<'a>(asset: &AccountInfo<'a>, collection: Option<&AccountInfo<'a>>, payer: &AccountInfo<'a>, authority: &AccountInfo<'a>,
                    new_owner: &AccountInfo<'a>, core: &AccountInfo<'a>, seeds: &[&[&[u8]]]) -> Result<()> {
    let mut infos = vec![asset.clone(), payer.clone(), authority.clone(), new_owner.clone(), core.clone()];
    if let Some(c) = collection { infos.push(c.clone()); }
    call(vec![AccountMeta::new(asset.key(), false), opt(collection.map(|c| c.key()), false, false),
              AccountMeta::new(payer.key(), true), AccountMeta::new_readonly(authority.key(), true),
              AccountMeta::new_readonly(new_owner.key(), false), opt(None, false, false), opt(None, false, false)],
         vec![TRANSFER_V1, 0], &infos, seeds)
}

/// BurnV1 by the owner.
pub fn burn<'a>(asset: &AccountInfo<'a>, collection: Option<&AccountInfo<'a>>, payer: &AccountInfo<'a>, authority: &AccountInfo<'a>,
                core: &AccountInfo<'a>, seeds: &[&[&[u8]]]) -> Result<()> {
    let mut infos = vec![asset.clone(), payer.clone(), authority.clone(), core.clone()];
    if let Some(c) = collection { infos.push(c.clone()); }
    call(vec![AccountMeta::new(asset.key(), false), opt(collection.map(|c| c.key()), false, true),
              AccountMeta::new(payer.key(), true), AccountMeta::new_readonly(authority.key(), true),
              opt(None, false, false), opt(None, false, false)],
         vec![BURN_V1, 0], &infos, seeds)
}

/// UpdateV1 of the asset URI by the collection update authority.
pub fn update_uri<'a>(asset: &AccountInfo<'a>, collection: &AccountInfo<'a>, payer: &AccountInfo<'a>, authority: &AccountInfo<'a>,
                      system: &AccountInfo<'a>, core: &AccountInfo<'a>, uri: &str, seeds: &[&[&[u8]]]) -> Result<()> {
    let mut data = vec![UPDATE_V1, 0, 1];
    string(&mut data, uri);
    data.push(0); // new update authority: None
    call(vec![AccountMeta::new(asset.key(), false), AccountMeta::new_readonly(collection.key(), false),
              AccountMeta::new(payer.key(), true), AccountMeta::new_readonly(authority.key(), true),
              AccountMeta::new_readonly(system.key(), false), opt(None, false, false)],
         data, &[asset.clone(), collection.clone(), payer.clone(), authority.clone(), system.clone(), core.clone()], seeds)
}

/// UpdatePluginV1 PermanentFreezeDelegate { frozen } by the collection update authority.
pub fn set_frozen<'a>(asset: &AccountInfo<'a>, collection: &AccountInfo<'a>, payer: &AccountInfo<'a>, authority: &AccountInfo<'a>,
                      system: &AccountInfo<'a>, core: &AccountInfo<'a>, frozen: bool, seeds: &[&[&[u8]]]) -> Result<()> {
    call(vec![AccountMeta::new(asset.key(), false), AccountMeta::new(collection.key(), false),
              AccountMeta::new(payer.key(), true), AccountMeta::new_readonly(authority.key(), true),
              AccountMeta::new_readonly(system.key(), false), opt(None, false, false)],
         vec![UPDATE_PLUGIN_V1, PERMANENT_FREEZE, frozen as u8], &[asset.clone(), collection.clone(), payer.clone(), authority.clone(), system.clone(), core.clone()], seeds)
}
