// The Sanctuary services (#449): player trade (sanctuary_trade.gd), fallen recovery (sanctuary_recovery.gd) and the
// bounty board and hunts (sanctuary_bounties.gd). Each panel shows the service's state and sends one write at a time;
// the service owns custody, balances, windows and payouts. Writes are idempotent (one key per click).
import type { ApiClient, Failure, Result } from '../../shared/api';
import { h } from '../../shared/dom';
import { display, t } from '../../shared/i18n';

export type Json = Record<string, unknown>;
export const record = (value: unknown): value is Json => typeof value === 'object' && value !== null;
export const list = (value: unknown): Json[] => (Array.isArray(value) ? value.filter(record) : []);
export const text = (value: unknown): string =>
  typeof value === 'string' ? value : typeof value === 'number' ? String(value) : '';
export const code = (failure: Failure): string => (failure.kind === 'rejected' ? failure.code : failure.kind);

export function call(
  api: ApiClient,
  method: 'GET' | 'POST' | 'DELETE',
  path: string,
  signal: AbortSignal,
  body?: unknown,
) {
  return api.request<Json>({
    method,
    path,
    body,
    signal,
    idempotent: method !== 'GET',
    parse: (b) => (record(b) ? b : undefined),
  });
}

export interface Panel {
  readonly element: HTMLElement;
  close(): void;
}

/** One service panel at a time over the street; polling stops when it closes or the screen is left. */
export function panel(id: string, title: string, signal: AbortSignal, onClose: () => void) {
  const notice = h('p', { class: 'notice', role: 'status' });
  const body = h('div', { class: 'rows' });
  let timer: ReturnType<typeof setInterval> | undefined;
  const close = () => {
    clearInterval(timer);
    element.remove();
    onClose();
  };
  const element = h(
    'section',
    { class: 'panel service', id, role: 'dialog', 'aria-label': t(title) },
    h('h2', {}, t(title)),
    notice,
    body,
    h('button', { class: 'close', click: close }, t('ui.common.back')),
  );
  signal.addEventListener('abort', () => clearInterval(timer), { once: true });
  return {
    element,
    notice,
    body,
    close,
    every(ms: number, tick: () => Promise<void>) {
      let busy = false;
      timer = setInterval(() => {
        if (busy) return;
        busy = true;
        void tick().finally(() => (busy = false));
      }, ms);
    },
  };
}

const TRADE = '/sanctuary/trades/v1';
const STATUS: Record<string, string> = {
  invited: 'ui.trade.invited',
  open: 'ui.trade.open',
  committed: 'ui.trade.committed',
  cancelled: 'ui.trade.cancelled',
  invalidated: 'ui.trade.invalidated',
};
const REASONS = [
  'stale_ownership',
  'ineligible_item',
  'insufficient_capacity',
  'insufficient_balance',
  'empty_trade',
  'presence_lost',
];

interface Contribution {
  gear: string[];
  supplies: { item_id: string; quantity: number }[];
  ld: number;
}
const contribution = (value: unknown): Contribution => {
  const row = record(value) ? value : {};
  return {
    gear: Array.isArray(row['gear']) ? row['gear'].map(text) : [],
    supplies: list(row['supplies']).map((s) => ({ item_id: text(s['item_id']), quantity: Number(s['quantity'] ?? 0) })),
    ld: Number(row['ld'] ?? 0),
  };
};
const summary = (c: Contribution): string => {
  const items = [
    ...c.gear.map((id) => display(id.replace(/^account:\d+:/, ''))),
    ...c.supplies.map((s) => `${display(s.item_id)} ×${String(s.quantity)}`),
    ...(c.ld > 0 ? [`${String(c.ld)} LD`] : []),
  ];
  return items.length ? items.join(', ') : t('ui.trade.empty');
};

