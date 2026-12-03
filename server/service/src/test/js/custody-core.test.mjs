// P14 UX-01: Wallet Standard edge cases, currency labels, automatic status and safe retry (node --test).
import test from 'node:test';
import assert from 'node:assert/strict';
import { CHAIN, CURRENCIES, connect, follow, money, operations, returnToGame, sign, usableWallets } from '../../main/resources/wallet/custody-core.mjs';

const LINKED = 'Linked1111111111111111111111111111111111111';
const signer = (behaviour = async ({ transaction }) => [{ signedTransaction: Uint8Array.from([...transaction, 9]) }]) => ({
  'solana:signTransaction': { supportedTransactionVersions: ['legacy', 0], signTransaction: behaviour }
});
const wallet = ({ chains = [CHAIN], accounts = [{ address: LINKED, chains: [CHAIN] }], connectError, sig } = {}) => ({
  name: 'Test wallet', chains, accounts: [],
  features: { 'standard:connect': { connect: async () => { if (connectError) throw connectError; return { accounts }; } }, ...signer(sig) }
});
const code = (c) => (e) => e.code === c;
const memory = () => { const m = new Map(); return { getItem: (k) => m.get(k) ?? null, setItem: (k, v) => m.set(k, v) }; };

test('no wallet, a wallet without devnet, the wrong account and cancellations have their own codes', async () => {
  await assert.rejects(connect([], LINKED), code('wallet_missing'));
  await assert.rejects(connect([wallet({ chains: ['solana:mainnet'] })], LINKED), code('wallet_devnet_unsupported'));
  assert.equal(usableWallets([wallet({ chains: ['solana:mainnet'] })]).unsupported.length, 1);
  await assert.rejects(connect([wallet({ accounts: [{ address: 'Other111111111111111111111111111111111111111', chains: [CHAIN] }] })], LINKED),
    code('wallet_wrong_account'));
  await assert.rejects(connect([wallet({ accounts: [{ address: LINKED, chains: ['solana:mainnet'] }] })], LINKED), code('wallet_devnet_unsupported'));
  await assert.rejects(connect([wallet({ connectError: Object.assign(new Error('User rejected the request.'), { code: 4001 }) })], LINKED),
    code('wallet_connect_cancelled'));
  const connected = await connect([wallet()], LINKED);
  assert.equal(connected.account.address, LINKED);
  const cancelled = await connect([wallet({ sig: async () => { throw new Error('Transaction declined by user'); } })], LINKED);
  await assert.rejects(sign(cancelled, btoa('abc')), code('wallet_signing_cancelled'));
  assert.equal(await sign(connected, btoa('abc')), btoa('abc\u0009'));
});

test('Gold, LD, test LD and test SOL are never shown with the same label', () => {
  const labels = Object.values(CURRENCIES).map((c) => c.label);
  assert.equal(new Set(labels).size, 4);
  assert.match(money('tld', 1_500_000), /thử nghiệm \(devnet\)$/);
  assert.match(money('sol', 5000), /SOL thử nghiệm/);
  assert.doesNotMatch(money('ld', 1_000_000), /devnet/);
  assert.doesNotMatch(money('gold', 3), /LD/);
});

test('status follows the receipt by itself when the RPC recovers', async () => {
  const replies = [new Error('fetch failed'), { state: 'submitted', network: 'degraded' }, new Error('503'),
    { state: 'finalized_not_applied', network: 'up' }, { state: 'applied', network: 'up', signature: 'sig' }];
  const seen = [];
  let clock = 0;
  const final = await follow(async () => { const r = replies.shift(); if (r instanceof Error) throw r; return r; }, 'op-1',
    { onState: (s) => seen.push(s.state), sleep: async (ms) => { clock += ms; }, now: () => clock });
  assert.equal(final.state, 'applied');
  assert.deepEqual(seen, ['unknown', 'submitted', 'unknown', 'finalized_not_applied', 'applied']);
});

test('reload keeps the operation; retry rechecks it before asking for a new signature', async () => {
  const storage = memory();
  let signatures = 0, prepared = 0, status = 'submitted', clock = 1_000_000;
  const api = async (path, method, body, key) => {
    if (path.startsWith('/custody/v1/operations/')) return { operation: 'op-7', state: status };
    prepared++;
    assert.equal(key, 'key-1', 'the same request key every time, so the server returns the same operation');
    return { operation: 'op-7', transaction: btoa('tx'), fee: { payer: 'wallet', lamports: 5000 } };
  };
  const counting = { wallet: wallet({ sig: async ({ transaction }) => { signatures++; return [{ signedTransaction: transaction }]; } }), account: { address: LINKED } };
  const args = () => ({ api, store: operations(storage, 42), signer: counting, submit: async () => 'sig-' + signatures, item: 'sword',
    now: () => clock, newKey: () => 'key-1' });

  const first = await returnToGame(args());
  assert.equal(first.operation, 'op-7');
  assert.equal(signatures, 1);
  // Reload (a new store over the same storage) and cancel: the operation and its signature are still there.
  assert.equal(operations(storage, 42).get('op-7').signature, 'sig-1');
  // Retry too soon: the earlier signature may still land, so no second signature is requested.
  clock += 30_000;
  await assert.rejects(returnToGame(args()), (e) => e.code === 'retry_wait');
  assert.equal(signatures, 1);
  // The receipt arrived meanwhile: retry resumes it, no new signature.
  status = 'finalized_not_applied';
  const resumed = await returnToGame(args());
  assert.equal(resumed.resumed, true);
  assert.equal(signatures, 1);
  // Expired without a receipt: after the window the same operation is signed again.
  status = 'submitted';
  clock += 200_000;
  await returnToGame(args());
  assert.equal(signatures, 2);
  assert.equal(prepared, 2);
});
