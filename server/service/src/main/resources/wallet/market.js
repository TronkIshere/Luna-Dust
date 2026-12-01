'use strict';

const root = '/sanctuary/market/v1/bridge';
const chain = 'solana:devnet';
const el = (id) => document.getElementById(id);
const wallets = [];
const base58 = /^[1-9A-HJ-NP-Za-km-z]{64,90}$/;
let session;
let address;
let busy = false;
let history = [];

const register = (...providers) => {
  wallets.push(...providers.filter((provider) => !wallets.includes(provider)));
  renderWallets();
  return () => {
    for (const provider of providers) {
      const index = wallets.indexOf(provider);
      if (index !== -1) wallets.splice(index, 1);
    }
    renderWallets();
  };
};
window.addEventListener('wallet-standard:register-wallet', (event) => event.detail({ register }));
window.dispatchEvent(new CustomEvent('wallet-standard:app-ready', { detail: { register } }));

const errors = {
  market_bridge_missing: 'Tài khoản này chưa có quyền dùng quầy thử nghiệm hoặc biên nhận không tồn tại.',
  market_bridge_unconfirmed: 'Solana chưa xác nhận giao dịch này. Hãy kiểm tra lại sau.',
  market_bridge_proof_used: 'Biên nhận này đã có chữ ký. Hãy kiểm tra giao dịch đã lưu.',
  market_bridge_wallet_required: 'Hãy liên kết ví thử nghiệm trước.',
  market_bridge_pending: 'Bạn đang có một lệnh rút đang xử lý.',
  expedition_active: 'Hãy trở về Sanctuary trước khi nạp hoặc rút.',
  unauthenticated: 'Phiên đăng nhập đã hết hạn. Hãy đăng xuất rồi đăng nhập lại.'
};
const states = {
  quoted: 'Chờ ký', credited: 'Đã cộng vào chợ', held: 'Đang rút', paid: 'Đã chuyển về ví', refunded: 'Đã hoàn vào chợ'
};

function status(message, isError = false) {
  el('status').textContent = message;
  el('status').classList.toggle('error', isError);
}

async function api(path, method = 'GET', data, key) {
  const headers = {};
  if (session) headers.Authorization = 'Bearer ' + session.accessToken;
  if (data !== undefined) headers['Content-Type'] = 'application/json';
  if (key) headers['Idempotency-Key'] = key;
  const response = await fetch(path, {
    method, headers, cache: 'no-store', body: data === undefined ? undefined : JSON.stringify(data)
  });
  const body = await response.json().catch(() => ({}));
  if (!response.ok) {
    const error = new Error(errors[body.code] || body.detail || 'Không nhận được phản hồi của quầy.');
    error.code = body.code;
    error.httpStatus = response.status;
    throw error;
  }
  return body;
}

function stored(kind, value) {
  const key = 'luna-market:' + session.accountId + ':' + address + ':' + kind;
  if (value === null) sessionStorage.removeItem(key);
  else if (value !== undefined) sessionStorage.setItem(key, JSON.stringify(value));
  else return JSON.parse(sessionStorage.getItem(key));
}

function renderWallets() {
  const select = el('wallets');
  const previous = select.value;
  select.replaceChildren();
  for (const [index, wallet] of wallets.entries()) {
    const signer = wallet.features['solana:signTransaction'];
    if (wallet.features['standard:connect'] && wallet.chains.includes(chain)
        && signer?.supportedTransactionVersions?.includes('legacy')) {
      select.add(new Option(wallet.name, String(index)));
    }
  }
  if ([...select.options].some((option) => option.value === previous)) select.value = previous;
  if (!select.options.length) select.add(new Option('Chưa tìm thấy ví Solana hỗ trợ devnet', ''));
  select.disabled = busy || select.value === '';
  el('sign').disabled = busy || select.value === '' || Boolean(address && session && stored('deposit'));
}

function run(task) {
  return async (event) => {
    event.preventDefault();
    if (busy) return;
    busy = true;
    status('');
    for (const button of document.querySelectorAll('button')) button.disabled = true;
    renderWallets();
    try {
      await task(event.currentTarget);
    } catch (error) {
      status(error.message || 'Tác vụ chưa hoàn tất.', true);
    } finally {
      busy = false;
      for (const button of document.querySelectorAll('button')) button.disabled = false;
      renderWallets();
    }
  };
}

