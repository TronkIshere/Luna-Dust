// The timed Ossuary stations' prompt and button (#445), ported from exploration_hud.gd `_update_station` and
// `_update_live_station`. The rules own the timing: the view carries how long until the station opens
// (`remaining_ms`) and, for live stations, how long it stays open (`window_ms`). The page counts those down from
// when it drew the view, and only enables the button when the rules would accept the command.
// The web surface has no walking inside a room, so the player always stands at the marker (`_station_near`).

export interface Station {
  readonly input?: string;
  readonly mechanism?: string;
  readonly started?: boolean;
  readonly remaining_ms?: number;
  readonly window_ms?: number;
  readonly step?: number;
  readonly beats?: number;
  readonly total?: number;
}

export interface StationCue {
  /** The prompt: a string id and its arguments, after the step label (`<room>.step_<n>`). */
  readonly prompt: string;
  readonly args: readonly number[];
  /** The interact button's string id. */
  readonly button: string;
  readonly enabled: boolean;
}

const HAULING = new Set(['canto1:ossuary.x1', 'canto1:ossuary.x2', 'canto1:riptide.r1', 'canto1:warden_grotto.r1']);

/** ExplorationRoom.station_target: which marker the next beat of a live station uses. */
export function stationTarget(station: Station): string {
  if (station.input === undefined || station.started !== true) return 'stations';
  const beat = station.beats ?? 0;
  if (station.mechanism === 'echo') return (['relays', 'resonators', 'stations'] as const)[beat % 3] ?? 'stations';
  if (station.mechanism === 'bell') return (['resonators', 'relays', 'stations'] as const)[beat % 3] ?? 'stations';
  return beat % 2 === 0 ? 'relays' : 'stations';
}

/** The prompt and button `elapsed` ms after the view was drawn. */
export function stationCue(station: Station, room: string, elapsed: number): StationCue {
  const started = station.started === true;
  if (station.input === undefined) {
    const seconds = started ? Math.max(0, Math.ceil(((station.remaining_ms ?? 0) - elapsed) / 1000)) : 0;
    return {
      prompt: seconds > 0 ? 'ui.explore.ossuary_timer' : 'ui.explore.ossuary_ready',
      args: seconds > 0 ? [Math.floor(seconds / 60), seconds % 60] : [],
      button: started ? 'ui.explore.ossuary_finish' : 'ui.explore.ossuary_start',
      enabled: seconds === 0,
    };
  }
  const untilOpen = Math.ceil(((station.remaining_ms ?? 0) - elapsed) / 1000);
  const untilClose = Math.ceil(((station.window_ms ?? 0) - elapsed) / 1000);
  const mechanism = station.mechanism ?? 'water';
  const ready = started && untilOpen <= 0;
  let prompt = 'ui.explore.ossuary_ready';
  let args: number[] = [];
  if (started) {
    if (untilOpen > 0) {
      prompt = `ui.explore.ossuary_wait_${mechanism}`;
      args = [untilOpen];
    } else if (untilClose > 0) {
      prompt = 'ui.explore.ossuary_flow_open';
      args = [(station.beats ?? 0) + 1, station.total ?? 0, untilClose];
    } else prompt = 'ui.explore.ossuary_flow_missed';
  }
  let button: string;
  if (ready && untilClose <= 0) button = 'ui.explore.ossuary_flow_retry';
  else if (mechanism !== 'water') {
    const target = stationTarget(station);
    button = `ui.explore.ossuary_act_${mechanism}${target === 'resonators' ? '_resonator' : target === 'relays' ? '_relay' : ''}`;
  } else if (HAULING.has(room))
    button = (station.beats ?? 0) % 2 === 0 ? 'ui.explore.ossuary_haul' : 'ui.explore.ossuary_tie';
  else button = !started || (station.beats ?? 0) % 2 === 1 ? 'ui.explore.ossuary_valve' : 'ui.explore.ossuary_latch';
  return { prompt, args, button, enabled: !started || ready };
}
