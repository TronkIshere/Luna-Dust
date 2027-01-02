import { h } from '../shared/dom';
import { display, t } from '../shared/i18n';
import { intentText } from './cues';
import { portrait, lantern, meter, vitals, heart, statBlock, keycap, itemIcon, skillIcon, effect } from './hud';
import type { Stats } from './notebook';
import type { CombatView, ExpeditionHost } from './expedition';

interface Details {
  combatants?: Record<string, { stats?: Stats; weapon?: string; affliction?: string }>;
  ranks?: Record<string, { actor_ranks: number[]; target_ranks: number[] }>;
  preview?: { hit_percent: number; crit_percent?: number; heal_range?: number[] };
}
type Action = { kind: 'skill' | 'item' | 'move'; id: string; targets: readonly string[] };
const c = (key: string, ...values: (number | string)[]) => t('ui.combat.' + key, ...values);
const pick = (a: Action, target: string) =>
  a.kind === 'skill'
    ? { type: 'use_skill', skill_id: a.id, target_id: target }
    : a.kind === 'item'
      ? { type: 'use_item', item_id: a.id, target_id: target }
      : { type: 'move_rank', target_id: target };
const pips = (ranks: number[], reverse = false) =>
  h(
    'span',
    { class: 'pips' },
    ...(reverse ? [4, 3, 2, 1] : [1, 2, 3, 4]).map((i) => h('i', { class: ranks.includes(i) ? 'lit' : '' })),
  );