function amount(form) {
  return Math.round(Number(new FormData(form).get('amount')) * 100) * 10_000;
}

async function loadAccount() {
  el('transfers').hidden = true;
  el('link-wallet').hidden = true;
  try {
    address = (await api('/wallet')).address;
  } catch (error) {
    if (error.code !== 'no_wallet') throw error;
    address = undefined;
    el('wallet-address').textContent = 'Chưa có ví liên kết.';
    el('link-wallet').hidden = false;
    return;
  }
  el('wallet-address').textContent = address;
  await loadReceipts();
  el('transfers').hidden = false;
  const withdrawal = stored('withdraw');
  el('withdraw').elements.amount.readOnly = Boolean(withdrawal);
  if (withdrawal) el('withdraw').elements.amount.value = withdrawal.amount_minor / 1_000_000;
}

function addButton(container, label, action) {
  const button = document.createElement('button');
  button.type = 'button';
  button.className = 'secondary';
  button.textContent = label;
  button.disabled = busy;
  button.addEventListener('click', run(action));
  container.append(button);
}

function renderReceipts() {
  const list = el('receipts');
  list.replaceChildren();
  const pending = stored('deposit');
  el('resume').hidden = !pending;
  if (!history.length) list.append('Chưa có giao dịch.');
  for (const receipt of history) {
    const row = document.createElement('li');
    const title = document.createElement('strong');
    const amount = (receipt.amount_minor / 1_000_000).toLocaleString('vi-VN');
    const action = receipt.direction === 'deposit' ? 'Nạp' : 'Rút';
    const state = receipt.state === 'quoted' && receipt.signature ? 'Chờ xác nhận' : states[receipt.state];
    title.textContent = action + ' ' + amount + ' LD  /  ' + state;
    const id = document.createElement('code');
    id.className = 'receipt-id';
    id.textContent = receipt.id;
    row.append(title, id);
    const actions = document.createElement('div');
    actions.className = 'row';
    if (receipt.signature) {
      const link = document.createElement('a');
      link.href = 'https://explorer.solana.com/tx/' + encodeURIComponent(receipt.signature) + '?cluster=devnet';
      link.target = '_blank';
      link.rel = 'noopener noreferrer';
      link.textContent = 'Xem trên Solana Explorer';
      actions.append(link);
    }
    if (receipt.state === 'quoted' && receipt.signature) {
      addButton(actions, 'Kiểm tra đã nạp', () => confirm(receipt.id, receipt.signature));
    }
    row.append(actions);
    if (receipt.state === 'quoted' && !receipt.signature) {
      const details = document.createElement('details');
      const label = document.createElement('summary');
      label.textContent = 'Xác nhận bằng chữ ký đã gửi';
      const signature = document.createElement('input');
      signature.setAttribute('aria-label', 'Chữ ký giao dịch Solana');
      signature.maxLength = 90;
      signature.spellcheck = false;
      details.append(label, signature);
      addButton(details, 'Kiểm tra chữ ký', async () => {
        const value = signature.value.trim();
        if (!base58.test(value)) throw new Error('Nhập chữ ký giao dịch Solana hợp lệ.');
        await confirm(receipt.id, value);
      });
      row.append(details);
    }
    list.append(row);
  }
}

async function loadReceipts() {
  history = (await api(root)).transfers;
  const pending = stored('deposit');
  if (pending && history.some((row) => row.id === pending.id && row.state === 'credited')) stored('deposit', null);
  renderReceipts();
}

async function confirm(id, signature) {
  await api(root + '/deposits/' + id + '/confirm', 'POST', { signature }, 'proof-' + signature);
  status('Đã xác nhận nạp LD vào chợ.');
  await loadReceipts();
}

