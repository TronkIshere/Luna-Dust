// Exports the Godot sources listed in assets.json into public/generated/: PNGs, Phaser atlases with pivots and
// frame durations, and manifest.json keyed by stable id. Any broken mapping stops the export with the source path.
// Rules: CONVENTIONS.md §4 (anchors and pixel scaling).
import { createHash } from 'node:crypto';
import { existsSync, mkdirSync, readdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { packFiles } from './pack.mjs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const ID = /^[a-z0-9_]+(\.[a-z0-9_]+)+$/;

export class AssetError extends Error {}
const fail = (source, why) => {
  throw new AssetError(`${source}: ${why}`);
};

function png(path) {
  let bytes;
  try {
    bytes = readFileSync(path);
  } catch {
    fail(path, 'file not found');
  }
  if (bytes.toString('ascii', 1, 4) !== 'PNG') fail(path, 'not a PNG');
  return { bytes, w: bytes.readUInt32BE(16), h: bytes.readUInt32BE(20) };
}

const sourcePath = (gameDir, res) => {
  if (!res.startsWith('res://')) fail(res, 'source must be a res:// path');
  return join(gameDir, res.slice('res://'.length));
};

/** Reads a Godot 4 SpriteFrames .tres whose frames are AtlasTextures over one texture or one CanvasTexture. */
export function readSpriteFrames(file, gameDir) {
  let text;
  try {
    text = readFileSync(file, 'utf8').replaceAll('\r\n', '\n');
  } catch {
    fail(file, 'file not found');
  }
  const ext = Object.fromEntries(
    [...text.matchAll(/\[ext_resource type="Texture2D" path="([^"]+)" id="([^"]+)"\]/g)].map(([, p, id]) => [id, p]),
  );
  const canvas = {};
  for (const [, id, body] of text.matchAll(
    /\[sub_resource type="CanvasTexture" id="([^"]+)"\]\n([\s\S]*?)(?=\n\n|\n\[|$)/g,
  )) {
    const diffuse = /diffuse_texture = ExtResource\("([^"]+)"\)/.exec(body)?.[1];
    const normal = /normal_texture = ExtResource\("([^"]+)"\)/.exec(body)?.[1];
    if (!diffuse || !ext[diffuse]) fail(file, `CanvasTexture ${id} has no diffuse texture`);
    canvas[id] = { diffuse: ext[diffuse], normal: normal ? ext[normal] : undefined };
  }
  const regions = {};
  for (const [, id, body] of text.matchAll(
    /\[sub_resource type="AtlasTexture" id="([^"]+)"\]\n([\s\S]*?)(?=\n\n|\n\[|$)/g,
  )) {
    const ref = /atlas = (ExtResource|SubResource)\("([^"]+)"\)/.exec(body);
    const rect = /region = Rect2\(([-\d.]+), ([-\d.]+), ([-\d.]+), ([-\d.]+)\)/.exec(body);
    if (!ref) fail(file, `AtlasTexture ${id} has no atlas`);
    const texture = ref[1] === 'ExtResource' ? { diffuse: ext[ref[2]] } : canvas[ref[2]];
    if (!texture?.diffuse) fail(file, `AtlasTexture ${id} points at unknown texture ${ref[2]}`);
    if (!rect) fail(file, `AtlasTexture ${id} has no region`);
    regions[id] = { texture, x: +rect[1], y: +rect[2], w: +rect[3], h: +rect[4] };
  }
  // The animations value is a Godot Variant array; with SubResource refs and StringNames as strings it is JSON.
  // Metadata lines may come first (the base class sheets carry metadata/canto_skill_keys).
  const rest =
    /\[resource\]\n(?:[\w/]+ = [^\n]*\n)*?animations = ([\s\S]*)$/.exec(text)?.[1] ?? fail(file, 'no animations block');
  const value = rest.split(/\n[a-z_]+ = /)[0].trim();
  let list;
  try {
    list = JSON.parse(value.replace(/SubResource\("([^"]+)"\)/g, '"$1"').replace(/&"/g, '"'));
  } catch (error) {
    fail(file, `animations block is not readable: ${error.message}`);
  }
  const textures = [...new Set(Object.values(regions).map((r) => r.texture.diffuse))];
  if (textures.length !== 1) fail(file, `expected one atlas texture, found ${textures.length}`);
  const { texture } = Object.values(regions)[0];
  const size = png(sourcePath(gameDir, texture.diffuse));
  const animations = list.map((anim) => {
    const name = typeof anim.name === 'string' ? anim.name : fail(file, 'animation without a name');
    const speed = Number(anim.speed);
    if (!(speed > 0)) fail(file, `${name}: speed must be positive`);
    const frames = (anim.frames ?? []).map(({ duration: d, texture: id }) => {
      const r = regions[id] ?? fail(file, `${name}: frame ${id} is not an AtlasTexture`);
      if (r.x < 0 || r.y < 0 || r.x + r.w > size.w || r.y + r.h > size.h) {
        fail(file, `${name}: frame ${id} region ${r.x},${r.y} ${r.w}x${r.h} is outside ${size.w}x${size.h}`);
      }
      if (!(Number(d) > 0)) fail(file, `${name}: frame ${id} has a non-positive duration`);
      return { id, region: r, ms: Math.round((Number(d) / speed) * 1000) };
    });
    if (frames.length === 0) fail(file, `${name}: no frames`);
    return { name, loop: anim.loop === true, frames };
  });
  return { texture, size, animations };
}

