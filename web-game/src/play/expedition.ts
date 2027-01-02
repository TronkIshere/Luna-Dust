import './hud.css';
import { portrait } from './hud';
import { combatHud } from './combat-hud';
import { createDungeon, strikes, type WalkSync, companionLabel } from '../render/dungeon';
import type { Formation, RoomView } from './room';
// The expedition surface (#445): exploration, turn-based combat and the result, drawn from the rules' views. Ported
// from the Godot exploration HUD (exploration_hud.gd), combat HUD (combat_hud.gd) and result (ranked_combat.gd).
// It sends one typed command per choice and draws only what the reply holds: the events in order through the
// timeline, then the view. Nothing here decides an outcome; buttons offer only what the view lists as legal.
import { h } from '../shared/dom';
import { currentLocale, display, t } from '../shared/i18n';
import { getSetting } from '../shared/settings';
import { settingsPanel } from '../shared/settings-panel';
import { matches } from '../shared/input';
import { refusal, type Reply } from '../local/session';
import { eventText, resultLines } from './cues';
import type { Intent, Settlement } from './cues';
import { fieldNotes, roomSignals, type Cleared } from './traces';
import { audio } from '../render/audio';
import { mountArena, type Arena, type BattleView } from '../render/battle';
import { stationCue, type Station } from './station';
import { notebookPanel, type Presentation } from './notebook';
import { Timeline } from './timeline';
import type { WireEvent } from './timeline';

type Command = Record<string, unknown>;

interface Member {
  readonly id: string;
  readonly hp: number;
  readonly max_hp: number;
  readonly stress: number;
}

interface PackItem {
  readonly id: string;
  readonly kind: string;
}

interface Expedition extends RoomView {
  readonly actions?: readonly string[];
  readonly feature?: string;
  readonly light_band?: string;
  readonly hunger?: { readonly rations_required?: number; readonly rooms_until_meal?: number };
  readonly dust_budget?: number;
  readonly pack?: readonly PackItem[];
  readonly party?: readonly Member[];
  readonly map?: readonly { room_id: string; template: string; visited: boolean; x: number; y: number }[];
  readonly chart_mode?: string;
  readonly chart_links?: readonly [string, string][];
  readonly fallen_gear?: readonly { id?: string; item_id?: string; member_id?: string; template_id?: string }[];
  readonly forge_gear?: readonly { id: string; member_id: string; camp_available?: boolean }[];
  readonly mineral_deposits?: readonly { id: string; mineral: string; quantity: number }[];
  readonly ossuary_station?: Station;
  readonly ossuary_shift?: number;
}

interface Combatant {
  readonly rank_size?: number;
  readonly type_id?: string;
  readonly id: string;
  readonly side: 'party' | 'enemy';
  readonly rank: number;
  readonly hp: number;
  readonly max_hp: number;
  readonly stress: number;
  readonly dead: boolean;
  readonly last_breath: boolean;
  readonly statuses: readonly { status_id: string; remaining?: number; stacks?: number }[];
}

const raidObjectives = {
  leech_roots: ['Cut leech roots', 'Cắt rễ hút máu'],
  binding_root: ['Cut binding root', 'Cắt rễ trói'],
  brood: ['Intercept brood', 'Chặn đàn con'],
  moon_double: ['Strike double', 'Đánh phân thân'],
  side_eye: ['Blind side eye', 'Phá mắt phụ'],
  anchor: ['Break anchor', 'Phá mỏ neo'],
} as const;
export interface CombatView {
  readonly raid?: {
    front: 'A' | 'B';
    phase: number;
    hp: number;
    target: string;
    objective: keyof typeof raidObjectives;
    remaining: number;
    max: number;
    bound: string;
    my_turn: boolean;
  };
  readonly type: 'combat';
  readonly fight_id?: number;
  readonly turn_id?: number;
  readonly retreat_consent?: boolean;
  readonly formation?: Formation;
  readonly can_cancel_support?: boolean;
  readonly support_pending?: boolean;
  readonly preferred?: readonly string[];
  readonly support_request?: readonly string[];
  readonly peer_fighting?: boolean;
  readonly support_call?: 'available' | 'sent' | 'active';
  readonly actions: readonly { skill_id: string; target_ids: readonly string[] }[];
  readonly items?: readonly { item_id: string; remaining: number; target_ids: readonly string[] }[];
  readonly move_target_ids?: readonly string[];
  readonly retreat?: { available: boolean; chance_percent?: number };
  readonly active_actor_id: string;
  readonly combatants: readonly Combatant[];
  readonly intents: readonly Intent[];
  readonly light: number;
  readonly round: number;
  readonly turn_order: readonly string[];
}

const FIELD_ITEMS = new Set([
  'canto1:mineral_moondew_stone',
  'canto1:forge_d01',
  'canto1:forge_d03',
  'canto1:forge_d04',
  'canto1:forge_d05',
  'canto1:forge_d07',
  'canto1:forge_d09',
  'canto1:forge_d10',
]);
const PROMPTS: Record<string, string> = {
  none: 'ui.explore.prompt_none',
  curio: 'ui.explore.prompt_curio',
  trap: 'ui.explore.prompt_trap',
  encounter: 'ui.explore.prompt_encounter',
  treasure: 'ui.explore.prompt_treasure',
  camp: 'ui.explore.prompt_camp',
  authored_event: 'ui.explore.prompt_event',
  objective: 'ui.explore.prompt_objective',
};
const BAND = (band: string) => t(`ui.combat.light.${band}`);
// Exploration.LightBand.at: the combat view carries the light value only.
const LIGHT_BAND = (light: number) => (light > 75 ? 'bright' : light > 50 ? 'dim' : light > 25 ? 'dark' : 'pitch');

export interface ExpeditionHost {
  notesOwner?: string;
  /** How this player cleared the boss in the story, '' if not yet (#519). */
  cleared?: (boss: string) => Cleared;
  legacy?: (id: string) => void;
  walk?: WalkSync;
  crewName?: (account: string) => string;
  readonly body: HTMLElement;
  readonly signal: AbortSignal;
  /** Sends one gameplay command; resolves with the reply (a refusal is a reply too). */
  send(command: Command): Promise<Reply>;
  say(text: string): void;
  /** The run ended and the player chose to go back to the Sanctuary. */
  done(): void;
  /** Gear and stats for the notebook at a revision (local rules); absent where the host has none. */
  presentation?(revision: number, skill?: string, target?: string): Promise<Record<string, unknown>>;
}

export interface ExpeditionPlay {
  /**
   * A reply fetched outside this page's own commands (a co-op partner's decision, a timeout): it is shown when it is
   * newer than the one on screen and nothing is being sent or presented; otherwise the next poll offers it again.
   */
  offer(reply: Reply): void;
  connection?(online: boolean): void;
}

