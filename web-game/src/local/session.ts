// The browser's local session (#444): the same wire v2 envelopes the Godot LocalSession posts to the Java process,
// answered by the rules Worker. It owns the save while open (a Web Lock keeps a second tab out) and writes every
// change to IndexedDB. A storage failure never stops play; it is reported so the player can export.
import { parseRecord, SAVE_FORMAT, SAVE_VERSION, SaveStore, StorageError } from './save-store';
import type { SaveFiles, SaveRecord, StorageProblem } from './save-store';
import type { Opened, Presented, RunJournal, Sent, WorkerCall, WorkerReply, WorkerRequest } from './protocol';

export interface LocalManifest {
  readonly rules: string;
  readonly pack: string;
  readonly packs: string;
  /** Test seed (`?seed=` in the page URL), as LUNADUST_TEST_SEED on desktop; absent in play: seeds come from the save. */
  readonly seed?: number;
  /** Review layout (`?layout=` with a test seed), as `-Dlunadust.review.cantoLayout` on desktop. */
  readonly layout?: number;
}

export type OpenFailure =
  | { kind: 'unsupported' }
  | { kind: 'busy' }
  | { kind: 'newer_save'; save: number }
  | { kind: 'unreadable'; detail: string }
  | { kind: 'runtime_failed'; detail: string };

const VERSIONS = { contract: 'v2', rules: 'p3', content: 'p3' } as const;
const LOCK = 'luna-local-save';

/** A Worker running the rules, one request at a time. */
class RulesWorker {
  private readonly worker = new Worker(new URL('./rules.worker.ts', import.meta.url), { type: 'module' });
  private next = 0;
  private readonly pending = new Map<
    number,
    { resolve: (v: Opened | Sent | Presented) => void; reject: (e: Error) => void }
  >();

  constructor() {
    this.worker.onmessage = (event: MessageEvent<WorkerReply>) => {
      const reply = event.data;
      const waiting = this.pending.get(reply.id);
      this.pending.delete(reply.id);
      if (reply.ok) waiting?.resolve(reply.value);
      else waiting?.reject(new Error(reply.error));
    };
    this.worker.onerror = (event) => {
      for (const waiting of this.pending.values()) waiting.reject(new Error(event.message || 'rules worker failed'));
      this.pending.clear();
    };
  }

  call<T extends Opened | Sent | Presented>(request: WorkerCall): Promise<T> {
    const id = ++this.next;
    return new Promise<T>((resolve, reject) => {
      this.pending.set(id, { resolve: resolve as (v: Opened | Sent | Presented) => void, reject });
      this.worker.postMessage({ ...request, id } satisfies WorkerRequest);
    });
  }

  terminate(): void {
    this.worker.terminate();
    for (const waiting of this.pending.values()) waiting.reject(new Error('closed'));
    this.pending.clear();
  }
}

export function localSupported(): boolean {
  return typeof Worker !== 'undefined' && 'locks' in navigator;
}

/** Holds the save's Web Lock until `release`; null when another tab has it. */
async function takeLock(): Promise<(() => void) | null> {
  return new Promise((resolve) => {
    void navigator.locks.request(LOCK, { ifAvailable: true }, (lock) => {
      if (!lock) {
        resolve(null);
        return undefined;
      }
      return new Promise<void>((release) => resolve(release));
    });
  });
}

export class LocalGame {
  storageProblem: StorageProblem | null;
  private run: RunJournal | null;
  private files: SaveFiles;
  private readonly revisions = new Map<string, number>();
  private writing: Promise<void> = Promise.resolve();
  private listeners = new Set<() => void>();
  private closed = false;
  private readonly storageOff: boolean;

  private constructor(
    private readonly worker: RulesWorker,
    readonly store: SaveStore,
    private readonly manifest: LocalManifest,
    private readonly release: () => void,
    opened: Opened,
    run: RunJournal | null,
    storageProblem: StorageProblem | null,
    readonly lostRun: boolean,
  ) {
    this.files = opened.files;
    this.run = opened.resumed === null ? null : run;
    this.storageProblem = storageProblem;
    this.storageOff = storageProblem !== null;
    this.resumed = opened.resumed === null ? null : (JSON.parse(opened.resumed) as Reply);
    if (this.resumed?.session_id && typeof this.resumed.revision === 'number')
      this.revisions.set(this.resumed.session_id, this.resumed.revision);
  }

