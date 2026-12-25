// The local rules runtime (#444): the TeaVM-compiled Java rules in a Worker, in place of the desktop's Java process.
// One request at a time, like the desktop loopback session. The page persists what this Worker reports.
import type { SaveFiles } from './save-store';
import type { Opened, Presented, RunJournal, Sent, WorkerReply, WorkerRequest } from './protocol';

interface Rules {
  putFile(path: string, text: string): void;
  loadSave(snapshot: string): void;
  saveFiles(): string;
  start(seed: number): string;
  reply(envelope: string): string;
  targetInfo(session: string, revision: number, skill: string, target: string): string;
  presentation(session: string, revision: number): string;
  setClock(ms: number): void;
  setCantoLayout(version: number): void;
}

/** -1 is player mode: seeds come from the cursor files in the save, as in the desktop runtime. */
let seed = -1;

let rules: Rules | undefined;
let files = '{}';
let run: RunJournal | null = null;

async function load(rulesUrl: string, packUrl: string): Promise<Rules> {
  const module = (await import(/* @vite-ignore */ new URL(rulesUrl, self.location.origin).href)) as Rules;
  const reply = await fetch(new URL(packUrl, self.location.origin));
  if (!reply.ok) throw new Error(`pack ${String(reply.status)}`);
  const pack = (await reply.json()) as Record<string, string>;
  for (const [path, text] of Object.entries(pack)) module.putFile(`/pkg/${path}`, text);
  return module;
}

function begin(module: Rules, snapshot: SaveFiles): string {
  module.loadSave(JSON.stringify(snapshot));
  const hash = module.start(seed);
  files = module.saveFiles();
  return hash;
}

/**
 * Opens the save. A run in progress is rebuilt by replaying its journal from the save taken before it started; it is
 * resumed only if the replay ends on the same reply and the same files. Otherwise the run is dropped and the last
 * settled save opens (a run that is not resumed never settles, so nothing is granted twice).
 */
function open(module: Rules, saved: SaveFiles, journal: RunJournal | null): Opened | Sent {
  if (journal) {
    const hash = begin(module, journal.base);
    let last = '';
    // Each command replays at the time it was first answered, so a timed Ossuary station resolves the same way.
    journal.journal.forEach((envelope, index) => {
      module.setClock(journal.times?.[index] ?? Date.now());
      last = module.reply(envelope);
    });
    const replayed = JSON.stringify(sorted(JSON.parse(module.saveFiles()) as SaveFiles));
    if (last === journal.last && replayed === JSON.stringify(sorted(saved))) {
      files = module.saveFiles();
      run = journal;
      return { hash, files: JSON.parse(files) as SaveFiles, resumed: last, lostRun: false };
    }
    run = null;
    return { hash: begin(module, saved), files: JSON.parse(files) as SaveFiles, resumed: null, lostRun: true };
  }
  run = null;
  return { hash: begin(module, saved), files: JSON.parse(files) as SaveFiles, resumed: null, lostRun: false };
}

function sorted(snapshot: SaveFiles): SaveFiles {
  return Object.fromEntries(Object.entries(snapshot).sort(([a], [b]) => (a < b ? -1 : a > b ? 1 : 0)));
}

function send(module: Rules, envelope: string, at: number): Opened | Sent {
  const message = JSON.parse(envelope) as { type?: string; command?: { type?: string } };
  const before = files;
  if (message.type === 'command_request' && message.command?.type === 'start_run') {
    run = { base: JSON.parse(files) as SaveFiles, journal: [], times: [], last: '' };
  }
  module.setClock(at);
  const reply = module.reply(envelope);
  files = module.saveFiles();
  if (run && message.type === 'command_request')
    run = { ...run, journal: [...run.journal, envelope], times: [...(run.times ?? []), at], last: reply };
  const ended = (JSON.parse(reply) as { view?: { ending?: unknown } }).view?.ending !== undefined;
  if (ended) run = null;
  return {
    reply,
    files: files === before ? null : (JSON.parse(files) as SaveFiles),
    run,
    journalChanged: message.type === 'command_request',
  };
}

self.onmessage = async (event: MessageEvent<WorkerRequest>) => {
  const request = event.data;
  try {
    let value: Opened | Sent | Presented;
    if (request.op === 'open') {
      rules ??= await load(request.rules, request.pack);
      seed = request.seed;
      rules.setCantoLayout(request.layout ?? 0);
      value = open(rules, request.files, request.run);
    } else if (!rules) {
      throw new Error('rules_not_started');
    } else if (request.op === 'presentation') {
      value = {
        presentation:
          request.skill && request.target
            ? rules.targetInfo(request.session, request.revision, request.skill, request.target)
            : rules.presentation(request.session, request.revision),
      };
    } else {
      value = send(rules, request.envelope, request.at ?? Date.now());
    }
    self.postMessage({ id: request.id, ok: true, value } satisfies WorkerReply);
  } catch (error) {
    self.postMessage({ id: request.id, ok: false, error: String(error).slice(0, 300) } satisfies WorkerReply);
  }
};