/** Shows `reply` (a run in progress or just ended), then lets the player act until the run ends. */
export function playExpedition(host: ExpeditionHost, first: Reply, animate: boolean): ExpeditionPlay {
  const notes = fieldNotes(host.notesOwner ?? 'local', host.signal, host.cleared);
  const warnings = roomSignals(notes);
  const timeline = new Timeline();
  const log = h('ol', { id: 'journal', class: 'journal', 'aria-label': t('ui.combat.journal') });
  const stage = h('div', { class: 'scene' });
  // The battle stage above the combat HUD, mounted at the first fight (art loads per fight).
  const arenaBox = h('div', { class: 'arena', id: 'arena', 'aria-hidden': 'true' });
  arenaBox.hidden = true;
  let arena: Arena | null = null;
  let mounting: Promise<Arena> | null = null;
  const panel = h('section', { class: 'panel expedition', id: 'run' }, arenaBox, stage, log);
  host.body.replaceChildren(panel);
  let current: Reply = first;
  let busy = false;
  let connected = true;
  // Selections only shape the next command; they never change state.
  let member = '';

  let duel: ReturnType<typeof combatHud> | null = null;

  const skip = (event: KeyboardEvent) => {
    if (timeline.playing && (event.key === ' ' || event.key === 'Escape' || event.key === 'Enter')) {
      event.preventDefault();
      timeline.skip();
    }
  };
  document.addEventListener('keydown', skip, { signal: host.signal });
  // Pause (pause_menu.gd): the menu action opens it outside a presentation; it decides nothing and leaving is a
  // Desperate Retreat sent like any other command, so it is offered only where the view lists it.
  let paused: HTMLElement | null = null;
  let back: (() => void) | null = null; // the open sub-page's way back to the menu
  const closePause = () => {
    paused?.remove();
    paused = null;
    stage.inert = false;
    focusFirst();
  };
  function openPause(): boolean {
    const view = current.view ?? {};
    if (paused || busy || timeline.playing || typeof view['ending'] === 'string') return false;
    const combat = view['type'] === 'combat';
    const actions = new Set(((view['expedition'] ?? {}) as Expedition).actions ?? []);
    const box = h('section', { class: 'panel pause', id: 'pause', role: 'dialog', 'aria-labelledby': 'pause-title' });
    dungeon.clear();
    paused = box;
    stage.inert = true;
    const menu = () => {
      back = null;
      const leave = h(
        'button',
        {
          id: 'pause-leave',
          disabled: combat || busy || !actions.has('desperate_retreat'),
          title: combat ? t('ui.pause.no_quit_combat') : '',
          click: () => {
            back = menu;
            box.replaceChildren(
              h('h2', { id: 'pause-title' }, t('ui.pause.leave_title')),
              h('p', {}, t('ui.pause.leave_body')),
              h(
                'button',
                { id: 'pause-confirm-leave', click: () => (closePause(), void act({ type: 'desperate_retreat' })) },
                t('ui.pause.leave'),
              ),
              h('button', { id: 'pause-stay', click: menu }, t('ui.pause.stay')),
            );
          },
        },
        t('ui.pause.leave_expedition'),
      );
      const resume = h('button', { id: 'pause-resume', click: closePause }, t('ui.pause.resume'));
      box.replaceChildren(
        h('h2', { id: 'pause-title' }, t('ui.pause.title')),
        resume,
        h(
          'button',
          {
            id: 'pause-settings',
            click: () => {
              back = menu;
              box.replaceChildren(settingsPanel(host.signal, menu, menu));
            },
          },
          t('ui.title.settings'),
        ),
        h(
          'button',
          {
            id: 'pause-journal',
            click: () => {
              back = menu;
              // The run's own journal: every event line shown so far, newest last.
              const lines = [...log.querySelectorAll('li:not([hidden])')]
                .slice(-30)
                .map((li) => h('li', {}, li.textContent));
              box.replaceChildren(
                h('h2', { id: 'pause-title' }, t('ui.pause.journal')),
                combat ? '' : notes.journal(),
                lines.length ? h('ol', { class: 'journal' }, ...lines) : h('p', {}, t('ui.journal.empty')),
                h('button', { click: menu }, t('ui.common.back')),
              );
            },
          },
          t('ui.pause.journal'),
        ),
        leave,
      );
      resume.focus();
    };
    panel.append(box);
    menu();
    return true;
  }
  document.addEventListener(
    'keydown',
    (event) => {
      if (
        notes.open() ||
        event.defaultPrevented ||
        event.altKey ||
        event.ctrlKey ||
        event.metaKey ||
        !panel.isConnected
      )
        return;
      if (book.open && !paused && !busy && !timeline.playing && !event.repeat && bookKey(event.code)) {
        event.preventDefault();
        event.stopImmediatePropagation();
        return;
      }
      if (
        !event.repeat &&
        !paused &&
        !busy &&
        !timeline.playing &&
        duel &&
        !(event.code === 'Enter' && event.target instanceof HTMLButtonElement) &&
        duel.key(event.code)
      ) {
        event.preventDefault();
        event.stopImmediatePropagation();
        return;
      }
      if (event.repeat || !matches('ui_cancel', event) || timeline.playing) return;
      if (!paused && book.open) {
        book.open = false; // Escape closes the notebook before it pauses (exploration_hud.gd)
        drawNotebook();
        focusFirst();
      } else if (paused) {
        // Back out of a sub-page first, as pause_menu.gd closes its overlay before resuming.
        if (back) back();
        else closePause();
      } else if (!openPause()) return; // the result screen keeps the page's own Back
      event.preventDefault();
      event.stopImmediatePropagation();
    },
    { signal: host.signal },
  );
  // A hidden tab shows the rest of the reply at once: presentation never waits on a background timer.
  document.addEventListener('visibilitychange', () => document.hidden && timeline.skip(), { signal: host.signal });

  let stationTimer: ReturnType<typeof setInterval> | undefined;
  host.signal.addEventListener('abort', () => clearInterval(stationTimer), { once: true });

  let seq = 0;
  function record(event: WireEvent): void {
    const text = eventText(event);
    // Every event shown, in order: data-seq lets a test read the whole stream although the list keeps 120 lines.
    const item = h('li', { 'data-event': JSON.stringify(event), 'data-seq': String(seq++) }, text);
    item.hidden = text === '';
    log.append(item);
    while (log.children.length > 120) log.firstElementChild?.remove();
    if (text) log.scrollTop = log.scrollHeight;
  }

  async function present(reply: Reply, animated: boolean): Promise<void> {
    const events = (reply.events ?? []) as WireEvent[];
    const view = reply.view ?? {};
    if (animated && events.length > 0) {
      const live = liveState();
      stage.dataset['presenting'] = '1';
      stage.append(h('button', { id: 'skip', class: 'skip', click: () => timeline.skip() }, t('web.play.skip')));
      const fast = getSetting('fast_combat');
      const show = (event: WireEvent) => {
        record(event);
        live(event);
        arena?.play(event, fast);
        audio().event(event);
      };
      await timeline.play(events, show, {
        fast,
        hidden: () => document.hidden,
        signal: host.signal,
      });
      delete stage.dataset['presenting'];
    }
    // A resumed reply (animated false) was shown before the reload: only its view is drawn again.
    if (host.signal.aborted) return;
    draw(reply, view);
  }

  /** While events play, the cards of the previous view follow hp, rank and death events. */
  function liveState(): (event: WireEvent) => void {
    return (event) => {
      const id = typeof event['unit_id'] === 'string' ? event['unit_id'] : '';
      const card = stage.querySelector<HTMLElement>(`[data-unit="${CSS.escape(id)}"]`);
      if (!card) return;
      if (event.type === 'hp_changed' && typeof event['hp'] === 'number') {
        const hp = card.querySelector('.hp');
        if (hp) hp.textContent = hpText(event['hp'], Number(card.dataset['max'] ?? 0));
        card.classList.add('hit');
        setTimeout(() => card.classList.remove('hit'), 200);
      }
      if (event.type === 'unit_died') card.classList.add('dead');
      if (event.type === 'last_breath') card.classList.add('last-breath');
    };
  }

  function draw(reply: Reply, view: Record<string, unknown>): void {
    clearInterval(stationTimer);
    if (paused) closePause(); // A co-op partner may have replaced the decision while the menu was open.
    current = reply;
    if (typeof view['ending'] === 'string' || view['type'] === 'combat') {
      notes.close();
      dungeon.stop();
    }
    duel = null;
    log.hidden = view['type'] === 'combat' && typeof view['ending'] !== 'string';
    panel.dataset['revision'] = String(reply.revision ?? '');
    stageFor(typeof view['ending'] !== 'string' && view['type'] === 'combat' ? (view as unknown as BattleView) : null);
    // audio_mix.gd: the beds follow the view (ranked_combat.gd calls result, combat or observe_exploration).
    if (typeof view['ending'] === 'string') audio().result(view);
    else if (view['type'] === 'combat') audio().combat(view);
    else audio().exploration(view);
    if (typeof view['ending'] === 'string') drawResult(view);
    else if (view['type'] === 'combat') drawCombat(view as unknown as CombatView);
    else drawExploration(view);
  }

  function stageFor(view: BattleView | null): void {
    arenaBox.hidden = view === null;
    if (arena) arena.show(view);
    else if (view) {
      mounting ??= mountArena(arenaBox, host.signal);
      void mounting.then(
        (mounted) => {
          arena = mounted;
          const latest = current.view;
          mounted.show(
            latest?.['type'] === 'combat' && typeof latest['ending'] !== 'string'
              ? (latest as unknown as BattleView)
              : null,
          );
        },
        // Without a canvas renderer the HUD alone still plays the fight.
        () => (arenaBox.hidden = true),
      );
    }
  }

  async function act(command: Command): Promise<void> {
    if (notes.open() || !connected || paused || busy || timeline.playing) return;
    if (command['type'] !== 'mine' && command['type'] !== 'move') dungeon.clear();
    busy = true;
    for (const button of panel.querySelectorAll('button')) button.disabled = true;
    let reply: Reply;
    try {
      const pose = dungeon.pose();
      const strike = pose && command['type'] === 'mine' && String(command['deposit_id']).startsWith('luna_dust_vein_');
      reply = await host.send(strike ? { ...command, x: pose.x, y: pose.y } : command);
    } catch {
      // The rules Worker failed: the command did not apply. Keep the last view so the player can retry or leave.
      busy = false;
      if (host.signal.aborted) return;
      dungeon.clear();
      host.say(t('web.local.runtime_failed'));
      draw(current, current.view ?? {});
      return;
    }
    busy = false;
    if (host.signal.aborted) return;
    if (reply.type === 'command_result') {
      if (command['type'] === 'mine' && typeof command['deposit_id'] === 'string')
        dungeon.confirm(command['deposit_id']);

      book.slot = -1;
      await present(reply, true);
    } else {
      dungeon.clear();
      host.say(t('web.local.refused', refusal(reply)));
      draw(current, current.view ?? {});
    }
  }

  const commandButton = (label: string, command: Command, extra: Record<string, string> = {}) =>
    h('button', { 'data-command': JSON.stringify(command), ...extra, click: () => void act(command) }, label);

  function formationPanel(plan: Formation) {
    const vi = currentLocale() === 'vi';
    const members = plan.members;
    const me = members.find((m) => m.self);
    const ownerName = (m: Formation['members'][number]) =>
      m.self ? (vi ? 'Bạn' : 'You') : (host.crewName?.(m.account) ?? '#' + m.account);
    const title =
      plan.sides === 2 && plan.front
        ? (vi ? 'Mặt trận ' : 'Front ') + plan.front
        : plan.reinforcing
          ? vi
            ? 'Viện trợ vòng sau'
            : 'Next round'
          : vi
            ? 'Đội hình'
            : 'Formation';
    const head = h(
      'div',
      { class: 'line-head' },
      h('strong', {}, title),
      h(
        'span',
        {},
        String(members.filter((m) => m.ready).length) + ' / ' + String(members.length) + (vi ? ' sẵn sàng' : ' ready'),
      ),
    );
    if (plan.sides === 2) {
      const other = plan.front === 'A' ? 'B' : 'A';
      head.append(
        h('span', {}, other + (plan.other_ready ? (vi ? ' đã sẵn sàng' : ' ready') : vi ? ' đang chọn' : ' preparing')),
      );
    }
    if (members.length === 3) {
      const label = vi ? 'Vị trí 4' : 'Rank 4';
      const extra = h(
        'select',
        { id: 'formation-extra', 'aria-label': label },
        h('option', { value: '0', disabled: true }, vi ? 'Chọn người' : 'Choose player'),
        ...members.map((m) => h('option', { value: m.account, disabled: m.eligible.length < 2 }, ownerName(m))),
      );
      extra.value = plan.extra;
      extra.addEventListener('change', () => void act({ type: 'formation_extra', account: extra.value }));
      head.append(h('label', {}, label + ' ', extra));
    }
    const heroName = (m: Formation['members'][number], id: string) => {
      const roster = [...new Set([...m.eligible, ...m.reserve])];
      return (
        display(id) +
        (roster.filter((other) => display(other) === display(id)).length > 1
          ? ' #' + String(roster.indexOf(id) + 1)
          : '')
      );
    };
    const body = h('div', { class: 'line-owners' });
    for (const m of members) {
      const picks = h('div', { class: 'line-picks' });
      for (const [index, id] of m.picked.entries())
        picks.append(
          h(
            'span',
            { title: heroName(m, id) },
            h('b', {}, String(m.ranks[index])),
            portrait(id),
            h('span', {}, heroName(m, id)),
          ),
        );
      if (m.picked.length < m.slots) picks.append(h('span', {}, vi ? 'Thiếu người' : 'Missing hero'));
      const bench = h(
        'div',
        { class: 'line-bench' },
        h('small', {}, vi ? 'Dự bị' : 'Reserve'),
        ...m.reserve.map((id) => h('span', { title: heroName(m, id) }, portrait(id))),
      );
      body.append(
        h(
          'div',
          { class: m.self ? 'line-self' : '' },
          h('strong', { title: ownerName(m) }, (m.ready ? '✓ ' : '') + ownerName(m)),
          picks,
          bench,
        ),
      );
    }
    const footer = h('div', { class: 'line-foot' });
    if (me && members.length > 1) {
      const options = me.eligible.flatMap((first) =>
        me.slots === 1
          ? [{ first, second: 'none' }]
          : me.eligible.filter((id) => id !== first).map((second) => ({ first, second })),
      );
      const selector = h(
        'select',
        { id: 'formation-pick', 'aria-label': vi ? 'Ra trận' : 'Deploy' },
        ...options.map(({ first, second }, i) =>
          h(
            'option',
            { value: String(i) },
            [first, second]
              .filter((id) => id !== 'none')
              .map((id) => heroName(me, id))
              .join(' → '),
          ),
        ),
      );
      selector.selectedIndex = options.findIndex(
        (o) => o.first === me.picked[0] && o.second === (me.picked[1] ?? 'none'),
      );
      selector.addEventListener('change', () => {
        const choice = options[selector.selectedIndex];
        if (choice) void act({ type: 'formation_pick', ...choice });
      });
      footer.append(selector);
    }
    if (!plan.front && !plan.lead && !plan.reinforcing)
      footer.append(
        commandButton(vi ? 'Đứng ngoài' : 'Stand down', { type: 'formation_leave' }, { id: 'formation-leave' }),
      );
    footer.append(commandButton(vi ? 'Hủy' : 'Cancel', { type: 'formation_cancel' }, { id: 'formation-cancel' }));
    const ready = commandButton(
      me?.ready ? (vi ? 'Đang chờ' : 'Waiting') : vi ? 'Sẵn sàng' : 'Ready',
      { type: 'formation_ready' },
      { id: 'formation-ready' },
    );
    ready.disabled = !plan.can_confirm || !!me?.ready;
    footer.append(ready);
    return h('section', { class: 'deployment' }, head, body, footer);
  }

  function pairPicker(ids: readonly string[], preferred: readonly string[], accept: boolean) {
    const vi = currentLocale() === 'vi';
    const label = accept ? (vi ? 'Ở lại' : 'Stay') : vi ? 'Vào trận' : 'Join';
    const pairs = ids.flatMap((a, i) => ids.slice(i + 1).map((b) => [a, b]));
    if (ids.length === 1 && ids[0]) pairs.push([ids[0], ids[0]]);
    const select = h(
      'select',
      { 'aria-label': label, id: accept ? 'stay-pair' : 'join-pair' },
      ...pairs.map((pair, i) =>
        h('option', { value: String(i) }, [...new Set(pair)].map((id) => display(id)).join(' + ')),
      ),
    );
    select.selectedIndex = Math.max(
      0,
      pairs.findIndex((pair) => pair.every((id) => preferred.includes(id))),
    );
    const submit = () => {
      const pair = pairs[select.selectedIndex];
      if (pair) void act({ type: accept ? 'accept_support' : 'select_pair', first: pair[0], second: pair[1] });
    };
    const picker = h('label', {}, label + ' ', select);
    if (accept)
      picker.append(h('button', { id: 'accept_support', click: submit }, vi ? 'Nhận viện trợ' : 'Accept support'));
    else select.addEventListener('change', submit);
    return picker;
  }

  function actors(party: readonly Member[]) {
    return h(
      'div',
      { class: 'travel-actors' },
      ...party.map((m) =>
        h(
          'button',
          {
            'data-pick-member': m.id,
            'aria-pressed': String(member === m.id),
            title: t('ui.explore.choose_actor'),
            click: () => {
              member = m.id;
              book.member = member;
              draw(current, current.view ?? {});
            },
          },
          portrait(m.id),
          display(m.id),
        ),
      ),
    );
  }

  // As on desktop, a sketch remembers only rooms recorded with the sheet open.
  const marks = new Map<string, NonNullable<Expedition['map']>[number]>();
  const links = new Map<string, [string, string]>();
  let previous = '',
    here = '',
    lastMark = '';
  function recordRoom(data: Expedition) {
    const room = data.map?.find((entry) => entry.room_id === here && entry.visited);
    if (data.chart_mode !== 'sketch' || !book.map || !room) return;
    marks.set(here, room);
    lastMark = here;
    if (marks.has(previous)) links.set([previous, here].sort().join('/'), [previous, here]);
    drawNotebook();
  }
  function chart(data: Expedition): HTMLElement | null {
    if (!book.map || data.chart_mode === 'none') return null;
    const provided = data.chart_mode === 'provided';
    const rooms = provided ? (data.map ?? []) : [...marks.values()];
    if (!rooms.length) return null;
    const xs = rooms.map((r) => r.x),
      ys = rooms.map((r) => r.y);
    const left = Math.min(...xs),
      top = Math.min(...ys);
    const w = Math.max(...xs) - left + 1,
      height = Math.max(...ys) - top + 1;
    const paper = h('div', { id: 'chart', 'aria-label': t('ui.explore.chart_title') });
    const canvas = h('canvas', { width: '384', height: '256' });
    paper.append(canvas);
    const g = canvas.getContext('2d');
    if (!g) return null;
    const scale = Math.min(302 / w, 172 / height);
    const coords = new Map(
      rooms.map((r) => [
        r.room_id,
        { x: 192 + (r.x - left - (w - 1) / 2) * scale, y: 128 + (r.y - top - (height - 1) / 2) * scale },
      ]),
    );
    g.strokeStyle = '#503c2d';
    g.lineWidth = 2;
    for (const [start, end] of provided ? (data.chart_links ?? []) : links.values()) {
      const a = coords.get(start),
        b = coords.get(end);
      if (!a || !b) continue;
      g.beginPath();
      g.moveTo(a.x, a.y);
      g.lineTo(b.x, b.y);
      g.stroke();
    }
    const radius = Math.min(14, scale * 0.3);
    for (const room of rooms) {
      const point = coords.get(room.room_id);
      if (!point) continue;
      const active = room.room_id === (provided ? here : lastMark);
      g.fillStyle = active ? '#943121' : room.visited ? '#4d453c' : '#b7ab8a';
      g.fillRect(point.x - radius, point.y - radius, 2 * radius, 2 * radius);
      g.strokeRect(point.x - radius, point.y - radius, 2 * radius, 2 * radius);
      g.textAlign = 'center';
      g.textBaseline = 'middle';
      g.font = String(radius * 1.35) + 'px Dust, sans-serif';
      g.fillStyle = active || room.visited ? '#ede1be' : '#423728';
      g.fillText(room.room_id.replace(/^room-/, '').toUpperCase(), point.x, point.y, radius * 1.8);
    }
    return paper;
  }
  function stationTick(station: Station | undefined, room: string): void {
    clearInterval(stationTimer);
    if (!station) return;
    const prompt = h('p', { class: 'station', id: 'station', 'aria-live': 'polite' });
    stage.querySelector('.light')?.after(prompt);
    const drawn = performance.now();
    const step = `${room}.step_${String(station.step ?? 1)}`;
    const update = () => {
      const cue = stationCue(station, room, performance.now() - drawn);
      prompt.textContent = cue.prompt === 'ui.explore.ossuary_ready' ? t(step) : t(cue.prompt, t(step), ...cue.args);
      const button = stage.querySelector<HTMLButtonElement>('[data-station]');
      if (button) {
        button.textContent = t(cue.button);
        if (!busy && !timeline.playing) button.disabled = !cue.enabled;
      }
    };
    update();
    stationTimer = setInterval(update, 250);
  }

  // The notebook (expedition_notebook.gd): open over exploration until closed; it follows each new view.
  let hold: ReturnType<typeof setTimeout> | undefined;
  function release() {
    clearTimeout(hold);
    hold = undefined;
    stage.querySelector('#book-retreat')?.classList.remove('holding');
  }
  function holdRetreat() {
    const b = stage.querySelector<HTMLButtonElement>('#book-retreat');
    if (!b || b.disabled || hold !== undefined) return;
    b.classList.add('holding');
    hold = setTimeout(() => {
      release();
      if (b.isConnected && book.open && !paused && !document.hidden) void act({ type: 'desperate_retreat' });
    }, 1000);
  }
  for (const event of ['pointerup', 'pointercancel', 'blur'])
    window.addEventListener(event, release, { signal: host.signal });
  document.addEventListener(
    'keyup',
    (e) => {
      if (e.code === 'KeyR') release();
    },
    { signal: host.signal },
  );
  function bookKey(code: string) {
    if (code === 'KeyR') {
      holdRetreat();
      return true;
    }
    const keys: Record<string, string> = {
      Tab: '#notebook-close',
      KeyI: '[data-tab="1"]',
      KeyM: '#book-map',
      KeyO: '#book-oil',
      KeyU: '#book-use',
      KeyX: '#book-discard',
      KeyG: '#book-record',
      ArrowLeft: '#notebook-prev',
      ArrowRight: '#notebook-next',
    };
    if (code === 'KeyQ' || code === 'KeyE')
      keys[code] = '[data-tab="' + String((book.tab + (code === 'KeyQ' ? 2 : 1)) % 3) + '"]';
    if (code === 'KeyM' && book.tab === 0) {
      book.map = true;
      book.tab = 2;
      drawNotebook();
      return true;
    }
    const selector = keys[code];
    if (!selector) return false;
    stage.querySelector<HTMLButtonElement>('#notebook ' + selector)?.click();
    return true;
  }
  const book = { slot: -1, filter: 'all', map: false, open: false, tab: 0, member: '', leader: '' };
  const dungeon = createDungeon(
    host.signal,
    () =>
      connected &&
      !busy &&
      !paused &&
      !notes.open() &&
      !timeline.playing &&
      !book.open &&
      !panel.querySelector('.well-choices .deployment'),
    (tab, map) => void openNotebook(tab, map),
    host.walk,
    (type) => void act({ type }),
  );
  let bookMeta: Presentation = {};
  function drawNotebook(): void {
    release();
    dungeon.frame.querySelector('#notebook')?.remove();
    const tools = stage.querySelector<HTMLElement>('.field-tools');
    if (tools) tools.inert = book.open;
    const view = current.view ?? {};
    if (!book.open || view['type'] === 'combat' || typeof view['ending'] === 'string') return;
    const expedition = (view['expedition'] ?? {}) as Expedition;
    book.leader = member;
    if (!expedition.party?.some((m) => m.id === book.member)) book.member = member;
    const panelBook = notebookPanel(
      {
        location: display(expedition.room_template ?? here),
        well: expedition.well,
        crewName: host.crewName,
        companion: expedition.well ? companionLabel(expedition.well) : '',
        prompt: t(PROMPTS[expedition.feature ?? 'none'] ?? 'ui.explore.prompt_none'),
        mode: expedition.chart_mode ?? 'sketch',
        chart: chart(expedition),
        actions: expedition.actions ?? [],
        usable: FIELD_ITEMS,
        party: expedition.party ?? [],
        pack: expedition.pack ?? [],
        light: expedition.well?.fuel ?? Number(view['light'] ?? 0),
        band: expedition.light_band ?? LIGHT_BAND(Number(view['light'] ?? 0)),
        hunger: expedition.hunger ?? {},
      },
      bookMeta,
      book,
      {
        lead: (id) => {
          member = id; // the travel actor: a selection for the next command, not state
          draw(current, current.view ?? {});
        },
        close: () => {
          book.open = false;
          drawNotebook();
          stage.querySelector<HTMLElement>('.field-book')?.focus({ preventScroll: true });
        },
        redraw: drawNotebook,
        record: () => recordRoom(expedition),
        send: (cmd) => void act(cmd),
        ...(host.legacy ? { legacy: host.legacy } : {}),
        room: () => {
          book.open = false;
          drawNotebook();
          stage.querySelector('.field-tools')?.scrollIntoView({ block: 'center' });
        },
      },
    );
    dungeon.frame.append(panelBook);
    panelBook.querySelector('#book-retreat')?.addEventListener('pointerdown', (event) => {
      if (event instanceof PointerEvent && event.button === 0) holdRetreat();
    });
    panelBook.querySelector<HTMLElement>('[aria-selected="true"]')?.focus({ preventScroll: true });
  }
  async function openNotebook(tab = 0, map = false): Promise<void> {
    dungeon.clear();
    if (!book.open) {
      book.member = member;
      dungeon.frame.scrollIntoView({ block: 'center' });
    }
    book.open = true;
    book.tab = tab;
    book.map = map;
    const revision = current.revision ?? -1;
    const info = host.presentation ? await host.presentation(revision).catch(() => ({})) : {};
    if (current.revision !== revision || host.signal.aborted) return;
    bookMeta = info;
    drawNotebook();
  }

  let lootDismissed = false;
  function drawExploration(view: Record<string, unknown>): void {
    const expedition = (view['expedition'] ?? {}) as Expedition;
    const actions = new Set(expedition.actions ?? []);
    const exits = (view['exits'] ?? []) as string[];
    const party = expedition.party ?? [];
    const pack = expedition.pack ?? [];
    const light = Number(view['light'] ?? 0);
    const feature = expedition.feature ?? 'none';
    const room = typeof view['room_id'] === 'string' ? view['room_id'] : '';
    if (here !== room) {
      previous = here;
      here = room;
    }
    panel.dataset['mode'] = 'exploration';
    panel.dataset['room'] = room;
    panel.dataset['light'] = String(light);
    panel.dataset['band'] = expedition.light_band ?? LIGHT_BAND(light);
    const needsMember = ['interact', 'approach', 'avoid', 'camp', 'recover_gear'].some((a) => actions.has(a));
    if (!party.some((m) => m.id === member)) member = party[0]?.id ?? '';
    const who = member ? { member_id: member } : {};
    const buttons: HTMLElement[] = [];
    const shift = expedition.ossuary_shift === undefined ? {} : { ossuary_shift: expedition.ossuary_shift };
    if (actions.has('move'))
      for (const exit of exits)
        buttons.push(
          commandButton(
            t('web.local.go', t(`web.local.dir.${exit}`)),
            { type: 'move', exit_id: exit, ...shift },
            {
              'data-exit': exit,
            },
          ),
        );
    const well = expedition.well;
    const vi = currentLocale() === 'vi';
    dungeon.frame.querySelector('#boss-loot')?.remove();
    const loot = well?.loot;
    if (loot && !lootDismissed) {
      const code = loot.template.replace('canto1:forge_', '');
      const weapon = new URL(`../../../game/assets/art/items/forge/${code}.png`, import.meta.url).href;
      const tray = h(
        'aside',
        { id: 'boss-loot', 'data-open': String(loot.open) },
        h('img', { src: weapon, alt: '' }),
        h(
          'div',
          {},
          h('strong', {}, vi ? loot.name_vi : loot.name_en),
          h('small', {}, display(loot.role) + '  /  ' + (vi ? 'Rút an toàn để giữ đồ' : 'Extract safely to keep')),
        ),
      );
      if (loot.open) {
        tray.append(
          h(
            'span',
            {},
            String(loot.voted) + ' / ' + String(loot.total) + '   ',
            h('b', { 'data-loot-time': '' }, String(loot.seconds) + 's'),
          ),
        );
        if (loot.choice) tray.append(h('strong', {}, (vi ? 'Đã chọn ' : 'Voted ') + loot.choice.toUpperCase()));
        else {
          for (const choice of ['need', 'greed', 'pass']) {
            const btn = commandButton(
              choice === 'need' ? 'Need' : choice === 'greed' ? 'Greed' : vi ? 'Bỏ qua' : 'Pass',
              { type: 'loot_vote', choice },
              { id: 'loot-' + choice },
            );
            btn.disabled = choice === 'need' && !loot.can_need;
            btn.title =
              choice === 'need'
                ? vi
                  ? 'Ưu tiên khi có nhân vật còn sống dùng được'
                  : 'Priority for a living hero who can equip it'
                : choice === 'greed'
                  ? vi
                    ? 'Nhận nếu không ai chọn Need'
                    : 'Roll if nobody needs it'
                  : vi
                    ? 'Từ chối vật phẩm'
                    : 'Decline the item';
            tray.append(btn);
          }
        }
      } else {
        const id = loot.winner ?? '0';
        const result =
          id === '0'
            ? vi
              ? 'Cả đoàn bỏ qua'
              : 'Everyone passed'
            : (loot.won ? (vi ? 'Bạn thắng' : 'You won') : (host.crewName?.(id) ?? '#' + id)) +
              ' / ' +
              (loot.winning_choice ?? '').toUpperCase() +
              ' ' +
              String(loot.roll);
        tray.append(
          h('strong', { 'data-winner': id }, result),
          h(
            'button',
            {
              'aria-label': vi ? 'Đóng' : 'Close',
              click: () => {
                lootDismissed = true;
                tray.remove();
              },
            },
            '×',
          ),
        );
      }
      dungeon.frame.append(tray);
    }
    const labels: Record<string, string> = vi
      ? {
          support: 'Viện trợ vòng sau',
          cancel_support: 'Hủy viện trợ',
          boss_ready: 'Chuẩn bị đấu boss',
          cancel_boss: 'Hủy xác nhận',
          withdraw_offer: 'Đề nghị cả đoàn rút',
          withdraw_accept: 'Đồng ý rút cả đoàn',
          withdraw_decline: 'Hủy đề nghị rút',
        }
      : {
          support: 'Join next round',
          cancel_support: 'Cancel support',
          boss_ready: 'Prepare boss fight',
          cancel_boss: 'Cancel readiness',
          withdraw_offer: 'Propose party retreat',
          withdraw_accept: 'Accept party retreat',
          withdraw_decline: 'Cancel party retreat',
        };
    dungeon.frame.querySelector('.rescue-calls')?.remove();
    if (well?.calls?.length) {
      const alerts = h(
        'aside',
        { class: 'rescue-calls', role: 'status' },
        h('strong', {}, vi ? 'Tín hiệu cầu viện' : 'Call for aid'),
      );
      for (const call of well.calls)
        alerts.append(
          h(
            'span',
            { 'data-caller': call.account },
            host.crewName?.(call.account) ?? '#' + call.account,
            call.room ? h('b', {}, call.room.toUpperCase()) : null,
          ),
        );
      dungeon.frame.append(alerts);
    }
    const choices = h('div', { class: 'well-choices' });
    if (well?.boss === 'raid')
      choices.append(
        vi ? 'Chưa mở Boss Raid cho đoàn trên 2 người' : 'Boss raids for larger parties are not available yet',
      );
    if (well?.boss === 'gather') choices.append(vi ? 'Chờ đồng đội đến cửa boss' : 'Gather at the boss door');
    if (well?.boss === 'waiting') choices.append(vi ? 'Đang chờ đồng đội xác nhận' : 'Waiting for partner');
    if (well?.options?.includes('support') && well.available?.length && well.preferred)
      choices.append(pairPicker(well.available, well.preferred, false));
    for (const type of well?.options ?? []) {
      const button = commandButton(labels[type] ?? type, { type }, { id: type });
      if (type === 'withdraw_offer' || type.startsWith('withdraw_')) buttons.push(button);
      else choices.append(button);
    }
    if (well?.formation) choices.replaceChildren(formationPanel(well.formation));
    if (actions.has('approach') && !well?.formation) {
      const confirm = well?.boss === 'confirm';
      const approach = commandButton(
        confirm ? (vi ? 'Xác nhận đấu boss' : 'Confirm boss fight') : t('ui.explore.action_approach'),
        { type: 'approach', ...who },
        { id: 'approach' },
      );
      if (confirm) choices.prepend(approach);
      else buttons.push(approach);
    }
    dungeon.frame.querySelector('.well-choices')?.remove();
    if (choices.childNodes.length) dungeon.frame.append(choices);
    if (actions.has('avoid'))
      buttons.push(commandButton(t('ui.explore.action_avoid'), { type: 'avoid', ...who }, { id: 'avoid' }));
    if (actions.has('interact')) {
      const station = expedition.ossuary_station;
      if (station) {
        // A timed Ossuary station: its button follows the countdown below (stationTick).
        // exploration_hud.gd: a station without its own input takes the generic operation token.
        const command = { type: 'interact', ...who, supply_id: station.input ?? 'ossuary_operation' };
        buttons.push(commandButton(t('ui.explore.action_interact'), command, { id: 'interact', 'data-station': '1' }));
      } else {
        buttons.push(commandButton(t('ui.explore.action_interact'), { type: 'interact', ...who }, { id: 'interact' }));
        // A curio can take a supply from the pack (a suitable one guarantees success).
        if (feature === 'curio')
          for (const supply of new Set(pack.filter((i) => i.kind === 'supply').map((i) => i.id)))
            buttons.push(
              commandButton(`${t('ui.explore.action_interact')}: ${display(supply)}`, {
                type: 'interact',
                ...who,
                supply_id: supply,
              }),
            );
      }
    }
    if (actions.has('camp'))
      for (const skill of ['tend', 'comfort'])
        buttons.push(
          commandButton(
            `${t('ui.explore.action_camp')}: ${display(skill)}`,
            { type: 'camp', ...who, skill },
            {
              'data-camp': skill,
              title: t('ui.explore.camp_tip'),
            },
          ),
        );
    for (const gear of actions.has('patch_in_camp') ? (expedition.forge_gear ?? []) : [])
      if (gear.camp_available !== false)
        buttons.push(commandButton(display(gear.id), { type: 'patch_in_camp', gear_id: gear.id }));
    for (const gear of actions.has('recover_gear') ? (expedition.fallen_gear ?? []) : []) {
      const item = gear.item_id ?? gear.id ?? '';
      buttons.push(
        commandButton(`${t('ui.explore.action_recover')}: ${display(gear.template_id ?? item)}`, {
          type: 'recover_gear',
          ...who,
          item_id: item,
        }),
      );
    }
    for (const vein of expedition.dust_veins ?? [])
      if (vein.strikes < strikes)
        buttons.push(
          commandButton(
            t('ui.explore.dust_vein', vein.strikes, strikes, light),
            { type: 'mine', deposit_id: vein.id },
            {
              'data-vein': vein.id,
            },
          ),
        );
    for (const deposit of expedition.mineral_deposits ?? [])
      buttons.push(
        commandButton(
          t('ui.explore.mine_deposit', display(deposit.mineral), deposit.quantity),
          {
            type: 'mine',
            deposit_id: deposit.id,
          },
          { 'data-ore': deposit.id },
        ),
      );
    if (actions.has('use_oil'))
      buttons.push(commandButton(t('ui.explore.action_use_oil'), { type: 'use_oil' }, { id: 'use-oil' }));
    if (actions.has('extract') && !loot?.open)
      buttons.push(commandButton(t('ui.explore.action_extract'), { type: 'extract' }, { id: 'extract' }));
    if (actions.has('desperate_retreat'))
      buttons.push(
        commandButton(
          t('ui.explore.action_retreat'),
          { type: 'desperate_retreat' },
          {
            id: 'retreat',
            title: t('ui.explore.retreat_tip'),
          },
        ),
      );

    const entering = !dungeon.frame.isConnected;
    arenaBox.dataset['terrain'] = expedition.room_template ?? '';
    dungeon.show({ id: room, data: expedition, exits, light, member, buttons });
    warnings(
      dungeon.frame,
      room,
      expedition,
      !!well?.boss || actions.has('approach') || feature === 'encounter',
      actions.has('avoid'),
    );
    const bag = dungeon.frame.querySelector('.field-book');
    if (bag)
      bag.textContent = t(expedition.chart_mode === 'none' ? 'ui.explore.walk_no_chart' : 'ui.explore.walk_keys');
    if (entering) requestAnimationFrame(() => dungeon.frame.scrollIntoView({ block: 'center' }));
    // Contextual interactions stay available below the field for keyboard
    // navigation. Mining is a proximity action, never a remote command.
    const tools = h(
      'section',
      { class: 'field-tools' },
      h(
        'header',
        {},
        h('strong', {}, display(expedition.room_template ?? room)),
        h(
          'span',
          { class: 'light', 'data-band': panel.dataset['band'] },
          t('ui.explore.light', light, BAND(panel.dataset['band'])),
        ),
        ...['company', 'pack', 'expedition'].map((tab, i) =>
          h(
            'button',
            { id: i === 0 ? 'open-notebook' : 'open-' + tab, click: () => void openNotebook(i) },
            t('ui.explore.tab_' + tab),
          ),
        ),
      ),
      h('p', { class: 'prompt', 'data-feature': feature }, t(PROMPTS[feature] ?? 'ui.explore.prompt_none')),
      needsMember ? actors(party) : '',
      h('div', { class: 'actions' }, ...buttons.filter((button) => !button.matches('[data-vein],[data-ore]'))),
    );
    tools.inert = book.open;
    stage.replaceChildren(dungeon.frame, tools);
    stationTick(expedition.ossuary_station, expedition.room_template ?? '');
    focusFirst();
    if (book.open) void openNotebook(book.tab, book.map); // the open notebook follows the new view and its gear
  }

  function drawCombat(view: CombatView) {
    const entering = panel.dataset['mode'] !== 'combat';
    book.open = false;
    Object.assign(panel.dataset, {
      mode: 'combat',
      actor: view.active_actor_id,
      round: String(view.round),
      band: LIGHT_BAND(view.light),
    });
    duel = combatHud(
      view,
      current.revision ?? 0,
      host,
      log,
      LIGHT_BAND(view.light),
      (command) => void act(command),
      () => void openPause(),
    );
    stage.replaceChildren(duel.root);
    if (view.fight_id !== undefined) {
      panel.dataset['fight'] = String(view.fight_id);
      panel.dataset['turn'] = String(view.turn_id);
      fightStatus(view);
    }
    if (entering) requestAnimationFrame(() => panel.scrollIntoView({ block: 'center' }));
  }
  function fightStatus(view: CombatView) {
    stage.querySelector('.fight-status')?.remove();
    const vi = currentLocale() === 'vi';
    const strip = h('div', { class: 'fight-status' });
    const raid = view.raid;
    if (raid) {
      strip.dataset['front'] = raid.front;
      strip.dataset['phase'] = String(raid.phase);
      const label = raidObjectives[raid.objective][vi ? 1 : 0];
      strip.append(
        h('strong', {}, (vi ? 'Mặt trận ' : 'Front ') + raid.front),
        h('span', {}, (vi ? 'Pha ' : 'Phase ') + String(raid.phase) + ' / 3'),
        h('span', {}, String(raid.hp) + ' HP'),
      );
      if (raid.bound)
        strip.append(
          h('span', { class: 'raid-bound' }, display(raid.bound.replace(/^\d+:/, '')) + (vi ? ' bị trói' : ' bound')),
        );
      const task = label + ' ' + String(raid.max - raid.remaining) + '/' + String(raid.max);
      if (raid.front === 'B' && raid.remaining) {
        const hit = commandButton(
          task,
          { type: 'use_skill', skill_id: 'raid:break', target_id: raid.target },
          { id: 'raid-break' },
        );
        hit.disabled = !raid.my_turn;
        strip.append(hit);
      } else strip.append(h('span', {}, (raid.front === 'A' ? 'B • ' : '') + task));
    } else if (view.formation) strip.append(formationPanel(view.formation));
    else if (view.support_call) {
      const sent = view.support_call === 'sent';
      const kind = sent ? 'recall_support' : 'call_support';
      strip.append(
        view.support_call === 'active'
          ? vi
            ? 'Đã gọi viện trợ'
            : 'Aid requested'
          : commandButton(
              sent ? (vi ? 'Thu tín hiệu' : 'Recall signal') : vi ? 'Gọi viện trợ' : 'Call for aid',
              { type: kind },
              { id: kind },
            ),
      );
    }
    if (view.can_cancel_support)
      strip.append(
        commandButton(vi ? 'Hủy viện trợ' : 'Cancel support', { type: 'formation_cancel' }, { id: 'formation-cancel' }),
      );
    if (view.support_request && view.preferred) strip.append(pairPicker(view.support_request, view.preferred, true));
    if (view.support_pending) strip.append(vi ? 'Viện trợ ở vòng sau' : 'Support next round');
    if (view.peer_fighting && !view.formation && !raid)
      strip.append(vi ? 'Đồng đội đang giao chiến' : 'Partner in combat');
    if (view.retreat_consent !== undefined && !view.actions.length && !view.move_target_ids?.length) {
      strip.append(
        commandButton(
          view.retreat_consent
            ? vi
              ? 'Hủy đồng ý rút'
              : 'Revoke retreat consent'
            : vi
              ? 'Cho phép rút lượt này'
              : 'Allow retreat this turn',
          { type: 'allow_retreat' },
          { id: 'allow_retreat' },
        ),
      );
    }
    if (strip.childNodes.length) stage.append(strip);
  }
  function drawResult(view: Record<string, unknown>): void {
    const ending = String(view['ending']);
    const settlement = view['settlement'] as
      (Settlement & { survivors?: string[]; returned_pack?: PackItem[]; secured_loot?: string[] }) | undefined;
    panel.dataset['mode'] = 'ended';
    panel.dataset['ending'] = ending;
    panel.dataset['gold'] = String(settlement?.gold_awarded ?? 0);
    const lines = resultLines(ending, settlement);
    const story = (
      settlement as
        { canto?: { story: boolean; advanced: boolean; boss_defeated: boolean; first_gold: number } } | undefined
    )?.canto;
    if (story) {
      const vi = document.documentElement.lang === 'vi';
      lines.push(
        story.advanced
          ? (vi ? 'Tiến độ Canto I đã lưu. Vàng lần đầu +' : 'Canto I saved. First clear +') + String(story.first_gold)
          : story.boss_defeated && ending !== 'full_extraction'
            ? vi
              ? 'Đã ghi chiến công. Cần hoàn tất mục tiêu và rút trọn vẹn.'
              : 'Boss recorded. Complete the objective and fully extract to advance.'
            : !story.story
              ? vi
                ? 'Hỗ trợ. Giữ nguyên mốc truyện.'
                : 'Support. Your story is unchanged.'
              : vi
                ? 'Chưa qua mốc truyện.'
                : 'Story objective incomplete.',
      );
    }
    host.say(lines[0] ?? '');
    const back = h('button', { id: 'to-sanctuary', click: () => host.done() }, t('web.local.back_to_sanctuary'));
    stage.replaceChildren(
      h('h2', {}, lines[0] ?? ''),
      ...lines.slice(1).map((line) => h('p', {}, line)),
      settlement?.survivors?.length
        ? h('p', { id: 'survivors' }, `${t('ui.explore.tab_company')}: ${settlement.survivors.map(display).join(', ')}`)
        : '',
      settlement?.returned_pack?.length
        ? h(
            'p',
            { id: 'returned-pack' },
            `${t('ui.explore.tab_pack')}: ${settlement.returned_pack.map((i) => display(i.id)).join(', ')}`,
          )
        : '',
      back,
    );
    back.focus();
  }

  function focusFirst(): void {
    if (panel.dataset['mode'] === 'exploration') dungeon.frame.focus({ preventScroll: true });
    else stage.querySelector<HTMLElement>('.actions button')?.focus();
  }

  // Last, after every binding above exists.
  void present(first, animate);
  return {
    connection(online) {
      connected = online;
      if (!online) dungeon.clear();
    },
    offer(reply) {
      if (busy || timeline.playing || host.signal.aborted) return;
      if ((reply.revision ?? -1) < (current.revision ?? -1)) return;
      if (reply.revision === current.revision) {
        const loot = (reply.view?.['expedition'] as Expedition | undefined)?.well?.loot;
        if (loot) {
          const clock = dungeon.frame.querySelector('[data-loot-time]');
          if (clock && loot.open) clock.textContent = String(loot.seconds) + 's';
          if (!loot.open && clock && !paused) {
            void present(reply, false);
            return;
          }
        }
        // Hell doors change on the server clock, even when neither explorer has acted.
        const next = (reply.view?.['expedition'] as Expedition | undefined)?.ossuary_shift;
        const prior = (current.view?.['expedition'] as Expedition | undefined)?.ossuary_shift;
        if (next !== undefined && prior !== undefined && next > prior && !paused) void present(reply, false);
        return;
      }

      const showing = current.view;
      if (
        showing?.['fight_id'] !== undefined &&
        showing['fight_id'] === reply.view?.['fight_id'] &&
        showing['turn_id'] === reply.view['turn_id'] &&
        showing['retreat_consent'] === reply.view['retreat_consent'] &&
        JSON.stringify(showing['raid']) === JSON.stringify(reply.view['raid']) &&
        JSON.stringify(showing['formation']) === JSON.stringify(reply.view['formation']) &&
        showing['support_pending'] === reply.view['support_pending'] &&
        Boolean(showing['support_request']) === Boolean(reply.view['support_request'])
      ) {
        // Refresh signals separately so another room cannot clear the selected skill or target.
        if (
          showing['peer_fighting'] !== reply.view['peer_fighting'] ||
          showing['support_call'] !== reply.view['support_call']
        )
          fightStatus(reply.view as unknown as CombatView);
        current = reply;
        panel.dataset['revision'] = String(reply.revision);
        return;
      }
      book.slot = -1; // a selection made for the replaced state (CONVENTIONS §5 "Cleared at a resync"); draw clears the rest
      void present(reply, true);
    },
  };
}

function hpText(hp: number, max: number): string {
  return `HP ${String(hp)}/${String(max)}`;
}
