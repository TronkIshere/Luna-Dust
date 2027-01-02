// Music, ambience and cues (#445), ported from audio_mix.gd. Four looping beds (Music, Ambience, Tide, Detail) fade
// over 0.32 s when their file changes, plus a heartbeat layer at Last Breath and one-shot cues for events. Levels are
// Godot's dB values, scaled by the master, music, sfx and ambience settings. Nothing here changes game state.
// Browsers start audio only after a user gesture: until then the beds wait and the first key or click starts them.
import { getSetting, onSettingChange, type SettingKey } from '../shared/settings';
import { loadManifest, type Manifest } from './assets';
import type { WireEvent } from '../play/timeline';

const QUIET = -72;
const FADE_MS = 320;
const SCENES: Record<string, readonly [string, string]> = {
  title: ['m01-title.mp3', ''],
  prologue: ['m02-whispers-in-the-fog.ogg', 'a02-wind-loop.ogg'],
  sanctuary: ['m03-sanctuary.mp3', 'a06-restaurant-chatter.ogg'],
  guild: ['m04-guild-hall.wav', 'a07-wood-creak.ogg'],
  memorial: ['m16-memorial.ogg', ''],
  bounty: ['m17-bounty.mp3', ''],
  credits: ['m18-credits.ogg', ''],
  ending: ['m19-niche.mp3', ''],
  epilogue: ['m19-epilogue.ogg', ''],
};
const BOSS_TRACKS: Record<string, string> = {
  'canto1:root_mother': 'm08-root-mother.mp3',
  'canto1:moonwatch_beast': 'm09-moonwatch.mp3',
  'canto1:tide_eye_matriarch': 'm10-matriarch.mp3',
  'canto1:tidewarden': 'm11-tidewarden.ogg',
};
const PHASE_TELLS: Record<string, string> = {
  'canto1:root_mother_uproot': 'canto1:root_mother',
  'canto1:moonwatch_beast_break_chain': 'canto1:moonwatch_beast',
  'canto1:tide_eye_matriarch_wake_eyes': 'canto1:tide_eye_matriarch',
  'canto1:tidewarden_shudder': 'canto1:tidewarden',
};
const EVENT_CUES: Record<string, string> = {
  deathblow: 'combat/c16-deathblow-check.wav',
  rank_changed: 'combat/c10-move-swap.wav',
  room_entered: 'exploration/e01-stone-walk.wav',
  gear_recovered: 'exploration/e18-corpse-looting.wav',
  curio_resolved: 'exploration/e09-curio-search.wav',
  camped: 'exploration/e14-camp-setup.wav',
  stress_collapse: 'special/s02-break-sting.wav',
};
const ITEM_CUES: Record<string, string> = {
  'canto1:murky_water': 'combat/c12-drink.wav',
  'canto1:clean_bandage': 'combat/c13-bandage.wav',
  'canto1:hard_bread': 'combat/c14-eat.wav',
};
const HIT_CUES: Record<string, string> = {
  hit: 'c02-light-hit.wav',
  critical: 'c04-critical.wav',
  miss: 'c05-miss.wav',
  dodge: 'c06-dodge.wav',
  guard: 'c07-guard-spark.wav',
};
const STATUS_CUES = new Set(['bleed', 'blight', 'stun', 'mark', 'weaken', 'blind', 'guard', 'taunt']);
const PUBLIC_INTENTS = new Set(['attack', 'debuff', 'other']);

type Bus = 'music' | 'sfx' | 'ambience';
// HTMLMediaElement.volume throws outside [0, 1]; float steps of a fade can land a hair below 0.
const clamp = (volume: number) => Math.min(1, Math.max(0, volume));
const text = (value: unknown, fallback = ''): string => (typeof value === 'string' ? value : fallback);
interface Layer {
  cue: string;
  level: number;
  readonly bus: Bus;
  readonly player: HTMLAudioElement;
}

