// P14 UX-01: wallet and custody logic shared by the item page and the P15 browser client. No DOM access here, so
// node --test covers it (server/service/src/test/js). Every failure is an Error with a stable `code`.

export const CHAIN = 'solana:devnet';

/** Currencies are never shown with the same label: Gold and LD are game balances, the test ones live on devnet. */
export const CURRENCIES = {
  gold: { label: 'Gold', where: 'game', decimals: 0 },
  ld: { label: 'LD', where: 'game market', decimals: 6 },
  tld: { label: 'LD thử nghiệm (devnet)', where: 'Solana devnet token', decimals: 6 },
  sol: { label: 'SOL thử nghiệm (devnet)', where: 'Solana devnet fee', decimals: 9 }
};

export function money(kind, minor) {
  const c = CURRENCIES[kind];
  if (!c) throw failure('unknown_currency');
  const value = Number(minor) / 10 ** c.decimals;
  return value.toLocaleString('vi-VN', { maximumFractionDigits: c.decimals }) + ' ' + c.label;
}

export function failure(code, detail) {
  const error = new Error(MESSAGES[code] || detail || code);
  error.code = code;
  return error;
}

/** Player text and the retry action for each code the page can meet (the API table is in the UX spec). */
export const MESSAGES = {
  wallet_missing: 'Chưa tìm thấy ví Solana. Cài một ví hỗ trợ Wallet Standard rồi tải lại trang.',
  wallet_devnet_unsupported: 'Ví này không hỗ trợ Solana devnet. Bật devnet trong ví hoặc chọn ví khác.',
  wallet_wrong_account: 'Ví đang mở tài khoản khác với ví đã liên kết. Chuyển sang đúng tài khoản rồi thử lại.',
  wallet_connect_cancelled: 'Bạn đã huỷ kết nối ví. Bấm lại để kết nối.',
  wallet_signing_cancelled: 'Bạn đã huỷ ký. Không có gì được gửi; có thể ký lại.',
  link_wallet_first: 'Hãy liên kết ví trước.',
  wallet_not_holder: 'Ví đã liên kết không còn giữ vật phẩm này.',
  item_in_transition: 'Vật phẩm đang có thao tác chưa xong. Chờ trạng thái cập nhật.',
  bridge_reconciliation: 'Hệ thống đang đối soát chuỗi. Thử lại sau.',
  bridge_migrating: 'Cầu cũ đang chuyển đổi. Dùng trang vật phẩm mới.',
  chain_unavailable: 'Solana RPC tạm thời không phản hồi. Thử lại cùng yêu cầu.',
  custody_disabled: 'Lưu ký chưa bật trên máy chủ này.',
  invalid_recipient: 'Địa chỉ ví nhận không hợp lệ.',
  gift_to_self: 'Không thể tặng cho chính ví của bạn.',
  retry_wait: 'Chữ ký trước có thể vẫn đang được xử lý. Chờ trạng thái trước khi ký lại.',
  not_cancellable: 'Thao tác này chưa thể huỷ: giao dịch có thể vẫn đang xử lý. Chờ trạng thái cập nhật.',
  chain_state_unexpected: 'Trên chuỗi đã có thay đổi cho vật phẩm này nên không huỷ được. Hệ thống sẽ đối soát; liên hệ hỗ trợ nếu kéo dài.'
};

/** Wallet Standard wallets that can sign legacy devnet transactions, and the ones that cannot (for a clear message). */
export function usableWallets(wallets) {
  const usable = [], unsupported = [];
  for (const wallet of wallets) {
    const signer = wallet.features?.['solana:signTransaction'];
    const solana = (wallet.chains || []).some((c) => c.startsWith('solana:'));
    if (wallet.features?.['standard:connect'] && signer?.supportedTransactionVersions?.includes('legacy')
        && wallet.chains.includes(CHAIN)) usable.push(wallet);
    else if (solana) unsupported.push(wallet);
  }
  return { usable, unsupported };
}

const rejected = (error) => error?.code === 4001 || /reject|cancel|denied|declined/i.test(String(error?.message || error?.name || ''));

