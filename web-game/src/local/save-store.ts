// The local save in IndexedDB (#444, CONVENTIONS.md §6). Two slots: `current` and `previous`. Every write puts both in
// one transaction, so an interrupted or failed write leaves the earlier pair whole. Local saves never hold online
// credentials and the Java service has no way to accept one.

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

export type StorageProblem = 'unavailable' | 'full' | 'failed';

export class StorageError extends Error {
  constructor(
    readonly problem: StorageProblem,
    cause?: unknown,
  ) {
    super(`local save storage ${problem}`, { cause });
  }
}

const DB = 'luna-local';
const SLOTS = 'slots';

function problemOf(error: unknown): StorageProblem {
  return error instanceof DOMException && error.name === 'QuotaExceededError' ? 'full' : 'failed';
}

function done(request: IDBRequest): Promise<unknown> {
  return new Promise((resolve, reject) => {
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error ?? new Error('IndexedDB request failed'));
  });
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

export class SaveStore {
  private db: IDBDatabase | undefined;

  private async open(): Promise<IDBDatabase> {
    if (this.db) return this.db;
    if (typeof indexedDB === 'undefined') throw new StorageError('unavailable');
    try {
      const request = indexedDB.open(DB, 1);
      request.onupgradeneeded = () => request.result.createObjectStore(SLOTS);
      const db = (await done(request)) as IDBDatabase;
      // The browser can delete the database under us (site data cleared); the next call opens a new one.
      db.onclose = () => (this.db = undefined);
      db.onversionchange = () => {
        db.close();
        this.db = undefined;
      };
      this.db = db;
      return db;
    } catch (error) {
      throw new StorageError('unavailable', error);
    }
  }

  private async transaction<T>(mode: IDBTransactionMode, work: (slots: IDBObjectStore) => Promise<T>): Promise<T> {
    for (let attempt = 0; ; attempt++) {
      let tx: IDBTransaction;
      try {
        tx = (await this.open()).transaction(SLOTS, mode);
      } catch (error) {
        // A connection closed by a cleared site opens once more before the failure is reported.
        if (error instanceof DOMException && error.name === 'InvalidStateError' && attempt === 0) {
          this.db = undefined;
          continue;
        }
        throw error instanceof StorageError ? error : new StorageError('failed', error);
      }
      const finished = new Promise<void>((resolve, reject) => {
        tx.oncomplete = () => resolve();
        tx.onabort = () => reject(tx.error ?? new DOMException('aborted', 'AbortError'));
        tx.onerror = () => reject(tx.error ?? new Error('IndexedDB transaction failed'));
      });
      try {
        const value = await work(tx.objectStore(SLOTS));
        await finished;
        return value;
      } catch (error) {
        // Roll back anything the transaction already did, so a failed write never leaves half a pair.
        try {
          tx.abort();
        } catch {
          // Already finished or aborted by the browser.
        }
        await finished.catch(() => undefined);
        throw new StorageError(problemOf(error), error);
      }
    }
  }

  /** Both slots as stored. A slot that does not parse comes back as `unreadable` so it is never overwritten silently. */
  async read(): Promise<{ current: SaveRecord | 'unreadable' | null; previous: SaveRecord | null; raw: unknown }> {
    return this.transaction('readonly', async (slots) => {
      const [current, previous] = await Promise.all([done(slots.get('current')), done(slots.get('previous'))]);
      return {
        current: current === undefined ? null : (parseRecord(current) ?? 'unreadable'),
        previous: parseRecord(previous) ?? null,
        raw: current,
      };
    });
  }

  /**
   * Writes `record` as current. The old current becomes previous in the same transaction, unless `keepPrevious` (the
   * old current is unreadable: the last readable save stays in previous).
   */
  async write(record: SaveRecord, keepPrevious = false): Promise<void> {
    await this.transaction('readwrite', async (slots) => {
      if (!keepPrevious) {
        const old = parseRecord(await done(slots.get('current')));
        if (old && !sameFiles(old, record)) await done(slots.put(old, 'previous'));
      }
      await done(slots.put(record, 'current'));
    });
  }

  /**
   * Puts previous back as current. The current one, readable or not, becomes previous, so nothing is lost and the swap
   * can be undone.
   */
  async restorePrevious(): Promise<SaveRecord | null> {
    return this.transaction('readwrite', async (slots) => {
      const [current, previous] = await Promise.all([done(slots.get('current')), done(slots.get('previous'))]);
      const restored = parseRecord(previous);
      if (!restored) return null;
      await done(slots.put(restored, 'current'));
      if (current !== undefined) await done(slots.put(current, 'previous'));
      return restored;
    });
  }

  /**
   * Starts a new save. A readable current save moves to previous, so a reset can be undone once; an unreadable one is
   * dropped (it was offered for export) and the last readable save stays in previous.
   */
  async reset(): Promise<void> {
    await this.transaction('readwrite', async (slots) => {
      const current: unknown = await done(slots.get('current'));
      if (parseRecord(current)) await done(slots.put(current, 'previous'));
      await done(slots.delete('current'));
    });
  }
}

function sameFiles(a: SaveRecord, b: SaveRecord): boolean {
  return JSON.stringify(a.files) === JSON.stringify(b.files);
}