/** Godot's linear volume for a dB level on a bus (AudioServer: db_to_linear), times the player's settings. */
export function gain(db: number, bus: Bus): number {
  if (db <= QUIET) return 0;
  return clamp(10 ** (db / 20) * getSetting('master') * getSetting(bus));
}

/** combat and exploration music drops 1.5 dB per stress tier of the most stressed member (`_music_level`). */
export function musicLevel(stress: number): number {
  return -13 - 1.5 * Math.floor(Math.min(100, Math.max(0, stress)) / 25);
}

class Mixer {
  private manifest: Manifest | null = null;
  private loading: Promise<void> | null = null;
  private readonly layers = new Map<string, Layer>();
  private unlocked = false;
  private mode = '';
  private boss = '';
  private bossPhase = 1;
  private stress = 0;
  private light = 'bright';
  private highTide = false;
  private safe = false;
  private unrest = 0;
  private intents = new Map<string, string>();
  private intentRound = -1;
  private readonly pendingIntents = new Map<string, string>();
  private intentPlayer: HTMLAudioElement | null = null;
  private readonly skillFiles = new Map<string, string>();
  /** Test evidence: the beds by slot and the one-shot cues played, on <html data-audio-*>. */
  private cues = 0;

  constructor() {
    const unlock = () => {
      this.unlocked = true;
      for (const layer of this.layers.values()) void layer.player.play().catch(() => undefined);
    };
    for (const type of ['pointerdown', 'keydown'] as const)
      document.addEventListener(type, unlock, { once: true, capture: true });
    onSettingChange((key: SettingKey) => {
      if (key === 'master' || key === 'music' || key === 'sfx' || key === 'ambience')
        for (const layer of this.layers.values()) layer.player.volume = gain(layer.level, layer.bus);
    }, new AbortController().signal);
  }

  private ready(): Promise<void> {
    this.loading ??= loadManifest().then(
      (manifest) => {
        this.manifest = manifest;
        for (const [skill, path] of Object.entries(manifest.audioSkills ?? {})) this.skillFiles.set(skill, path);
      },
      () => undefined,
    );
    return this.loading;
  }

  private url(cue: string): string | null {
    const url = this.manifest?.audio?.[cue];
    return url ? `/${url}` : null;
  }

  /** #519: how restless the region is (0 calm to 3 outbreak). It adds a quiet bed under the dungeon ambience. */
  region(stage: number): void {
    if (stage === this.unrest) return;
    this.unrest = stage;
    if (this.mode === 'exploration') this.unrestBed();
  }

  private unrestBed(): void {
    const bed = this.safe || this.unrest === 0 ? '' : 'm02-whispers-in-the-fog.ogg';
    this.bed('Detail', bed, bed ? ([QUIET, -36, -31, -26][this.unrest] ?? QUIET) : QUIET);
  }

  // ---- scenes ----------------------------------------------------------------------------------------------------
  place(id: string): void {
    const sources = SCENES[id];
    if (!sources) return;
    this.resetEncounter();
    this.heartbeat(false);
    this.mode = id;
    this.bed('Music', sources[0], -12);
    this.bed('Ambience', sources[1], -22);
    this.bed('Tide', '', QUIET);
    this.bed('Detail', id === 'prologue' ? 'a01-shore-wave.wav' : id === 'guild' ? 'a08-dust-fire-hum.ogg' : '', -29);
    this.light = 'bright';
    this.highTide = false;
  }

