import { describe, expect, it } from 'vitest';
import { follows, parseWorld, type Region } from './world';

describe('region state', () => {
  const region = {
    route: 'canto1:root_mother',
    cycle: 4,
    revision: 2,
    stage: 3,
    deadline: '2026-12-25T10:00:00Z',
    recovery: null,
    effects: false,
    veins: 2,
    victories: 0,
  };
  it('reads the regions and shows none while the Director is off', () => {
    expect(parseWorld({ active: true, regions: [region] })).toMatchObject([{ stage: 3, veins: 2 }]);
    expect(parseWorld({ active: false, regions: [] })).toEqual([]);
  });
  it('never winds a region back', () => {
    const at = (cycle: number, revision: number): Region => ({ ...region, cycle, revision });
    expect(follows(at(4, 2), undefined)).toBe(true);
    expect(follows(at(4, 3), at(4, 2))).toBe(true);
    expect(follows(at(4, 1), at(4, 2))).toBe(false);
    expect(follows(at(5, 0), at(4, 9))).toBe(true);
    expect(follows(at(4, 9), at(5, 0))).toBe(false);
  });
  it('refuses a malformed reply', () => {
    for (const bad of [
      { stage: 4 },
      { deadline: 'soon' },
      { recovery: 'won' },
      { veins: -1 },
      { route: 7 },
      { cycle: '4' },
    ])
      expect(parseWorld({ active: true, regions: [{ ...region, ...bad }] })).toBeUndefined();
    expect(parseWorld({ regions: [] })).toBeUndefined();
  });
});