export function combatHud(
  view: CombatView,
  revision: number,
  host: ExpeditionHost,
  log: HTMLElement,
  band: string,
  send: (cmd: Record<string, unknown>) => void,
  pause: () => void,
) {
  const units = view.combatants.filter((u) => !u.dead);
  const actor = units.find((u) => u.id === view.active_actor_id) ?? units[0];
  if (!actor) throw new Error('Combat view without actors');
  const active = actor;
  const skills: Action[] = view.actions.map((a) => ({ kind: 'skill', id: a.skill_id, targets: a.target_ids }));
  const items: Action[] = (view.items ?? []).map((a) => ({ kind: 'item', id: a.item_id, targets: a.target_ids }));
  const move: Action = { kind: 'move', id: 'move', targets: view.move_target_ids ?? [] };
  const footer = h('div', { class: 'iron-frame' });
  const stats = h('section', { class: 'hud-stats' });
  const summary = h('div', { class: 'skill-summary' });
  const strip = h('div', { class: 'techniques' });
  const field = h('div', { class: 'battle-hits' });
  const inspect = h('div', { class: 'inspect' });
  const picker = h('div', { class: 'item-picker', hidden: true });
  const journal = h('button', { class: 'journal-toggle', click: toggleLog }, 'J  ' + c('journal'));
  let meta: Details = {},
    chosen: Action | undefined,
    over: Action | undefined;
  const first = units.find((u) => u.side === 'enemy') ?? active;
  let target = first;
  let serial = 0;
  let retreat = false;
  const buttons = (code: string, text: string, click: () => void) => h('button', { click }, keycap(code, c(text)));
  const cancel = buttons('Esc', 'cancel', reset);
  const confirm = buttons('E', 'confirm_short', commit);
  const pass = buttons('↵', 'pass', () => send({ type: 'pass_turn' }));
  pass.id = 'pass';
  pass.dataset['command'] = JSON.stringify({ type: 'pass_turn' });
  const reposition = buttons('M', 'move_short', () => select(move));
  reposition.dataset['move'] = '1';
  const supplies = buttons('I', 'items', () => {
    if (!items.length) return;
    const open = picker.hidden;
    reset();
    picker.hidden = !open;
    cancel.setAttribute('aria-disabled', String(!open));
  });
  const leave = buttons('R', 'retreat', () => {
    if (view.retreat?.available) {
      reset();
      retreat = true;
      refresh();
    }
  });
  leave.id = 'combat-retreat';
  if (view.retreat?.available) leave.dataset['command'] = JSON.stringify({ type: 'retreat' });
  // The desktop confirmation is explicit for retreat, including when selected using R.
  const options = h('div', { class: 'hud-options' }, supplies, pass, reposition, leave);
  for (const [button, ok] of [
    [supplies, items.length > 0],
    [reposition, move.targets.length > 0],
    [leave, view.retreat?.available],
  ] as const)
    button.setAttribute('aria-disabled', String(!ok));
  const panel = h(
    'section',
    { class: 'hud-target' },
    h('header', {}, c('target'), journal),
    inspect,
    h('div', { class: 'decision' }, cancel, confirm),
  );
  const rail = h('div', { class: 'hud-actions actions' }, summary, strip, options, picker);
  footer.append(stats, rail, panel);
  const makePortrait = (u: typeof active) => portrait(u.id, u.side === 'enemy', u.type_id);
  const order = view.turn_order.map((id) => units.find((u) => u.id === id)).filter((u) => u !== undefined);
  const top = h(
    'div',
    { class: 'battle-top' },
    h('div', { class: 'encounter' }, h('strong', {}, c('encounter')), h('span', {}, c('clear_room'))),
    h(
      'div',
      { class: 'round' },
      c('round', view.round),
      h(
        'div',
        { class: 'initiative' },
        ...order.map((u) =>
          h('span', { title: display(u.id), class: u.side + (u.id === active.id ? ' acting' : '') }, makePortrait(u)),
        ),
      ),
    ),
    h(
      'div',
      { class: 'fire' },
      lantern(),
      h(
        'div',
        {},
        h('span', {}, c('lantern'), h('strong', {}, String(view.light))),
        meter(view.light, 100, 'fuel'),
        h('span', {}, c('light.' + band)),
      ),
      h('button', { 'aria-label': t('ui.pause.title'), click: pause }, '☰'),
    ),
    h('div', { class: 'turn', role: 'status' }, t('ui.cue.turn', display(active.id))),
  );
  const root = h('div', { class: 'combat-hud' }, top, field, footer);
  const effects = (u: typeof active) => [
    ...(u.last_breath ? [effect('last_breath')] : []),
    ...u.statuses.map((s) => effect(s.status_id, s.remaining, s.stacks)),
  ];
  function describe() {
    const info = meta.combatants?.[active.id];
    const statsData = info?.stats;
    const title = display(active.id);
    stats.replaceChildren(
      h(
        'div',
        { class: 'identity' },
        makePortrait(active),
        h(
          'div',
          {},
          h('strong', { class: 'engraved', title }, title),
          h(
            'div',
            { class: 'loadout' },
            h(
              'span',
              {},
              [statsData?.level ? c('level_short', statsData.level) : '', info?.weapon ? display(info.weapon) : '']
                .filter(Boolean)
                .join('  ·  '),
            ),
            ...effects(active),
            info?.affliction ? effect(info.affliction) : '',
          ),
        ),
      ),
      vitals(active, 'combat'),
      statBlock(statsData, true),
    );
  }
  const choices = skills.map((a, index) => {
    const b = h(
      'button',
      {
        'data-skill': a.id,
        'aria-label': display(a.id),
        'aria-disabled': String(!a.targets.length),
        title: a.targets.length ? '' : c('no_legal_target'),
        click: () => select(a),
        mouseenter: () => hover(a),
        focus: () => hover(a),
        mouseleave: () => hover(),
        blur: () => hover(),
      },
      skillIcon(a.id),
      h('span', {}, String(index + 1)),
    );
    const range = h('div', { class: 'range' });
    strip.append(h('div', {}, b, range));
    return { b, range, a };
  });
  for (const [i, a] of items.entries()) {
    picker.append(
      h(
        'button',
        { 'data-item': a.id, click: () => select(a) },
        itemIcon(a.id),
        display(a.id) + ' ×' + String(view.items?.[i]?.remaining ?? 0),
      ),
    );
  }
  function toggleLog() {
    log.hidden = !log.hidden;
    picker.hidden = true;
    journal.setAttribute('aria-expanded', String(!log.hidden));
    cancel.setAttribute('aria-disabled', String(!chosen && !retreat && log.hidden));
    if (!log.hidden) log.scrollTop = log.scrollHeight;
  }
  function reset() {
    retreat = false;
    picker.hidden = true;
    log.hidden = true;
    chosen = undefined;
    over = undefined;
    target = first;
    refresh();
  }
  function select(a: Action) {
    if (!a.targets.length) return;
    if (chosen === a) {
      reset();
      return;
    }
    retreat = false;
    log.hidden = true;
    picker.hidden = true;
    over = undefined;
    chosen = a;
    target = units.find((u) => u.id === a.targets[0]) ?? first;
    refresh();
  }
  function commit() {
    if (retreat) send({ type: 'retreat' });
    else if (chosen?.targets.includes(target.id)) send(pick(chosen, target.id));
  }
  function hover(a?: Action) {
    over = a;
    preview();
  }
  // One decision revision has immutable previews. Hover, focus and click often request the same pair.
  const previews = new Map<string, Promise<Details>>();
  function preview() {
    const ticket = ++serial;
    const action = over ?? chosen;
    const valid = action?.targets.includes(target.id);
    const unit = over && !valid ? (units.find((u) => u.id === action?.targets[0]) ?? target) : target;
    const intent = view.intents.find((i) => i.enemy_id === unit.id);
    const label = action ? (action.kind === 'move' ? c('move_short') : display(action.id)) : '';
    const chance = h('span', { class: 'chance' });
    summary.replaceChildren(h('strong', { title: label }, label), chance);
    const health = h('div', { class: 'target-health' }, heart(), meter(unit.hp, unit.max_hp));
    const hp = h(
      'div',
      { class: 'health-readout' },
      String(unit.hp) + ' / ' + String(unit.max_hp) + ' HP',
      ...effects(unit),
    );
    const name = display(unit.id);
    inspect.replaceChildren(h('strong', { class: 'engraved', title: name }, name), health, hp);
    if (retreat) {
      inspect.replaceChildren(
        h('strong', { class: 'danger' }, c('retreat')),
        h('div', {}, c('retreat_chance', view.retreat?.chance_percent ?? 0)),
      );
      return;
    }
    if (!action && intent) {
      summary.textContent = intentText(intent);
      summary.title = summary.textContent;
    } else summary.removeAttribute('title');
    if (action?.kind !== 'skill' || !host.presentation || !action.targets.includes(unit.id)) return;
    const key = JSON.stringify([action.id, unit.id]);
    const request = previews.get(key) ?? host.presentation(revision, action.id, unit.id);
    previews.set(key, request);
    void request
      .then((data: Details) => {
        if (!root.isConnected || ticket !== serial || !data.preview) return;
        const { hit_percent, crit_percent, heal_range } = data.preview;
        const [min, max] = heal_range ?? [];
        if (min !== undefined && max !== undefined) {
          chance.textContent = c('heal_short', min, max);
          const low = Math.min(unit.max_hp, unit.hp + min),
            high = Math.min(unit.max_hp, unit.hp + max);
          hp.replaceChildren(
            String(unit.hp) +
              (low === high ? (low === unit.hp ? '' : ' → ' + String(low)) : ' → ' + String(low) + '–' + String(high)) +
              ' / ' +
              String(unit.max_hp),
            ...effects(unit),
          );
          health.lastElementChild?.append(
            h('i', { class: 'estimate', style: 'width:' + String((100 * high) / unit.max_hp) + '%' }),
          );
        } else
          chance.textContent = [
            c('hit_percent', hit_percent),
            crit_percent === undefined ? '' : c('crit_percent', crit_percent),
          ].join('  ');
      })
      .catch(() => previews.delete(key));
  }
  function refresh() {
    journal.setAttribute('aria-expanded', String(!log.hidden));
    cancel.setAttribute('aria-disabled', String(!chosen && picker.hidden && !retreat && log.hidden));
    confirm.setAttribute('aria-disabled', String(!retreat && !chosen));
    for (const { a, b, range } of choices) {
      b.setAttribute('aria-pressed', String(a === chosen));
      const ranks = meta.ranks?.[a.id];
      range.replaceChildren(pips(ranks?.actor_ranks ?? [], true), pips(ranks?.target_ranks ?? []));
    }
    field.replaceChildren(
      ...units.map((u) => {
        const legal = chosen?.targets.includes(u.id);
        const size = u.rank_size ?? 1;
        const rank = u.rank + (size - 1) / 2;
        const x = u.side === 'party' ? 279 - (rank - 1) * 68 : 361 + (rank - 1) * 68;
        const attrs = {
          class: 'silhouette ' + u.side + (legal ? ' legal' : ''),
          'data-unit': u.id,
          'data-rank': String(u.rank),
          'data-max': String(u.max_hp),
          style: 'left:' + String(x / 6.4) + '%;width:' + String((size * 62) / 6.4) + '%',
          'aria-label': display(u.id) + ' ' + String(u.hp) + '/' + String(u.max_hp),
        };
        const aim = () => {
          if (chosen && !legal) return;
          target = u;
          for (const el of field.children)
            el.classList.toggle('aimed', Boolean(chosen) && el.getAttribute('data-unit') === u.id);
          preview();
        };
        const zone =
          chosen && legal
            ? h('button', {
                ...attrs,
                'data-target': u.id,
                'data-command': JSON.stringify(pick(chosen, u.id)),
                click: () => {
                  aim();
                  commit();
                },
                mouseenter: aim,
                focus: aim,
              })
            : h('div', { ...attrs, mouseenter: aim });
        if (u === target && legal) zone.classList.add('aimed');
        zone.append(
          h('span', { class: 'hp sr-hp' }, String(u.hp)),
          h('span', { class: 'beneath' }, u.side === 'party' ? meter(u.stress, 100, 'strain') : '', ...effects(u)),
        );
        return zone;
      }),
    );
    preview();
  }
  describe();
  refresh();
  if (host.presentation)
    void host
      .presentation(revision)
      .then((data) => {
        if (root.isConnected) {
          meta = data;
          describe();
          for (const { a, range } of choices) {
            const ranks = meta.ranks?.[a.id];
            range.replaceChildren(pips(ranks?.actor_ranks ?? [], true), pips(ranks?.target_ranks ?? []));
          }
        }
      })
      .catch(() => undefined);
  function key(code: string) {
    if (code === 'Escape') {
      if (!chosen && !retreat && picker.hidden && log.hidden) return false;
      reset();
    } else if (code === 'KeyJ') toggleLog();
    else if (code === 'KeyI') supplies.click();
    else if (code === 'KeyM') select(move);
    else if (code === 'KeyR') leave.click();
    else if (code === 'KeyE' || (code === 'Enter' && chosen)) commit();
    else if (code === 'Enter' && picker.hidden && !retreat && log.hidden) pass.click();
    else if (/^Digit[1-9]$/.test(code)) {
      const a = (picker.hidden ? skills : items)[Number(code.slice(-1)) - 1];
      if (a) select(a);
    } else if (chosen && (code === 'ArrowLeft' || code === 'ArrowRight')) {
      const legal = [...field.querySelectorAll<HTMLElement>('[data-target]')].sort(
        (a, b) => parseFloat(a.style.left) - parseFloat(b.style.left),
      );
      const i = legal.findIndex((b) => b.dataset['target'] === target.id);
      legal[(i + legal.length + (code === 'ArrowLeft' ? -1 : 1)) % legal.length]?.focus({ preventScroll: true });
    } else return false;
    return true;
  }
  return { root, key };
}