  /** `observe_exploration`: the beds of the room the run is in. */
  exploration(view: Record<string, unknown>): void {
    const data = (view['expedition'] ?? {}) as Record<string, unknown>;
    const room = typeof data['room_template'] === 'string' ? data['room_template'] : '';
    const region = typeof data['region'] === 'string' ? data['region'] : room.includes('tide') ? 'tidecaves' : 'ruins';
    const party = (data['party'] ?? []) as { stress?: number; hp?: number }[];
    const stress = Math.max(0, ...party.map((m) => m.stress ?? 0));
    const lastBreath = party.some((m) => m.hp === 0);
    const safe =
      typeof data['safe'] === 'boolean' ? data['safe'] : ['camp', 'gate', 'entry', 'safe_room'].includes(room);
    const tide = typeof data['tide'] === 'string' ? data['tide'] : '';
    const light = typeof data['light_band'] === 'string' ? data['light_band'] : 'bright';
    const highTide = tide === 'high' || tide === 'rising';
    this.resetEncounter();
    this.heartbeat(lastBreath);
    this.mode = 'exploration';
    this.light = light;
    const tidecaves = region === 'tidecaves';
    let music = tidecaves ? 'm06-tidecaves.wav' : light === 'bright' ? 'm05-bright.ogg' : 'm05-dark.ogg';
    let ambience = tidecaves ? 'a05-low-water.mp3' : 'a03-dungeon-ambience.ogg';
    if (safe) ambience = 'a04-fireplace.wav';
    else if (light === 'pitch') {
      music = '';
      ambience = 'a10-pitch-bed.ogg';
    }
    this.bed('Music', music, safe ? -17 : musicLevel(stress));
    this.bed('Ambience', ambience, safe ? -21 : -26);
    this.bed('Tide', tidecaves && highTide && !safe && light !== 'pitch' ? 'm06-tide-pad.ogg' : '', -24);
    this.safe = safe;
    this.unrestBed();
    if (tidecaves && highTide && !this.highTide) this.play('library/a05-surge.wav', -21);
    this.highTide = tidecaves && highTide;
  }

  combat(view: Record<string, unknown>): void {
    let next = '';
    let stress = 0;
    let lastBreath = false;
    for (const f of (view['combatants'] ?? []) as Record<string, unknown>[]) {
      const type = typeof f['type_id'] === 'string' ? f['type_id'] : '';
      if (BOSS_TRACKS[type]) next = type;
      if (f['side'] === 'party' && f['dead'] !== true) {
        stress = Math.max(stress, Number(f['stress'] ?? 0));
        lastBreath ||= f['last_breath'] === true;
      }
    }
    if (this.mode !== 'combat' || this.boss !== next) {
      this.bossPhase = 1;
      this.intents.clear();
      this.intentRound = -1;
      this.pendingIntents.clear();
      this.intentPlayer?.pause();
    }
    this.mode = 'combat';
    this.boss = next;
    this.stress = stress;
    this.combatMusic();
    this.bed('Ambience', this.light === 'pitch' ? 'a10-pitch-bed.ogg' : '', -31);
    this.bed('Tide', '', QUIET);
    this.bed('Detail', '', QUIET);
    this.heartbeat(lastBreath);
    this.observeIntents(view);
  }

  result(view: Record<string, unknown>): void {
    this.resetEncounter();
    this.heartbeat(false);
    this.mode = 'result';
    this.bed('Music', 'm15-settlement.ogg', -23);
    this.bed('Ambience', '', QUIET);
    this.bed('Tide', '', QUIET);
    this.bed('Detail', '', QUIET);
    const wipe = view['ending'] === 'party_wipe' || view['outcome'] === 'defeat';
    const retreat = view['ending'] === 'desperate_retreat' || view['outcome'] === 'retreat';
    if (retreat) this.play('special/s11-retreat.wav');
    else this.play(wipe ? 'library/m13-party-wipe.ogg' : 'library/m12-victory.wav');
    const settlement = (view['settlement'] ?? {}) as { deaths?: unknown[] };
    if (!wipe && (settlement.deaths?.length ?? 0) > 0) this.play('library/m14-permanent-death.ogg', -15);
  }

