// Reads public/generated/manifest.json (tools/export-assets.mjs) and loads assets into Phaser by stable id.
import type Phaser from 'phaser';

interface Frame {
  readonly frame: string;
  readonly ms: number;
}
export type Asset =
  | { kind: 'image'; url: string; w: number; h: number }
  | {
      kind: 'strip';
      url: string;
      frameWidth: number;
      frameHeight: number;
      frames: number;
      fps?: number;
      columns?: number;
    }
  | {
      kind: 'spriteFrames';
      url: string;
      atlas: string;
      normal?: string;
      animations: { key: string; repeat: number; frames: Frame[] }[];
    };

export interface Manifest {
  readonly packs: string;
  readonly assets: Readonly<Record<string, Asset>>;
  /** Godot audio path (under assets/audio/canto1) to its URL. */
  readonly audio?: Readonly<Record<string, string>>;
  /** Skill id to the audio path of its cue (remaining-sfx-qa.json). */
  readonly audioSkills?: Readonly<Record<string, string>>;
}

export async function loadManifest(signal?: AbortSignal): Promise<Manifest> {
  const response = await fetch('/generated/manifest.json', signal ? { signal } : {});
  const body = (await response.json()) as Partial<Manifest> & { format?: string };
  if (body.format !== 'luna-web-manifest-v1' || typeof body.packs !== 'string' || typeof body.assets !== 'object') {
    throw new Error('generated/manifest.json is not a luna-web-manifest-v1 file');
  }
  return body as Manifest;
}

function asset(manifest: Manifest, id: string): Asset {
  const found = manifest.assets[id];
  if (!found) throw new Error(`No exported asset "${id}" (tools/assets.json)`);
  return found;
}

export function queueAssets(scene: Phaser.Scene, manifest: Manifest, ids: readonly string[]): void {
  for (const id of ids) {
    const entry = asset(manifest, id);
    if (entry.kind === 'image') scene.load.image(id, '/' + entry.url);
    else if (entry.kind === 'strip')
      scene.load.spritesheet(id, '/' + entry.url, { frameWidth: entry.frameWidth, frameHeight: entry.frameHeight });
    else scene.load.atlas(id, '/' + entry.url, '/' + entry.atlas);
  }
}

/** Creates the Godot clips of a sprite-frames asset as Phaser animations named "<id>:<clip>". */
export function createAnimations(scene: Phaser.Scene, manifest: Manifest, id: string): void {
  const entry = asset(manifest, id);
  if (entry.kind === 'strip' && entry.fps !== undefined && !scene.anims.exists(id)) {
    scene.anims.create({ key: id, frames: scene.anims.generateFrameNumbers(id), frameRate: entry.fps, repeat: -1 });
  }
  if (entry.kind !== 'spriteFrames') return;
  for (const clip of entry.animations) {
    const key = `${id}:${clip.key}`;
    if (scene.anims.exists(key)) continue;
    scene.anims.create({
      key,
      repeat: clip.repeat,
      frames: clip.frames.map(({ frame, ms }) => ({ key: id, frame, duration: ms })),
    });
  }
}

export function firstFrame(manifest: Manifest, id: string, clip: string): string {
  const entry = asset(manifest, id);
  const frame =
    entry.kind === 'spriteFrames' ? entry.animations.find((a) => a.key === clip)?.frames[0]?.frame : undefined;
  if (!frame) throw new Error(`${id} has no clip ${clip}`);
  return frame;
}
