import { describe, expect, it } from 'vitest';
import legendFile from '../../../content/cantos/canto_01/maps/legend.json';
import z0File from '../../../content/cantos/canto_01/maps/z0_cliff_outcrop.json';
import triggersFile from '../../../content/cantos/canto_01/triggers.json';
import { openingTarget, Triggers, Zone, type MapData, type Trigger } from './story';

const zone = () => new Zone(z0File as unknown as MapData, legendFile.walkable);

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