async function submitSigned(pending) {
  status('Đang gửi giao dịch đã ký lên Solana devnet…');
  let result;
  try {
    result = await api(root + '/deposits/' + pending.id + '/transaction', 'POST', pending.data);
  } catch (error) {
    await loadReceipts().catch(() => {});
    throw new Error(error.message + ' Bản ký được giữ trên tab để thử gửi lại.');
  }
  await loadReceipts();
  try {
    await confirm(result.id, result.signature);
  } catch (error) {
    if (error.code !== 'market_bridge_unconfirmed') throw error;
    status('Đã gửi lên devnet. Khi Solana xác nhận, bấm Kiểm tra đã nạp để cộng LD vào chợ.');
  }
}

el('login').addEventListener('submit', run(async (form) => {
  const credentials = Object.fromEntries(new FormData(form));
  try {
    const { accessToken, accountId } = await api('/auth/login', 'POST', credentials);
    session = { accessToken, accountId };
  } finally {
    form.elements.password.value = '';
  }
  el('login').hidden = true;
  el('account').hidden = false;
  await loadAccount();
}));

el('logout').addEventListener('click', run(() => {
  session = undefined;
  address = undefined;
  history = [];
  el('account').hidden = true;
  el('login').hidden = false;
  el('link-page').hidden = true;
  el('link-page').removeAttribute('href');
  el('receipts').replaceChildren();
  el('wallet-address').textContent = '';
  el('deposit').reset();
  el('withdraw').reset();
}));

el('start-link').addEventListener('click', run(async () => {
  const challenge = await api('/wallet/challenge', 'POST');
  const page = el('link-page');
  page.href = '/wallet/link.html?c=' + encodeURIComponent(challenge.challengeId);
  page.hidden = false;
  status('Mở trang liên kết. Khi ký xong, quay lại tab này và bấm Kiểm tra liên kết.');
}));
el('load-wallet').addEventListener('click', run(loadAccount));
el('refresh').addEventListener('click', run(loadReceipts));
el('resend').addEventListener('click', run(() => submitSigned(stored('deposit'))));
el('clear-retry').addEventListener('click', run(() => {
  stored('deposit', null);
  renderReceipts();
  status('Đã bỏ bản ký trên tab. Hãy kiểm tra chữ ký trong biên nhận trước khi tạo lần nạp mới.');
}));

el('deposit').addEventListener('submit', run(async (form) => {
  if (stored('deposit')) throw new Error('Hãy xử lý giao dịch đã ký trước khi nạp thêm.');
  const wallet = wallets[Number(el('wallets').value)];
  if (!el('wallets').value || !wallet) throw new Error('Chọn ví hỗ trợ Solana devnet.');
  const { accounts } = await wallet.features['standard:connect'].connect();
  const account = accounts.find((item) => item.address === address && item.chains.includes(chain)
    && item.features.includes('solana:signTransaction'));
  if (!account) throw new Error('Hãy chọn đúng ví đã liên kết và bật Solana devnet trong ví.');
  const quote = await api(root + '/deposits', 'POST', { amount_minor: amount(form) }, crypto.randomUUID());
  await loadReceipts();
  const { blockhash, transaction } = await api(root + '/deposits/' + quote.id + '/transaction');
  const bytes = Uint8Array.from(atob(transaction), (character) => character.charCodeAt(0));
  status('Kiểm tra số LD và ký trong ví.');
  const [{ signedTransaction }] = await wallet.features['solana:signTransaction'].signTransaction({
    account, chain, transaction: bytes
  });
  const pending = { id: quote.id, data: { blockhash, transaction: btoa(String.fromCharCode(...signedTransaction)) } };
  stored('deposit', pending);
  renderReceipts();
  await submitSigned(pending);
}));

el('withdraw').addEventListener('submit', run(async (form) => {
  const pending = stored('withdraw') || { key: crypto.randomUUID(), amount_minor: amount(form) };
  stored('withdraw', pending);
  form.elements.amount.readOnly = true;
  try {
    await api(root + '/withdrawals', 'POST', { amount_minor: pending.amount_minor }, pending.key);
  } catch (error) {
    if (error.httpStatus >= 400 && error.httpStatus < 500) {
      stored('withdraw', null);
      form.elements.amount.readOnly = false;
    }
    throw error;
  }
  stored('withdraw', null);
  form.elements.amount.readOnly = false;
  form.reset();
  status('Yêu cầu rút đã được ghi nhận. Làm mới biên nhận để xem kết quả.');
  await loadReceipts();
}));
