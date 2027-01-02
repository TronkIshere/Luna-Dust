import { describe, expect, it } from 'vitest';
import { useLocale } from '../shared/i18n';
import { display } from '../shared/i18n';
import { eventText, intentText, resultLines, stressTier } from './cues';
import { Timeline } from './timeline';
import type { WireEvent } from './timeline';

Object.assign(globalThis, { document: { documentElement: {} } });
await useLocale('en');

const events: WireEvent[] = [
  { type: 'battle_started', encounter_id: 'watch_post' },
  { type: 'round_started', round: 1 },
  {
    type: 'action_resolved',
    actor_id: 'rogue_2',
    skill_id: 'rogue_shiv',
    target_id: 'foe_watchman',
    result: 'hit',
    hp_delta: -6,
  },
];

describe('timeline', () => {
  const options = (hidden = false) => ({ fast: false, hidden: () => hidden, signal: new AbortController().signal });

  it('shows every event in order', async () => {
    const shown: string[] = [];
    await new Timeline().play(events, (e) => shown.push(e.type), options(true));
    expect(shown).toEqual(['battle_started', 'round_started', 'action_resolved']);
  });

  it('fast-forwards the previous reply when the next one arrives, without dropping or repeating events', async () => {
    const timeline = new Timeline();
    const shown: string[] = [];
    const first = timeline.play(events, (e) => shown.push(`a:${e.type}`), options());
    expect(timeline.playing).toBe(true);
    const second = timeline.play(events.slice(0, 1), (e) => shown.push(`b:${e.type}`), options());
    await Promise.all([first, second]);
    expect(shown).toEqual(['a:battle_started', 'b:battle_started', 'a:round_started', 'a:action_resolved']);
    expect(timeline.playing).toBe(false);
  });

  it('skip ends the wait at once', async () => {
    const timeline = new Timeline();
    const started = performance.now();
    const playing = timeline.play(events, () => undefined, options());
    timeline.skip();
    await playing;
    expect(performance.now() - started).toBeLessThan(200);
  });
});

describe('cues', () => {
  it('uses the Godot stress tiers', () => {
    expect([0, 24, 25, 49, 50, 75, 99, 100, 140].map(stressTier)).toEqual([0, 0, 1, 1, 2, 3, 3, 4, 4]);
  });

  it('names content IDs as the Godot client', () => {
    expect(display('knight_1')).toBe('Knight');
    expect(display('barber_surgeon_3')).toBe('Barber-Surgeon');
    expect(display('foe_watchman_2')).toBe('Watchman 2');
    expect(display('rogue_shiv')).not.toBe('rogue_shiv');
  });

  it('writes journal lines and intents', () => {
    expect(eventText(events[2] as WireEvent)).toContain('6 damage');
    expect(eventText({ type: 'turn_started', actor_id: 'knight_1' })).toBe('');
    const warden = 'foe_canto1:tidewarden';
    expect(eventText({ type: 'unit_died', unit_id: warden, source: 'stilled' })).toContain('Stilled, not slain');
    expect(eventText({ type: 'unit_died', unit_id: warden })).toContain('has fallen');
    expect(intentText({ enemy_id: 'foe_watchman', intent_type: 'attack', target_id: 'dustreader_4' })).toBe(
      '⚔ Watchman: Attack → Dustreader',
    );
  });

  it('summarises a settlement', () => {
    expect(resultLines('full_extraction', { gold_awarded: 116, dust_awarded: 0, deaths: [], burns: [] })).toEqual([
      'Full extraction',
      expect.stringContaining('116') as string,
    ]);
    expect(resultLines('party_wipe', { deaths: [1, 2], burns: [] })).toHaveLength(2);
  });
});
