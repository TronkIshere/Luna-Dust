// The battle stage (#445), ported from ranked_arena.gd: the four rank slots of each side on a 640 px stage, each
// fighter drawn with its class or enemy combat sheet, and the events of a reply played on it as the timeline shows
// them (attack clips, hits with the damage, deaths, rank moves, the acting fighter). It only draws: targets and
// commands stay on the DOM surface (src/play/expedition.ts), and every frame follows the rules' view.
import Phaser from 'phaser';
import { getSetting } from '../shared/settings';
import { bindRole, combatArt, isBoss, loadRole, phaseClips, isTransformation } from './combat-art';
import type { WireEvent } from '../play/timeline';
import { type Fighter } from './fighter-art';

// The arena's rows (ranked_arena.gd) on a 640 px wide stage, cropped to the band the fighters stand in.
const VIEW = { w: 640, h: 262 };
const TOP = 0;
const FEET_Y = 169; // ROW_Y 135 + the 34 px feet offset of CharacterArt.place_combat
const BODY = 90 * 0.68 * 1.3; // a one-slot fighter's body height (slot scale 0.68, COMBAT_SCALE 1.3)
export interface BattleView {
  readonly combatants: readonly Fighter[];
  readonly active_actor_id: string;
  readonly light: number;
}

export interface Arena {
  /** Draws the fight of a combat view; `null` clears the stage between fights. */
  show(view: BattleView | null): void;
  /** One event of a reply, as the timeline shows it. */
  play(event: WireEvent, fast: boolean): void;
}

const rankX = (side: string, rank: number) => (side === 'party' ? 279 - (rank - 1) * 68 : 361 + (rank - 1) * 68);

interface Entry {
  data: Fighter;
  readonly sprite: Phaser.GameObjects.Sprite | Phaser.GameObjects.Rectangle;
  readonly art: string | null;
  readonly bar: Phaser.GameObjects.Rectangle;
  readonly back: Phaser.GameObjects.Rectangle;
}

class BattleScene extends Phaser.Scene {
  private entries = new Map<string, Entry>();
  private marker!: Phaser.GameObjects.Triangle;
  private shade!: Phaser.GameObjects.Rectangle;
  private latest: BattleView | null = null;
  ready!: () => void;
  /** Each clip played for an event ("<sheet>:<clip>"), for the page's test evidence. */
  clipped: (key: string) => void = () => undefined;

  constructor(private readonly surface: HTMLElement) {
    super('battle');
  }

  private backdrop!: Phaser.GameObjects.Image;
  preload(): void {
    for (const key of ['ossuary', 'moonwatch', 'grotto', 'tide'])
      this.load.image(key, '/generated/dungeon/' + key + '.png');
  }
  create(): void {
    this.backdrop = this.add
      .image(0, TOP - 48, 'ossuary')
      .setOrigin(0)
      .setDisplaySize(VIEW.w, 390);
    this.add.rectangle(0, TOP, VIEW.w, VIEW.h, 0x090910, 0.31).setOrigin(0);
    this.shade = this.add.rectangle(0, TOP, VIEW.w, VIEW.h, 0x000000, 0).setOrigin(0).setDepth(20);
    this.marker = this.add.triangle(0, 0, 0, 0, 10, 0, 5, 7, 0xd9a441).setDepth(21).setVisible(false);
    this.cameras.main.setZoom(2).centerOn(VIEW.w / 2, TOP + VIEW.h / 2);
    this.ready();
  }

  show(view: BattleView | null): void {
    this.latest = view;
    delete this.surface.dataset['ready'];
    if (!view) {
      for (const entry of this.entries.values()) this.destroyEntry(entry);
      this.entries.clear();
      this.marker.setVisible(false);
      return;
    }
    const needed = [...new Set(view.combatants.map((f) => combatArt(f)))].filter((id) => !this.textures.exists(id));
    if (needed.length > 0) {
      // Art loads per fight, only for the fighters in it (E-18 budget: art per zone, not up front).
      for (const key of needed) loadRole(this, key);
      this.load.once(Phaser.Loader.Events.COMPLETE, () => {
        if (this.latest) this.sync(this.latest);
      });
      this.load.start();
    }
    this.sync(view);
  }

