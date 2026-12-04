// Converts one Godot 4 SpriteFrames resource (.tres with AtlasTexture sub-resources) into a Phaser atlas (JSON hash)
// and animation list. Godot keeps the pivot in code (CharacterArt.place_map: centered, offset (0, -26)), so the
// caller passes the offset; the origin is derived from it. Any broken mapping throws with the source path.
import { readFileSync } from 'node:fs';
import { join } from 'node:path';

function pngSize(path) {
  const bytes = readFileSync(path);
  if (bytes.toString('ascii', 1, 4) !== 'PNG') throw new Error(`${path}: not a PNG`);
  return { w: bytes.readUInt32BE(16), h: bytes.readUInt32BE(20) };
}

export function exportSpriteFrames(gameDir, resPath, offset, sourceFile) {
  const source = sourceFile ?? join(gameDir, resPath.replace('res://', ''));
  const text = readFileSync(source, 'utf8').replaceAll('\r\n', '\n'); // checkouts may use CRLF
  const fail = (why) => { throw new Error(`${source}: ${why}`); };
  const textures = Object.fromEntries([...text.matchAll(/\[ext_resource type="Texture2D" path="([^"]+)" id="([^"]+)"\]/g)]
    .map(([, path, id]) => [id, path]));
  const regions = {};
  for (const [, id, body] of text.matchAll(/\[sub_resource type="AtlasTexture" id="([^"]+)"\]\n([\s\S]*?)(?=\n\[|\n*$)/g)) {
    const atlas = /atlas = ExtResource\("([^"]+)"\)/.exec(body)?.[1];
    const rect = /region = Rect2\(([-\d.]+), ([-\d.]+), ([-\d.]+), ([-\d.]+)\)/.exec(body);
    if (!atlas || !textures[atlas]) fail(`AtlasTexture ${id} has no known atlas`);
    if (!rect) fail(`AtlasTexture ${id} has no region`);
    regions[id] = { texture: textures[atlas], x: +rect[1], y: +rect[2], w: +rect[3], h: +rect[4] };
  }
  const block = /\[resource\]\nanimations = \[\n([\s\S]*?)\n\]/.exec(text)?.[1] ?? fail('no animations block');
  const texturePaths = new Set(Object.values(regions).map((r) => r.texture));
  if (texturePaths.size !== 1) fail(`expected one atlas texture, found ${texturePaths.size}`);
  const [texture] = texturePaths;
  const png = join(gameDir, texture.replace('res://', ''));
  const size = pngSize(png);
  const frames = {};
  const animations = [];
  for (const line of block.split('\n')) {
    const name = /"name": &"([^"]+)"/.exec(line)?.[1] ?? fail(`animation without a name: ${line.slice(0, 60)}`);
    const speed = Number(/"speed": ([\d.]+)/.exec(line)?.[1] ?? fail(`${name}: no speed`));
    const loop = /"loop": true/.test(line);
    const list = [...line.matchAll(/\{"duration": ([\d.]+), "texture": SubResource\("([^"]+)"\)\}/g)].map(([, duration, id]) => {
      const region = regions[id] ?? fail(`${name}: frame ${id} is not an AtlasTexture`);
      if (region.x < 0 || region.y < 0 || region.x + region.w > size.w || region.y + region.h > size.h) {
        fail(`${name}: frame ${id} region ${region.x},${region.y} ${region.w}x${region.h} is outside ${size.w}x${size.h}`);
      }
      if (!(Number(duration) > 0) || !(speed > 0)) fail(`${name}: non-positive frame time`);
      frames[id] = { frame: { x: region.x, y: region.y, w: region.w, h: region.h }, rotated: false, trimmed: false,
        spriteSourceSize: { x: 0, y: 0, w: region.w, h: region.h }, sourceSize: { w: region.w, h: region.h },
        pivot: { x: 0.5 - offset.x / region.w, y: 0.5 - offset.y / region.h } };
      return { frame: id, duration: Math.round((Number(duration) / speed) * 1000) };
    });
    if (list.length === 0) fail(`${name}: no frames`);
    animations.push({ key: name, frames: list, repeat: loop ? -1 : 0 });
  }
  return { png, atlas: { frames, meta: { image: texture.split('/').pop(), size, scale: '1', source: resPath } }, animations };
}
