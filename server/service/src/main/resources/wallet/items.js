// P14 UX-01 item page: DOM glue over custody-core.mjs (the tested logic).
import { CHAIN, connect, failure, follow, money, operations, returnToGame, sign, FINAL } from '/custody/v1/custody-core.mjs';

const RPC = 'https://api.devnet.solana.com';
const SALE_FEES = { royalty: 300, treasury: 100, burn: 100 }; // basis points, program Config (ADR-13)
const el = (id) => document.getElementById(id);
const wallets = [];
let session, address, store, busy = false;

const register = (...providers) => { wallets.push(...providers.filter((p) => !wallets.includes(p))); return () => {}; };
window.addEventListener('wallet-standard:register-wallet', (event) => event.detail({ register }));
window.dispatchEvent(new CustomEvent('wallet-standard:app-ready', { detail: { register } }));

function status(message, isError = false) {
  el('status').textContent = message;
  el('status').classList.toggle('error', isError);
}

async function api(path, method = 'GET', data, key) {
  const headers = {};
  if (session) headers.Authorization = 'Bearer ' + session.accessToken;
  if (data !== undefined) headers['Content-Type'] = 'application/json';
  if (key) headers['Idempotency-Key'] = key;
  const response = await fetch(path, { method, headers, cache: 'no-store', body: data === undefined ? undefined : JSON.stringify(data) });
  const body = await response.json().catch(() => ({}));
  if (!response.ok) throw failure(body.code || 'http_' + response.status, body.detail);
  return body;
}

/** Sends the wallet-signed transaction to devnet; the receipt, not this reply, decides the outcome. */
async function submit(signed) {
  const response = await fetch(RPC, { method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ jsonrpc: '2.0', id: 1, method: 'sendTransaction', params: [signed, { encoding: 'base64' }] }) });
  const body = await response.json();
  if (body.error) throw failure('chain_unavailable', body.error.message);
  return body.result;
}

function run(task) {
  return async (event) => {
    event?.preventDefault?.();
    if (busy) return;
    busy = true;
    status('');
    document.querySelectorAll('button').forEach((b) => { b.disabled = true; });
    try { await task(event?.currentTarget); } catch (error) { status(error.message || 'Chưa hoàn tất.', true); } finally {
      busy = false;
      document.querySelectorAll('button').forEach((b) => { b.disabled = false; });
    }
  };
}

const explorer = (kind, id) => 'https://explorer.solana.com/' + kind + '/' + encodeURIComponent(id) + '?cluster=devnet';
const STATES = { submitted: 'Đã gửi, chờ xác nhận', incomplete: 'Chưa hoàn tất: thử lại', finalized_not_applied: 'Đã xác nhận, đang áp dụng',
  applied: 'Hoàn tất', quarantine: 'Đang được kiểm tra', cancelled: 'Đã huỷ, vật phẩm ở lại game', abandoned: 'Đã huỷ, vật phẩm ở lại game', unknown: 'Mất kết nối, sẽ tự cập nhật' };
const NETWORK = { up: '', degraded: ' (Solana RPC chậm: trạng thái sẽ tự cập nhật)', out_of_service: ' (chuỗi tạm dừng)', unreachable: ' (mất kết nối)' };

function button(container, label, action, secondary = true) {
  const b = document.createElement('button');
  b.type = 'button';
  b.textContent = label;
  if (secondary) b.className = 'secondary';
  b.addEventListener('click', run(action));
  container.append(b);
  return b;
}

function link(container, text, href) {
  const a = Object.assign(document.createElement('a'), { href, textContent: text, target: '_blank', rel: 'noopener noreferrer' });
  container.append(a, ' ');
}

async function track(id, line) {
  history.replaceState(null, '', '?op=' + encodeURIComponent(id));
  const final = await follow(api, id, { onState: (s) => { line.textContent = (STATES[s.state] || s.state) + (NETWORK[s.network] || ''); } });
  if (final && (FINAL.includes(final.state) || final.state === 'incomplete')) {
    if (final.state !== 'incomplete') store.drop(id);
    history.replaceState(null, '', location.pathname);
    await load();
  }
}

async function load() {
  address = undefined;
  try { address = (await api('/wallet')).address; } catch (error) { if (error.code !== 'no_wallet') throw error; }
  el('wallet-address').textContent = address || 'Chưa có ví liên kết.';
  el('link-wallet').hidden = Boolean(address);
  el('balances').textContent = 'Phí mạng trả bằng ' + money('sol', 5000) + '. Gold và LD là số dư trong game, không phải token.';
  const inventory = await api('/sanctuary/trades/v1/inventory');
  const list = el('in-game');
  list.replaceChildren();
  for (const gear of inventory.gear || []) {
    const row = document.createElement('li');
    row.append(Object.assign(document.createElement('strong'), { textContent: gear.template_id }), ' ',
      Object.assign(document.createElement('code'), { textContent: gear.id }), document.createElement('br'));
    if (address && !gear.equipped_member) button(row, 'Xuất ra ví (máy chủ trả phí)', () => exportItem(gear.id, row));
    list.append(row);
  }
  const chainList = el('on-chain');
  chainList.replaceChildren();
  for (const item of await api('/custody/v1/items')) chainList.append(renderChainItem(item));
  const pending = new URLSearchParams(location.search).get('op') || store.all().find((op) => op.id)?.id;
  if (pending) {
    const line = document.createElement('p');
    el('on-chain').prepend(line);
    track(pending, line);
  }
}