/** sanctuary_trade.gd: invite (or browse), accept, edit the own offer, both confirm the same revision. */
export function tradePanel(api: ApiClient, you: string, peer: string, signal: AbortSignal, onClose: () => void): Panel {
  const ui = panel('trade', 'ui.trade.title', signal, onClose);
  let offer: Json = {};
  let inventory: Json | null = null;
  let draft: Contribution | null = null;
  const sender = () => offer['sender'] === you;
  const mine = () => contribution(offer[sender() ? 'sender_offer' : 'recipient_offer']);
  const theirs = () => contribution(offer[sender() ? 'recipient_offer' : 'sender_offer']);
  const refused = (failure: Failure): void => {
    ui.notice.textContent = t('ui.trade.refused', code(failure));
  };
  const unsaved = () => draft !== null && JSON.stringify(draft) !== JSON.stringify(mine());

  async function show(result: Result<Json>): Promise<void> {
    if (!result.ok) {
      refused(result.failure);
      return;
    }
    const opened = offer['status'] !== 'open' && result.value['status'] === 'open';
    offer = result.value;
    if (opened || (offer['status'] === 'committed' && !inventory)) {
      const inv = await call(api, 'GET', `${TRADE}/inventory`, signal);
      if (inv.ok) inventory = inv.value;
      draft = mine();
    }
    render();
  }

  async function browse(): Promise<void> {
    const result = await call(api, 'GET', TRADE, signal);
    if (!result.ok) {
      refused(result.failure);
      return;
    }
    offer = {};
    const rows = [...list(result.value['offers']), ...list(result.value['recent'])];
    ui.body.replaceChildren(
      h('p', {}, t('ui.trade.select')),
      ...rows.map((row) =>
        h(
          'button',
          {
            'data-offer': text(row['id']),
            click: () => void call(api, 'GET', `${TRADE}/${text(row['id'])}`, signal).then(show),
          },
          `${t('ui.trade.with_player', text(row['sender'] === you ? row['recipient'] : row['sender']))} · ${t(STATUS[text(row['status'])] ?? 'ui.trade.select')}`,
        ),
      ),
    );
  }

  async function act(verb: string): Promise<void> {
    const body: Json = { revision: Number(offer['revision']) };
    if (verb === 'edit' && draft) body['contribution'] = draft;
    const result = await call(api, 'POST', `${TRADE}/${text(offer['id'])}/${verb}`, signal, body);
    if (result.ok) await show(result);
    else {
      // A stale revision or a lost reply: read the trade again, never resend.
      await show(await call(api, 'GET', `${TRADE}/${text(offer['id'])}`, signal));
      refused(result.failure);
    }
  }

  function form(): HTMLElement {
    const own = draft ?? mine();
    const gear = list(inventory?.['gear']).map((item) => {
      const id = text(item['id']);
      const box = h('input', { type: 'checkbox', 'data-gear': id });
      box.checked = own.gear.includes(id);
      box.addEventListener('change', () => {
        const next = new Set(own.gear);
        if (box.checked) next.add(id);
        else next.delete(id);
        draft = { ...own, gear: [...next].sort() };
        render();
      });
      return h('label', {}, box, ` ${display(text(item['template_id']))}`);
    });
    const supplies = list(inventory?.['supplies']).map((item) => {
      const id = text(item['item_id']);
      const count = h('input', {
        type: 'number',
        min: '0',
        max: text(item['quantity']),
        value: String(own.supplies.find((s) => s.item_id === id)?.quantity ?? 0),
        'data-supply': id,
      });
      count.addEventListener('change', () => {
        const quantity = Math.max(0, Math.min(Number(item['quantity']), Math.floor(Number(count.value) || 0)));
        const rest = own.supplies.filter((s) => s.item_id !== id);
        draft = { ...own, supplies: quantity > 0 ? [...rest, { item_id: id, quantity }] : rest };
        render();
      });
      return h('label', {}, `${display(id)} `, count);
    });
    const ld = h('input', {
      type: 'number',
      min: '0',
      max: text(inventory?.['ld'] ?? 0),
      value: String(own.ld),
      id: 'trade-ld',
    });
    ld.addEventListener('change', () => {
      draft = { ...own, ld: Math.max(0, Math.floor(Number(ld.value) || 0)) };
      render();
    });
    return h(
      'fieldset',
      { class: 'trade-form' },
      h('legend', {}, t('ui.trade.inventory')),
      ...gear,
      ...supplies,
      h('label', {}, `${t('ui.trade.ld')} `, ld),
      h(
        'button',
        {
          click: () => {
            draft = mine();
            render();
          },
        },
        t('ui.trade.reset'),
      ),
    );
  }

  function render(): void {
    const status = text(offer['status']);
    const vote = (asSender: boolean) =>
      t(
        offer[asSender ? 'sender_confirmed' : 'recipient_confirmed'] === true
          ? 'ui.trade.accepted_offer'
          : 'ui.trade.awaiting_offer',
      );
    const reason = text(offer['reason']);
    ui.element.dataset['status'] = status;
    ui.element.dataset['revision'] = text(offer['revision']);
    ui.notice.textContent = `${t(STATUS[status] ?? 'ui.trade.select')} · ${t('ui.trade.revision', Number(offer['revision'] ?? 0))}${
      REASONS.includes(reason) ? `\n${t(`ui.trade.${reason}`)}` : ''
    }`;
    const button = (label: string, verb: string, enabled: boolean) =>
      h('button', { 'data-trade': verb, disabled: !enabled, click: () => void act(verb) }, t(label));
    const live = status === 'invited' || status === 'open';
    const ownVote = offer[sender() ? 'sender_confirmed' : 'recipient_confirmed'] === true;
    ui.body.replaceChildren(
      h(
        'p',
        { id: 'trade-mine' },
        `${t('ui.trade.mine', summary(mine()))}${status === 'open' ? ` · ${vote(sender())}` : ''}`,
      ),
      h(
        'p',
        { id: 'trade-peer' },
        `${t('ui.trade.peer', summary(theirs()))}${status === 'open' ? ` · ${vote(!sender())}` : ''}`,
      ),
      status === 'open' && inventory ? form() : '',
      status === 'open' && unsaved() ? h('p', { class: 'hint' }, t('ui.trade.draft')) : '',
      button('ui.trade.accept', 'accept', status === 'invited' && !sender()),
      button('ui.trade.save', 'edit', status === 'open' && unsaved()),
      button('ui.trade.confirm', 'confirm', status === 'open' && !unsaved() && !ownVote),
      button('ui.shared.cancel', 'cancel', live),
      status === 'committed' && inventory
        ? h(
            'p',
            { id: 'trade-receipt' },
            `${t('ui.trade.received', summary(theirs()))}\n${t(
              'ui.trade.balance',
              Number(inventory['ld'] ?? 0),
              Number(inventory['occupied_slots'] ?? 0),
              Number(inventory['pack_slots'] ?? 0),
            )}`,
          )
        : '',
      h('button', { click: () => void browse() }, t('ui.trade.pending')),
    );
  }

  ui.every(1000, async () => {
    const status = text(offer['status']);
    if (status === 'invited' || status === 'open')
      await show(await call(api, 'GET', `${TRADE}/${text(offer['id'])}`, signal));
  });
  if (peer) void call(api, 'POST', TRADE, signal, { to: peer }).then(show);
  else void browse();
  return ui;
}

