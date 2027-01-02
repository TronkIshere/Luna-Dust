import './quest-board.css';
import { contractPaper, type Writ } from './contract-paper';
// The Quest Board (#450 R26/R27), ported from quest_board.gd and quest_board_actions.gd: papers by kind, six per page,
// newest-first as the service orders them; a paper's detail; event sign-ups, recruitment applications, the player's
// activity and expedition preparation. The same UI reads the hosted board (R26) or the offline preview (R27); only
// the hosted source can act. Every action posts, then reads the paper again (never a local guess).
import { h } from './dom';
import { t, currentLocale, display } from './i18n';

export interface BoardPost {
  readonly id: string;
  readonly kind: string;
  readonly title: string;
  readonly summary: string;
  readonly status: string;
}
export interface BoardPage {
  readonly revision: string;
  readonly page: number;
  readonly total: number;
  readonly previous_cursor: string | null;
  readonly next_cursor: string | null;
  readonly posts: readonly BoardPost[];
}
export interface BoardDetail extends BoardPost {
  readonly writ?: Writ;
  readonly previous?: Writ;
  readonly own_request?: boolean;
  readonly publisher?: string;
  readonly deadline?: string;
  readonly body: string;
  readonly facts: readonly { key: string; label: string; value: string }[];
  readonly subject_id: string | null;
}
/** A board write or activity read: the body on success, else the service's code. */
export type BoardReply = { ok: true; body: Record<string, unknown> } | { ok: false; code: string };
export interface BoardSource {
  page(kind: string, locale: string, cursor: string): Promise<BoardPage | null>;
  post(id: string, locale: string): Promise<BoardDetail | null>;
  /** The hosted board's other routes (relative to /sanctuary/quest-board/v1); null for the offline preview. */
  readonly hosted: { request(path: string, method: 'GET' | 'POST'): Promise<BoardReply> } | null;
}
export interface Preparation {
  readonly paper_id: string;
  readonly route: string;
  readonly party_id: string;
  readonly party_revision: number | string;
  readonly writ?: Writ;
}

const KINDS = ['all', 'expedition', 'recruitment', 'event', 'bounty', 'notice'];
const STATES = new Set(['open', 'closed', 'full', 'cancelled', 'unavailable']);
const state = (value: string) => t(STATES.has(value) ? `ui.quest_board.${value}` : `ui.quest_board.state_${value}`);
const ERRORS: Record<string, string> = {
  party_full: 'full',
  hold_expired: 'expired',
  party_closed: 'closed',
  board_post_closed: 'closed',
  event_closed: 'closed',
  already_in_party: 'already_in_party',
  player_already_has_hold: 'already_held',
  application_closed: 'closed',
};
const str = (v: unknown, fallback = ''): string => (typeof v === 'string' ? v : fallback);
/** An id or account the service sends as a string or a number. */
const idText = (v: unknown): string => (typeof v === 'string' || typeof v === 'number' ? String(v) : '');
const rows = (v: unknown): Record<string, unknown>[] =>
  Array.isArray(v) ? v.filter((r): r is Record<string, unknown> => typeof r === 'object' && r !== null) : [];

