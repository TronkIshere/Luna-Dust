// Presentation of authoritative events (#445). The rules reply with the events of one command and the view after it;
// the timeline shows those events one by one, then the view. It never sends commands and never changes the view: a
// skip, a hidden tab or the next reply only shortens what is shown, the state shown at the end is always the reply's.

export interface WireEvent {
  readonly type: string;
  readonly [field: string]: unknown;
}

/** How long one event stays on screen before the next, in ms. */
export function beat(event: WireEvent, fast: boolean): number {
  const base =
    event.type === 'action_resolved' || event.type === 'battle_started' || event.type === 'expedition_ended'
      ? 520
      : event.type === 'turn_started' || event.type === 'round_started' || event.type === 'round_ended'
        ? 140
        : 260;
  return fast ? Math.round(base / 4) : base;
}

export class Timeline {
  private current: { skip: () => void } | null = null;

  /** True while events are being shown. */
  get playing(): boolean {
    return this.current !== null;
  }

  /** Shows the remaining events of the current reply at once. */
  skip(): void {
    this.current?.skip();
  }

  /**
   * Shows `events` in order through `show`, waiting `beat` between them, then calls `done` once. A call while another
   * reply is still showing fast-forwards that one first, so events are always shown whole and in sequence.
   */
  async play(
    events: readonly WireEvent[],
    show: (event: WireEvent) => void,
    options: { fast: boolean; hidden: () => boolean; signal: AbortSignal },
  ): Promise<void> {
    this.skip();
    // An object, so the flag set by skip() is read fresh inside the loop.
    const state: { skipped: boolean; wake: (() => void) | null } = { skipped: false, wake: null };
    const entry = {
      skip: () => {
        state.skipped = true;
        state.wake?.();
      },
    };
    this.current = entry;
    const stop = () => entry.skip();
    options.signal.addEventListener('abort', stop, { once: true });
    try {
      for (const event of events) {
        show(event);
        if (state.skipped || options.hidden() || options.signal.aborted) continue;
        await new Promise<void>((resolve) => {
          const timer = setTimeout(resolve, beat(event, options.fast));
          state.wake = () => {
            clearTimeout(timer);
            resolve();
          };
        });
        state.wake = null;
      }
    } finally {
      options.signal.removeEventListener('abort', stop);
      if (this.current === entry) this.current = null;
    }
  }
}
