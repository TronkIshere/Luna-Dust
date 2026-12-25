import { describe, expect, it } from 'vitest';
import { parseWorld } from './world';

describe('region state', () => {
  const region = {
    route: 'canto1:root_mother',
    revision: '4.2',
    stage: 3,
    deadline: '2026-12-25T10:00:00Z',
    recovery: null,
    veins: 2,
    victories: 0,
  };
  it('reads the regions and shows none while the Director is off', () => {
    expect(parseWorld({ active: true, regions: [region] })).toMatchObject([{ stage: 3, veins: 2 }]);
    expect(parseWorld({ active: false, regions: [] })).toEqual([]);
  });
  it('refuses a malformed reply', () => {
    for (const bad of [{ stage: 4 }, { deadline: 'soon' }, { recovery: 'won' }, { veins: -1 }, { route: 7 }])
      expect(parseWorld({ active: true, regions: [{ ...region, ...bad }] })).toBeUndefined();
    expect(parseWorld({ regions: [] })).toBeUndefined();
  });
});