  /** The last reply of the run in progress, when one was resumed. */
  readonly resumed: Reply | null;

  static async open(
    manifest: LocalManifest,
  ): Promise<{ ok: true; game: LocalGame } | { ok: false; failure: OpenFailure; store: SaveStore }> {
    const store = new SaveStore();
    if (!localSupported()) return { ok: false, failure: { kind: 'unsupported' }, store };
    const release = await takeLock();
    if (!release) return { ok: false, failure: { kind: 'busy' }, store };
    let record: SaveRecord | null = null;
    let storageProblem: StorageProblem | null = null;
    try {
      const slots = await store.read();
      if (slots.current === 'unreadable') {
        release();
        return { ok: false, failure: { kind: 'unreadable', detail: 'not a Luna Dust save' }, store };
      }
      record = slots.current;
    } catch (error) {
      // No storage (blocked, private mode): play from an empty save and say so.
      storageProblem = error instanceof StorageError ? error.problem : 'failed';
    }
    if (record && record.save > SAVE_VERSION) {
      release();
      return { ok: false, failure: { kind: 'newer_save', save: record.save }, store };
    }
    const worker = new RulesWorker();
    try {
      const opened = await worker.call<Opened>({
        op: 'open',
        rules: manifest.rules,
        pack: manifest.pack,
        seed: manifest.seed ?? -1,
        ...(manifest.layout ? { layout: manifest.layout } : {}),
        files: record?.files ?? {},
        run: record?.run ?? null,
      });
      const game = new LocalGame(
        worker,
        store,
        manifest,
        release,
        opened,
        record?.run ?? null,
        storageProblem,
        opened.lostRun,
      );
      if (opened.lostRun) game.persist();
      return { ok: true, game };
    } catch (error) {
      worker.terminate();
      release();
      const detail = String(error).slice(0, 200);
      return record
        ? { ok: false, failure: { kind: 'unreadable', detail }, store }
        : { ok: false, failure: { kind: 'runtime_failed', detail }, store };
    }
  }

  onStorageChange(listener: () => void, signal: AbortSignal): void {
    this.listeners.add(listener);
    signal.addEventListener('abort', () => this.listeners.delete(listener), { once: true });
  }

  async query(query: Record<string, unknown>): Promise<Reply> {
    const at = this.testClock.shift();
    const sent = await this.worker.call<Sent>({
      op: 'send',
      ...(at === undefined ? {} : { at }),
      envelope: JSON.stringify({
        type: 'query_request',
        session_id: 'sanctuary',
        versions: VERSIONS,
        request_id: 'q',
        query,
      }),
    });
    const reply = JSON.parse(sent.reply) as Reply;
    // Hub commands (recruit, dismiss, rest) are expected at the revision the Sanctuary view was read at.
    if (typeof reply.revision === 'number') this.revisions.set('sanctuary', reply.revision);
    return reply;
  }

  /** The presentation metadata (equipment, dossiers) of a session at a revision; empty when it moved on. */
  async presentation(session: string, revision: number): Promise<Record<string, unknown>> {
    const got = await this.worker.call<Presented>({ op: 'presentation', session, revision });
    const parsed = JSON.parse(got.presentation) as { metadata?: Record<string, unknown> };
    return parsed.metadata ?? {};
  }

  /** Test hook: Ossuary clock times (ms) for the next commands, as recorded in a baseline trace. */
  testClock: number[] = [];

  async command(session: string, command: Record<string, unknown>): Promise<Reply> {
    const revision = this.revisions.get(session) ?? 0;
    const key = `${session}-${String(revision)}`;
    const sent = await this.worker.call<Sent>({
      op: 'send',
      envelope: JSON.stringify({
        type: 'command_request',
        session_id: session,
        versions: VERSIONS,
        request_id: key,
        idempotency_key: key,
        expected_revision: revision,
        command,
      }),
    });
    const reply = JSON.parse(sent.reply) as Reply;
    if (typeof reply.revision === 'number') this.revisions.set(session, reply.revision);
    if (sent.files) this.files = sent.files;
    this.run = sent.run;
    if (sent.files || sent.journalChanged) this.persist();
    return reply;
  }