  private sync(view: BattleView): void {
    const boss = view.combatants.map(combatArt).find(isBoss);
    const terrain = boss ?? this.surface.dataset['terrain'] ?? '';
    const scene = terrain.includes('warden')
      ? 'grotto'
      : terrain.includes('riptide') || terrain.includes('tide_eye')
        ? 'tide'
        : terrain.includes('moonwatch')
          ? 'moonwatch'
          : 'ossuary';
    this.backdrop.setTexture(scene).setDisplaySize(VIEW.w, 390);
    const live = new Set(view.combatants.filter((f) => !f.dead).map((f) => f.id));
    for (const [id, entry] of this.entries) {
      if (!live.has(id)) {
        this.destroyEntry(entry);
        this.entries.delete(id);
      }
    }
    for (const fighter of view.combatants) {
      if (fighter.dead) continue;
      let entry = this.entries.get(fighter.id);
      const art = combatArt(fighter);
      // Recreate a placeholder once its art has loaded.
      if (entry && entry.art !== art && this.textures.exists(art)) {
        this.destroyEntry(entry);
        entry = undefined;
      }
      entry ??= this.makeEntry(fighter, art);
      if (entry.sprite instanceof Phaser.GameObjects.Sprite) {
        const clips = phaseClips(art, entry.data.boss_phase, fighter.boss_phase);
        if (clips.length) {
          const s = entry.sprite;
          const pending = (s.getData('phases') as string[] | undefined) ?? [];
          pending.push(...clips);
          s.setData('phases', pending);
          if (!s.getData('transforming')) this.nextPhase(s, art, pending);
        }
      }
      entry.data = fighter;
      this.entries.set(fighter.id, entry);
      this.place(entry);
    }
    if ([...this.entries.values()].every((entry) => entry.art)) this.surface.dataset['ready'] = 'true';
    this.mark(view.active_actor_id);
    const band = view.light > 75 ? 'bright' : view.light > 50 ? 'dim' : view.light > 25 ? 'dark' : 'pitch';
    // The light band darkens the stage (ranked_arena.gd LIGHT_BANDS ambient), with the band named in the HUD.
    this.shade.setFillStyle(0x0b1030, { bright: 0, dim: 0.15, dark: 0.32, pitch: 0.48 }[band]);
  }

  private nextPhase(sprite: Phaser.GameObjects.Sprite, art: string, pending: string[]) {
    const clip = pending.shift();
    sprite.setData('transforming', !!clip);
    if (clip) {
      sprite.play(art + ':' + clip);
      this.clipped(art + ':' + clip);
    }
  }
  private makeEntry(fighter: Fighter, art: string): Entry {
    const loaded = this.textures.exists(art);
    let sprite: Entry['sprite'];
    if (loaded) {
      const s = this.add.sprite(0, FEET_Y, art).setDepth(5);
      s.setData('anchor', bindRole(this, art, s));
      s.on(Phaser.Animations.Events.ANIMATION_COMPLETE, () => {
        if (s.getData('transforming')) {
          this.nextPhase(s, art, s.getData('phases') as string[]);
          if (s.getData('transforming')) return;
        }
        if (!this.entries.get(fighter.id)?.data.dead) this.idle(s, art, this.entries.get(fighter.id)?.data);
      });
      this.idle(s, art, fighter);
      sprite = s;
    } else {
      sprite = this.add
        .rectangle(0, FEET_Y, 26, 54, fighter.side === 'party' ? 0x8fa3c9 : 0x9a6fb5)
        .setOrigin(0.5, 1)
        .setVisible(false)
        .setDepth(5);
    }
    const back = this.add.rectangle(0, FEET_Y + 8, 40, 4, 0x000000, 0.7).setDepth(6);
    const bar = this.add
      .rectangle(0, FEET_Y + 8, 40, 4, 0xa3463a)
      .setOrigin(0, 0.5)
      .setDepth(7);
    return { data: fighter, sprite, art: loaded ? art : null, bar, back };
  }

  private idle(sprite: Phaser.GameObjects.Sprite, art: string, fighter: Fighter | undefined): void {
    const phase = fighter?.boss_phase ?? 1;
    const clip = phase > 1 ? 'idle_phase_' + String(phase) : 'idle';
    if (this.anims.exists(`${art}:${clip}`)) sprite.play(`${art}:${clip}`, true);
  }

  private place(entry: Entry): void {
    const { data, sprite } = entry;
    const size = data.rank_size ?? 1;
    const x = (rankX(data.side, data.rank) + rankX(data.side, data.rank + size - 1)) / 2;
    const slot = size === 1 ? 1 : 1.5;
    sprite.x = x;
    if (sprite instanceof Phaser.GameObjects.Sprite && entry.art) {
      const factor = isBoss(entry.art) ? Math.min(BODY * slot * 2, 145) / 200 : (BODY * slot) / 181;
      sprite.setData('scale', factor);
      (sprite.getData('anchor') as () => void)();
    }
    const width = 40 * slot;
    entry.back.setPosition(x, FEET_Y + 8).setSize(width, 4);
    entry.back.setOrigin(0.5);
    entry.bar.setPosition(x - width / 2, FEET_Y + 8);
    this.setHp(entry, data.hp);
  }

  private setHp(entry: Entry, hp: number): void {
    const width = entry.back.width;
    entry.bar.setSize(Math.max(0, (width * hp) / Math.max(1, entry.data.max_hp)), 3);
  }

  private mark(id: string): void {
    const entry = this.entries.get(id);
    this.marker.setVisible(entry !== undefined);
    if (entry) this.marker.setPosition(entry.sprite.x - 5, FEET_Y - BODY - 18);
  }

