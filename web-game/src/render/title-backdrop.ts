// Port of game/src/presentation/title_backdrop.gd: plate, drifting shards, the 4-frame sea, the Awakened, falling
// dust and the logo, on the 1280x720 detail layer (CONVENTIONS.md §4). No menu logic here.
import Phaser from 'phaser';
import { createAnimations, firstFrame, queueAssets, type Manifest } from './assets';

const SIZE = { w: 1280, h: 720 };
const HORIZON = 440;
const SHARD_DRIFT = -3; // art px per second; the shard layer wraps every 1280 px
const LOGO = { x: 40, y: 24 };
const IDS = [
  'title.plate',
  'title.shards',
  'title.sea',
  'title.glow',
  'title.emblem',
  'title.wordmark',
  'title.logo_dust',
  'title.particles',
  'hero.awakened.map',
];

class TitleBackdrop extends Phaser.Scene {
  private shards: Phaser.GameObjects.Image[] = [];

  constructor(
    private readonly manifest: Manifest,
    private readonly reduceMotion: boolean,
  ) {
    super('title-backdrop');
  }

  preload(): void {
    queueAssets(this, this.manifest, IDS);
  }

  create(): void {
    this.add.image(0, 0, 'title.plate').setOrigin(0);
    this.shards = [0, SIZE.w].map((x) => this.add.image(180 + x, 28, 'title.shards').setOrigin(0));
    createAnimations(this, this.manifest, 'title.sea');
    const sea = this.add.sprite(0, HORIZON, 'title.sea').setOrigin(0);
    if (!this.reduceMotion) sea.play('title.sea');
    // Sprite2D with centered = false: the frame's top-left sits on the node position, so the pivot is not used.
    this.add
      .image(1120, 478, 'hero.awakened.map', firstFrame(this.manifest, 'hero.awakened.map', 'walk_NW'))
      .setOrigin(0);
    if (!this.reduceMotion) this.dust();
    const at = (id: string, x: number, y: number) => this.add.image(LOGO.x + x, LOGO.y + y, id).setOrigin(0);
    at('title.glow', 40, 2);
    at('title.emblem', 57, 0);
    at('title.wordmark', -4, 137);
    at('title.logo_dust', 22, 4);
  }

  override update(_time: number, delta: number): void {
    if (this.reduceMotion) return;
    for (const shard of this.shards) {
      shard.x += (SHARD_DRIFT * delta) / 1000;
      if (shard.x + shard.width < 0) shard.x += SIZE.w * 2;
    }
  }

  /** CPUParticles2D: 90 particles, 40 s life, 6–16 px/s down within 12°, gravity 2, one random frame each. */
  private dust(): void {
    const emitter = this.add.particles(SIZE.w / 2, -8, 'title.particles', {
      frame: [0, 1, 2, 3],
      lifespan: 40000,
      speed: { min: 6, max: 16 },
      angle: { min: 78, max: 102 },
      gravityY: 2,
      frequency: 40000 / 90,
      emitZone: { type: 'random', source: new Phaser.Geom.Rectangle(-SIZE.w / 2, -4, SIZE.w, 8), quantity: 1 },
    });
    emitter.fastForward(40000); // preprocess = 40 s
  }
}

/** Mounts the backdrop into the element until the signal aborts. */
export function mountTitleBackdrop(
  parent: HTMLElement,
  manifest: Manifest,
  reduceMotion: boolean,
  signal: AbortSignal,
): void {
  const game = new Phaser.Game({
    type: Phaser.AUTO,
    parent,
    width: SIZE.w,
    height: SIZE.h,
    pixelArt: true,
    backgroundColor: '#0e0c14',
    scale: { mode: Phaser.Scale.FIT, autoCenter: Phaser.Scale.CENTER_BOTH },
    banner: false,
    scene: new TitleBackdrop(manifest, reduceMotion),
  });
  signal.addEventListener('abort', () => game.destroy(true), { once: true });
}
