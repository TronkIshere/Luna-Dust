// The single-player save (#444, CONVENTIONS.md §6), kept per account by the service (#503, D-71: /saves/v1). Two
// slots: `current` and `previous`, always written together with the revision they were read at, so an interrupted
// write leaves the earlier pair whole and a save changed on another device is refused, never overwritten.
import type { ApiClient } from '../shared/api';

export const SAVE_FORMAT = 'luna-local-save';
/** Save version 1: the browser snapshot of the desktop save directory (Java `p3-local-settlement-v1` and cursors). */
export const SAVE_VERSION = 1;

/** The save directory: file name → text, as the rules write it. */
export type SaveFiles = Record<string, string>;

export interface SaveRecord {
  readonly format: typeof SAVE_FORMAT;
  readonly save: number;
  readonly packs: string;
  readonly build: string;
  readonly savedAt: string;
  readonly files: SaveFiles;
  /** The run in progress: the save before `start_run`, every envelope since, and the last reply (for the replay check). */
  readonly run: {
    readonly base: SaveFiles;
    readonly journal: readonly string[];
    readonly times?: readonly number[];
    readonly last: string;
  } | null;
}

export type StorageProblem = 'unavailable' | 'full' | 'failed' | 'conflict';

export class StorageError extends Error {
  constructor(
    readonly problem: StorageProblem,
    cause?: unknown,
  ) {
    super(`save storage ${problem}`, { cause });
  }
}

/** A file a person picked or a slot read back: accept only the documented shape. */
export function parseRecord(value: unknown): SaveRecord | undefined {
  if (typeof value !== 'object' || value === null) return undefined;
  const r = value as Partial<Record<keyof SaveRecord, unknown>>;
  const files = (v: unknown): v is SaveFiles =>
    typeof v === 'object' && v !== null && Object.values(v).every((text) => typeof text === 'string');
  const run = r.run as { base?: unknown; journal?: unknown; times?: unknown; last?: unknown } | null | undefined;
  const runOk =
    run === null ||
    (typeof run === 'object' &&
      files(run.base) &&
      Array.isArray(run.journal) &&
      run.journal.every((e) => typeof e === 'string') &&
      (run.times === undefined || (Array.isArray(run.times) && run.times.every((n) => typeof n === 'number'))) &&
      typeof run.last === 'string');
  if (
    r.format !== SAVE_FORMAT ||
    typeof r.save !== 'number' ||
    !Number.isInteger(r.save) ||
    typeof r.packs !== 'string' ||
    typeof r.build !== 'string' ||
    typeof r.savedAt !== 'string' ||
    !files(r.files) ||
    !runOk
  )
    return undefined;
  return value as SaveRecord;
}

/** A slot's text as the service holds it: a record, or (unreadable) whatever was stored. */
function decode(text: unknown): unknown {
  if (typeof text !== 'string') return undefined;
  try {
    return JSON.parse(text) as unknown;
  } catch {
    return text;
  }
}

const encode = (value: unknown): string | null => (value === undefined ? null : JSON.stringify(value));

export class SaveStore {
  private revision: number | undefined;
  private current: unknown;
  private previous: unknown;

  constructor(private readonly api: ApiClient) {}

  private async load(): Promise<void> {
    const got = await this.api.request({
      method: 'GET',
      path: '/saves/v1',
      parse: (body) => {
        const b = body as { revision?: unknown; current?: unknown; previous?: unknown } | null;
        return b && typeof b.revision === 'number' ? b : undefined;
      },
    });
    if (!got.ok) throw failure(got.failure);
    this.revision = got.value.revision as number;
    this.current = decode(got.value.current);
    this.previous = decode(got.value.previous);
  }

  /** Writes both slots at the revision they were read at. */
  private async put(current: unknown, previous: unknown): Promise<void> {
    if (this.revision === undefined) await this.load();
    const sent = await this.api.request({
      method: 'PUT',
      path: '/saves/v1',
      idempotent: true,
      body: { revision: this.revision, current: encode(current), previous: encode(previous) },
      parse: (body) => {
        const revision = (body as { revision?: unknown } | null)?.revision;
        return typeof revision === 'number' ? revision : undefined;
      },
    });
    if (!sent.ok) {
      // A write with no definite answer may have landed: read the revision again before the next one.
      if (sent.failure.kind !== 'rejected') this.revision = undefined;
      throw failure(sent.failure);
    }
    this.revision = sent.value;
    this.current = current;
    this.previous = previous;
  }

  /** Both slots as stored. A slot that does not parse comes back as `unreadable` so it is never overwritten silently. */
  async read(): Promise<{ current: SaveRecord | 'unreadable' | null; previous: SaveRecord | null; raw: unknown }> {
    await this.load();
    return {
      current: this.current === undefined ? null : (parseRecord(this.current) ?? 'unreadable'),
      previous: parseRecord(this.previous) ?? null,
      raw: this.current,
    };
  }

  /**
   * Writes `record` as current. The old current becomes previous in the same write, unless `keepPrevious` (the
   * old current is unreadable: the last readable save stays in previous).
   */
  async write(record: SaveRecord, keepPrevious = false): Promise<void> {
    if (this.revision === undefined) await this.load();
    const old = parseRecord(this.current);
    const previous = !keepPrevious && old && !sameFiles(old, record) ? old : this.previous;
    await this.put(record, previous);
  }

  /**
   * Puts previous back as current. The current one, readable or not, becomes previous, so nothing is lost and the swap
   * can be undone.
   */
  async restorePrevious(): Promise<SaveRecord | null> {
    await this.load();
    const restored = parseRecord(this.previous);
    if (!restored) return null;
    await this.put(restored, this.current);
    return restored;
  }

  /**
   * Starts a new save. A readable current save moves to previous, so a reset can be undone once; an unreadable one is
   * dropped (it was offered for export) and the last readable save stays in previous.
   */
  async reset(): Promise<void> {
    await this.load();
    await this.put(undefined, parseRecord(this.current) ? this.current : this.previous);
  }
}

function failure(f: { kind: string; status?: number; code?: string }): StorageError {
  // A write whose every attempt went unanswered (unknown_outcome) is a service out of reach, as a failed read is.
  if (['unauthorized', 'unavailable', 'unknown_outcome', 'aborted'].includes(f.kind))
    return new StorageError('unavailable');
  if ('code' in f && f.code === 'save_conflict') return new StorageError('conflict');
  if ('code' in f && f.code === 'save_too_large') return new StorageError('full');
  return new StorageError('failed');
}

function sameFiles(a: SaveRecord, b: SaveRecord): boolean {
  return JSON.stringify(a.files) === JSON.stringify(b.files);
}