  play(event: WireEvent, fast: boolean): void {
    this.tweens.timeScale = fast ? 4 : 1;
    this.anims.globalTimeScale = fast ? 4 : 1;
    const unit = typeof event['unit_id'] === 'string' ? this.entries.get(event['unit_id']) : undefined;
    switch (event.type) {
      case 'turn_started':
        if (typeof event['actor_id'] === 'string') this.mark(event['actor_id']);
        return;
      case 'action_resolved': {
        const actor = typeof event['actor_id'] === 'string' ? this.entries.get(event['actor_id']) : undefined;
        if (!actor) return;
        const skill = typeof event['skill_id'] === 'string' ? event['skill_id'].replace(/^canto1:/, '') : '';
        if (actor.art && isTransformation(actor.art, skill)) return;
        this.clip(actor, [skill, skill.slice(skill.indexOf('_') + 1), 'attack', 'strike', 'guard']);
        const lunge = actor.data.side === 'party' ? 12 : -12;
        // combat_feedback.gd: no lunge with reduced combat motion.
        if (!getSetting('reduced_combat_motion'))
          this.tweens.add({ targets: actor.sprite, x: actor.sprite.x + lunge, duration: 120, yoyo: true });
        return;
      }
      case 'hp_changed': {
        if (!unit || typeof event['hp'] !== 'number') return;
        const delta = event['hp'] - unit.data.hp;
        unit.data = { ...unit.data, hp: event['hp'] };
        this.setHp(unit, event['hp']);
        if (delta < 0) this.clip(unit, ['hit']);
        if (delta !== 0) this.float(unit, delta);
        return;
      }
      case 'unit_died':
        if (!unit) return;
        unit.data = { ...unit.data, dead: true };
        this.clip(unit, ['death']);
        this.tweens.add({ targets: [unit.bar, unit.back], alpha: 0, duration: 300 });
        return;
      case 'last_breath':
        // No colour flash with flicker reduction (combat_feedback.gd set_flicker_enabled).
        if (unit?.sprite instanceof Phaser.GameObjects.Sprite && !getSetting('flicker_reduction'))
          unit.sprite.setTint(0xff8a80);
        return;
      case 'last_breath_ended':
        if (unit?.sprite instanceof Phaser.GameObjects.Sprite) unit.sprite.clearTint();
        return;
      case 'rank_changed':
        if (!unit || typeof event['to_rank'] !== 'number') return;
        unit.data = { ...unit.data, rank: event['to_rank'] };
        this.place(unit);
        return;
      default:
        return;
    }
  }

  private clip(entry: Entry, names: readonly string[]): void {
    if (!(entry.sprite instanceof Phaser.GameObjects.Sprite) || !entry.art) return;
    if (entry.sprite.getData('transforming')) return;
    const name = names.find((n) => n && this.anims.exists(`${entry.art ?? ''}:${n}`));
    if (name) {
      entry.sprite.play(`${entry.art}:${name}`);
      this.clipped(`${entry.art}:${name}`);
    }
  }

  private float(entry: Entry, delta: number): void {
    const text = this.add
      .text(entry.sprite.x, FEET_Y - BODY - 4, delta > 0 ? `+${String(delta)}` : String(delta), {
        fontFamily: 'system-ui',
        fontSize: '11px',
        color: delta > 0 ? '#8fe39a' : '#ffd0c8',
        stroke: '#060707',
        strokeThickness: 3,
      })
      .setOrigin(0.5)
      .setDepth(22);
    this.tweens.add({ targets: text, y: text.y - 18, alpha: 0, duration: 700, onComplete: () => text.destroy() });
  }

  private destroyEntry(entry: Entry): void {
    entry.sprite.destroy();
    entry.bar.destroy();
    entry.back.destroy();
  }
}

/** Mounts the stage into `parent` until the signal aborts. */
export async function mountArena(parent: HTMLElement, signal: AbortSignal): Promise<Arena> {
  const scene = new BattleScene(parent);
  const ready = new Promise<void>((resolve) => (scene.ready = resolve));
  const game = new Phaser.Game({
    type: Phaser.AUTO,
    parent,
    width: VIEW.w * 2,
    height: VIEW.h * 2,
    pixelArt: true,
    backgroundColor: '#15161c',
    scale: { mode: Phaser.Scale.FIT, autoCenter: Phaser.Scale.CENTER_BOTH },
    banner: false,
    scene,
  });
  signal.addEventListener('abort', () => game.destroy(true), { once: true });
  await ready;
  let clips = 0;
  scene.clipped = (key) => {
    parent.dataset['clips'] = String(++clips);
    parent.dataset['clip'] = key;
  };
  return {
    show: (view) => {
      scene.show(view);
      requestAnimationFrame(() => game.scale.refresh()); // the stage may have been hidden between fights
    },
    play: (event, fast) => scene.play(event, fast),
  };
}
