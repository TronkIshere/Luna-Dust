// The Canto I story map (#445), ported from canto_map.gd and canto_campaign.gd: the zone's ground painted with the
// terrain modules, the authored props, the guild hall plate, and the Awakened walking at 100 px/s on the 640x360 view.
// The page decides what a step means (areas, exits, triggers); this scene only draws and walks where the zone allows.
// shortcut: the cliff and quarter zones use the tiled ground, not Godot's polygon terrain reconstruction, and NPCs
// are name markers; the art pass of #445 replaces both.
import Phaser from 'phaser';
import { createAnimations, queueAssets, type Manifest } from './assets';
import { TILE, type Point, type Zone } from '../play/story';
import { claimWalking, pressed } from '../shared/input';

const VIEW = { w: 640, h: 360 };
const SPEED = 100;
const MATERIALS: Record<string, string> = {
  Z0: 'slate',
  Z1a: 'flagstone',
  Z1b: 'flagstone',
  Z1c: 'flagstone',
  Z2: 'earth',
  Z3: 'earth',
  Z4: 'cobbles',
  Z5: 'timber',
};
const DIRECTIONS = ['E', 'SE', 'S', 'SW', 'W', 'NW', 'N', 'NE'];

export interface MapHooks {
  /** False while the story, a menu or a run holds the player. */
  canMove(): boolean;
  /** Called after each step with the avatar's foot position. */
  moved(at: Point): void;
}

export interface CantoMapView {
  show(zone: Zone, at: Point, flags: ReadonlySet<string>, hidden: ReadonlySet<string>): void;
  /** The objective marker ("E" or "▼") over a point, or none. */
  mark(at: Point | null, text: string): void;
  /** Teleports the avatar (tests and scripted arrivals). */
  place(at: Point): void;
  /** Re-measures the canvas after its parent was hidden (FIT scaling saw a zero size). */
  refresh(): void;
  /** Other players on this zone (#505), drawn as named ghosts; an empty list clears them. */
  others(players: readonly { readonly name: string; readonly x: number; readonly y: number }[]): void;
  readonly avatar: Point;
}

class CantoScene extends Phaser.Scene {
  zone: Zone | null = null;
  private layer: Phaser.GameObjects.Container | null = null;
  private hero!: Phaser.GameObjects.Sprite;
  private marker!: Phaser.GameObjects.Text;
  private facing = 'S';
  private ghosts: Phaser.GameObjects.GameObject[] = [];
  ready!: () => void;

  constructor(
    private readonly manifest: Manifest,
    private readonly hooks: MapHooks,
  ) {
    super('canto-map');
  }

  preload(): void {
    const ids = Object.keys(this.manifest.assets).filter((id) => id.startsWith('canto.') || id === 'hero.awakened.map');
    queueAssets(this, this.manifest, ids);
  }

  create(): void {
    createAnimations(this, this.manifest, 'hero.awakened.map');
    this.hero = this.add.sprite(0, 0, 'hero.awakened.map').setDepth(10);
    this.hero.play('hero.awakened.map:walk_S');
    this.hero.anims.pause();
    this.marker = this.add
      .text(0, 0, '', {
        fontFamily: 'system-ui',
        fontSize: '12px',
        color: '#c6e6e2',
        stroke: '#060707',
        strokeThickness: 3,
      })
      .setOrigin(0.5, 1)
      .setDepth(11);
    this.cameras.main.setZoom(2);
    this.cameras.main.startFollow(this.hero, true);
    this.ready();
  }

  show(zone: Zone, at: Point, flags: ReadonlySet<string>, hidden: ReadonlySet<string>): void {
    this.zone = zone;
    this.layer?.destroy();
    this.others([]); // the players seen belong to the zone being left
    const layer = this.add.container(0, 0).setDepth(0);
    this.layer = layer;
    const data = zone.data;
    if (data.plate) {
      layer.add(this.add.image(0, 0, 'canto.plate.guild_hall').setOrigin(0));
    } else {
      const material = MATERIALS[data.zone] ?? 'slate';
      const wall = material === 'flagstone' || material === 'cobbles' ? 'stone_wall' : 'slate_dark';
      const trail = this.textures.exists(`canto.terrain.${material}_trail`) ? `${material}_trail` : material;
      data.rows.forEach((row, y) => {
        Array.from({ length: row.length }, (_, x) => row.charAt(x)).forEach((char, x) => {
          const sheet = char === '~' ? 'water' : char === '#' || char === 'o' ? wall : char === ';' ? trail : material;
          const key = `canto.terrain.${sheet}`;
          const entry = this.manifest.assets[key];
          if (!entry || entry.kind !== 'strip') return;
          const columns = entry.columns ?? 1;
          const rows = entry.frames / columns;
          const frame = (y % rows) * columns + (x % columns);
          layer.add(this.add.image(x * TILE, y * TILE, key, frame).setOrigin(0));
        });
      });
    }
    for (const prop of data.props ?? []) {
      if (prop.pickup && hidden.has(prop.pickup)) continue;
      let state = 'intact';
      for (const [flag, value] of Object.entries(prop.on_flag ?? {})) if (flags.has(flag)) state = value;
      const keys = [
        prop.prop === 'fireplace' && state !== 'intact' ? 'fireplace_lit' : '',
        prop.art_v3 ?? '',
        state === 'intact' ? prop.prop : `${prop.prop}_${state}`,
      ].filter(Boolean);
      const key = keys.map((k) => `canto.prop.${k}`).find((k) => this.textures.exists(k));
      const point = zone.center(prop.cell);
      if (key) layer.add(this.add.image(point.x, point.y + TILE / 2, key).setOrigin(0.5, 1));
    }
    const npcs = data.npcs ?? [];
    for (const npc of npcs) {
      const point = npc.anchor ? zone.anchor(npc.anchor) : npc.at ? { x: npc.at[0], y: npc.at[1] } : null;
      if (!point) continue;
      layer.add(this.add.circle(point.x, point.y, 5, 0xd9a441, 0.8));
    }
    this.cameras.main.setBounds(0, 0, Math.max(zone.width, VIEW.w), Math.max(zone.height, VIEW.h));
    this.place(at);
  }

