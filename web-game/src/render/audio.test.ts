import { describe, expect, it } from 'vitest';
import { gain, musicLevel } from './audio';

describe('audio levels', () => {
  it('drops music 1.5 dB per stress tier, as _music_level', () => {
    expect(musicLevel(0)).toBe(-13);
    expect(musicLevel(24)).toBe(-13);
    expect(musicLevel(25)).toBe(-14.5);
    expect(musicLevel(100)).toBe(-19);
    expect(musicLevel(140)).toBe(-19);
  });

  it('turns dB into a linear volume and keeps QUIET silent', () => {
    expect(gain(-72, 'music')).toBe(0);
    expect(gain(0, 'sfx')).toBeLessThanOrEqual(1);
    expect(gain(-20, 'sfx')).toBeLessThan(gain(-12, 'sfx'));
  });
});
