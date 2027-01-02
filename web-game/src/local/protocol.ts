// Messages between the page and the local rules Worker.
import type { SaveFiles } from './save-store';

export interface RunJournal {
  readonly base: SaveFiles;
  readonly journal: readonly string[];
  /** The Ossuary clock (ms) each journal entry was answered at; absent in saves from before #445. */
  readonly times?: readonly number[];
  readonly last: string;
}

export type WorkerCall =
  | { op: 'open'; rules: string; pack: string; seed: number; layout?: number; files: SaveFiles; run: RunJournal | null }
  | { op: 'send'; envelope: string; at?: number }
  | { op: 'presentation'; session: string; revision: number; skill: string; target: string };

export type WorkerRequest = WorkerCall & { id: number };

export interface Opened {
  readonly hash: string;
  readonly files: SaveFiles;
  /** The last reply of a resumed run, or null when no run was resumed. */
  readonly resumed: string | null;
  /** A run was in progress but could not be rebuilt; the last settled save opened instead. */
  readonly lostRun: boolean;
}

export interface Sent {
  readonly reply: string;
  /** The save directory after the request, or null when it did not change. */
  readonly files: SaveFiles | null;
  readonly run: RunJournal | null;
  readonly journalChanged: boolean;
}

/** Presentation metadata as JSON; it changes nothing, so it is not journaled or saved. */
export interface Presented {
  readonly presentation: string;
}

export type WorkerReply =
  { id: number; ok: true; value: Opened | Sent | Presented } | { id: number; ok: false; error: string };