const RECOVERY = '/recovery/v1/contracts';

/** sanctuary_recovery.gd: walk the fallen run's map within the window and recover each fallen item. */
export function recoveryPanel(api: ApiClient, signal: AbortSignal, onClose: () => void): Panel {
  const ui = panel('recovery', 'ui.recovery.title', signal, onClose);
  const clock = h('p', { class: 'clock', id: 'recovery-clock' });
  ui.element.insertBefore(clock, ui.body);
  let contract: Json = {};
  let deadline = 0;
  const failed = (failure: Failure): void => {
    ui.notice.textContent = t(code(failure) === 'recovery_expired' ? 'ui.recovery.expired' : 'ui.recovery.unavailable');
  };

  async function browse(): Promise<void> {
    contract = {};
    clock.textContent = '';
    const result = await call(api, 'GET', RECOVERY, signal);
    if (!result.ok) {
      failed(result.failure);
      return;
    }
    const rows = list(result.value['contracts']);
    ui.notice.textContent = rows.length ? '' : t('ui.recovery.empty');
    ui.element.dataset['contracts'] = String(rows.length);
    ui.body.replaceChildren(
      ...rows.map((row) =>
        h(
          'button',
          { 'data-contract': text(row['id']), click: () => void send(`${RECOVERY}/${text(row['id'])}/start`) },
          t(
            'ui.recovery.contract',
            display(text(row['scenario'])),
            Math.ceil(Number(row['remaining_ms'] ?? 0) / 60000),
          ),
        ),
      ),
    );
  }

  async function send(path: string, body?: unknown, claimed?: string): Promise<void> {
    const result = await call(api, 'POST', path, signal, body);
    if (!result.ok) {
      failed(result.failure);
      return;
    }
    render(record(result.value['contract']) ? result.value['contract'] : result.value);
    if (claimed) ui.notice.textContent = t('ui.recovery.received', display(claimed));
  }

  function render(view: Json): void {
    contract = view;
    deadline = performance.now() + Number(view['remaining_ms'] ?? 0);
    const here = text(view['room_id']);
    const map = record(view['map']) && record(view['map']['rooms']) ? view['map']['rooms'] : {};
    const fallen = list(view['items']).filter((item) => item['state'] === 'fallen');
    ui.notice.textContent = t(fallen.length ? 'ui.recovery.corpse_map' : 'ui.recovery.empty');
    const xs = Object.values(map)
      .filter(record)
      .map((r) => Number(r['x']));
    const ys = Object.values(map)
      .filter(record)
      .map((r) => Number(r['y']));
    const grid = h('div', { class: 'chart', role: 'img', 'aria-label': t('ui.recovery.corpse_map') });
    for (const [room, at] of Object.entries(map)) {
      if (!record(at)) continue;
      const marked = fallen.some((item) => item['room_id'] === room);
      const cell = h('span', {
        class: room === here ? 'room here' : marked ? 'room visited' : 'room',
        'data-room': room,
      });
      cell.style.gridColumn = String(Number(at['x']) - Math.min(...xs) + 1);
      cell.style.gridRow = String(Number(at['y']) - Math.min(...ys) + 1);
      grid.append(cell);
    }
    const exits = record(view['exits']) ? view['exits'] : {};
    ui.body.replaceChildren(
      grid,
      ...fallen
        .filter((item) => item['room_id'] === here)
        .map((item) =>
          h(
            'button',
            {
              'data-claim': text(item['id']),
              click: () =>
                void send(
                  `${RECOVERY}/${text(contract['id'])}/claim`,
                  { item_id: item['id'] },
                  text(item['template_id']),
                ),
            },
            t('ui.recovery.claim', display(text(item['template_id']))),
          ),
        ),
      ...Object.entries(exits).map(([direction, room]) =>
        h(
          'button',
          { click: () => void send(`${RECOVERY}/${text(contract['id'])}/move`, { from: here, room_id: room }) },
          t('ui.recovery.move', display(direction)),
        ),
      ),
      h('button', { click: () => void browse() }, t('ui.recovery.title')),
    );
  }

  ui.every(500, () => {
    if (contract['id'] !== undefined) {
      const seconds = Math.ceil(Math.max(0, deadline - performance.now()) / 1000);
      clock.textContent = t('ui.recovery.time', Math.floor(seconds / 60), seconds % 60);
    }
    return Promise.resolve();
  });
  void browse();
  return ui;
}

