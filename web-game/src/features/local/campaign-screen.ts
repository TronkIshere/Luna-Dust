// New Game: the Canto I story campaign (#445), ported from canto_campaign.gd. The player walks the authored zones
// Z0–Z5, the prologue triggers T01–T15 play their scenes, dialogues and grants, the guild is named on the service
// (R08), and the five contracts run as local expeditions through the expedition surface. Story flags live in this
// page, as on desktop; each contract's settlement is the rules' and goes to the local save.
import { showLoading } from '../../render/loading';
import { audio } from '../../render/audio';
import { h } from '../../shared/dom';
import { display, t } from '../../shared/i18n';
import { getSetting } from '../../shared/settings';
import type { Screen } from '../../shared/screen';

import { mountCantoMap, type CantoMapView } from '../../render/canto-map';
import { LocalGame, refusal, type Reply } from '../../local/session';
import { fieldNotes } from '../../play/traces';
import { playExpedition } from '../../play/expedition';
import { openRegionMap } from '../../play/region-map';
import { openQuestBoard } from '../../shared/quest-board';
import { fixtureBoard } from '../../shared/quest-board-fixture';
import {
  AFTER_CONTRACT,
  CONTRACTS,
  FIRST_ZONE,
  openingTarget,
  ROOM_DIALOGUE,
  Triggers,
  Zone,
  type Dialogue,
  type DialogueLine,
  type MapData,
  type Point,
  type Trigger,
} from '../../play/story';
import { localManifest } from './local-screen';

const PACK = 'content/cantos/canto_01/';
/** Scripted pickups are granted by their trigger and never twice (`_collect`). */
const PICKUPS = new Set(['shard_1', 'shard_2', 'shard_3', 'broken_rosary', 'chest']);
/** Carried over a detour to sign in or name the guild (the page is left and opened again). */
const DETOUR = 'luna.campaign.detour';
const PRESENCE_MS = 1000;
export const GUILD_NAMED = 'luna.campaign.guild';

interface Saved {
  zone: string;
  at: Point;
  fired: string[];
  flags: string[];
  inventory: Record<string, number>;
  collected: string[];
  contract: number;
  roomDialogue: string[];
  played: string[];
  answers?: Record<string, number>;
}

/** The route title of a contract, as ranked_combat.gd `_present_hub`. */
function contractName(id: string): string {
  if (id === 'canto1:quest_ruins') return t('canto1:quest.ruins.title');
  if (id === 'canto1:quest_ruins_well') return t('canto1:quest.ruins.well');
  return t(`canto1:enemy.${id.replace('canto1:', '')}.name`);
}