  /** `observe_event`: the cue of one event, as the timeline shows it. */
  event(event: WireEvent): void {
    const kind = event.type;
    const cue = EVENT_CUES[kind];
    if (cue) this.play(cue);
    switch (kind) {
      case 'unit_died':
        this.play(
          event['source'] === 'fled'
            ? 'enemies/maddened-merfolk-retreat.wav'
            : event['source'] === 'stilled'
              ? 'special/s14-heart-stilled.wav'
              : 'combat/c15-death-fall.wav',
        );
        return;
      case 'turn_started':
        this.play('ui/u17-turn-start.wav', -22);
        return;
      case 'trap_resolved':
        if (event['success'] !== true) this.play('exploration/e10-trap-trigger.wav');
        return;
      case 'light_changed': {
        if (typeof event['band'] === 'string') this.light = event['band'];
        if (this.mode === 'combat') this.bed('Ambience', this.light === 'pitch' ? 'a10-pitch-bed.ogg' : '', -31);
        const delta = Number(event['delta'] ?? 0);
        if (delta !== 0)
          this.play(delta > 0 ? 'exploration/e11-lantern-refuel.wav' : 'exploration/e12-light-drop.wav', -18);
        return;
      }
      case 'item_used': {
        const item = ITEM_CUES[text(event['item_id'], '')];
        if (item) this.play(item, -18);
        return;
      }
      case 'meal':
        if (Number(event['eaten'] ?? 0) > 0) this.play('combat/c14-eat.wav', -18);
        return;
      case 'stress_break':
        this.play('clarity' in event ? 'special/s03-clarity-sting.wav' : 'special/s02-break-sting.wav');
        return;
      case 'boss_cue':
        if (event['cue'] === 'closed') this.play('special/s15-oculus-dark.wav', -17);
        else if (event['cue'] === 'burn') this.play('special/s15-root-bed-oil.wav', -17);
        else if (event['cue'] === 'drain' && event['skill_id'] === 'canto1:open_sluice')
          this.play('special/s15-sluice-drain.wav', -17);
        return;
      case 'action_resolved': {
        const skill = text(event['skill_id'], '');
        // shortcut: the phase comes from the phase tells only, not CantoBossArt.phase_clip's pose table.
        if (this.boss && PHASE_TELLS[skill] === this.boss && this.bossPhase < 2) {
          this.bossPhase = 2;
          this.play('special/s07-boss-phase-change.wav');
          this.combatMusic();
        }
        const file = this.skillFiles.get(skill);
        if (file) this.play(file, -18);
        const hpDelta = Number(event['hp_delta'] ?? 0);
        if (hpDelta > 0 && !file) this.play('skills/alice-healing.wav', -21);
        const outcome = text(event['result'], '');
        const hit = HIT_CUES[outcome];
        if (hit && (hpDelta < 0 || ['miss', 'dodge', 'guard'].includes(outcome))) this.play(`combat/${hit}`);
        return;
      }
      case 'status_applied':
      case 'status_tick': {
        const data = (event['status'] ?? {}) as { status_id?: string };
        const status = text(event['status_id'] ?? data.status_id, '');
        if (STATUS_CUES.has(status))
          this.play(`combat/c09-${status}-${kind === 'status_applied' ? 'apply' : 'tick'}.wav`, -18);
        return;
      }
      default:
        return;
    }
  }

  /** Silences every layer (leaving play). */
  stop(): void {
    for (const slot of [...this.layers.keys()]) this.setLayer(slot, '', 'music', QUIET);
    this.resetEncounter();
    this.mode = '';
  }

  // ---- players ---------------------------------------------------------------------------------------------------
  play(cue: string, level = -12): void {
    void this.ready().then(() => {
      const url = this.url(cue);
      if (!url) return;
      document.documentElement.dataset['audioCues'] = String(++this.cues);
      document.documentElement.dataset['audioCue'] = cue;
      if (!this.unlocked || document.hidden) return;
      const player = new Audio(url);
      player.volume = gain(level, 'sfx');
      void player.play().catch(() => undefined);
    });
  }

  private combatMusic(): void {
    let source = BOSS_TRACKS[this.boss] ?? 'm07-combat.ogg';
    if (this.boss === 'canto1:root_mother' && this.bossPhase > 1) source = 'm08-root-mother-variant.ogg';
    this.bed('Music', source, musicLevel(this.stress) + (this.bossPhase > 1 ? 2 : 0));
  }

