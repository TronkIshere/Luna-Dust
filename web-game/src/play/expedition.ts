// The expedition surface (#445): exploration, turn-based combat and the result, drawn from the rules' views. Ported
// from the Godot exploration HUD (exploration_hud.gd), combat HUD (combat_hud.gd) and result (ranked_combat.gd).
// It sends one typed command per choice and draws only what the reply holds: the events in order through the
// timeline, then the view. Nothing here decides an outcome; buttons offer only what the view lists as legal.
import { h } from '../shared/dom';
import { display, t } from '../shared/i18n';
import { getSetting } from '../shared/settings';
import { settingsPanel } from '../shared/settings-panel';
import { matches } from '../shared/input';
import { refusal, type Reply } from '../local/session';
import { eventText, intentText, resultLines, statusName, stressTier, tierName } from './cues';
import type { Intent, Settlement } from './cues';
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

interface Expedition {
  readonly actions?: readonly string[];
  readonly feature?: string;
  readonly light_band?: string;
  readonly hunger?: { readonly rations_required?: number; readonly rooms_until_meal?: number };
  readonly dust_carried?: number;
  readonly dust_budget?: number;
  readonly pack?: readonly PackItem[];
  readonly party?: readonly Member[];
  readonly map?: readonly { room_id: string; template: string; visited: boolean; x: number; y: number }[];
  readonly chart_mode?: string;
  readonly fallen_gear?: readonly { id?: string; item_id?: string; member_id?: string; template_id?: string }[];
  readonly forge_gear?: readonly { id: string; member_id: string; camp_available?: boolean }[];
  readonly mineral_deposits?: readonly { id: string; mineral: string; quantity: number }[];
  readonly dust_veins?: readonly { id: string; strikes: number }[];
  readonly ossuary_station?: Station;
  readonly ossuary_shift?: number;
  readonly room_template?: string;
}