  place(at: Point): void {
    this.hero.setPosition(at.x, at.y - 26);
    this.hero.setData('foot', at);
  }

  others(players: readonly { readonly name: string; readonly x: number; readonly y: number }[]): void {
    for (const ghost of this.ghosts) ghost.destroy();
    this.ghosts = players.flatMap((p) => [
      this.add
        .sprite(p.x, p.y - 26, 'hero.awakened.map')
        .setAlpha(0.55)
        .setDepth(9),
      this.add
        .text(p.x, p.y - 58, p.name, {
          fontFamily: 'system-ui',
          fontSize: '10px',
          color: '#e8dcc0',
          stroke: '#060707',
          strokeThickness: 3,
        })
        .setOrigin(0.5, 1)
        .setDepth(11),
    ]);
  }

  get foot(): Point {
    return this.hero.getData('foot') as Point;
  }

  mark(at: Point | null, text: string): void {
    this.marker.setVisible(at !== null);
    if (at) this.marker.setPosition(at.x, at.y - 18).setText(text);
  }

  override update(_time: number, delta: number): void {
    const zone = this.zone;
    if (!zone) return;
    // The bound walk actions (Settings > Controls), as canto_map.gd reads Input.get_vector.
    const dx = (pressed('walk_right') ? 1 : 0) - (pressed('walk_left') ? 1 : 0);
    const dy = (pressed('walk_down') ? 1 : 0) - (pressed('walk_up') ? 1 : 0);
    if ((dx === 0 && dy === 0) || !this.hooks.canMove()) {
      this.hero.anims.pause();
      return;
    }
    const length = Math.hypot(dx, dy);
    const step = (SPEED * delta) / 1000 / length;
    let at = this.foot;
    for (const next of [
      { x: at.x + dx * step, y: at.y },
      { x: at.x, y: at.y + dy * step },
    ]) {
      // canto_campaign.gd _try_step: the foot must be on ground, and on a door cell or standing room.
      if (zone.canWalk(next) && (zone.exitAt(next) !== '' || zone.canStand(next))) at = next;
    }
    const direction = DIRECTIONS[(Math.round(Math.atan2(dy, dx) / (Math.PI / 4)) + 8) % 8] ?? 'S';
    if (direction !== this.facing || !this.hero.anims.isPlaying) {
      this.facing = direction;
      this.hero.play(`hero.awakened.map:walk_${direction}`, true);
    }
    this.place(at);
    this.hooks.moved(at);
  }
}

/** Mounts the map into `parent` until the signal aborts; resolves once the scene can draw. */
export function mountCantoMap(
  parent: HTMLElement,
  manifest: Manifest,
  hooks: MapHooks,
  signal: AbortSignal,
): Promise<CantoMapView> {
  const scene = new CantoScene(manifest, hooks);
  const ready = new Promise<void>((resolve) => (scene.ready = resolve));
  const game = new Phaser.Game({
    type: Phaser.AUTO,
    parent,
    width: VIEW.w * 2,
    height: VIEW.h * 2,
    pixelArt: true,
    backgroundColor: '#1b1b1a',
    scale: { mode: Phaser.Scale.FIT, autoCenter: Phaser.Scale.CENTER_BOTH },
    banner: false,
    scene,
  });
  signal.addEventListener('abort', () => game.destroy(true), { once: true });
  claimWalking(signal);
  return ready.then(() => ({
    show: (zone, at, flags, hidden) => scene.show(zone, at, flags, hidden),
    mark: (at, text) => scene.mark(at, text),
    place: (at) => scene.place(at),
    others: (players) => scene.others(players),
    refresh: () => {
      game.scale.refresh();
      requestAnimationFrame(() => game.scale.refresh()); // the parent's size is only laid out on the next frame
    },
    get avatar() {
      return scene.foot;
    },
  }));
}
