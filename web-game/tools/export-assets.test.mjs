import { mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join, resolve } from 'node:path';
import { afterAll, describe, expect, it } from 'vitest';
import { AssetError, exportAssets, readSpriteFrames } from './export-assets.mjs';

const game = resolve(import.meta.dirname, '../../game');
const barber = join(game, 'assets/art/characters/base/walk/barber.tres');
// Each export writes ~100 MB: every scratch folder is removed when the file's tests end.
const made = [];
const scratch = () => {
  const dir = mkdtempSync(join(tmpdir(), 'luna-assets-'));
  made.push(dir);
  return dir;
};
// Removing the exported copies can take longer than the default 10 s on a busy disk.
afterAll(() => made.forEach((dir) => rmSync(dir, { recursive: true, force: true })), 60_000);

function broken(edit) {
  const file = join(scratch(), 'broken.tres');
  writeFileSync(file, edit(readFileSync(barber, 'utf8')));
  return file;
}

describe('export-assets', () => {
  it('reads both Godot SpriteFrames layouts with frame times and the CanvasTexture normal map', () => {
    const walk = readSpriteFrames(barber, game);
    expect(walk.animations).toHaveLength(8);
    expect(walk.animations[0].frames.map((f) => f.ms)).toEqual([110, 90, 110, 90]);
    const hero = readSpriteFrames(join(game, 'assets/art/characters/heroes/awakened/awakened_map.tres'), game);
    expect(hero.texture.normal).toMatch(/-normal\.png$/);
  });

  it('stops with the source path when a frame region leaves its texture', () => {
    const file = broken((t) => t.replace('region = Rect2(0, 0, 64, 64)', 'region = Rect2(0, 0, 64, 9999)'));
    expect(() => readSpriteFrames(file, game)).toThrow(
      new AssetError(`${file}: walk_S: frame S_0 region 0,0 64x9999 is outside 256x512`),
    );
  });

  it('stops with the source path when an animation names a missing frame', () => {
    const file = broken((t) => t.replace('SubResource("S_1")', 'SubResource("S_404")'));
    expect(() => readSpriteFrames(file, game)).toThrow(`${file}: walk_S: frame S_404 is not an AtlasTexture`);
  });

  it('rejects missing sources, duplicate ids and unstable ids', () => {
    const run = (list) => () =>
      exportAssets({ rules: null, out: scratch(), list: { format: 'luna-web-assets-v1', ...list } });
    expect(run({ images: [{ id: 'title.none', source: 'res://assets/art/ui/title/none.png' }] })).toThrow(
      /none\.png: file not found/,
    );
    const plate = { id: 'title.plate', source: 'res://assets/art/ui/title/plate.png' };
    expect(run({ images: [plate, plate] })).toThrow(
      'res://assets/art/ui/title/plate.png: id "title.plate" is used twice',
    );
    expect(run({ images: [{ ...plate, id: 'Plate' }] })).toThrow('id "Plate" must be dotted lower-case words');
  });

  it('names outputs by id and content hash, and lists the installed packs', () => {
    const manifest = exportAssets({ rules: null, out: scratch() });
    expect(manifest.assets['title.plate'].url).toMatch(/^generated\/title\.plate\.[0-9a-f]{12}\.png$/);
    expect(manifest.packs).toBe('core=1,canto1=1');
  });

  it('adds the rules bundle and the content pack under hashed names, and stops when the bundle is missing', () => {
    const rules = join(scratch(), 'rules.js');
    writeFileSync(rules, 'export const start = () => "";');
    const out = scratch();
    const { local } = exportAssets({ rules, out, list: { format: 'luna-web-assets-v1' } });
    expect(local.rules).toMatch(/^generated\/local\.rules\.[0-9a-f]{12}\.js$/);
    const pack = JSON.parse(readFileSync(join(out, local.pack.replace('generated/', '')), 'utf8'));
    expect(Object.keys(pack)).toContain('contracts/wire/schema.json');
    expect(Object.keys(pack)).toContain('content/core/catalog.json');
    const missing = join(scratch(), 'none.js');
    expect(() => exportAssets({ rules: missing, out: scratch(), list: { format: 'luna-web-assets-v1' } })).toThrow(
      `${missing}: the rules bundle is missing; run npm run rules`,
    );
  });
});
