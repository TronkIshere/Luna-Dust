import { describe, expect, it, vi } from 'vitest';
import { amount, priceMinor } from './town';

describe('market money (sanctuary_market.gd _price_minor/_amount)', () => {
  it('parses whole-cent prices and refuses the rest', () => {
    expect(priceMinor('2')).toBe(2_000_000);
    expect(priceMinor('2,5')).toBe(2_500_000);
    expect(priceMinor('0.01')).toBe(10_000);
    expect(priceMinor('100000000')).toBe(100_000_000_000_000);
    for (const bad of ['', '1.234', '1.2.3', '-1', 'abc', '100000000.01', '1234567890'])
      expect(priceMinor(bad)).toBe(0);
  });
  it('shows at least two decimals, with a comma in Vietnamese', () => {
    vi.stubGlobal('document', { documentElement: { lang: 'en' } });
    expect(amount(2_500_000)).toBe('2.50');
    expect(amount(1_234_567)).toBe('1.234567');
    vi.stubGlobal('document', { documentElement: { lang: 'vi' } });
    expect(amount(47_500)).toBe('0,0475');
    vi.unstubAllGlobals();
  });
});