  private observeIntents(view: Record<string, unknown>): void {
    const round = Number(view['round'] ?? 0);
    if (round !== this.intentRound) {
      this.intents.clear();
      this.pendingIntents.clear();
      this.intentRound = round;
    }
    const current = new Map<string, string>();
    for (const intent of (view['intents'] ?? []) as Record<string, unknown>[]) {
      const category = text(intent['intent_type'], 'other');
      if (PUBLIC_INTENTS.has(category)) current.set(text(intent['enemy_id'], ''), category);
    }
    for (const [enemy, category] of this.pendingIntents)
      if (current.get(enemy) !== category) this.pendingIntents.delete(enemy);
    for (const [enemy, category] of current)
      if (this.intents.get(enemy) !== category) this.pendingIntents.set(enemy, category);
    this.intents = current;
    if (!this.intentPlayer || this.intentPlayer.paused || this.intentPlayer.ended) this.nextIntent();
  }

  private nextIntent(): void {
    const first = this.pendingIntents.entries().next();
    if (first.done) return;
    const [enemy, category] = first.value;
    this.pendingIntents.delete(enemy);
    void this.ready().then(() => {
      const url = this.url(`intent/${category}.wav`);
      if (!url || !this.unlocked || document.hidden) return;
      this.intentPlayer = new Audio(url);
      this.intentPlayer.volume = gain(-12, 'sfx');
      this.intentPlayer.addEventListener('ended', () => this.nextIntent(), { once: true });
      void this.intentPlayer.play().catch(() => undefined);
    });
  }

  private resetEncounter(): void {
    this.intents.clear();
    this.intentRound = -1;
    this.pendingIntents.clear();
    this.intentPlayer?.pause();
    this.boss = '';
    this.bossPhase = 1;
  }

  private heartbeat(active: boolean): void {
    this.setLayer('Heartbeat', active ? 'combat/s01-last-breath-heartbeat.wav' : '', 'sfx', -18);
  }

  private bed(slot: string, source: string, level: number): void {
    this.setLayer(
      slot,
      source ? `library/${source}` : '',
      slot === 'Music' || slot === 'Tide' ? 'music' : 'ambience',
      level,
    );
  }

  private setLayer(slot: string, cue: string, bus: Bus, level: number): void {
    document.documentElement.dataset[`audio${slot}`] = cue;
    const previous = this.layers.get(slot);
    if (previous?.cue === cue) {
      if (previous.level !== level) {
        previous.level = level;
        fade(previous.player, gain(level, bus));
      }
      return;
    }
    if (previous) {
      this.layers.delete(slot);
      fade(previous.player, 0, () => {
        previous.player.pause();
        previous.player.removeAttribute('src');
      });
    }
    if (!cue) return;
    void this.ready().then(() => {
      const url = this.url(cue);
      // A later change of this slot wins over this one.
      if (!url || document.documentElement.dataset[`audio${slot}`] !== cue || this.layers.has(slot)) return;
      const player = new Audio(url);
      player.loop = true;
      player.preload = 'auto';
      player.volume = 0;
      this.layers.set(slot, { cue, level, bus, player });
      if (this.unlocked) void player.play().catch(() => undefined);
      fade(player, gain(level, bus));
    });
  }
}

function fade(player: HTMLAudioElement, to: number, done?: () => void): void {
  const from = player.volume;
  const start = performance.now();
  const step = (now: number) => {
    const t = Math.min(1, (now - start) / FADE_MS);
    player.volume = clamp(from + (to - from) * t);
    if (t < 1) requestAnimationFrame(step);
    else done?.();
  };
  // A hidden tab gets no animation frames: set the level at once.
  if (document.hidden) {
    player.volume = clamp(to);
    done?.();
  } else requestAnimationFrame(step);
}

let mixer: Mixer | null = null;
/** The one mixer of the page, as Godot's AudioMix autoload (made on first use: it listens on the document). */
export function audio(): Mixer {
  mixer ??= new Mixer();
  return mixer;
}
