import { describe, expect, it } from 'vitest';
import { leadIn, signs } from './traces';
import { CONTRACTS } from './story';
import archive from '../../../game/assets/maps/canto_traces.json';
import vi from '../../../game/i18n/canto1.vi.json';
import en from '../../../game/i18n/canto1.en.json';

describe('Canto I observations', () => {
  it('splits the cave prologue into three visits and two optional finds', () => {
    expect(CONTRACTS.find(([id]) => id === 'canto1:tide_eye_matriarch')?.[1]).toEqual([]);
    expect(archive.town).toEqual(['town_talk', 'julian_inn', 'alice_chapel']);
    expect(signs('canto1:riptide.a1', 'a1', false)?.clue).toBe('tidecaves_entry');
    expect(signs('canto1:riptide.g1', 'g1', false)?.clue).toBe('tidecaves_deep');
    expect(signs('canto1:riptide.g2', 'g2', true)?.clue).toBeUndefined();
    expect(signs('canto1:ossuary.a1', 'a1', false)?.clue).toBeUndefined();
  });
  it.each([
    ['ossuary', 'l2', 'l3'],
    ['moonwatch', 'o1', 'o2'],
    ['riptide', 'g3', 'g4'],
    ['warden_grotto', 'g2', 'g3'],
  ] as const)('distinguishes the approach and a cleared boss in %s', (family, near, gate) => {
    const at = (room: string, foe = false) => signs('canto1:' + family + '.' + room, room, foe)?.risk;
    expect(at('a1')).toBe('low');
    expect(at(near)).toBe('medium');
    expect(at(gate)).toBe('high');
    expect(at('b1', true)).toBe('certain');
    expect(at('b1')).toBeNull();
    expect(at('v1')).toBeNull();
  });
  it('recognises the four original campaign arenas without mislabelling the scout route', () => {
    for (const [key, item] of Object.entries(archive.traces)) {
      if (!('stage' in item)) continue;
      expect(signs(item.stage, 'room-1', true)).toMatchObject({ risk: 'certain', boss: key });
      expect(signs(item.stage, 'room-1', false)?.risk).toBeNull();
    }
    expect(signs('hall', 'room-1', true)).toBeUndefined();
  });
  it('uses a return line only after a clear and only when it is written', () => {
    const none = () => false;
    const all = () => true;
    expect(leadIn('tidewarden', 'defeated', none)).toBe('canto1:boss.tidewarden.intro');
    expect(leadIn('tidewarden', '', all)).toBe('canto1:boss.tidewarden.intro');
    expect(leadIn('tidewarden', 'defeated', all)).toBe('canto1:boss.tidewarden.return');
    expect(leadIn('tidewarden', 'stilled', all)).toBe('canto1:boss.tidewarden.return_stilled');
    for (const locale of [vi, en])
      expect(Object.hasOwn(locale.strings, 'canto1:boss.tidewarden.return_stilled')).toBe(true);
  });
  it('uses published dialogue keys in both languages and leaves other maps alone', () => {
    expect(signs('hall', 'b1', true)).toBeUndefined();
    for (const [name, item] of Object.entries(archive.traces)) {
      const id = 'family' in item ? 'canto1:boss.' + item.art + '.intro' : 'canto1:dlg.' + name + '.' + item.quote;
      for (const locale of [vi, en]) {
        expect(Object.hasOwn(locale.strings, id)).toBe(true);
        if ('family' in item) expect(Object.hasOwn(locale.strings, id.replace('.intro', '.return'))).toBe(true);
      }
    }
  });
});
