// Copies what the spike serves into public/generated: the TeaVM rules bundle, the content packs and wire schema,
// and one Godot walk animation converted by export-sprite.mjs.
import { cpSync, mkdirSync, readdirSync, rmSync, statSync, writeFileSync } from 'node:fs';
import { join, relative, resolve, sep } from 'node:path';
import { exportSpriteFrames } from './export-sprite.mjs';

const [repoArg, rulesArg, resArg = 'res://assets/art/characters/base/walk/barber.tres'] = process.argv.slice(2);
const repo = resolve(repoArg);
const out = resolve('public/generated');
rmSync(out, { recursive: true, force: true });
mkdirSync(join(out, 'sprites'), { recursive: true });
cpSync(resolve(rulesArg), join(out, 'rules.js'));
const walk = (d) => readdirSync(d).flatMap((n) => statSync(join(d, n)).isDirectory() ? walk(join(d, n)) : [join(d, n)]);
const pack = [...walk(join(repo, 'content')), join(repo, 'contracts/wire/schema.json')].map((file) => {
  const path = relative(repo, file).split(sep).join('/');
  cpSync(file, join(out, 'pack', path));
  return path;
});
writeFileSync(join(out, 'pack-files.json'), JSON.stringify(pack));
const sprite = exportSpriteFrames(join(repo, 'game'), resArg, { x: 0, y: -26 });
cpSync(sprite.png, join(out, 'sprites', 'barber.png'));
writeFileSync(join(out, 'sprites', 'barber.json'), JSON.stringify(sprite.atlas));
writeFileSync(join(out, 'sprites', 'barber.anims.json'), JSON.stringify(sprite.animations));
console.log(`prepared ${pack.length} pack files, ${Object.keys(sprite.atlas.frames).length} frames, ${sprite.animations.length} animations`);
