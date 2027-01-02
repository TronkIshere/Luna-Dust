// Friends (#505, /social/v1): find a player by in-game name, send or answer a request, see where each friend is, and
// invite a friend to the party from anywhere (the service keeps the invitation until they come to the Sanctuary).
import type { ApiClient } from '../../shared/api';
import { h } from '../../shared/dom';
import { t } from '../../shared/i18n';
import { call, code, list, panel, text, type Json, type Panel } from './services';

const POLL_MS = 3000;

export function friendsPanel(
  api: ApiClient,
  signal: AbortSignal,
  onClose: () => void,
  /** Invites a friend to a party; absent when the caller is not free to form one. */
  invite: ((account: string) => void) | null,
): Panel {
  const ui = panel('friends', 'web.social.title', signal, onClose);
  const query = h('input', {
    id: 'friend-search',
    type: 'search',
    minlength: '2',
    maxlength: '24',
    'aria-label': t('web.social.search'),
    placeholder: t('web.social.search'),
  });
  const found = h('ul', { id: 'friend-results', class: 'players' });
  const search = h('form', { class: 'friend-search' }, query, h('button', { type: 'submit' }, t('web.social.find')));
  ui.element.insertBefore(h('div', {}, search, found), ui.body);
  const say = (failure: Parameters<typeof code>[0]) => (ui.notice.textContent = t('web.social.refused', code(failure)));

  let lastQuery = '';
  async function act(path: string, body?: unknown): Promise<void> {
    const result = await call(api, 'POST', path, signal, body);
    if (signal.aborted) return;
    if (!result.ok) say(result.failure);
    else ui.notice.textContent = '';
    await Promise.all([refresh(), lastQuery ? find(lastQuery) : undefined]);
  }

  /** Shows the players whose name starts with `q`, each with what can be done about them now. */
  async function find(q: string): Promise<void> {
    lastQuery = q;
    const result = await call(api, 'GET', `/social/v1/players?q=${encodeURIComponent(q)}`, signal);
    if (signal.aborted || q !== lastQuery) return; // A slow answer must not replace a newer search.
    if (!result.ok) {
      say(result.failure);
      return;
    }
    const rows = list(result.value['players']);
    found.replaceChildren(
      ...(rows.length ? rows.map(resultRow) : [h('li', { class: 'muted' }, t('web.social.nobody'))]),
    );
  }

  search.addEventListener('submit', (event) => {
    event.preventDefault();
    const q = query.value.trim();
    if (q.length >= 2) void find(q);
  });

  function resultRow(row: Json): HTMLElement {
    const account = text(row['account']);
    const relation = text(row['relation']);
    return h(
      'li',
      { 'data-found': account },
      text(row['name']),
      relation === 'none' || relation === 'incoming'
        ? h(
            'button',
            { 'data-befriend': account, click: () => void act('/social/v1/friends', { account }) },
            t(relation === 'none' ? 'web.social.add' : 'web.social.accept'),
          )
        : h('span', { class: 'muted' }, t(`web.social.relation_${relation}`)),
    );
  }

  async function refresh(): Promise<void> {
    const result = await call(api, 'GET', '/social/v1/friends', signal);
    if (signal.aborted || !result.ok) return;
    const v = result.value;
    const friendPath = (account: string, action: string) => `/social/v1/friends/${account}/${action}`;
    const section = (title: string, rows: HTMLElement[]) =>
      rows.length ? [h('h3', {}, t(title)), h('ul', { class: 'players' }, ...rows)] : [];
    ui.body.replaceChildren(
      ...section(
        'web.social.invitations',
        list(v['invitations']).map((row) =>
          h('li', { 'data-friend-invitation': text(row['id']) }, t('web.social.invited', text(row['name']))),
        ),
      ),
      ...section(
        'web.social.incoming',
        list(v['incoming']).map((row) => {
          const account = text(row['account']);
          return h(
            'li',
            { 'data-incoming': account },
            text(row['name']),
            h(
              'button',
              { 'data-accept': account, click: () => void act(friendPath(account, 'accept')) },
              t('web.social.accept'),
            ),
            h('button', { click: () => void act(friendPath(account, 'decline')) }, t('web.social.decline')),
          );
        }),
      ),
      ...section(
        'web.social.outgoing',
        list(v['outgoing']).map((row) => {
          const account = text(row['account']);
          return h(
            'li',
            { 'data-outgoing': account },
            text(row['name']),
            h('button', { click: () => void act(friendPath(account, 'cancel')) }, t('web.social.cancel')),
          );
        }),
      ),
      h('h3', {}, t('web.social.friends')),
      ...(list(v['friends']).length ? [] : [h('p', { class: 'muted' }, t('web.social.no_friends'))]),
      h(
        'ul',
        { id: 'friend-list', class: 'players' },
        ...list(v['friends']).map((row) => {
          const account = text(row['account']);
          const where = text(row['where']);
          return h(
            'li',
            { 'data-friend': account, 'data-where': where },
            `${text(row['name'])} · ${t(`web.social.where_${where === 'map' ? 'map' : where === 'sanctuary' ? 'sanctuary' : 'offline'}`)}`,
            invite
              ? h('button', { 'data-invite-friend': account, click: () => invite(account) }, t('ui.shared.invite'))
              : '',
            h('button', { click: () => void act(friendPath(account, 'remove')) }, t('web.social.remove')),
          );
        }),
      ),
    );
  }

  void refresh();
  // The search results follow the other player's answer too.
  ui.every(POLL_MS, () => Promise.all([refresh(), lastQuery ? find(lastQuery) : undefined]).then(() => undefined));
  return ui;
}