/** Opens the board in `parent` until closed (Escape, Close) or the signal aborts. */
export function openQuestBoard(
  parent: HTMLElement,
  source: BoardSource,
  signal: AbortSignal,
  onPrepare?: (prep: Preparation) => void,
  partyTerms?: (route: string) => HTMLElement | string,
  activeParty?: () => string | undefined,
  note?: HTMLElement,
): void {
  if (parent.querySelector('#quest-board')) return;
  const local = new AbortController();
  const done = AbortSignal.any([signal, local.signal]);
  const back = document.activeElement instanceof HTMLElement ? document.activeElement : null;
  const status = h('p', { class: 'notice', id: 'board-status', 'aria-live': 'polite' });
  const filter = h(
    'select',
    { id: 'board-filter' },
    ...KINDS.map((k) => h('option', { value: k }, t(`ui.quest_board.${k}`))),
  );
  const refresh = h('button', { id: 'board-refresh', hidden: true }, t('ui.quest_board.refresh'));
  const prev = h('button', { id: 'board-prev' }, t('ui.quest_board.previous'));
  const next = h('button', { id: 'board-next' }, t('ui.quest_board.next'));
  const pageLine = h('span', { id: 'board-page' });
  const grid = h('div', { class: 'papers', id: 'board-papers' });
  const list = h(
    'div',
    { class: 'board-list' },
    note ?? '',
    h('div', { class: 'row' }, h('label', { for: 'board-filter' }, t('ui.quest_board.filter')), filter, refresh),
    grid,
    h('div', { class: 'row' }, prev, pageLine, next),
  );
  const detail = h('div', { id: 'board-detail', hidden: true });
  const toList = h('button', { id: 'board-back', hidden: true }, t('ui.common.back'));
  const close = h('button', { id: 'board-close' }, t('ui.quest_board.close'));
  const header = h(
    'div',
    { class: 'row' },
    h('h2', { id: 'board-title' }, t('ui.quest_board.title')),
    source.hosted
      ? h('button', { id: 'board-activity', click: () => void activity() }, t('ui.quest_board.activity'))
      : h('span', { class: 'muted' }, t('ui.quest_board.preview')),
    toList,
    close,
  );
  const box = h(
    'dialog',
    {
      class: 'panel quest-board',
      id: 'quest-board',
      role: 'dialog',
      'aria-labelledby': 'board-title',
      'data-source': source.hosted ? 'hosted' : 'preview',
    },
    h('div', { class: 'board-surface' }, header, list, detail, status),
  );
  let view: BoardPage | null = null;
  let kind = 'all';
  let generation = 0;
  let watch: { generation: number; path: string; signature: string; redraw: () => Promise<void> } | undefined;
  const seats = (body: Record<string, unknown>) =>
    JSON.stringify(rows(body['applications']).map((r) => [r['id'], r['status'], r['deadline_at']]));
  let busy = false;
  let updated = false;

  const dismiss = () => {
    box.close();
    local.abort();
    back?.focus({ preventScroll: true });
  };
  done.addEventListener('abort', () => box.remove(), { once: true });
  box.addEventListener('cancel', (e) => {
    e.preventDefault();
    if (!detail.hidden) showList();
    else dismiss();
  });
  close.addEventListener('click', dismiss);
  addEventListener(
    'keydown',
    (event) => {
      if (
        !busy &&
        detail.hidden &&
        event.target !== filter &&
        (event.code === 'ArrowLeft' || event.code === 'ArrowRight')
      ) {
        event.preventDefault();
        event.stopImmediatePropagation();
        if (!event.repeat) (event.code === 'ArrowLeft' ? prev : next).click();
        return;
      }
      if (event.code !== 'Escape' && event.code !== 'Pad1') return;
      event.preventDefault();
      event.stopImmediatePropagation();
      if (!detail.hidden) showList();
      else dismiss();
    },
    { capture: true, signal: done },
  );
  filter.addEventListener('change', () => {
    kind = filter.value;
    void load('');
  });
  refresh.addEventListener('click', () => void load(''));
  prev.addEventListener('click', () => view?.previous_cursor != null && void load(view.previous_cursor));
  next.addEventListener('click', () => view?.next_cursor != null && void load(view.next_cursor));
  toList.addEventListener('click', showList);

  let selected = '';
  function showList(): void {
    generation++;
    detail.hidden = true;
    toList.hidden = true;
    list.hidden = false;
    status.textContent =
      view === null ? t('ui.quest_board.unavailable') : view.total === 0 ? t('ui.quest_board.empty') : '';
    (
      grid.querySelector<HTMLElement>('[data-paper="' + CSS.escape(selected) + '"]') ??
      grid.querySelector<HTMLElement>('button')
    )?.focus();
  }

  async function load(cursor: string): Promise<void> {
    const mine = ++generation;
    busy = true;
    if (!cursor) updated = false;
    status.textContent = t('ui.quest_board.loading');
    for (const b of [prev, next, filter]) b.disabled = true;
    const page = await source.page(kind, currentLocale(), cursor);
    if (done.aborted || mine !== generation) return;
    busy = false;
    filter.disabled = false;
    const direction = cursor && view && page ? Math.sign(page.page - view.page) : 0;
    view = page;
    const total = page?.total ?? 0;
    status.textContent = page === null ? t('ui.quest_board.unavailable') : total === 0 ? t('ui.quest_board.empty') : '';
    pageLine.textContent = t('ui.quest_board.page', page?.page ?? 1, Math.max(1, Math.ceil(total / 6)), total);
    refresh.textContent = t(updated ? 'ui.quest_board.new_posts' : 'ui.quest_board.refresh');
    refresh.hidden = !(page === null || updated);
    prev.disabled = page?.previous_cursor == null;
    next.disabled = page?.next_cursor == null;
    box.dataset['total'] = String(total);
    box.dataset['page'] = String(page?.page ?? 0);
    grid.replaceChildren(
      ...(page?.posts ?? []).map((post) =>
        h(
          'button',
          {
            class: `paper paper-${post.kind}`,
            'data-paper': post.id,
            title: post.title,
            'data-kind': post.kind,
            click: () => void read(post.id),
          },
          h('small', {}, t(`ui.quest_board.${post.kind}`)),
          h('strong', {}, post.title),
          h('span', {}, post.status === 'open' ? post.summary : t(`ui.quest_board.${post.status}`)),
        ),
      ),
    );
    if (direction && !matchMedia('(prefers-reduced-motion: reduce)').matches)
      grid.animate(
        [
          { transform: 'translateX(' + String(direction * 3) + '%)', opacity: 0.5 },
          { transform: 'translateX(0)', opacity: 1 },
        ],
        { duration: 170, easing: 'ease-out' },
      );
    grid.querySelector<HTMLElement>('button')?.focus({ preventScroll: true });
  }

  function openDetail(): void {
    list.hidden = true;
    detail.hidden = false;
    toList.hidden = false;
    delete detail.dataset['paper'];
    detail.replaceChildren();
    detail.scrollTop = 0;
    toList.focus();
  }

  async function read(id: string): Promise<void> {
    if (busy) return;
    const mine = ++generation;
    openDetail();
    status.textContent = t('ui.quest_board.loading');
    selected = id;
    const post = await source.post(id, currentLocale());
    if (done.aborted || mine !== generation) return;
    if (!post) {
      status.textContent = t('ui.quest_board.unavailable');
      return;
    }
    status.textContent = '';
    const actions = h('div', { class: 'board-actions', id: 'board-actions' });
    detail.dataset['paper'] = post.id;
    detail.dataset['kind'] = post.kind;
    detail.replaceChildren(
      h('h3', {}, post.title),
      h('p', {}, `${t(`ui.quest_board.${post.kind}`)} · ${t(`ui.quest_board.${post.status}`)}`),
      h('p', {}, post.body),
      h(
        'dl',
        {},
        ...post.facts.flatMap((f) => [
          h('dt', { 'data-fact': f.key }, f.label),
          h('dd', {}, f.key === 'contract' && f.value.startsWith('canto1:') ? display(f.value) : f.value),
        ]),
      ),
      actions,
    );
    if (post.writ) detail.replaceChildren(contractPaper(post, post.writ, post.previous), actions);
    const hosted = source.hosted;
    if (!hosted) return;
    if (post.own_request) {
      actions.textContent =
        currentLocale() === 'vi'
          ? 'Bạn đã gửi yêu cầu này. Một đội khác sẽ đi tìm thẻ đồng.'
          : 'You posted this request. Another party must recover the tag.';
      return;
    }
    const route =
      post.kind === 'expedition'
        ? post.subject_id
        : post.kind === 'recruitment'
          ? post.facts.find((f) => f.key === 'contract')?.value
          : null;
    if (
      post.writ?.type !== 'rescue' &&
      route &&
      partyTerms &&
      (post.kind !== 'recruitment' || post.subject_id === activeParty?.())
    )
      detail.insertBefore(h('div', { class: 'paper-party' }, partyTerms(route)), actions);
    if (post.kind === 'event' || post.kind === 'recruitment') void paperActions(post, actions, mine);
    if (
      (post.kind === 'expedition' || post.kind === 'recruitment') &&
      (post.status === 'open' || post.status === 'full')
    )
      detail.append(
        h(
          'button',
          { id: 'board-prepare', click: () => void prepare(post) },
          post.previous ? (currentLocale() === 'vi' ? 'Xác nhận lại' : 'Reconfirm') : t('ui.quest_board.prepare'),
        ),
      );
  }

  async function prepare(post: BoardDetail): Promise<void> {
    const id = post.id;
    const hosted = source.hosted;
    if (!hosted) return;
    const mine = generation;
    if (post.writ) {
      const fresh = await source.post(id, currentLocale());
      if (done.aborted || mine !== generation) return;
      if (!fresh || fresh.id !== id || fresh.status !== 'open') return read(id);
    }
    const reply = await hosted.request(`/posts/${encodeURIComponent(id)}/preparation`, 'GET');
    if (done.aborted || mine !== generation) return;
    if (reply.ok) {
      const b = reply.body;
      onPrepare?.({
        paper_id: str(b['paper_id']),
        ...(post.writ ? { writ: post.writ } : {}),
        route: str(b['route']),
        party_id: str(b['party_id']),
        party_revision: typeof b['party_revision'] === 'number' ? b['party_revision'] : str(b['party_revision']),
      });
      dismiss();
    } else
      status.textContent = t(
        reply.code === 'board_party_required' ? 'ui.quest_board.party_required' : 'ui.quest_board.paper_unavailable',
      );
  }

  /** quest_board_actions.gd: one write, then the same paper (or activity) read again. */
  async function perform(path: string, redraw: () => Promise<void>): Promise<void> {
    const hosted = source.hosted;
    if (!hosted || busy) return;
    busy = true;
    status.textContent = t('ui.quest_board.loading');
    const reply = await hosted.request(path, 'POST');
    busy = false;
    if (done.aborted) return;
    await redraw();
    if (reply.ok) status.textContent = path === '/parties' ? t('ui.quest_board.party_created') : '';
    else status.textContent = state(ERRORS[reply.code] ?? 'unavailable');
  }

  const action = (key: string, path: string, redraw: () => Promise<void>) =>
    h('button', { 'data-action': path.split('/').pop() ?? '', click: () => void perform(path, redraw) }, t(key));

  async function paperActions(post: BoardDetail, into: HTMLElement, mine: number): Promise<void> {
    const hosted = source.hosted;
    if (!hosted) return;
    const paper = encodeURIComponent(post.id);
    const redraw = async () => {
      if (post.kind === 'recruitment') return read(post.id);
      into.replaceChildren();
      await paperActions(post, into, generation);
    };
    if (post.kind === 'event') {
      const reply = await hosted.request(`/posts/${paper}/registration`, 'GET');
      if (done.aborted || mine !== generation) return;
      if (!reply.ok) return void (status.textContent = t('ui.quest_board.unavailable'));
      eventRows(reply.body, paper, into, redraw);
    } else {
      const route = `/posts/${paper}/applications`;
      const reply = await hosted.request(route, 'GET');
      if (done.aborted || mine !== generation) return;
      if (!reply.ok) return void (status.textContent = t('ui.quest_board.unavailable'));
      watch = { generation: mine, path: route, signature: seats(reply.body), redraw };
      const leader = reply.body['leader'] === true;
      if (!leader) detail.querySelector('#board-prepare')?.remove();
      const apps = rows(reply.body['applications']);
      for (const row of apps) into.append(application(row, leader, redraw));
      if (
        !leader &&
        !activeParty?.() &&
        !apps.some((r) => ['pending', 'held', 'confirmed', 'full'].includes(str(r['status'])))
      )
        into.append(action('ui.quest_board.apply', route, redraw));
    }
  }

  function eventRows(
    data: Record<string, unknown>,
    paper: string,
    into: HTMLElement,
    redraw: () => Promise<void>,
  ): void {
    const current = str(data['status'], 'not_registered');
    const registration = str(data['registration'], 'closed');
    into.append(
      h(
        'p',
        { 'data-registration': current },
        current === 'waitlisted' && typeof data['waitlist_position'] === 'number'
          ? t('ui.quest_board.waiting_position', data['waitlist_position'])
          : state(current),
      ),
    );
    if (registration === 'closed' && current !== 'cancelled') into.append(h('p', {}, state('closed')));
    const route = `/posts/${paper}/registration/`;
    if ((current === 'confirmed' || current === 'waitlisted') && registration !== 'cancelled')
      into.append(action('ui.quest_board.withdraw_signup', `${route}withdraw`, redraw));
    else if (registration === 'open' || registration === 'full')
      into.append(
        action(
          registration === 'full' ? 'ui.quest_board.join_waitlist' : 'ui.quest_board.register',
          `${route}register`,
          redraw,
        ),
      );
  }

  function application(row: Record<string, unknown>, leader: boolean, redraw: () => Promise<void>): HTMLElement {
    const current = str(row['status'], 'closed');
    const text = h('span', {}, `${leader ? `${idText(row['account'])} · ` : ''}${state(current)}`);
    const line = h('div', { class: 'row', 'data-application': idText(row['id']) }, text);
    const route = `/applications/${encodeURIComponent(idText(row['id']))}/`;
    if (leader && current === 'pending') line.append(action('ui.quest_board.approve', `${route}approve`, redraw));
    if (leader && ['pending', 'held', 'full'].includes(current))
      line.append(action('ui.quest_board.reject', `${route}reject`, redraw));
    if (!leader && ['pending', 'held', 'full'].includes(current)) {
      if (current === 'held') {
        // A held seat counts down from the service's own clock pair (server_time → deadline_at).
        const confirm = action('ui.quest_board.confirm_seat', `${route}confirm`, redraw);
        const left = Date.parse(str(row['deadline_at'])) - Date.parse(str(row['server_time']));
        const until = Date.now() + (Number.isFinite(left) ? Math.max(0, left) : 0);
        const tick = () => {
          const seconds = Math.ceil((until - Date.now()) / 1000);
          confirm.disabled = seconds <= 0;
          text.textContent = seconds > 0 ? t('ui.quest_board.hold_time', seconds) : state('expired');
          if (seconds > 0 && line.isConnected && !done.aborted) setTimeout(tick, 500);
        };
        line.append(confirm);
        tick();
      }
      line.append(action('ui.quest_board.withdraw_application', `${route}withdraw`, redraw));
    }
    return line;
  }

  async function activity(): Promise<void> {
    const hosted = source.hosted;
    if (!hosted || busy) return;
    const mine = ++generation;
    openDetail();
    const into = h('div', { class: 'board-actions', id: 'board-activity-list' });
    detail.append(into);
    const redraw = async () => {
      into.replaceChildren();
      await fill();
    };
    const fill = async () => {
      const events = await hosted.request('/registrations', 'GET');
      const apps = await hosted.request('/applications', 'GET');
      const history = await hosted.request('/contracts', 'GET');
      if (done.aborted || mine !== generation) return;
      if (!events.ok || !apps.ok) return void (status.textContent = t('ui.quest_board.unavailable'));
      status.textContent = '';
      watch = { generation: mine, path: '/applications', signature: seats(apps.body), redraw };
      const title = (row: Record<string, unknown>) =>
        str(currentLocale() === 'vi' ? (row['title_vi'] ?? row['title']) : row['title']);
      const vi = currentLocale() === 'vi';
      into.append(
        action('ui.quest_board.form_party', '/parties', redraw),
        h(
          'button',
          {
            'data-action': 'rescue',
            click: () =>
              void (async () => {
                if (busy) return;
                busy = true;
                const r = await hosted.request('/rescue', 'POST');
                busy = false;
                if (done.aborted || mine !== generation) return;
                if (r.ok) await read(str(r.body['id']));
                else
                  status.textContent =
                    r.code === 'board_paper_unavailable'
                      ? vi
                        ? 'Chưa có trường hợp hy sinh đủ điều kiện.'
                        : 'No unreported loss on record.'
                      : t('ui.quest_board.unavailable');
              })(),
          },
          vi ? 'Xin cứu hộ cho tổn thất gần nhất' : 'Request rescue for latest loss',
        ),
      );
      if (history.ok)
        for (const c of rows(history.body['contracts'])) {
          const active = c['status'] === 'active',
            paid = c['status'] === 'paid';
          const label = active
            ? vi
              ? 'Đã xuất phát · Quyền thưởng còn hiệu lực'
              : 'Departed · Reward protected'
            : paid
              ? vi
                ? 'Đã nhận thưởng'
                : 'Paid'
              : vi
                ? 'Không hoàn thành'
                : 'Failed';
          into.append(
            h(
              'p',
              { 'data-contract': str(c['id']) },
              display(str(c['route'])) +
                ' / ' +
                (c['objective'] === 'rescue' ? (vi ? 'Cứu hộ' : 'Rescue') : vi ? 'Săn' : 'Hunt') +
                ' / ' +
                label +
                ' / ' +
                (active || paid ? String(c['reward']) : '0') +
                (vi ? ' vàng' : ' gold'),
            ),
          );
        }
      into.append(h('h4', {}, t('ui.quest_board.my_events')));
      for (const row of rows(events.body['registrations'])) {
        into.append(h('p', {}, title(row)));
        eventRows(row, encodeURIComponent(str(row['paper_id'])), into, redraw);
      }
      into.append(h('h4', {}, t('ui.quest_board.my_applications')));
      for (const row of rows(apps.body['applications']))
        into.append(h('p', {}, title(row)), application(row, false, redraw));
    };
    await fill();
  }

  let checking = false;
  const seatPoll = setInterval(() => {
    const target = watch;
    if (!target || !source.hosted || checking || busy || target.generation !== generation) return;
    checking = true;
    void source.hosted
      .request(target.path, 'GET')
      .then(async (result) => {
        if (
          !done.aborted &&
          !busy &&
          target === watch &&
          target.generation === generation &&
          result.ok &&
          target.signature !== seats(result.body)
        )
          await target.redraw();
      })
      .finally(() => {
        checking = false;
      });
  }, 2000);
  done.addEventListener('abort', () => clearInterval(seatPoll), { once: true });

  // quest_board.gd _process/check_update: every 15 s the first page is read again; a new revision offers refresh.
  const poll = setInterval(() => {
    if (busy || view === null) return;
    const mine = generation;
    void source.page(kind, currentLocale(), '').then((latest) => {
      if (done.aborted || mine !== generation || !latest || latest.revision === view?.revision) return;
      updated = true;
      refresh.textContent = t('ui.quest_board.new_posts');
      refresh.hidden = false;
    });
  }, 15000);
  done.addEventListener('abort', () => clearInterval(poll), { once: true });

  parent.append(box);
  box.showModal();
  void load('');
}
