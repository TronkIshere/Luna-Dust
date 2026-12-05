import { describe, expect, it } from 'vitest';
import { LINKS, SITES } from './region-map';

// The authored Canto maps, read at test time (canto_region_map.gd builds its roads from their exits).
const maps = import.meta.glob<{ exits: Record<string, { to: string }> }>(
  '../../../content/cantos/canto_01/maps/z*.json',
  { eager: true, import: 'default' },
);

describe('region map', () => {
  it('draws exactly the roads the authored Canto maps have', () => {
    const derived: [string, string][] = [];
    for (const id of Object.keys(SITES)) {
      if (id === 'expedition') continue;
      const area = Object.entries(maps).find(([path]) => path.endsWith(`/${id.replace('canto1:', '')}.json`))?.[1];
      expect(area, id).toBeDefined();
      for (const exit of Object.values(area?.exits ?? {}))
        if (exit.to in SITES && (exit.to === 'expedition' || id < exit.to)) derived.push([id, exit.to]);
    }
    expect(LINKS.map((l) => [...l])).toEqual(derived);
  });
});