const screen: Screen = async ({ root, signal, api, go, announce }) => {
  // loading_screen.gd: the local game, the content and the map, one step each; leaving removes it.
  const loading = showLoading(root, 'ruins', 4);
  signal.addEventListener('abort', () => loading.done(false), { once: true });
  const manifest = await localManifest(signal);
  loading.step();
  const [pack] = await Promise.all([
    fetch(manifest.pack, { signal }).then((r) => r.json() as Promise<Record<string, string>>),
  ]);
  // A function, so TypeScript does not treat the flag as fixed after the first check.
  const left = () => signal.aborted;
  if (left()) return;
  loading.step();
  const file = (path: string): unknown => JSON.parse(pack[PACK + path] ?? 'null');
  const opened = await LocalGame.open(manifest, api);
  loading.step();
  if (left()) {
    if (opened.ok) opened.game.close();
    return;
  }
  // Recovery (a busy tab, an unreadable save) belongs to the local screen.
  if (!opened.ok) {
    go('local');
    return;
  }
  const game = opened.game;
  signal.addEventListener('abort', () => game.close(), { once: true });

  const triggers = new Triggers((file('triggers.json') as { triggers: Trigger[] }).triggers);
  const dialogues = new Map<string, Dialogue>();
  for (const name of ['dialogue_prologue', 'dialogue_regions', 'dialogue_sanctuary'])
    for (const row of (file(`narrative/${name}.json`) as { dialogues: Dialogue[] }).dialogues)
      dialogues.set(row.id, row);
  const speakers = new Map(
    (file('narrative/speakers.json') as { speakers: { id: string; name?: string }[] }).speakers.map((s) => [
      s.id,
      s.name,
    ]),
  );
  const zones = new Map<string, Zone>();
  const zoneOf = (name: string): Zone => {
    let zone = zones.get(name);
    if (!zone) {
      zone = new Zone(file(`maps/${name}.json`) as MapData);
      zones.set(name, zone);
    }
    return zone;
  };

  let zone = zoneOf(FIRST_ZONE);
  let busy = false;
  let contract = 0;
  const inventory: Record<string, number> = {};
  const collected = new Set<string>();
  const roomDialogue = new Set<string>();
  let guildName = '';
  const answers: Record<string, number> = {};
  // The personal opening may span a sign-in detour. Only authored option indexes cross to the journal.
  async function remember(scene: string, answer: number) {
    if (!guildName || !api.signedIn) return;
    await api.request({
      method: 'POST',
      path: '/coop/v1/canto/choice',
      body: { scene, answer },
      signal,
      idempotent: true,
      parse: () => true,
    });
  }

  const caption = h('p', { class: 'caption', id: 'campaign-caption', 'aria-live': 'polite' });
  const canvas = h('div', { class: 'canto-map', id: 'canto-map' });
  const speaker = h('strong', { id: 'story-speaker' });
  const line = h('p', { id: 'story-line' });
  const choices = h('div', { class: 'actions', id: 'story-choices' });
  const next = h('button', { id: 'story-next' }, `${t('ui.title.continue')} [E]`);
  const panel = h(
    'section',
    { class: 'panel story', id: 'story', hidden: true, role: 'dialog' },
    speaker,
    line,
    choices,
    next,
  );
  const run = h('div', { id: 'contract', hidden: true });
  const regionButton = h(
    'button',
    { id: 'open-region-map', class: 'region-open', click: () => openRegionMap(view, zone.data.id, signal) },
    t('ui.region_map.open'),
  );
  const nearby = h('ul', { id: 'nearby', class: 'nearby', 'aria-label': t('web.social.nearby') });
  const view = h('div', { class: 'campaign' }, canvas, caption, regionButton, nearby, panel, run);
  const notes = fieldNotes('local', signal);
  const townClues = notes.town();
  view.append(townClues);
  root.append(view);

  const map: CantoMapView = mountCantoMap(
    canvas,
    {
      canMove: () =>
        !notes.open() &&
        !busy &&
        panel.hidden === true &&
        run.hidden === true &&
        !view.querySelector('#region-map, #quest-board'),
      moved: (at) => void step(at),
    },
    signal,
  );
  if (left()) return;
  loading.step();
  loading.done();

  // ---- players on the same zone (#505, /world/v1/presence) ---------------------------------------------------------
  // Each second: send where the avatar stands and draw the others the service sees on this zone. A failed call only
  // skips a beat; the story never waits on it.
  let presenceSeq = Date.now(); // rising across reloads of the same account
  const presence = async (): Promise<void> => {
    if (signal.aborted) return;
    const at = map.avatar as { x: number; y: number } | undefined; // undefined until the first zone is shown
    if (!at) return;
    const result = await api.request({
      method: 'POST',
      path: '/world/v1/presence',
      signal,
      body: {
        zone: zone.data.id,
        seq: ++presenceSeq,
        x: Math.max(0, Math.round(at.x)),
        y: Math.max(0, Math.round(at.y)),
      },
      parse: (body) => {
        const rows = (body as { players?: unknown } | null)?.players;
        return Array.isArray(rows) ? (rows as Record<string, unknown>[]) : undefined;
      },
    });
    if (left() || !result.ok) return;
    const others = result.value.map((p) => ({
      account: typeof p['account'] === 'string' ? p['account'] : '',
      name: typeof p['name'] === 'string' ? p['name'] : '',
      friend: p['friend'] === true,
      x: Number(p['x']),
      y: Number(p['y']),
    }));
    map.others(others);
    nearby.replaceChildren(
      ...others.map((p) =>
        h(
          'li',
          { 'data-account': p.account, ...(p.friend ? { 'data-friend': '' } : {}) },
          p.friend ? `★ ${p.name}` : p.name,
        ),
      ),
    );
  };
  const presenceTimer = setInterval(() => void presence(), PRESENCE_MS);
  void presence();
  signal.addEventListener(
    'abort',
    () => {
      clearInterval(presenceTimer);
      void api.request({ method: 'DELETE', path: '/world/v1/presence', parse: () => true });
    },
    { once: true },
  );

  // ---- story panel -----------------------------------------------------------------------------------------------
  let advance: (() => void) | null = null;
  next.addEventListener('click', () => advance?.());
  document.addEventListener(
    'keydown',
    (event) => {
      if (
        notes.open() ||
        event.defaultPrevented ||
        event.repeat ||
        event.altKey ||
        event.ctrlKey ||
        event.metaKey ||
        view.querySelector('#quest-board,#region-map') ||
        event.target instanceof HTMLInputElement
      )
        return;
      if (!panel.hidden && !next.hidden && ['e', 'E', 'Enter', ' '].includes(event.key)) {
        event.preventDefault();
        advance?.();
      } else if (
        panel.hidden &&
        run.hidden &&
        !busy &&
        !view.querySelector('#quest-board, #region-map') &&
        (event.key === 'e' || event.key === 'E')
      ) {
        void interact();
      } else if (panel.hidden && run.hidden && !busy && event.code === 'KeyM' && !view.querySelector('#region-map')) {
        event.preventDefault();
        openRegionMap(view, zone.data.id, signal); // canto_campaign.gd: M opens the region map
      }
    },
    { signal },
  );

  function message(row: DialogueLine): Promise<void> {
    const name = row.speaker ? speakers.get(row.speaker) : undefined;
    speaker.textContent = name ? t(name) : '';
    line.textContent = t(row.text ?? '');
    choices.replaceChildren();
    next.hidden = false;
    panel.hidden = false;
    panel.dataset['line'] = row.text ?? '';
    next.focus();
    return new Promise((resolve) => {
      advance = () => {
        advance = null;
        panel.hidden = true;
        resolve();
      };
    });
  }

  function choose(options: readonly string[]): Promise<number> {
    speaker.textContent = '';
    line.textContent = '';
    next.hidden = true;
    panel.hidden = false;
    return new Promise((resolve) => {
      choices.replaceChildren(
        ...options.map((text, index) =>
          h(
            'button',
            {
              'data-choice': String(index),
              click: () => {
                panel.hidden = true;
                choices.replaceChildren();
                resolve(index);
              },
            },
            text,
          ),
        ),
      );
      choices.querySelector('button')?.focus();
    });
  }

  async function dialogue(id: string): Promise<void> {
    for (const [lineIndex, row] of (dialogues.get(id)?.lines ?? []).entries()) {
      if (row.text) await message(row);
      else if (row.choices?.length) {
        const picked = await choose(row.choices.map((c) => t(c.text)));
        const scene = id.replace('canto1:', '') + '.' + String(lineIndex);
        answers[scene] = picked;
        if (guildName) await remember(scene, picked);
        for (const reply of row.choices[picked]?.then ?? []) await message(reply);
      }
    }
    log('story', id);
  }

  /** Test-visible record of what the story played, in order. */
  const played: string[] = [];
  function log(kind: string, id: string): void {
    played.push(`${kind}:${id}`);
    view.dataset['played'] = String(played.length);
  }

  // ---- map and triggers ----------------------------------------------------------------------------------------
  function outsideGate() {
    const gate = zoneOf('z4_poor_quarter').anchor('hunt_gate');
    return gate ? { x: gate.x, y: gate.y - 38 } : undefined;
  }
  function showZone(name: string, entry = '', at?: Point): void {
    zone = zoneOf(name);
    // audio_mix.gd SCENES: the cliff-to-quarter prologue bed, the guild hall's own.
    audio().place(zone.data.zone === 'Z5' ? 'guild' : 'prologue');
    const arrival = at ?? zone.arrival(entry);
    if (!arrival) throw new Error(`No walkable arrival for ${name} via ${entry}`);
    const hidden = new Set(
      [...collected].filter((k) => k.startsWith(`${zone.data.id}/`)).map((k) => k.split('/')[1] ?? ''),
    );
    map.show(zone, zone.safeArrival(arrival, entry), triggers.flags, hidden);
    view.dataset['zone'] = zone.data.zone;
    update();
  }

  function update(): void {
    const target = zone.data.zone === 'Z0' ? openingTarget(triggers.flags) : '';
    const at = target === 'east' ? zone.door('east') : target ? zone.anchor(target) : null;
    map.mark(getSetting('hints') ? at : null, target === 'sword' || target === 'puddle' ? 'E' : '▼');
    view.dataset['flags'] = [...triggers.flags].sort().join(' ');
    townClues.hidden = busy || zone.data.zone !== 'Z4' || contract < 3;
    view.dataset['contract'] = String(contract);
    view.dataset['busy'] = busy ? '1' : '';
    captionText();
  }

  let showingLock = false;
  function captionText(): void {
    showingLock = false;
    const flags = triggers.flags;
    let hint = t('web.campaign.walk');
    const zoneId = zone.data.zone;
    if (zoneId === 'Z0' && triggers.fired.length > 0)
      hint += ` · ${t(`web.campaign.beat_${String(Math.min(triggers.fired.length, 4))}`)}`;
    else if (zoneId === 'Z1a' && !flags.has('FLAG_COURT_CHECKED')) hint += ` · ${t('web.campaign.hint_embers')}`;
    else if (zoneId === 'Z1b' && !flags.has('FLAG_SHARD')) hint += ` · ${t('web.campaign.hint_shard')}`;
    else if (zoneId === 'Z1c' && !flags.has('FLAG_PASSAGE_CHECKED')) hint += ` · ${t('web.campaign.hint_passage')}`;
    else if ((zoneId === 'Z3' && !flags.has('FLAG_MERCHANT')) || (zoneId === 'Z5' && !flags.has('FLAG_GUILD_NAMED')))
      hint += ' · E';
    else if (zoneId === 'Z4' && guildName) hint += ` · ${guildName}  ${String(contract)}/${String(CONTRACTS.length)}`;
    const title = display(zone.data.id.slice(zone.data.id.indexOf('_') + 1));
    caption.textContent = `${zoneId} · ${title} — ${getSetting('hints') ? hint : ''}`;
  }

  async function fire(on: string, target: string): Promise<boolean> {
    if (busy) return false;
    const trigger = triggers.handle({ on, zone: zone.data.id, target });
    if (!trigger) return false;
    busy = true;
    update();
    try {
      await present(trigger);
    } finally {
      busy = false;
      update();
    }
    return true;
  }

  async function present(trigger: Trigger): Promise<void> {
    log('trigger', trigger.id);
    for (const action of trigger.actions) {
      if (action.do === 'scene' && action.scene) await dialogue(action.scene);
      else if (action.do === 'dialogue' && action.dialogue) {
        await dialogue(action.dialogue);
        const followed = triggers.handle({ on: 'dialogue_end', zone: zone.data.id, target: action.dialogue });
        if (followed) await present(followed);
      } else if (action.do === 'grant') for (const id of action.items ?? []) inventory[id] = (inventory[id] ?? 0) + 1;
      else if (action.do === 'open' && action.ui === 'pack') await dialogue('canto1:prologue_gear');
      else if (action.do === 'open' && action.ui === 'guild_naming') await nameGuild();
      update();
    }
  }

  async function step(at: Point): Promise<void> {
    if (busy) return;
    for (const area of zone.areasAt(at)) if (await fire('enter', area)) return;
    const exit = zone.exitAt(at);
    if (!exit) {
      if (showingLock) captionText();
      return;
    }
    if (!zone.exitOpen(exit, triggers.flags)) {
      if (!showingLock) caption.textContent = t('web.campaign.locked');
      showingLock = true;
      return;
    }
    const door = zone.data.exits[exit];
    if (!door) return;
    if (door.to.startsWith('canto1:')) showZone(door.to.slice('canto1:'.length), door.entry);
    else if (door.to === 'expedition') await startContract();
  }

  async function interact(): Promise<void> {
    const exit = zone.exitAt(map.avatar);
    if (exit && zone.exitOpen(exit, triggers.flags)) {
      await step(map.avatar);
      return;
    }
    const target = zone.nearAnchor(map.avatar);
    if (!target) return;
    if (target.startsWith('quest_board')) {
      // canto_campaign.gd _open_quest_board: the guild hall board. Here it is the offline preview (R27); the hosted
      // board with live actions is in the shared Sanctuary street (R26).
      openQuestBoard(view, fixtureBoard, signal);
      return;
    }
    const key = `${zone.data.id}/${target}`;
    if (PICKUPS.has(target) && !collected.has(key)) {
      collected.add(key);
      showZone(zone.data.id.replace('canto1:', ''), '', map.avatar);
    }
    await fire('interact', target);
  }

  // ---- guild naming (R08: the name is the service's) ----------------------------------------------------------
  async function nameGuild(): Promise<void> {
    if (!api.signedIn) {
      detour('sign-in');
      return new Promise(() => undefined); // the page is left
    }
    detour('guild');
    return new Promise(() => undefined);
  }

  function detour(to: 'sign-in' | 'guild'): void {
    const saved: Saved = {
      zone: zone.data.id.replace('canto1:', ''),
      at: map.avatar,
      fired: triggers.fired,
      flags: [...triggers.flags],
      inventory,
      collected: [...collected],
      contract,
      roomDialogue: [...roomDialogue],
      answers,
      played,
    };
    sessionStorage.setItem(DETOUR, JSON.stringify(saved));
    go(to, 'campaign');
  }

  // ---- contracts -----------------------------------------------------------------------------------------------
  async function startContract(): Promise<void> {
    busy = true;
    update();
    const row = CONTRACTS[contract];
    if (!row) {
      await message({ text: `Canto I · ${guildName}` });
      busy = false;
      showZone('z4_poor_quarter', '', outsideGate());
      return;
    }
    const [id, before] = row;
    for (const dlg of before) await dialogue(dlg);
    const result = await playContract(id);
    if (signal.aborted) return;
    log('contract', `${id}:${result}`);
    // Back at the hunt gate first: the aftermath plays over the quarter, as on desktop.
    showZone('z4_poor_quarter', '', outsideGate());
    if (result === 'full_extraction') {
      contract++;
      update();
      const after = AFTER_CONTRACT[id];
      if (after?.flag) triggers.flags.add(after.flag);
      for (const dlg of after?.dialogues ?? []) {
        if (dlg === 'canto1:dlg_ending') audio().place('ending');
        if (dlg === 'canto1:dlg_epilogue') audio().place('epilogue');
        await dialogue(dlg);
      }
    }
    busy = false;
    update();
  }

  /** The Sanctuary prep with the route locked to the contract, then the run; resolves with its ending. */
  async function playContract(id: string): Promise<string> {
    const sanctuary = await game.query({ type: 'get_sanctuary' });
    const roster = (sanctuary.view?.['roster'] ?? []) as { id: string; status: string }[];
    const party = roster.filter((m) => m.status === 'ready').slice(0, 4);
    run.hidden = false;
    canvas.hidden = true;
    caption.hidden = true;
    const body = h('div', { id: 'local-body' });
    const notice = h('p', { class: 'notice', id: 'local-notice', 'aria-live': 'polite' });
    const embark = h('button', { id: 'start-run', disabled: party.length === 0 }, t('web.campaign.embark'));
    body.append(
      h(
        'section',
        { class: 'panel form', id: 'sanctuary', 'data-route': id },
        h('h2', {}, t('web.campaign.contract', contractName(id))),
        id === 'canto1:tide_eye_matriarch'
          ? h(
              'p',
              {},
              document.documentElement.lang === 'vi'
                ? 'Theo lối đá qua một trong hai ngả triều. Hạ Mẹ Mắt Triều ở hồ, hoàn thành mục tiêu rồi rút trọn vẹn.'
                : 'Follow either tide channel to the pool. Defeat the Matriarch, finish the objective and fully extract.',
            )
          : null,
        h('ul', {}, ...party.map((m) => h('li', {}, display(m.id)))),
        embark,
      ),
    );
    run.replaceChildren(h('div', { class: 'local' }, notice, body));
    embark.focus();
    await new Promise<void>((resolve) => embark.addEventListener('click', () => resolve(), { once: true }));
    embark.disabled = true;
    const session = `campaign-${Date.now().toString(36)}`;
    const first = await game.command(session, {
      type: 'start_run',
      scenario_id: id,
      tier: 'easy',
      party_ids: party.map((m) => m.id),
    });
    if (first.type !== 'command_result') {
      notice.textContent = t('web.local.refused', refusal(first));
      run.hidden = true;
      canvas.hidden = false;
      caption.hidden = false;
      map.refresh();
      return 'refused';
    }
    let last: Reply = first;
    const ending = await new Promise<string>((resolve) => {
      playExpedition(
        {
          body,
          signal,
          say: (text) => {
            notice.textContent = text;
            announce(text);
          },
          presentation: (revision, skill, target) => game.presentation(session, revision, skill, target),
          send: async (command) => {
            const reply = await game.command(session, command);
            last = reply;
            const room = reply.view?.['room_id'];
            const cue = typeof room === 'string' ? ROOM_DIALOGUE[id]?.[room] : undefined;
            if (cue && !roomDialogue.has(cue)) {
              roomDialogue.add(cue);
              await dialogue(cue);
            }
            return reply;
          },
          done: () => {
            const ending = last.view?.['ending'];
            resolve(typeof ending === 'string' ? ending : '');
          },
        },
        first,
        true,
      );
    });
    run.hidden = true;
    canvas.hidden = false;
    caption.hidden = false;
    map.refresh();
    window.scrollTo(0, 0); // the run's page was taller than the map
    return ending;
  }

  // ---- start -----------------------------------------------------------------------------------------------------
  const carried = sessionStorage.getItem(DETOUR);
  sessionStorage.removeItem(DETOUR);
  const named = sessionStorage.getItem(GUILD_NAMED);
  if (carried) {
    const saved = JSON.parse(carried) as Saved;
    for (const id of saved.fired) triggers.fired.push(id);
    for (const flag of saved.flags) triggers.flags.add(flag);
    Object.assign(inventory, saved.inventory);
    for (const key of saved.collected) collected.add(key);
    for (const key of saved.roomDialogue) roomDialogue.add(key);
    contract = saved.contract;
    played.push(...saved.played);
    Object.assign(answers, saved.answers ?? {});
    showZone(saved.zone, '', saved.at);
    if (named) {
      // Back from naming the guild on the service (T15 `_name_guild`).
      sessionStorage.removeItem(GUILD_NAMED);
      guildName = named;
      await Promise.all(Object.entries(answers).map(([scene, answer]) => remember(scene, answer)));
      triggers.flags.add('FLAG_GUILD_NAMED');
      busy = true;
      await dialogue('canto1:prologue_named');
      busy = false;
      update();
    } else if (!triggers.flags.has('FLAG_GUILD_NAMED') && triggers.fired.includes('canto1:t15_fire')) {
      // Back from signing in: the naming is still due.
      detour('guild');
      return;
    }
  } else {
    showZone(FIRST_ZONE);
    await fire('start', '');
  }

  // Browser test hook (P16 owns them): only with ?test in the URL. It moves the avatar; the story itself runs as usual.
  if (new URLSearchParams(location.search).has('test')) {
    Object.assign(window, {
      lunaCampaign: {
        anchor: (name: string) => zone.anchor(name),
        area: (name: string) => {
          if (name === 'sea_edge') return zone.anchor(name);
          const r = zone.data.areas?.[name];
          return r ? zone.center([r[0] + Math.floor(r[2] / 2), r[1] + Math.floor(r[3] / 2)]) : null;
        },
        teleport: (at: Point) => {
          map.place(at);
          void step(at);
        },
        exit: (name: string) => {
          const door = zone.data.exits[name];
          if (!door) return;
          const at = zone.door(name);
          if (!at) return;
          map.place(at);
          void step(at);
        },
        interact: () => void interact(),
        clock: (times: number[]) => (game.testClock = [...times]),
        played: () => [...played],
        inventory: () => ({ ...inventory }),
      },
    });
  }
};

export default screen;
