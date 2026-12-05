import { beforeEach, describe, expect, it } from 'vitest';

const memory = new Map<string, string>();
Object.assign(globalThis, {
  localStorage: {
    getItem: (k: string) => memory.get(k) ?? null,
    setItem: (k: string, v: string) => memory.set(k, v),
    removeItem: (k: string) => memory.delete(k),
  },
  addEventListener: () => undefined,
});
const { binding, keyName, rebind, resetBindings } = await import('./input');

describe('input bindings', () => {
  beforeEach(() => resetBindings());

  it('starts from the Godot input map', () => {
    expect(binding('ui_cancel')).toEqual(['Escape', 'Pad1']);
    expect(binding('strike')).toContain('KeyF');
  });

  it('replaces only the bindings of the same kind, and survives a reload of the store', () => {
    rebind('walk_up', 'KeyI');
    expect(binding('walk_up')).toEqual(['KeyI', 'Pad12']);
    rebind('walk_up', 'Pad5');
    expect(binding('walk_up')).toEqual(['Pad5', 'KeyI']);
    expect(JSON.parse(memory.get('luna.controls') ?? '{}')).toEqual({ walk_up: ['Pad5', 'KeyI'] });
  });

  it('names keys and buttons for display', () => {
    expect([keyName('KeyW'), keyName('ShiftLeft'), keyName('Pad3'), keyName('Digit1')]).toEqual([
      'W',
      'Shift',
      '#3',
      '1',
    ]);
  });
});
