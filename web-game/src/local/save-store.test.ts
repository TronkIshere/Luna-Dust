import { describe, expect, it } from 'vitest';
import { parseRecord, SAVE_FORMAT } from './save-store';

const record = {
  format: SAVE_FORMAT,
  save: 1,
  packs: 'core=1,canto1=1',
  build: 'b',
  savedAt: '2026-12-04T00:00:00.000Z',
  files: { 'settlements-v1.json': '{}' },
  run: null,
};

describe('parseRecord', () => {
  it('accepts a save record, with or without a run in progress', () => {
    expect(parseRecord(record)).toBe(record);
    const running = { ...record, run: { base: {}, journal: ['{}'], last: '{}' } };
    expect(parseRecord(running)).toBe(running);
  });

  it('rejects anything else, including a save whose files or journal are not text', () => {
    for (const bad of [
      null,
      'save',
      { ...record, format: 'other' },
      { ...record, save: 1.5 },
      { ...record, files: { 'settlements-v1.json': 5 } },
      { ...record, run: { base: {}, journal: [1], last: '' } },
      { ...record, run: { base: {}, journal: [] } },
    ]) {
      expect(parseRecord(bad)).toBeUndefined();
    }
  });
});
