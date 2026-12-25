import type Phaser from 'phaser';
import catalogue from './roster.json';
import { fighterArt, foeArt, type Fighter } from './fighter-art';

interface Role {
  dir: string;
  boss: boolean;
  sheets: Record<string, [number, number]>;
  clips: Record<string, [string, (number | string)[], number | number[]]>;
  cuts?: Record<string, [string, number, number, number, number, number]>;
}
const roster = catalogue as unknown as Record<string, Role>;
const sheet = (art: string, name: string) => (name === 'states' ? art : art + '/' + name);

export function combatArt(f: Pick<Fighter, 'id' | 'type_id' | 'side'>) {
  const party = f.side === 'party';
  const key = party ? fighterArt(f.id.replace(/^\d+:/, '')) : foeArt(f);
  if (roster[key]) return key;
  // The legacy tutorial uses generic encounter names instead of Canto content ids.
  if (party) return 'fighter.awakened';
  if (key.includes('drummer')) return 'foe.repeater';
  if (key.includes('crawler')) return 'foe.shellback';
  if (key.includes('hound')) return 'foe.ossuary_hound';
  return 'foe.lamp_keeper';
}
export const isBoss = (key: string) => roster[key]?.boss === true;

const transformations: Record<string, readonly [string, string]> = {
  'foe.root_mother': ['root_mother_uproot', 'root_mother_arch'],
  'foe.moonwatch_beast': ['moonwatch_beast_break_chain', 'moonwatch_beast_moon_form'],
  'foe.tide_eye_matriarch': ['tide_eye_matriarch_wake_eyes', 'tide_eye_matriarch_flood_form'],
  'foe.tidewarden': ['tidewarden_shudder', 'tidewarden_heart_form'],
};
export const isTransformation = (art: string, clip: string) => transformations[art]?.includes(clip) ?? false;
// Derive the film from the observed phase change. No replay on reconnect or repeated snapshots.
export function phaseClips(art: string, prior?: number, next?: number) {
  return prior && next && next > prior ? (transformations[art]?.slice(prior - 1, next - 1) ?? []) : [];
}

export function loadRole(scene: Phaser.Scene, art: string) {
  const role = roster[art];
  if (!role) throw new Error('Missing role ' + art);
  for (const [name, [w, h]] of Object.entries(role.sheets)) {
    const key = sheet(art, name);
    if (scene.textures.exists(key)) continue;
    const file = '/world/combat/' + role.dir + '/' + name + '.png';
    if (w) scene.load.spritesheet(key, file, { frameWidth: w, frameHeight: h });
    else scene.load.image(key, file);
  }
}

// Keep the artist's texture rectangles intact. Moonwatch uses irregular poses,
// other body layers are trimmed to their own cell sizes with feet on the baseline.
export function bindRole(scene: Phaser.Scene, art: string, sprite: Phaser.GameObjects.Sprite) {
  const role = roster[art];
  if (!role) throw new Error('Missing role ' + art);
  if (!scene.anims.exists(art + ':idle')) {
    for (const [name, [page, x, y, w, h]] of Object.entries(role.cuts ?? {})) {
      scene.textures.get(sheet(art, page)).add(name, 0, x, y, w, h);
    }
    for (const [clip, [page, ids, timing]] of Object.entries(role.clips)) {
      const frames = ids.map((frame, i) => {
        const source = page || role.cuts?.[frame]?.[0];
        if (!source) throw new Error('Missing pose ' + art);
        return { key: sheet(art, source), frame, duration: Array.isArray(timing) ? (timing[i] ?? 0) : 0 };
      });
      scene.anims.create({
        key: art + ':' + clip,
        frames,
        skipMissedFrames: !isTransformation(art, clip),
        frameRate: 1000 / (Array.isArray(timing) ? 1 : timing),
        repeat: clip.startsWith('idle') ? -1 : 0,
      });
    }
  }
  const anchor = () => {
    const width = sprite.frame.realWidth;
    const crop = role.cuts?.[sprite.frame.name];
    const scale = Number(sprite.getData('scale') ?? 1);
    sprite.setOrigin(0.5, width === 256 ? 0.953125 : 1);
    sprite.setScale(crop ? (scale * crop[5]) / width : scale);
  };
  sprite.on('animationstart', anchor).on('animationupdate', anchor);
  return anchor;
}
