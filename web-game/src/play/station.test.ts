import { describe, expect, it } from 'vitest';
import { stationCue, stationTarget } from './station';

describe('Ossuary stations', () => {
  it('counts a timed station down and only then offers Finish', () => {
    const station = { started: true, remaining_ms: 65_000, step: 1 };
    expect(stationCue(station, 'canto1:ossuary.a1', 0)).toEqual({
      prompt: 'ui.explore.ossuary_timer',
      args: [1, 5],
      button: 'ui.explore.ossuary_finish',
      enabled: false,
    });
    expect(stationCue(station, 'canto1:ossuary.a1', 65_000).enabled).toBe(true);
    expect(stationCue({ started: false, step: 1 }, 'canto1:ossuary.a1', 0).button).toBe('ui.explore.ossuary_start');
  });

  it('opens a live station window, then reports a missed window with a retry', () => {
    const station = {
      input: 'canto1:rope',
      mechanism: 'rope',
      started: true,
      remaining_ms: 2000,
      window_ms: 5000,
      beats: 0,
      total: 3,
    };
    const waiting = stationCue(station, 'canto1:ossuary.c1', 0);
    expect(waiting).toMatchObject({ prompt: 'ui.explore.ossuary_wait_rope', args: [2], enabled: false });
    expect(waiting.button).toBe('ui.explore.ossuary_act_rope_relay');
    expect(stationCue(station, 'canto1:ossuary.c1', 2500)).toMatchObject({
      prompt: 'ui.explore.ossuary_flow_open',
      args: [1, 3, 3],
      enabled: true,
    });
    expect(stationCue(station, 'canto1:ossuary.c1', 6000)).toMatchObject({
      prompt: 'ui.explore.ossuary_flow_missed',
      button: 'ui.explore.ossuary_flow_retry',
      enabled: true,
    });
  });

  it('picks the marker of echo and bell beats, and the water labels', () => {
    expect(stationTarget({ input: 'x', mechanism: 'echo', started: true, beats: 1 })).toBe('resonators');
    expect(stationTarget({ input: 'x', mechanism: 'bell', started: true, beats: 1 })).toBe('relays');
    expect(stationCue({ input: 'x', started: false }, 'canto1:ossuary.x1', 0).button).toBe('ui.explore.ossuary_haul');
    expect(stationCue({ input: 'x', started: false }, 'canto1:ossuary.c1', 0).button).toBe('ui.explore.ossuary_valve');
  });
});

describe('station prompt text', () => {
  it('fills the Godot %02d timer format', async () => {
    const { t } = await import('../shared/i18n');
    expect(t('%s   %02d:%02d', 'Anchor', 1, 5)).toBe('Anchor   01:05');
  });
});
