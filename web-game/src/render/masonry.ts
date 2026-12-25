import { center, type Floor } from '../play/room';
import type { Point } from '../play/story';

const images = new Map<string, HTMLImageElement>();
export function image(name: string) {
  const old = images.get(name);
  if (old) return old;
  const img = new Image();
  img.src = name.startsWith('actors/') ? '/world/' + name + '.png' : '/generated/dungeon/' + name + '.png';
  images.set(name, img);
  return img;
}
export function glow(g: CanvasRenderingContext2D, p: Point, r: number, color: string) {
  const light = g.createRadialGradient(p.x, p.y, 0, p.x, p.y, r);
  light.addColorStop(0, color);
  light.addColorStop(1, 'transparent');
  g.save();
  g.globalCompositeOperation = 'screen';
  g.fillStyle = light;
  g.fillRect(p.x - r, p.y - r, 2 * r, 2 * r);
  g.restore();
}
export function palette(template: string) {
  if (template.includes('moonwatch')) return ['sanctum', 'oculus'] as const;
  if (template.includes('grotto')) return ['grotto', 'ironreef'] as const;
  if (template.includes('riptide') || template.includes('tide')) return ['tide', 'brood'] as const;
  return ['ossuary', 'briar'] as const;
}
export const border = 112;
// Draw once on entry. The entrance and stair direction always come from the active exits.
export function masonry(room: Floor) {
  const [stone, rock] = palette(room.template);
  const moon = stone === 'sanctum';
  const floor = image(moon ? 'moonwatch' : stone),
    wall = image(rock),
    gate = image(stone),
    edges = image('edges');
  const water = image('water'),
    props = image('remnants'),
    side = image('eastwell'),
    stairs = image('stairwell');
  if ([floor, wall, gate, edges, water, props, side, stairs].some((i) => !i.naturalWidth)) return null;
  const surface = document.createElement('canvas');
  surface.width = room.width + border * 2;
  surface.height = room.height + border * 2;
  const g = surface.getContext('2d');
  if (!g) throw new Error('Canvas unavailable');
  g.imageSmoothingEnabled = false;
  g.translate(border, border);
  const { plan, seed } = room;
  const ground = (x: number, y: number) => '.+~'.includes(plan.rows[y]?.[x] ?? '#');
  const tiles = (draw: (x: number, y: number, a: number, b: number) => void) =>
    plan.rows.forEach((row, y) => Array.from(row).forEach((_, x) => draw(x, y, x * 32, y * 32)));
  tiles((x, y, a, b) => {
    if (!ground(x, y)) return;
    g.drawImage(
      floor,
      ((x + seed) % (moon ? 24 : 23)) * 32,
      (moon ? 224 : 256) + ((y + (seed % 8)) % 8) * 32,
      32,
      32,
      a,
      b,
      32,
      32,
    );
    if (plan.rows[y]?.[x] === '~') {
      g.drawImage(water, (x % 12) * 32, (y % 12) * 32, 32, 32, a, b, 32, 32);
      g.fillStyle = '#06141699';
      g.fillRect(a, b, 32, 32);
    }
  });
  if (moon) {
    const area = plan.rows
      .flatMap((r, y) => Array.from(r).map((_, x) => ({ x, y })))
      .find(({ x, y }) =>
        Array.from({ length: 5 }, (_, i) => plan.rows[y + i]?.slice(x, x + 8)).every((s) => s === '........'),
      );
    if (area) g.drawImage(gate, 184, 236, 400, 240, area.x * 32, area.y * 32, 256, 160);
  }
  for (const [index, p] of room.pools.entries()) {
    g.globalAlpha = 0.76;
    g.drawImage(edges, 384 * (index % 2) + 84, 396, 211, 93, p.x - 22, p.y - 19, 44, 38);
  }
  g.globalAlpha = 1;
  tiles((x, y, a, b) => {
    if (!ground(x, y)) return;
    if (!ground(x, y - 1)) {
      let depth = 1;
      while (depth < 4 && !ground(x, y - depth - 1)) depth++;
      const h = Math.min(112, depth * 32);
      // Keep the courses aligned across a wall, even where columns step inward.
      const u = ((x + seed) % 23) * 32;
      if (h >= 96) g.drawImage(gate, ((x + seed) % 8) * 32, 0, 32, 224, a, b - h, 32, h);
      else g.drawImage(wall, u, 480 - h, 32, h, a, b - h, 32, h);
      const shade = g.createLinearGradient(0, b, 0, b + 28);
      shade.addColorStop(0, '#060605b0');
      shade.addColorStop(1, 'transparent');
      g.fillStyle = shade;
      g.fillRect(a, b, 32, 28);
    }
    for (const dir of [-1, 1])
      if (!ground(x + dir, y)) {
        const l = dir < 0 ? a - 21 : a + 32;
        g.drawImage(wall, ((x + seed) % 21) * 32, (y % 8) * 32, 21, 32, l, b, 21, 32);
        g.fillStyle = '#05060566';
        g.fillRect(dir < 0 ? a : a + 26, b, 6, 32);
      }
    if (!ground(x, y + 1)) {
      g.drawImage(edges, (stone === 'ossuary' ? 0 : 384) + 18 + (x % 9) * 36, 36, 36, 80, a, b + 21, 32, 34);
    }
  });
  for (const [sideName, p] of room.doors) {
    g.save();
    g.translate(p.x, p.y);
    if (sideName === 'north') g.drawImage(gate, 298, 0, 178, 225, -48, -113, 96, 121);
    else if (sideName === 'south') g.drawImage(stairs, -29, -8, 58, 90);
    else {
      if (sideName === 'west') g.scale(-1, 1);
      g.drawImage(side, -12, -27, 72, 60);
    }
    g.restore();
  }
  const ids: Record<string, number> = {
    fallen_column: 1,
    root_bed: 4,
    carved_rock: moon ? 2 : 5,
    table_broken: 6,
    fallen_altar: 7,
    lantern_post: 7,
  };
  for (const [type, x, y, kind] of plan.props ?? []) {
    if (kind === 'block' && !room.solid(x, y)) continue;
    const p = center([x, y]),
      id = ids[type] ?? (kind === 'block' ? 0 : 5);
    const w = kind === 'block' ? 64 : 34,
      h = Math.round(w * 0.875);
    g.drawImage(props, (id % 4) * 96, Math.floor(id / 4) * 84, 96, 84, p.x - w / 2, p.y - h + 10, w, h);
  }
  return surface;
}
