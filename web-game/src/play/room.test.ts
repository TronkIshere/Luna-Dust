import { describe, expect, it } from 'vitest';
import { advance, FollowCamera } from './footsteps';
import { layout, rooms, dist } from './room';

describe('Footsteps and dungeon interaction', () => {
  it('keeps horizontal movement and slides along walls without tunnelling', () => {
    const origin = { x: 1, y: 1 };
    expect(advance(origin, 1, 0, 10, () => true)).toEqual({ x: 11, y: 1 });
    const p = advance(origin, 1, 1, 40, (q) => q.x < 6 || q.x > 8);
    expect(p.x).toBeLessThan(6);
    expect(p.y).toBeCloseTo(1 + 40 / Math.sqrt(2));
  });
  it('tracks the same target independently of frame rate and snaps after changing rooms', () => {
    const camera = new FollowCamera();
    const start = { x: 24, y: 76 },
      end = { x: 150, y: 128 };
    camera.follow(start, 0);
    const slow = camera.follow(end, 1 / 30);
    camera.reset();
    expect(camera.follow(start, 0)).toEqual(start);
    camera.follow(end, 1 / 60);
    expect(camera.follow(end, 1 / 60)).toEqual(slow);
    expect(camera.follow({ x: 540, y: 350 }, 0)).toEqual({ x: 540, y: 350 });
  });
  it('repairs a sealed corridor without removing unrelated cover', () => {
    const f = layout(
      {
        room_plan: {
          rows: ['#########', '#.......#', '#..######', '#########'],
          spawn: [1, 1],
          doors: { east: [7, 1] },
          props: [
            ['root_bed', 4, 1, 'block'],
            ['other', 2, 2, 'block'],
          ],
        },
      },
      ['east'],
    );
    expect(f.solid(4, 1)).toBe(false);
    expect(f.solid(2, 2)).toBe(true);
    expect(f.canStand(f.entry('east'))).toBe(true);
    expect(dist(f.entry('east'), { x: 240, y: 48 })).toBeGreaterThan(44);
  });
  it('makes active exits, enemies, ore and dust reachable on each authored floor', () => {
    for (const [name, plan] of Object.entries(rooms)) {
      const exits = Object.keys(plan.doors);
      const f = layout(
        {
          room_template: name,
          dust_veins: [{ id: 'dust', strikes: 0 }],
          mineral_deposits: [{ id: 'ore', mineral: 'mineral_coal' }],
        },
        exits,
      );
      const points = [f.spawn, f.foe, f.relic, ...f.doors.values(), ...f.sites.values()];
      expect(points.every(f.canStand), name).toBe(true);
      expect(f.doors.size).toEqual(exits.length);
      expect(f.sites.size).toBe(2);
      if (name.includes('riptide')) {
        expect(f.pools.length, name).toBeGreaterThan(0);
        for (const q of f.pools) expect(f.canStand(q) && points.every((p) => dist(p, q) > 39), name).toBe(true);
      } else expect(f.pools).toEqual([]);
    }
  });
  it('uses the authoritative plan when a passage moves', () => {
    const data = {
      room_template: 'canto1:moonwatch.a1',
      room_plan: { rows: ['#####', '#...#', '#####'], doors: { east: [3, 1] as const }, spawn: [1, 1] as const },
    };
    const f = layout(data, ['east']);
    expect(f.doors.get('east')).toEqual({ x: 112, y: 48 });
    expect(f.canStand({ x: 48, y: 16 })).toBe(false);
    expect(f.canStand({ x: 48, y: 48 })).toBe(true);
  });
});
