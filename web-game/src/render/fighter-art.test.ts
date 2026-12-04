import { describe, expect, it } from 'vitest';
import { fighterArt, foeArt } from './fighter-art';

describe('fighter art', () => {
  it('maps founders, hires and story fighters to their class sheet', () => {
    expect(fighterArt('knight_1')).toBe('fighter.knight');
    expect(fighterArt('barber_surgeon_3')).toBe('fighter.barber');
    expect(fighterArt('dustreader_4')).toBe('fighter.dustreader');
    expect(fighterArt('rogue_5')).toBe('fighter.rogue_r1');
    expect(fighterArt('rogue_6')).toBe('fighter.rogue_r2');
    expect(fighterArt('rogue_7')).toBe('fighter.rogue_r1');
    expect(fighterArt('canto1:awakened')).toBe('fighter.awakened');
  });

  it('maps enemies by type, else by id without the ordinal', () => {
    expect(foeArt({ id: 'e1', type_id: 'canto1:tidewarden' })).toBe('foe.tidewarden');
    expect(foeArt({ id: 'canto1:dust_root_2' })).toBe('foe.dust_root');
    expect(foeArt({ id: 'watchman_2' })).toBe('foe.watchman');
  });
});