  /** The save as a file the player can keep: the same record IndexedDB holds. */
  exportRecord(): SaveRecord {
    return this.record();
  }

  /** Resolves when every write so far has been tried. */
  settled(): Promise<void> {
    return this.writing;
  }

  close(): void {
    if (this.closed) return;
    this.closed = true;
    this.worker.terminate();
    void this.writing.finally(() => this.release());
  }

  private record(): SaveRecord {
    return {
      format: SAVE_FORMAT,
      save: SAVE_VERSION,
      packs: this.manifest.packs,
      build: __LUNA_BUILD__,
      savedAt: new Date().toISOString(),
      files: this.files,
      run: this.run,
    };
  }

  private persist(): void {
    // The stored save could not be read when this session opened: writing now could push it out of both slots.
    if (this.storageOff) return;
    const record = this.record();
    this.writing = this.writing.then(async () => {
      let problem: StorageProblem | null = null;
      try {
        await this.store.write(record);
      } catch (error) {
        problem = error instanceof StorageError ? error.problem : 'failed';
      }
      if (problem !== this.storageProblem) {
        this.storageProblem = problem;
        for (const listener of this.listeners) listener();
      }
    });
  }
}

export interface Reply {
  readonly type: string;
  readonly session_id?: string;
  readonly revision?: number;
  readonly code?: string;
  readonly error?: { readonly code?: string; readonly reason?: string };
  readonly events?: readonly Record<string, unknown>[];
  readonly view?: Record<string, unknown>;
}

/** Why a reply was refused, as ranked_combat.gd reads it: the rule's reason, else the error code. */
export const refusal = (reply: Reply): string => reply.code ?? reply.error?.reason ?? reply.error?.code ?? reply.type;

export type ImportResult = { ok: true } | { ok: false; reason: 'not_a_save' | 'newer_save' | 'unreadable' | 'storage' };

/**
 * Reads a save file a person picked: a browser export, or a desktop `settlements-v1.json` (the Java file itself).
 * It is opened in a throwaway Worker first; only a save the rules can read replaces the current one, which becomes
 * previous.
 */
export async function importSave(text: string, manifest: LocalManifest, store: SaveStore): Promise<ImportResult> {
  let value: unknown;
  try {
    value = JSON.parse(text);
  } catch {
    return { ok: false, reason: 'not_a_save' };
  }
  let record = parseRecord(value);
  if (
    !record &&
    typeof value === 'object' &&
    value !== null &&
    (value as { format?: unknown }).format === 'p3-local-settlement-v1'
  ) {
    record = {
      format: SAVE_FORMAT,
      save: SAVE_VERSION,
      packs: manifest.packs,
      build: __LUNA_BUILD__,
      savedAt: new Date().toISOString(),
      files: { 'settlements-v1.json': text },
      run: null,
    };
  }
  if (!record) return { ok: false, reason: 'not_a_save' };
  if (record.save > SAVE_VERSION) return { ok: false, reason: 'newer_save' };
  const worker = new RulesWorker();
  try {
    await worker.call<Opened>({
      op: 'open',
      rules: manifest.rules,
      pack: manifest.pack,
      seed: -1,
      files: record.files,
      run: null,
    });
    const check = await worker.call<Sent>({
      op: 'send',
      envelope: JSON.stringify({
        type: 'query_request',
        session_id: 'sanctuary',
        versions: VERSIONS,
        request_id: 'q',
        query: { type: 'get_sanctuary' },
      }),
    });
    if ((JSON.parse(check.reply) as Reply).type !== 'view_result') return { ok: false, reason: 'unreadable' };
  } catch {
    return { ok: false, reason: 'unreadable' };
  } finally {
    worker.terminate();
  }
  try {
    await store.write({ ...record, run: null, savedAt: new Date().toISOString() });
    return { ok: true };
  } catch {
    return { ok: false, reason: 'storage' };
  }
}

export function saveFileName(record: SaveRecord): string {
  return `luna-dust-save-${record.savedAt.slice(0, 19).replace(/[:T]/g, '-')}.json`;
}