/** Connects and returns the account matching the linked address on devnet. */
export async function connect(wallets, linkedAddress) {
  const { usable, unsupported } = usableWallets(wallets);
  if (!usable.length) throw failure(unsupported.length ? 'wallet_devnet_unsupported' : 'wallet_missing');
  const wallet = usable.find((w) => w.accounts?.some((a) => a.address === linkedAddress)) || usable[0];
  let accounts;
  try {
    ({ accounts } = await wallet.features['standard:connect'].connect());
  } catch (error) {
    if (rejected(error)) throw failure('wallet_connect_cancelled');
    throw error;
  }
  if (!accounts?.length) throw failure('wallet_connect_cancelled');
  const account = accounts.find((a) => a.address === linkedAddress);
  if (!account) throw failure('wallet_wrong_account');
  if (!(account.chains || wallet.chains).includes(CHAIN)) throw failure('wallet_devnet_unsupported');
  return { wallet, account };
}

/** Asks the wallet to sign the server-built transaction (base64) and returns the signed bytes as base64. */
export async function sign({ wallet, account }, transaction) {
  const bytes = Uint8Array.from(atob(transaction), (c) => c.charCodeAt(0));
  try {
    const [{ signedTransaction }] = await wallet.features['solana:signTransaction'].signTransaction({ account, chain: CHAIN, transaction: bytes });
    return btoa(String.fromCharCode(...signedTransaction));
  } catch (error) {
    if (rejected(error)) throw failure('wallet_signing_cancelled');
    throw error;
  }
}

/**
 * Pending operations survive reload and cancellation: they are kept per account in storage and the page URL carries
 * `?op=<id>`, so the same operation is followed instead of starting a new one.
 */
export function operations(storage, account) {
  const key = 'luna-custody:' + account;
  const read = () => JSON.parse(storage.getItem(key) || '{}');
  const write = (all) => storage.setItem(key, JSON.stringify(all));
  return {
    all: () => Object.values(read()),
    get: (id) => read()[id],
    forItem: (item, kind) => Object.values(read()).find((op) => op.item === item && op.kind === kind),
    put(op) { const all = read(); all[op.id] = { ...all[op.id], ...op }; write(all); return all[op.id]; },
    drop(id) { const all = read(); delete all[id]; write(all); }
  };
}

export const FINAL = ['applied', 'quarantine'];

/**
 * Follows an operation until a final state. A failed or unavailable status call (RPC or service down) is not an
 * outcome: polling continues with backoff, so the status catches up by itself when the receipt arrives.
 */
export async function follow(api, id, { onState = () => {}, sleep = (ms) => new Promise((r) => setTimeout(r, ms)), maxMs = 600_000, now = Date.now } = {}) {
  const start = now();
  let delay = 2_000, last;
  while (now() - start < maxMs) {
    try {
      last = await api('/custody/v1/operations/' + id);
      onState(last);
      if (FINAL.includes(last.state) || last.state === 'incomplete') return last;
      delay = 2_000;
    } catch (error) {
      onState({ operation: id, state: 'unknown', network: 'unreachable', error: error.code || 'network' });
      delay = Math.min(delay * 2, 30_000);
    }
    await sleep(delay);
  }
  return last;
}

/** A return signed less than this long ago may still land (blockhash lifetime); never ask for a second signature sooner. */
export const RESIGN_AFTER_MS = 120_000;

/**
 * Return to game. Reuses the stored request key, so the server answers with the same operation. Before any new
 * signature it rechecks that operation: applied → done; a receipt recorded → follow it; signed recently → wait.
 */
export async function returnToGame({ api, store, signer, submit, item, now = Date.now, newKey = () => crypto.randomUUID() }) {
  const prior = store.forItem(item, 'return');
  if (prior) {
    const status = await api('/custody/v1/operations/' + prior.id);
    if (FINAL.includes(status.state) || status.state === 'finalized_not_applied') return { operation: prior.id, resumed: true, status };
    if (prior.signedAt && now() - prior.signedAt < RESIGN_AFTER_MS) throw failure('retry_wait');
  }
  const key = prior?.key || newKey();
  const prepared = await api('/custody/v1/returns', 'POST', { item }, key);
  store.put({ id: prepared.operation, kind: 'return', item, key });
  const signed = await sign(signer, prepared.transaction);
  store.put({ id: prepared.operation, signedAt: now() });
  const signature = await submit(signed);
  store.put({ id: prepared.operation, signature });
  return { operation: prepared.operation, signature, fee: prepared.fee };
}
