import { beforeEach, describe, expect, it } from 'vitest';
import { getSetting, onSettingChange, setSetting } from './settings';

const memory = new Map<string, string>();
Object.assign(globalThis, {
  localStorage: { getItem: (k: string) => memory.get(k) ?? null, setItem: (k: string, v: string) => memory.set(k, v) },
});

describe('settings', () => {
  beforeEach(() => memory.clear());

  it('uses the Godot defaults', () => {
    expect(getSetting('language')).toBe('en');
    expect(getSetting('scale')).toBe(3);
    expect(getSetting('music')).toBe(0.8);
  });

  it('accepts values inside a slider range or a value list and rejects the rest', () => {
    setSetting('brightness', 1.25);
    setSetting('scale', 2);
    expect(getSetting('brightness')).toBe(1.25);
    expect(getSetting('scale')).toBe(2);
    expect(() => setSetting('brightness', 2)).toThrow(RangeError);
    expect(() => setSetting('scale', 5)).toThrow(RangeError);
  });

  it('ignores a corrupt or out-of-range stored value', () => {
    memory.set('luna.settings', '{"text_size":"huge","language":"vi"}');
    expect(getSetting('text_size')).toBe('normal');
    expect(getSetting('language')).toBe('vi');
    memory.set('luna.settings', 'not json');
    expect(getSetting('language')).toBe('en');
  });

  it('stops notifying when the screen signal aborts', () => {
    const leave = new AbortController();
    const seen: string[] = [];
    onSettingChange((key) => seen.push(key), leave.signal);
    setSetting('text_size', 'large');
    leave.abort();
    setSetting('text_size', 'normal');
    expect(seen).toEqual(['text_size']);
  });
});