const BOUNTY = '/bounties/v1';

/** sanctuary_bounties.gd: join the hunt area with two Wayfarers, claim a contract, then play the duel by turns. */
export function bountiesPanel(
  api: ApiClient,
  you: string,
  roster: readonly string[],
  signal: AbortSignal,
  onClose: () => void,
): Panel {
  const ui = panel('bounties', 'ui.bounty.title', signal, onClose);
  const time = h('p', { class: 'clock', id: 'bounty-clock' });
  ui.element.insertBefore(time, ui.body);
  const duel = roster.slice(0, 2);
  let hunt: Json = {};
  let shown = '';
  let deadline = 0;
  const failed = (): void => {
    ui.notice.textContent = t('ui.bounty.unavailable');
  };

  async function browse(): Promise<void> {
    const result = await call(api, 'GET', `${BOUNTY}/board`, signal);
    if (!result.ok) {
      failed();
      return;
    }
    const id = text(result.value['hunt_id']);
    if (id) return watch(id);
    hunt = {};
    board(result.value);
  }

  async function watch(id: string): Promise<void> {
    const result = await call(api, 'GET', `${BOUNTY}/hunts/${id}`, signal);
    if (result.ok) accept(result.value);
    else failed();
  }

  async function write(method: 'POST' | 'DELETE', path: string, body?: unknown): Promise<Json | null> {
    const result = await call(api, method, path, signal, body);
    if (result.ok) return result.value;
    failed();
    return null;
  }

  function board(view: Json): void {
    const key = JSON.stringify(view);
    if (key === shown) return;
    shown = key;
    time.textContent = '';
    const inArea = view['in_hunt_area'] === true;
    ui.element.dataset['area'] = String(inArea);
    ui.notice.textContent = t(inArea ? 'ui.bounty.area_ready' : 'ui.bounty.area_closed');
    const area = h(
      'button',
      {
        id: 'bounty-area',
        disabled: !inArea && duel.length !== 2,
        click: () =>
          void (inArea ? write('DELETE', `${BOUNTY}/area`) : write('POST', `${BOUNTY}/area`, { roster: duel })).then(
            (next) => next && board(next),
          ),
      },
      t(inArea ? 'ui.bounty.leave_area' : 'ui.bounty.join_area'),
    );
    ui.body.replaceChildren(
      duel.length === 2 ? h('p', {}, t('ui.bounty.roster', duel.map(display).join(', '))) : '',
      area,
      ...list(view['contracts']).map((contract) =>
        h(
          'button',
          {
            'data-bounty': text(contract['id']),
            disabled:
              !inArea ||
              contract['wanted'] === you ||
              contract['wanted_ready'] !== true ||
              contract['claimed'] === true ||
              contract['pair_paid_today'] === true ||
              view['budget_available'] !== true,
            click: () =>
              void write('POST', `${BOUNTY}/contracts/${text(contract['id'])}/claim`).then(
                (next) => next && accept(next),
              ),
          },
          t('ui.bounty.contract', text(contract['wanted']), Number(view['reward_gold'] ?? 0)),
        ),
      ),
    );
  }

  function accept(next: Json): void {
    const changed = ['id', 'revision', 'state'].some((k) => hunt[k] !== next[k]);
    hunt = next;
    deadline = performance.now() + Number(next['remaining_ms'] ?? 0);
    if (!changed) return;
    shown = '';
    if (hunt['state'] !== 'active') {
      const paid = Number(hunt['payout_gold'] ?? 0);
      ui.notice.textContent = paid > 0 ? t('ui.bounty.reward', paid) : t('ui.bounty.ended');
      ui.body.replaceChildren(h('button', { click: () => void browse() }, t('ui.bounty.title')));
      return;
    }
    const owned = hunt['turn_owner'] === you;
    ui.notice.textContent = t(owned ? 'ui.coop.your_turn' : 'ui.coop.peer_turn');
    const view = record(hunt['view']) ? hunt['view'] : {};
    const decide = (action: Json) =>
      void write('POST', `${BOUNTY}/hunts/${text(hunt['id'])}/decide`, {
        revision: Number(hunt['revision']),
        action,
      }).then((r) => r && accept(r));
    ui.body.replaceChildren(
      ...list(view['combatants']).map((f) =>
        h('p', {}, t('ui.bounty.health', display(text(f['id'])), Number(f['hp']), Number(f['max_hp']))),
      ),
      ...(owned
        ? [
            ...list(view['actions']).flatMap((skill) =>
              (Array.isArray(skill['target_ids']) ? skill['target_ids'] : []).map((target) =>
                h(
                  'button',
                  { click: () => decide({ type: 'use_skill', skill_id: skill['skill_id'], target_id: target }) },
                  `${display(text(skill['skill_id']))} → ${display(text(target))}`,
                ),
              ),
            ),
            ...(Array.isArray(view['move_target_ids']) ? view['move_target_ids'] : []).map((target) =>
              h(
                'button',
                { click: () => decide({ type: 'move_rank', target_id: target }) },
                t('ui.bounty.swap', display(text(target))),
              ),
            ),
            h('button', { click: () => decide({ type: 'pass_turn' }) }, t('ui.combat.pass')),
          ]
        : []),
    );
  }

  ui.every(600, async () => {
    if (hunt['state'] === 'active') {
      time.textContent = t('ui.bounty.deadline', Math.ceil(Math.max(0, deadline - performance.now()) / 1000));
      await watch(text(hunt['id']));
    } else if (hunt['id'] === undefined) await browse();
  });
  void browse();
  return ui;
}
