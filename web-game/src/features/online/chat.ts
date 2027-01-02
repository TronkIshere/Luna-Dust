import './living.css';
import type { ApiClient } from '../../shared/api';
import { h } from '../../shared/dom';
import { currentLocale } from '../../shared/i18n';
import { call, list, text } from './services';

const path = '/social/v1/chat';
type Channel = 'area' | 'party' | 'world';

export function sanctuaryChat(api: ApiClient, signal: AbortSignal) {
  const vi = currentLocale() === 'vi';
  const labels = vi
    ? { area: 'Khu vực', party: 'Tổ đội', world: 'Thế giới' }
    : { area: 'Area', party: 'Party', world: 'World' };
  const muted = new Set<string>();
  let channel: Channel = 'area';
  let party = '',
    you = '',
    dungeon = false,
    generation = 0,
    stamp = '',
    busy = false;
  const tabs = h('div', { class: 'chat-tabs' });
  const log = h('div', { class: 'chat-log', role: 'log', 'aria-live': 'polite' });
  const status = h('small', { role: 'status' });
  const input = h('input', {
    maxlength: '240',
    autocomplete: 'off',
    placeholder: vi ? 'Nhập tin nhắn…' : 'Write a message…',
  });
  input.addEventListener('keydown', (e) => e.stopPropagation());
  const world = h('input', { type: 'checkbox' });
  const settings = h('div', { class: 'chat-settings' });
  const send = h('button', { type: 'submit' }, vi ? 'Gửi' : 'Send');
  const danger = h(
    'button',
    { type: 'button', class: 'chat-danger', click: () => void publish(true) },
    vi ? '⚠ Nguy hiểm' : '⚠ Danger',
  );
  const form = h(
    'form',
    {
      submit: (e) => {
        e.preventDefault();
        void publish(false);
      },
    },
    input,
    send,
    danger,
  );
  const title = h('summary', {}, vi ? 'Trò chuyện' : 'Chat');
  const root = h(
    'details',
    { class: 'sanctuary-chat', open: true },
    title,
    tabs,
    log,
    form,
    status,
    h(
      'details',
      {},
      h('summary', {}, vi ? 'Bộ lọc' : 'Filters'),
      h('label', {}, world, vi ? ' Kênh thế giới' : ' World channel'),
      settings,
    ),
  );
  world.addEventListener('change', () => {
    localStorage.setItem('luna-world-' + you, String(world.checked));
    select(!world.checked && channel === 'world' ? (dungeon ? 'party' : 'area') : channel);
  });
  function select(next: Channel) {
    generation++;
    fetching = false;
    channel = next;
    stamp = '';
    input.value = '';
    status.textContent = '';
    log.replaceChildren();
    settings.replaceChildren();
    tabs.replaceChildren();
    for (const id of ['area', 'party', 'world'] as const) {
      if ((id === 'area' && dungeon) || (id === 'party' && !party) || (id === 'world' && !world.checked)) continue;
      tabs.append(
        h(
          'button',
          { 'data-channel': id, 'aria-pressed': String(id === channel), click: () => select(id) },
          labels[id],
        ),
      );
    }
    danger.hidden = channel !== 'party';
    title.textContent = (vi ? 'Trò chuyện  /  ' : 'Chat  /  ') + labels[channel];
    void refresh();
  }
  async function moderate(action: string, id: string) {
    const result = await call(api, 'POST', path + '/moderation', signal, { action, message: id });
    status.textContent = result.ok
      ? action === 'report'
        ? vi
          ? 'Đã gửi báo cáo'
          : 'Report sent'
        : ''
      : vi
        ? 'Không thể cập nhật'
        : 'Could not update';
    await refresh();
  }
  let fetching = false;
  async function refresh() {
    if (!you || signal.aborted || (!root.open && channel !== 'party')) return;
    fetching = true;
    const token = ++generation;
    const result = await call(api, 'GET', path + '?channel=' + channel, signal);
    if (token !== generation) return;
    fetching = false;
    if (!result.ok || (channel === 'party' && result.value['scope'] !== party)) {
      log.replaceChildren();
      stamp = '';
      return;
    }
    const next = JSON.stringify([result.value, [...muted]]);
    if (stamp === next) return;
    const follow = log.scrollHeight - log.clientHeight - log.scrollTop < 20;
    stamp = next;
    log.replaceChildren();
    settings.replaceChildren();
    for (const id of muted)
      settings.append(
        h(
          'button',
          {
            click: () => {
              muted.delete(id);
              void refresh();
            },
          },
          (vi ? 'Bật tiếng #' : 'Unmute #') + id,
        ),
      );
    const blocks = result.value['blocked'];
    if (Array.isArray(blocks))
      for (const id of blocks)
        settings.append(
          h('button', { click: () => void moderate('unblock', text(id)) }, (vi ? 'Bỏ chặn #' : 'Unblock #') + text(id)),
        );
    for (const row of list(result.value['messages'])) {
      const id = text(row['id']),
        sender = text(row['sender']);
      if (muted.has(sender)) continue;
      const author = text(row['name']) || '#' + sender;
      const line = h(
        'div',
        { class: row['danger'] ? 'chat-ping' : '' },
        h('strong', {}, author + '  '),
        row['danger'] ? danger.textContent || '!' : text(row['body']),
      );
      if (sender !== you)
        line.append(
          h(
            'details',
            {},
            h('summary', { 'aria-label': author }, '⋯'),
            h(
              'button',
              {
                click: () => {
                  muted.add(sender);
                  void refresh();
                },
              },
              vi ? 'Tắt tiếng' : 'Mute',
            ),
            h('button', { click: () => void moderate('block', id) }, vi ? 'Chặn' : 'Block'),
            h('button', { click: () => void moderate('report', id) }, vi ? 'Báo cáo' : 'Report'),
          ),
        );
      log.append(line);
    }
    if (!log.childElementCount) log.append(h('small', {}, vi ? 'Chưa có tin nhắn' : 'No messages yet'));
    if (follow) log.scrollTop = log.scrollHeight;
    if (!root.open && channel === 'party' && log.lastElementChild?.classList.contains('chat-ping'))
      title.textContent = (log.lastElementChild.firstChild?.textContent ?? '') + ' ' + danger.textContent;
  }
  async function publish(ping: boolean) {
    if (busy || (!ping && !input.value.trim())) return;
    busy = send.disabled = danger.disabled = true;
    const draft = input.value;
    const result = await api.request({
      method: 'POST',
      path,
      signal,
      body: { channel, body: draft, danger: ping, ...(channel === 'party' ? { party } : {}) },
      parse: () => true,
    });
    busy = send.disabled = danger.disabled = false;
    if (!result.ok) {
      status.textContent = vi ? 'Chưa gửi được. Hãy đợi vài giây.' : 'Not sent. Wait a few seconds.';
      return;
    }
    status.textContent = '';
    if (!ping && input.value === draft) input.value = '';
    await refresh();
  }
  root.addEventListener('toggle', () => {
    if (root.open) {
      title.textContent = (vi ? 'Trò chuyện  /  ' : 'Chat  /  ') + labels[channel];
      void refresh();
    }
  });
  const poll = setInterval(() => {
    if (!fetching) void refresh();
  }, 2000);
  signal.addEventListener('abort', () => clearInterval(poll), { once: true });
  return {
    root,
    update(account: string, group: string, inside: boolean) {
      if (you === account && party === group && inside === dungeon) return;
      if (!you) world.checked = localStorage.getItem('luna-world-' + account) !== 'false';
      you = account;
      party = group;
      dungeon = inside;
      select(dungeon ? 'party' : 'area');
    },
  };
}
