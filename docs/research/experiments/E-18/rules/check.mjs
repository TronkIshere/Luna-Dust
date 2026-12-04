// Node check of the TeaVM-compiled rules: content hash, JVM replay parity, and save/restore across instances.
import { readFileSync, readdirSync, statSync } from 'node:fs';
import { join, relative, sep } from 'node:path';
import { pathToFileURL } from 'node:url';

const [repo, evidence, bundle] = process.argv.slice(2);
const walk = (dir) => readdirSync(dir).flatMap((name) => {
  const path = join(dir, name);
  return statSync(path).isDirectory() ? walk(path) : [path];
});
const packFiles = [...walk(join(repo, 'content')), join(repo, 'contracts/wire/schema.json')];

async function fresh(tag) {
  // A new module instance = a new tab/Worker with an empty in-memory file system.
  const rules = await import(pathToFileURL(bundle).href + '?' + tag);
  for (const file of packFiles) rules.putFile('/pkg/' + relative(repo, file).split(sep).join('/'), readFileSync(file, 'utf8'));
  return rules;
}

const out = {};
let rules = await fresh('a');
let started = performance.now();
out.content_hash = rules.start(11);
out.start_ms = Math.round(performance.now() - started);

out.replays = {};
for (const name of ['seed-11', 'seed-29', 'seed-47', 'seed-65', 'seed-83', 'desperate-retreat']) {
  rules.putFile('/trace/' + name + '.json', readFileSync(join(evidence, 'expedition', name, 'trace.json'), 'utf8'));
  started = performance.now();
  const result = rules.replay('/trace/' + name + '.json');
  const trace = JSON.parse(readFileSync(join(evidence, 'expedition', name, 'trace.json'), 'utf8'));
  out.replays[name] = { result, state_hash: trace.state_hash, ms: Math.round(performance.now() - started) };
}

// Persisted decision: play seed 11's commands against the live session (same envelopes as the Godot client sends).
const trace = JSON.parse(readFileSync(join(evidence, 'expedition', 'seed-11', 'trace.json'), 'utf8'));
const versions = { contract: 'v2', rules: 'p3', content: 'p3' };
let revision = 0;
let last;
started = performance.now();
for (const command of trace.commands) {
  last = JSON.parse(rules.reply(JSON.stringify({ type: 'command_request', session_id: 'browser', versions,
    request_id: 'r-' + revision, idempotency_key: 'c-' + revision, expected_revision: revision, command })));
  if (last.type !== 'command_result') { out.play = { failed_at: revision, last }; break; }
  revision = last.revision ?? revision + 1;
}
out.play_ms = Math.round(performance.now() - started);
out.final_ending = last?.view?.ending ?? last?.view?.result?.ending ?? null;
const hub = (r) => JSON.parse(r.reply(JSON.stringify({ type: 'query_request', session_id: 'sanctuary', versions,
  request_id: 'q', query: { type: 'get_sanctuary' } })));
const before = hub(rules);
const saved = rules.readFile('/save/settlements-v1.json');
out.save_bytes = saved.length;
out.save_format = JSON.parse(saved).format;
out.receipts = JSON.parse(saved).receipts.length;

// Restore into a fresh instance from the exported bytes (the browser keeps them in IndexedDB).
rules = await fresh('b');
rules.putFile('/save/settlements-v1.json', saved);
rules.start(11);
const after = hub(rules);
out.hub_query_type = before.type;
out.restored_equal = JSON.stringify(before) === JSON.stringify(after);
const empty = await fresh('c');
empty.start(11);
out.without_save_differs = JSON.stringify(hub(empty)) !== JSON.stringify(after);

// Player mode (negative seed): seeds come from the cursor files beside the save, as in the desktop runtime.
const player = await fresh('d');
player.start(-1);
const run = JSON.parse(player.reply(JSON.stringify({ type: 'command_request', session_id: 'player', versions,
  request_id: 'p-0', idempotency_key: 'p-0', expected_revision: 0, command: trace.commands[0] })));
out.player_mode = { first_command: run.type, seed_cursor: player.readFile('/save/canto-dungeon-v4-seeds') };
console.log(JSON.stringify(out, null, 1));
const failed = Object.values(out.replays).some((r) => r.result !== 'match') || out.final_ending !== trace.ending
  || !out.restored_equal || !out.without_save_differs || out.player_mode.seed_cursor !== '1';
process.exit(failed ? 1 : 0);
