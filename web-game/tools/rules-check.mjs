// Golden-outcome check of the TeaVM-compiled local rules (#444 AC3), run in Node on the same bundle the Worker loads.
// Replays the P15 parity baseline traces through the JVM replay code and checks the save snapshot round trip.
// usage: node tools/rules-check.mjs [--out results]
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { pathToFileURL } from 'node:url';
import { packFiles } from './pack.mjs';

const repo = join(import.meta.dirname, '../..');
const out = process.argv.includes('--out') ? process.argv[process.argv.indexOf('--out') + 1] : 'results';
const bundle = join(import.meta.dirname, '../rules/target/js/rules.js');
const baseline = join(repo, 'docs/planning/phases/evidence/p15-baseline');
const files = packFiles(repo);

async function fresh(tag) {
  // A new module instance is a new Worker: an empty in-memory file system.
  const rules = await import(`${pathToFileURL(bundle).href}?${tag}`);
  for (const file of files) rules.putFile(`/pkg/${file}`, readFileSync(join(repo, file), 'utf8'));
  return rules;
}

const traces = [
  ...['seed-11', 'seed-29', 'seed-47', 'seed-65', 'seed-83', 'desperate-retreat'].map((name) => ({
    name: `expedition/${name}`,
    text: readFileSync(join(baseline, 'expedition', name, 'trace.json'), 'utf8'),
  })),
  ...readFileSync(join(baseline, 'campaign/campaign.jsonl'), 'utf8')
    .split('\n')
    .filter(Boolean)
    .map((text) => ({ name: `campaign/${JSON.parse(text).commands[0].scenario_id}`, text })),
];

const report = { bundle_bytes: readFileSync(bundle).length, replays: {} };
let rules = await fresh('replay');
report.content_hash = rules.start(11);
for (const { name, text } of traces) {
  const path = `/trace/${name.replace(/[/:]/g, '_')}.json`;
  rules.putFile(path, text);
  const started = performance.now();
  const result = rules.replay(path);
  const trace = JSON.parse(text);
  report.replays[name] = {
    result,
    ending: trace.ending,
    state_hash: trace.state_hash,
    ms: Math.round(performance.now() - started),
  };
}

// Save snapshot round trip: play seed 11's commands live (test-seed mode, as LUNADUST_TEST_SEED), export, restore
// into a new Worker. Player mode draws its seeds from the cursors in the save instead, so recorded moves would not fit.
const versions = { contract: 'v2', rules: 'p3', content: 'p3' };
const ask = (r, query) =>
  JSON.parse(
    r.reply(JSON.stringify({ type: 'query_request', session_id: 'sanctuary', versions, request_id: 'q', query })),
  );
const quest = JSON.parse(traces.find((t) => t.name === 'expedition/seed-11').text);
rules = await fresh('player');
rules.start(quest.seed);
let revision = 0;
for (const command of quest.commands) {
  const reply = JSON.parse(
    rules.reply(
      JSON.stringify({
        type: 'command_request',
        session_id: 'local',
        versions,
        request_id: `r-${revision}`,
        idempotency_key: `c-${revision}`,
        expected_revision: revision,
        command,
      }),
    ),
  );
  if (reply.type !== 'command_result') {
    report.player = { failed_at: revision, reply };
    break;
  }
  revision = reply.revision;
}
const snapshot = rules.saveFiles();
const before = ask(rules, { type: 'get_sanctuary' });
const restored = await fresh('restored');
restored.loadSave(snapshot);
restored.start(quest.seed);
const after = ask(restored, { type: 'get_sanctuary' });
const empty = await fresh('empty');
empty.start(quest.seed);
report.save = {
  files: Object.keys(JSON.parse(snapshot)),
  bytes: snapshot.length,
  receipts: JSON.parse(JSON.parse(snapshot)['settlements-v1.json']).receipts.length,
  restored_equal: JSON.stringify(before) === JSON.stringify(after),
  fresh_differs: JSON.stringify(ask(empty, { type: 'get_sanctuary' })) !== JSON.stringify(after),
};
// Player mode: seeds come from the cursor files in the save, as in the desktop runtime.
const player = await fresh('cursor');
player.start(-1);
player.reply(
  JSON.stringify({
    type: 'command_request',
    session_id: 'p',
    versions,
    request_id: 'p0',
    idempotency_key: 'p0',
    expected_revision: 0,
    command: quest.commands[0],
  }),
);
report.player_mode = { seed_cursor: JSON.parse(player.saveFiles())['canto-dungeon-v4-seeds'] };
let rejected = '';
try {
  restored.loadSave(JSON.stringify({ '../escape': '{}' }));
} catch (error) {
  rejected = String(error).slice(0, 120);
}
report.save.rejects_path_escape = rejected !== '';

const failures = [
  ...Object.entries(report.replays)
    .filter(([, r]) => r.result !== 'match')
    .map(([name, r]) => `${name}: ${r.result}`),
  ...(report.player ? [`player journey stopped at command ${report.player.failed_at}`] : []),
  ...(report.player_mode.seed_cursor === '1' ? [] : ['player mode did not advance its seed cursor']),
  ...(report.save.receipts === 1 ? [] : ['the journey did not settle one receipt']),
  ...(report.save.restored_equal ? [] : ['the restored Sanctuary differs']),
  ...(report.save.fresh_differs ? [] : ['a fresh save shows the same Sanctuary']),
  ...(report.save.rejects_path_escape ? [] : ['a snapshot entry outside /save was accepted']),
];
report.pass = failures.length === 0;
report.failures = failures;
mkdirSync(out, { recursive: true });
writeFileSync(join(out, 'rules-check.json'), `${JSON.stringify(report, null, 1)}\n`);
for (const [name, r] of Object.entries(report.replays))
  console.log(`${r.result === 'match' ? 'MATCH' : 'FAIL '} ${name} (${r.ms} ms)`);
console.log(report.pass ? 'PASS rules check' : `FAIL ${failures.join('; ')}`);
process.exit(report.pass ? 0 : 1);