function hashed(bytes) {
  return createHash('sha256').update(bytes).digest('hex').slice(0, 12);
}

export function exportAssets({
  repo = resolve(here, '../..'),
  out = resolve(here, '../public/generated'),
  list,
  rules = resolve(here, '../rules/target/js/rules.js'),
} = {}) {
  const gameDir = join(repo, 'game');
  const manifestFile = join(here, 'assets.json');
  const spec = list ?? JSON.parse(readFileSync(manifestFile, 'utf8'));
  if (spec.format !== 'luna-web-assets-v1') fail(manifestFile, `unknown format ${spec.format}`);
  rmSync(out, { recursive: true, force: true });
  mkdirSync(out, { recursive: true });
  if (!list) {
    const art = join(gameDir, 'assets/art');
    const hud = join(out, 'hud');
    const ui = JSON.parse(readFileSync(join(art, 'ui/ui_art.json'), 'utf8'));
    for (const group of ['items', 'skills', 'status', 'status_cb']) {
      mkdirSync(join(hud, group), { recursive: true });
      for (const [id, path] of Object.entries(ui[group]))
        writeFileSync(join(hud, group, id + '.png'), readFileSync(join(art, path)));
    }
    mkdirSync(join(hud, 'portraits'), { recursive: true });
    for (const file of readdirSync(join(art, 'portraits')).filter((f) => f.endsWith('.png')))
      writeFileSync(join(hud, 'portraits', file), readFileSync(join(art, 'portraits', file)));
    writeFileSync(join(hud, 'heart.png'), readFileSync(join(gameDir, 'assets/ui/combat-heart.png')));
    writeFileSync(join(hud, 'paper.png'), readFileSync(join(art, 'ui/controls/expedition_parchment.png')));
    const dir = join(out, 'dungeon');
    mkdirSync(dir, { recursive: true });
    for (const name of [
      'ossuary',
      'briar',
      'moonwatch',
      'sanctum',
      'oculus',
      'tide',
      'brood',
      'grotto',
      'ironreef',
      'edges',
      'eastwell',
      'stairwell',
      'remnants',
      'moon_pick',
      'moon_vein',
      'relics',
    ]) {
      writeFileSync(join(dir, name + '.png'), png(join(art, 'environment/descent_gate', name + '.png')).bytes);
    }
    for (const from of [
      'environment/props/hanging_lamp',
      'environment/canto_modules/terrain/water',
      ...readdirSync(join(art, 'items/minerals'))
        .filter((f) => f.endsWith('.png'))
        .map((f) => 'items/minerals/' + f.slice(0, -4)),
    ]) {
      writeFileSync(join(dir, from.split('/').at(-1) + '.png'), png(join(art, from + '.png')).bytes);
    }
  }
  const manifest = { format: 'luna-web-manifest-v1', assets: {} };
  const write = (id, name, bytes) => {
    const url = `${id}.${hashed(bytes)}.${name}`;
    writeFileSync(join(out, url), bytes);
    return `generated/${url}`;
  };
  const claim = (id, source) => {
    if (!ID.test(id)) fail(source, `id "${id}" must be dotted lower-case words`);
    if (manifest.assets[id]) fail(source, `id "${id}" is used twice`);
  };
  for (const { id, source } of spec.images ?? []) {
    claim(id, source);
    const image = png(sourcePath(gameDir, source));
    manifest.assets[id] = { kind: 'image', url: write(id, 'png', image.bytes), w: image.w, h: image.h, source };
  }
  for (const { id, source, frameWidth, fps } of spec.strips ?? []) {
    claim(id, source);
    const image = png(sourcePath(gameDir, source));
    if (!(frameWidth > 0) || image.w % frameWidth !== 0)
      fail(source, `width ${image.w} is not a multiple of ${frameWidth}`);
    if (fps !== undefined && !(fps > 0)) fail(source, 'fps must be positive');
    manifest.assets[id] = {
      kind: 'strip',
      url: write(id, 'png', image.bytes),
      frameWidth,
      frameHeight: image.h,
      frames: image.w / frameWidth,
      ...(fps ? { fps } : {}),
      source,
    };
  }
  // Every PNG of a folder under "<prefix>.<file name>": the Canto prop and terrain modules (#445). With `frame`, the
  // image is a grid of frame x frame cells (a tiled material), loaded as a Phaser spritesheet.
  for (const { prefix, source, frame } of spec.folders ?? []) {
    const dir = sourcePath(gameDir, source);
    if (!existsSync(dir)) fail(source, 'folder not found');
    for (const file of readdirSync(dir)
      .filter((name) => name.endsWith('.png'))
      .sort()) {
      const id = `${prefix}.${file.slice(0, -4)}`;
      claim(id, `${source}/${file}`);
      const image = png(join(dir, file));
      const url = write(id, 'png', image.bytes);
      if (frame === undefined) {
        manifest.assets[id] = { kind: 'image', url, w: image.w, h: image.h, source: `${source}/${file}` };
        continue;
      }
      if (image.w % frame !== 0 || image.h % frame !== 0)
        fail(`${source}/${file}`, `size is not a multiple of ${frame}`);
      manifest.assets[id] = {
        kind: 'strip',
        url,
        frameWidth: frame,
        frameHeight: frame,
        frames: (image.w / frame) * (image.h / frame),
        columns: image.w / frame,
        source: `${source}/${file}`,
      };
    }
  }
  for (const { id, source, offset } of spec.spriteFrames ?? []) {
    claim(id, source);
    if (!Array.isArray(offset) || offset.length !== 2)
      fail(source, 'offset must be [x, y] from the Godot placement code');
    const sheet = readSpriteFrames(sourcePath(gameDir, source), gameDir);
    const frames = {};
    for (const anim of sheet.animations) {
      for (const { id: frame, region: r } of anim.frames) {
        // Godot draws a centered frame at (-w/2, -h/2) + offset; Phaser's origin is the same point as a fraction.
        frames[frame] = {
          frame: { x: r.x, y: r.y, w: r.w, h: r.h },
          rotated: false,
          trimmed: false,
          spriteSourceSize: { x: 0, y: 0, w: r.w, h: r.h },
          sourceSize: { w: r.w, h: r.h },
          pivot: { x: 0.5 - offset[0] / r.w, y: 0.5 - offset[1] / r.h },
        };
      }
    }
    const diffuse = png(sourcePath(gameDir, sheet.texture.diffuse));
    const normal = sheet.texture.normal ? png(sourcePath(gameDir, sheet.texture.normal)) : undefined;
    const atlas = { frames, meta: { image: '', size: { w: sheet.size.w, h: sheet.size.h }, scale: '1' } };
    manifest.assets[id] = {
      kind: 'spriteFrames',
      url: write(id, 'png', diffuse.bytes),
      atlas: write(id, 'json', Buffer.from(JSON.stringify(atlas))),
      ...(normal ? { normal: write(`${id}.normal`, 'png', normal.bytes) } : {}),
      animations: sheet.animations.map((a) => ({
        key: a.name,
        repeat: a.loop ? -1 : 0,
        frames: a.frames.map((f) => ({ frame: f.id, ms: f.ms })),
      })),
      source,
    };
  }
  // Enemy combat sheets from the enemy art registry (PlaceholderArt._enemy_combat): one row of `cell` frames, 6 fps,
  // the idle clips loop. The registry is the only description of these sheets, so it is read as is.
  for (const { prefix, registry, feet } of spec.enemyArt ?? []) {
    const table = JSON.parse(readFileSync(sourcePath(gameDir, registry), 'utf8'));
    for (const [name, row] of Object.entries(table.enemies ?? {})) {
      const combat = row.combat;
      if (!combat) continue;
      const id = `${prefix}.${name.replace(/^canto1:/, '')}`;
      const source = `res://assets/art/${combat.atlas}`;
      claim(id, source);
      const [w, h] = combat.cell;
      const image = png(sourcePath(gameDir, source));
      if (!(w > 0 && h > 0) || image.w % w !== 0 || image.h < h) fail(source, `cell ${w}x${h} does not tile the sheet`);
      const frames = {};
      for (let i = 0; i < image.w / w; i++)
        frames[`c${i}`] = {
          frame: { x: i * w, y: 0, w, h },
          rotated: false,
          trimmed: false,
          spriteSourceSize: { x: 0, y: 0, w, h },
          sourceSize: { w, h },
          pivot: { x: 0.5, y: feet },
        };
      const animations = Object.entries(combat.animations).map(([key, cells]) => {
        for (const i of cells) if (!frames[`c${i}`]) fail(source, `${key}: cell ${i} is outside the sheet`);
        return {
          key,
          repeat: key.startsWith('idle') ? -1 : 0,
          frames: cells.map((i) => ({ frame: `c${i}`, ms: 167 })),
        };
      });
      const atlas = { frames, meta: { image: '', size: { w: image.w, h: image.h }, scale: '1' } };
      manifest.assets[id] = {
        kind: 'spriteFrames',
        url: write(id, 'png', image.bytes),
        atlas: write(id, 'json', Buffer.from(JSON.stringify(atlas))),
        animations,
        source,
      };
    }
  }
  // Audio (#445): the files AudioMix plays, copied as they are under generated/audio/ and listed by their Godot path.
  // Music and ambience stream from the network with range requests.
  // shortcut: WAV and FLAC are shipped untranscoded (no encoder in the toolchain); transcode to Opus when the build
  // gets one, which cuts the largest beds (10–12 MB) to about a tenth.
  if (spec.audio) {
    const { source, files = [], skillsFrom } = spec.audio;
    const dir = sourcePath(gameDir, source);
    const listed = [...files];
    // AudioMix._skill_files: each skill's cue, by skill id.
    manifest.audioSkills = {};
    if (skillsFrom) {
      const qa = JSON.parse(readFileSync(join(dir, skillsFrom), 'utf8'));
      for (const { path, subject } of qa.assets ?? [])
        if (typeof path === 'string' && path.startsWith('skills/') && typeof subject === 'string') {
          listed.push(path);
          manifest.audioSkills[subject] = path;
        }
    }
    mkdirSync(join(out, 'audio'), { recursive: true });
    manifest.audio = {};
    for (const path of [...new Set(listed)].sort()) {
      const file = join(dir, path);
      if (!existsSync(file)) fail(`${source}/${path}`, 'audio file not found');
      const bytes = readFileSync(file);
      const dot = path.lastIndexOf('.');
      const url = `audio/${path.slice(0, dot).replaceAll('/', '.')}.${hashed(bytes)}${path.slice(dot)}`;
      writeFileSync(join(out, url), bytes);
      manifest.audio[path] = `generated/${url}`;
    }
  }
  // X-Content-Packs, built the same way as RemoteSession.installed_pack_header from the pack manifests.
  manifest.packs = [
    'content/manifest.json',
    ...readdirSync(join(repo, 'content/cantos')).map((d) => `content/cantos/${d}/manifest.json`),
  ]
    .map((path) => {
      const pack = JSON.parse(readFileSync(join(repo, path), 'utf8'));
      if (typeof pack.pack !== 'string' || !Number.isInteger(pack.version))
        fail(path, 'pack manifest needs pack and version');
      return `${pack.pack}=${pack.version}`;
    })
    .join(',');
  // The local runtime (#444): the TeaVM rules bundle and the package it loads into /pkg, both content-hashed so a
  // cached copy can never pair with a different build.
  if (rules !== null) {
    if (!existsSync(rules)) fail(rules, 'the rules bundle is missing; run npm run rules');
    const pack = Object.fromEntries(packFiles(repo).map((path) => [path, readFileSync(join(repo, path), 'utf8')]));
    manifest.local = {
      rules: write('local.rules', 'js', readFileSync(rules)),
      pack: write('local.pack', 'json', Buffer.from(JSON.stringify(pack))),
    };
  }
  writeFileSync(join(out, 'manifest.json'), JSON.stringify(manifest, null, 1) + '\n');
  return manifest;
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  try {
    const manifest = exportAssets();
    console.log(`exported ${Object.keys(manifest.assets).length} assets to public/generated`);
  } catch (error) {
    console.error(error instanceof AssetError ? `asset export failed: ${error.message}` : error);
    process.exit(1);
  }
}
