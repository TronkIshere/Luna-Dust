import { describe, expect, it } from 'vitest';

import z0File from '../../../content/cantos/canto_01/maps/z0_cliff_outcrop.json';
import triggersFile from '../../../content/cantos/canto_01/triggers.json';
import { openingTarget, Triggers, Zone, type MapData, type Trigger } from './story';

const zone = () => new Zone(z0File as unknown as MapData);

describe('Triggers', () => {
  const rows = triggersFile.triggers as unknown as Trigger[];

  it('fires a trigger once, only after the ones it waits on', () => {
    const triggers = new Triggers(rows);
    const sword = rows.find((r) => r.target === 'sword');
    expect(sword).toBeDefined();
    if (!sword) return;
    const event = { on: sword.on, zone: sword.zone, target: sword.target };
    // T02 waits on T01 (the wake scene).
    expect(sword.after.length).toBeGreaterThan(0);
    expect(triggers.handle(event)).toBeNull();
    for (const id of sword.after) {
      const row = rows.find((r) => r.id === id);
      if (row) triggers.handle({ on: row.on, zone: row.zone, target: row.target });
    }
    expect(triggers.handle(event)?.id).toBe(sword.id);
    expect(triggers.handle(event)).toBeNull();
    for (const flag of sword.sets) expect(triggers.flags.has(flag)).toBe(true);
  });
});

describe('Zone', () => {
  it('arrives just inside a door and never on an exit', () => {
    const z0 = zone();
    const spawn = z0.arrival();
    expect(spawn && z0.canStand(spawn)).toBe(true);
    for (const name of Object.keys(z0.data.exits)) {
      const at = z0.arrival(name);
      if (at) expect(z0.exitAt(at)).toBe('');
    }
  });

  it('keeps the east exit closed until the sea is seen, and finds anchors in reach', () => {
    const z0 = zone();
    expect(z0.exitOpen('east', new Set())).toBe(false);
    const sword = z0.anchor('sword');
    expect(sword && z0.nearAnchor(sword)).toBe('sword');
    expect(openingTarget(new Set())).toBe('sword');
    expect(openingTarget(new Set(['FLAG_GEAR', 'FLAG_JOURNAL', 'FLAG_SEA_SEEN']))).toBe('east');
  });
});

const maps = import.meta.glob<MapData>('../../../content/cantos/canto_01/maps/z*.json', {
  eager: true,
  import: 'default',
});
describe('Canto I navigation', () => {
  it('keeps every door and story interaction reachable from the start', () => {
    expect(Object.keys(maps)).toHaveLength(8);
    for (const data of Object.values(maps)) {
      const z = new Zone(data);
      const spawn = z.safeArrival({ x: -500, y: -500 });
      expect(z.exitAt(spawn)).toBe('');
      const points = [{ x: Math.round(spawn.x / 8) * 8, y: Math.round(spawn.y / 8) * 8 }];
      const visited = new Set<number>();
      for (const { x, y } of points) {
        for (const [dx, dy] of [
          [1, 0],
          [-1, 0],
          [0, 1],
          [0, -1],
        ] as const) {
          const next = { x: x + dx * 8, y: y + dy * 8 },
            key = next.y * z.width + next.x;
          if (visited.has(key) || !z.canStand(next)) continue;
          if (![2, 4, 6].every((d) => z.canStand({ x: x + d * dx, y: y + d * dy }))) continue;
          visited.add(key);
          points.push(next);
        }
      }
      const reaches = (at: { x: number; y: number } | null, range: number) =>
        !!at && points.some((p) => (at.x - p.x) ** 2 + (at.y - p.y) ** 2 < range ** 2);
      for (const name of Object.keys(data.exits)) {
        const door = z.door(name);
        expect(reaches(door, 20), data.zone + ' exit ' + name).toBe(true);
        const entry = z.safeArrival(door ?? spawn, name);
        expect(z.exitAt(entry)).toBe('');
        expect(reaches(z.arrival(name) ?? spawn, 12), data.zone + ' arrival ' + name).toBe(true);
      }
      for (const name of Object.keys(data.anchors))
        expect(reaches(z.anchor(name), 34), data.zone + ' anchor ' + name).toBe(true);
    }
  });
});