function renderChainItem(item) {
  const row = document.createElement('li');
  const line = Object.assign(document.createElement('p'), { className: 'state', textContent: item.state + (item.legacy ? ' (tài sản cũ P9)' : '') });
  row.append(Object.assign(document.createElement('code'), { textContent: item.item }), line);
  link(row, 'Tài sản trên Explorer', explorer('address', item.asset));
  for (const step of item.history || []) {
    const p = document.createElement('p');
    p.className = 'muted';
    p.textContent = step.kind + ' · ' + (STATES[step.status] || step.status) + ' · ví ' + step.wallet + ' ';
    if (step.signature) link(p, 'giao dịch', explorer('tx', step.signature));
    row.append(p);
  }
  if (item.state === 'exporting' && item.operation_state === 'incomplete') {
    // The export transaction failed or expired: cancel it to keep the item in the game, then export again if wanted (#472).
    const actions = document.createElement('div');
    actions.className = 'row';
    button(actions, 'Huỷ xuất, giữ trong game', async () => {
      await api('/custody/v1/operations/' + encodeURIComponent(item.operation) + '/cancel', 'POST');
      store.drop(item.operation);
      await load();
    });
    row.append(actions);
  }
  if (item.state === 'at_wallet' && item.held_by_you) {
    const actions = document.createElement('div');
    actions.className = 'row';
    button(actions, 'Đưa về game (bạn ký, phí ' + money('sol', 5000) + ')', () => returnItem(item.item, line), false);
    const to = Object.assign(document.createElement('input'), { placeholder: 'Ví nhận (địa chỉ Solana)', maxLength: 44 });
    to.setAttribute('aria-label', 'Ví nhận quà');
    actions.append(to);
    button(actions, 'Tặng qua ví', () => giftItem(item.item, to.value.trim(), line));
    const price = Object.assign(document.createElement('input'), { type: 'number', min: '0.0001', step: '0.0001', placeholder: 'Giá (LD thử nghiệm)' });
    price.setAttribute('aria-label', 'Giá bán');
    actions.append(price);
    button(actions, 'Xem phí bán', () => salePreview(Number(price.value), line));
    row.append(actions);
  }
  return row;
}

async function exportItem(item, row) {
  const prior = store.forItem(item, 'export');
  const key = prior?.key || crypto.randomUUID();
  const op = await api('/custody/v1/exports', 'POST', { item }, key);
  store.put({ id: op.operation, kind: 'export', item, key });
  const line = document.createElement('p');
  row.append(line);
  await track(op.operation, line);
}

async function returnItem(item, line) {
  const signer = await connect(wallets, address);
  const result = await returnToGame({ api, store, signer, submit, item });
  line.textContent = result.resumed ? 'Đã có thao tác trước: tiếp tục theo dõi.' : 'Đã ký và gửi.';
  await track(result.operation, line);
}

async function giftItem(item, to, line) {
  const quote = await api('/custody/v1/gifts', 'POST', { item, to });
  const who = quote.recipient_linked ? 'ví này đã liên kết với một tài khoản Luna Dust' : 'ví này chưa liên kết tài khoản Luna Dust nào';
  if (!window.confirm('Tặng ' + item + ' tới ' + to + ' (' + who + '). Phí ' + money('sol', quote.fee.lamports) + '. Không thể hoàn tác.')) return;
  const signer = await connect(wallets, address);
  const signature = await submit(await sign(signer, quote.transaction));
  line.textContent = 'Đã gửi quà. ';
  link(line, 'Xem giao dịch', explorer('tx', signature));
}

function salePreview(price, line) {
  if (!(price > 0)) throw failure('invalid_price', 'Nhập giá lớn hơn 0.');
  const minor = Math.round(price * 1e6);
  const cut = (bps) => Math.floor(minor * bps / 10_000);
  const seller = minor - cut(SALE_FEES.royalty) - cut(SALE_FEES.treasury) - cut(SALE_FEES.burn);
  line.textContent = 'Người mua trả ' + money('tld', minor) + '; bạn nhận ' + money('tld', seller) + ' (bản quyền 3%, kho 1%, đốt 1%). '
    + 'Niêm yết dùng chợ ký quỹ mới; người mua ký một lần.';
}

el('login').addEventListener('submit', run(async (form) => {
  const credentials = Object.fromEntries(new FormData(form));
  try { session = await api('/auth/login', 'POST', credentials); } finally { form.elements.password.value = ''; }
  store = operations(localStorage, session.accountId);
  el('login').hidden = true;
  el('account').hidden = false;
  await load();
}));
el('logout').addEventListener('click', run(() => { session = undefined; el('account').hidden = true; el('login').hidden = false; }));
el('refresh').addEventListener('click', run(load));
el('load-wallet').addEventListener('click', run(load));
el('start-link').addEventListener('click', run(async () => {
  const challenge = await api('/wallet/challenge', 'POST');
  Object.assign(el('link-page'), { href: '/wallet/link.html?c=' + encodeURIComponent(challenge.challengeId), hidden: false });
  status('Mở trang liên kết, ký bằng ví, rồi bấm Kiểm tra liên kết.');
}));
status(CHAIN === 'solana:devnet' ? 'Chỉ dùng Solana devnet: tài sản thử nghiệm, không có giá trị.' : '');