interface Combatant {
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

interface CombatView {
  readonly type: 'combat';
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
  readonly body: HTMLElement;
  readonly signal: AbortSignal;
  /** Sends one gameplay command; resolves with the reply (a refusal is a reply too). */
  send(command: Command): Promise<Reply>;
  say(text: string): void;
  /** The run ended and the player chose to go back to the Sanctuary. */
  done(): void;
  /** Gear and stats for the notebook at a revision (local rules); absent where the host has none. */
  presentation?(revision: number): Promise<Record<string, unknown>>;
}

export interface ExpeditionPlay {
  /**
   * A reply fetched outside this page's own commands (a co-op partner's decision, a timeout): it is shown when it is
   * newer than the one on screen and nothing is being sent or presented; otherwise the next poll offers it again.
   */
  offer(reply: Reply): void;
}

/** Shows `reply` (a run in progress or just ended), then lets the player act until the run ends. */
export function playExpedition(host: ExpeditionHost, first: Reply, animate: boolean): ExpeditionPlay {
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
  // Selections only shape the next command; they never change state.
  let member = '';
  let slot = -1;
  let pending: { kind: 'skill' | 'item' | 'move'; id: string } | null = null;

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
    focusFirst();
  };
  function openPause(): boolean {
    const view = current.view ?? {};
    if (paused || timeline.playing || typeof view['ending'] === 'string') return false;
    const combat = view['type'] === 'combat';
    const actions = new Set(((view['expedition'] ?? {}) as Expedition).actions ?? []);
    const box = h('section', { class: 'panel pause', id: 'pause', role: 'dialog', 'aria-labelledby': 'pause-title' });
    paused = box;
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
      if (event.repeat || !matches('ui_cancel', event) || timeline.playing) return;
      if (!paused && book.open) {
        book.open = false; // Escape closes the notebook before it pauses (exploration_hud.gd)
        drawNotebook();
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
    if (text) item.scrollIntoView({ block: 'nearest' });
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
    current = reply;
    pending = null;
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
        // Without WebGL or the manifest the HUD alone still plays the fight.
        () => (arenaBox.hidden = true),
      );
    }
  }

  async function act(command: Command): Promise<void> {
    if (busy || timeline.playing) return;
    busy = true;
    for (const button of panel.querySelectorAll('button')) button.disabled = true;
    let reply: Reply;
    try {
      reply = await host.send(command);
    } catch {
      // The rules Worker failed: the command did not apply. Keep the last view so the player can retry or leave.
      busy = false;
      if (host.signal.aborted) return;
      host.say(t('web.local.runtime_failed'));
      draw(current, current.view ?? {});
      return;
    }
    busy = false;
    if (host.signal.aborted) return;
    if (reply.type === 'command_result') {
      slot = -1;
      await present(reply, true);
    } else {
      host.say(t('web.local.refused', refusal(reply)));
      draw(current, current.view ?? {});
    }
  }

  const commandButton = (label: string, command: Command, extra: Record<string, string> = {}) =>
    h('button', { 'data-command': JSON.stringify(command), ...extra, click: () => void act(command) }, label);

  function partyList(party: readonly Member[], selectable: boolean): HTMLElement {
    if (!party.some((m) => m.id === member)) member = party[0]?.id ?? '';
    return h(
      'ul',
      { class: 'party', 'aria-label': t('ui.explore.tab_company') },
      ...party.map((m) => {
        const tier = stressTier(m.stress);
        const row = h(
          'li',
          { 'data-member': m.id, 'data-stress-tier': String(tier), 'aria-current': m.id === member ? 'true' : 'false' },
          h('strong', {}, display(m.id)),
          ` ${t('ui.explore.member_vitals', m.hp, m.max_hp, m.stress, tierName(m.stress))}`,
        );
        if (selectable) {
          const pick = h('button', { class: 'pick', 'data-pick-member': m.id }, t('ui.explore.choose_actor'));
          pick.addEventListener('click', () => {
            member = m.id;
            draw(current, current.view ?? {});
          });
          pick.setAttribute('aria-pressed', String(m.id === member));
          row.append(pick);
        }
        return row;
      }),
    );
  }

  function chart(expedition: Expedition, here: string): HTMLElement | null {
    const rooms = expedition.map ?? [];
    if (rooms.length === 0) return null;
    const xs = rooms.map((r) => r.x);
    const ys = rooms.map((r) => r.y);
    const [minX, minY] = [Math.min(...xs), Math.min(...ys)];
    const grid = h('div', {
      class: 'chart',
      id: 'chart',
      role: 'img',
      'aria-label': t('ui.explore.chart_title'),
      title: t('ui.explore.map_legend'),
    });
    grid.style.gridTemplateColumns = `repeat(${String(Math.max(...xs) - minX + 1)}, 1fr)`;
    for (const room of rooms) {
      const cell = h('span', {
        class: room.room_id === here ? 'room here' : room.visited ? 'room visited' : 'room',
        'data-room': room.room_id,
        title: display(room.template),
      });
      cell.style.gridColumn = String(room.x - minX + 1);
      cell.style.gridRow = String(room.y - minY + 1);
      grid.append(cell);
    }
    return grid;
  }

  /** Counts a station down from when its view was drawn; the rules accept the command only once it opens. */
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
  const book = { open: false, tab: 0, member: '', leader: '' };
  let bookMeta: Presentation = {};
  function drawNotebook(): void {
    stage.querySelector('#notebook')?.remove();
    const view = current.view ?? {};
    if (!book.open || view['type'] === 'combat' || typeof view['ending'] === 'string') return;
    const expedition = (view['expedition'] ?? {}) as Expedition;
    book.leader = member;
    if (!book.member) book.member = member;
    const panelBook = notebookPanel(
      {
        party: expedition.party ?? [],
        pack: expedition.pack ?? [],
        light: Number(view['light'] ?? 0),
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
          stage.querySelector<HTMLElement>('#open-notebook')?.focus();
        },
        redraw: drawNotebook,
      },
    );
    stage.append(panelBook);
    panelBook.querySelector<HTMLElement>('[aria-selected="true"]')?.focus();
  }
  async function openNotebook(): Promise<void> {
    book.open = true;
    const revision = current.revision ?? -1;
    bookMeta = host.presentation ? await host.presentation(revision) : {};
    if (!host.signal.aborted && current.revision === revision) drawNotebook();
  }

  function drawExploration(view: Record<string, unknown>): void {
    const expedition = (view['expedition'] ?? {}) as Expedition;
    const actions = new Set(expedition.actions ?? []);
    const exits = (view['exits'] ?? []) as string[];
    const party = expedition.party ?? [];
    const pack = expedition.pack ?? [];
    const light = Number(view['light'] ?? 0);
    const feature = expedition.feature ?? 'none';
    const room = typeof view['room_id'] === 'string' ? view['room_id'] : '';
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
    if (actions.has('approach')) {
      buttons.push(commandButton(t('ui.explore.action_approach'), { type: 'approach', ...who }, { id: 'approach' }));
    }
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
      buttons.push(
        commandButton(
          t('ui.explore.dust_vein', vein.strikes, 3, light),
          { type: 'mine', deposit_id: vein.id },
          {
            'data-vein': vein.id,
          },
        ),
      );
    for (const deposit of expedition.mineral_deposits ?? [])
      buttons.push(
        commandButton(t('ui.explore.mine_deposit', display(deposit.mineral), deposit.quantity), {
          type: 'mine',
          deposit_id: deposit.id,
        }),
      );
    if (actions.has('use_oil'))
      buttons.push(commandButton(t('ui.explore.action_use_oil'), { type: 'use_oil' }, { id: 'use-oil' }));
    const selected = pack[slot];
    if (actions.has('discard') && selected)
      buttons.push(commandButton(t('ui.explore.action_discard'), { type: 'discard', slot }, { id: 'discard' }));
    if (actions.has('use_field_item') && selected && FIELD_ITEMS.has(selected.id))
      for (const target of party)
        buttons.push(
          commandButton(`${display(selected.id)} → ${display(target.id)}`, {
            type: 'use_field_item',
            member_id: target.id,
            item_id: selected.id,
          }),
        );
    if (actions.has('extract') && feature !== 'camp')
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

    const hunger = expedition.hunger ?? {};
    const meal = hunger.rooms_until_meal ?? 0;
    stage.replaceChildren(
      h('h2', {}, `${display(room)} · ${display(expedition.room_template ?? '')}`),
      h(
        'p',
        { class: 'light', 'data-band': panel.dataset['band'] },
        t('ui.explore.light', light, BAND(panel.dataset['band'])),
      ),
      h(
        'p',
        {},
        `${t(meal === 1 ? 'ui.explore.meal_one' : 'ui.explore.meal_many', meal)} · ${t(
          (hunger.rations_required ?? 0) === 1 ? 'ui.explore.rations_one' : 'ui.explore.rations_many',
          hunger.rations_required ?? 0,
        )} · ${t('ui.explore.dust_carried', expedition.dust_carried ?? 0)}`,
      ),
      h('p', { class: 'prompt', 'data-feature': feature }, t(PROMPTS[feature] ?? 'ui.explore.prompt_none')),
      partyList(party, needsMember),
      chart(expedition, room) ?? '',
      packList(pack),
      h('div', { class: 'actions' }, ...buttons),
      h('button', { id: 'open-notebook', click: () => void openNotebook() }, t('web.play.notebook')),
    );
    stationTick(expedition.ossuary_station, expedition.room_template ?? '');
    focusFirst();
    if (book.open) void openNotebook(); // the open notebook follows the new view and its gear
  }

  function packList(pack: readonly PackItem[]): HTMLElement {
    return h(
      'div',
      { class: 'pack' },
      h('h3', {}, t('ui.explore.pack', pack.length, 16)),
      h(
        'ol',
        {},
        ...pack.map((item, index) => {
          const button = h('button', { 'data-slot': String(index), 'data-kind': item.kind }, display(item.id));
          button.setAttribute('aria-pressed', String(index === slot));
          button.addEventListener('click', () => {
            slot = slot === index ? -1 : index;
            draw(current, current.view ?? {});
          });
          return h('li', {}, button);
        }),
      ),
    );
  }

  function card(unit: Combatant, view: CombatView, targets: ReadonlySet<string>): HTMLElement {
    const tier = stressTier(unit.stress);
    const intent = view.intents.find((i) => i.enemy_id === unit.id);
    const classes = ['unit', unit.side];
    if (unit.dead) classes.push('dead');
    if (unit.last_breath) classes.push('last-breath');
    if (unit.id === view.active_actor_id) classes.push('active');
    const body = h(
      'div',
      { class: 'card' },
      h('strong', {}, display(unit.id)),
      h('span', { class: 'hp' }, hpText(unit.hp, unit.max_hp)),
      unit.side === 'party'
        ? h('span', { class: 'stress', 'data-tier': String(tier) }, `${tierName(unit.stress)} ${String(unit.stress)}`)
        : '',
      unit.last_breath
        ? h('span', { class: 'cue', title: t('ui.combat.last_breath_tip') }, t('ui.combat.last_breath'))
        : '',
      ...unit.statuses.map((s) =>
        h(
          'span',
          { class: 'status', 'data-status': s.status_id },
          `${statusName(s.status_id)} ${String(s.remaining ?? '')}`,
        ),
      ),
      intent ? h('span', { class: 'intent' }, intentText(intent)) : '',
    );
    const attributes = {
      class: classes.join(' '),
      'data-unit': unit.id,
      'data-max': String(unit.max_hp),
      'data-rank': String(unit.rank),
    };
    if (!pending || !targets.has(unit.id)) return h('li', attributes, body);
    const command =
      pending.kind === 'skill'
        ? { type: 'use_skill', skill_id: pending.id, target_id: unit.id }
        : pending.kind === 'item'
          ? { type: 'use_item', item_id: pending.id, target_id: unit.id }
          : { type: 'move_rank', target_id: unit.id };
    return h('li', attributes, commandButton(t('ui.combat.target'), command, { 'data-target': unit.id }), body);
  }

  function drawCombat(view: CombatView): void {
    panel.dataset['mode'] = 'combat';
    panel.dataset['actor'] = view.active_actor_id;
    panel.dataset['round'] = String(view.round);
    const targets = new Set(
      pending?.kind === 'skill'
        ? (view.actions.find((a) => a.skill_id === pending?.id)?.target_ids ?? [])
        : pending?.kind === 'item'
          ? (view.items?.find((i) => i.item_id === pending?.id)?.target_ids ?? [])
          : pending?.kind === 'move'
            ? (view.move_target_ids ?? [])
            : [],
    );
    const side = (name: 'party' | 'enemy') =>
      h(
        'ol',
        {
          class: `side ${name}`,
          'aria-label': t(name === 'party' ? 'ui.combat.target_party' : 'ui.combat.target_opponent'),
        },
        ...view.combatants
          .filter((u) => u.side === name)
          .sort((a, b) => (name === 'party' ? b.rank - a.rank : a.rank - b.rank))
          .map((u) => card(u, view, targets)),
      );
    const choose = (kind: 'skill' | 'item' | 'move', id: string) => () => {
      pending = pending?.kind === kind && pending.id === id ? null : { kind, id };
      drawCombat(view);
      stage.querySelector<HTMLElement>('[data-target]')?.focus();
    };
    const choice = (label: string, kind: 'skill' | 'item' | 'move', id: string, attr: Record<string, string>) => {
      const button = h('button', { ...attr, click: choose(kind, id) }, label);
      button.setAttribute('aria-pressed', String(pending?.kind === kind && pending.id === id));
      return button;
    };
    const retreat = view.retreat;
    const band = LIGHT_BAND(view.light);
    panel.dataset['band'] = band;
    stage.replaceChildren(
      h(
        'p',
        { class: 'round' },
        `${t('ui.combat.round', view.round)} · ${t('ui.combat.lantern')}: ${BAND(band)} (${String(view.light)})`,
      ),
      h('p', { class: 'order' }, t('ui.combat.round_order', view.round, view.turn_order.map(display).join(' · '))),
      h('div', { class: 'field' }, side('party'), side('enemy')),
      h('ul', { class: 'intents' }, ...view.intents.map((i) => h('li', {}, intentText(i)))),
      h('p', { class: 'turn', role: 'status' }, t('ui.cue.turn', display(view.active_actor_id))),
      h(
        'div',
        { class: 'actions' },
        ...view.actions.map((a) =>
          choice(display(a.skill_id), 'skill', a.skill_id, {
            'data-skill': a.skill_id,
            title: t('ui.combat.legal_targets', a.target_ids.map(display).join(', ')),
          }),
        ),
        ...(view.items ?? []).map((i) =>
          choice(`${display(i.item_id)} ×${String(i.remaining)}`, 'item', i.item_id, { 'data-item': i.item_id }),
        ),
        ...((view.move_target_ids ?? []).length > 0
          ? [choice(t('ui.combat.move_rank'), 'move', 'move', { 'data-move': '1' })]
          : []),
        commandButton(t('ui.combat.pass'), { type: 'pass_turn' }, { id: 'pass' }),
        retreat?.available
          ? commandButton(
              t('ui.combat.retreat'),
              { type: 'retreat' },
              {
                id: 'combat-retreat',
                title: t('ui.combat.retreat_chance', retreat.chance_percent ?? 0),
              },
            )
          : '',
        pending
          ? h(
              'button',
              {
                click: () => {
                  pending = null;
                  drawCombat(view);
                },
              },
              t('ui.combat.cancel'),
            )
          : '',
      ),
    );
    if (!pending) focusFirst();
  }

  function drawResult(view: Record<string, unknown>): void {
    const ending = String(view['ending']);
    const settlement = view['settlement'] as
      (Settlement & { survivors?: string[]; returned_pack?: PackItem[]; secured_loot?: string[] }) | undefined;
    panel.dataset['mode'] = 'ended';
    panel.dataset['ending'] = ending;
    panel.dataset['gold'] = String(settlement?.gold_awarded ?? 0);
    const lines = resultLines(ending, settlement);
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
    stage.querySelector<HTMLElement>('.actions button')?.focus();
  }

  // Last, after every binding above exists.
  void present(first, animate);
  return {
    offer(reply) {
      if (busy || timeline.playing || host.signal.aborted) return;
      if ((reply.revision ?? -1) <= (current.revision ?? -1)) return;
      slot = -1; // a selection made for the replaced state (CONVENTIONS §5 "Cleared at a resync"); draw clears the rest
      void present(reply, true);
    },
  };
}

function hpText(hp: number, max: number): string {
  return `HP ${String(hp)}/${String(max)}`;
}
