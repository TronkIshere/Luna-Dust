// Checks the Ossuary station countdown of the expedition surface (src/play/station.ts, #445) against the rules: at
// each moment the page would offer the station's button enabled or disabled, the TeaVM bundle (the same one the
// Worker runs) must accept or refuse that command. Timed stations exist only on the review layouts 5–12 (the
// shipped direct route has none), so the check runs layout 5 (timed steps) and layout 7 (live stations).
// Usage: npm run rules && node tools/station-check.mjs [--out file]
import { readFileSync, writeFileSync } from 'node:fs';
import { join, resolve } from 'node:path';
import { pathToFileURL } from 'node:url';
import { packFiles } from './pack.mjs';
import { stationCue } from '../src/play/station.ts';

const repo = resolve(import.meta.dirname, '../..');
const out = process.argv.includes('--out') ? process.argv[process.argv.indexOf('--out') + 1] : null;
const rules = await import(pathToFileURL(resolve(import.meta.dirname, '../rules/target/js/rules.js')).href);
for (const file of packFiles(repo)) rules.putFile(`/pkg/${file}`, readFileSync(join(repo, file), 'utf8'));
const versions = { contract: 'v2', rules: 'p3', content: 'p3' };

function run(layout) {
  rules.setCantoLayout(layout);
  rules.start(11);
  let revision = 0;
  let clock = 1_000_000;
  const session = `station-${String(layout)}`;
  const send = (command) => {
    rules.setClock(clock);
    const reply = JSON.parse(
      rules.reply(
        JSON.stringify({
          type: 'command_request',
          session_id: session,
          versions,
          request_id: `r${String(revision)}-${String(clock)}`,
          idempotency_key: `k${String(revision)}-${String(clock)}`,
          expected_revision: revision,
          command,
        }),
      ),
    );
    if (reply.type === 'command_result') revision = reply.revision;
    return reply;
  };
  let reply = send({
    type: 'start_run',
    scenario_id: 'canto1:quest_ruins_well',
    tier: 'easy',
    party_ids: ['knight_1', 'rogue_2', 'barber_surgeon_3', 'dustreader_4'],
  });
  const checks = [];
  // Probe each station state at chosen moments: the cue's verdict, then what the rules do with the command.
  for (let probe = 0; probe < 8; probe++) {
    const expedition = reply.view?.expedition ?? {};
    const station = expedition.ossuary_station;
    if (!station) break;
    const room = expedition.room_template;
    const command = {
      type: 'interact',
      member_id: 'knight_1',
      supply_id: station.input ?? 'ossuary_operation', // as src/play/expedition.ts
    };
    const drawn = clock;
    // Moments: just after drawing, and just after the station opens. The first started live station is also
    // probed after its window has closed (a missed window: the page offers Try again).
    const missed = probe === 1 && station.input !== undefined && station.started === true;
    const moments = missed ? [0, (station.window_ms ?? 0) + 1] : [0, (station.remaining_ms ?? 0) + 1];
    for (const elapsed of moments) {
      clock = drawn + elapsed;
      const cue = stationCue(station, room, elapsed);
      const before = revision;
      const answer = send(command);
      const accepted = answer.type === 'command_result';
      checks.push({
        room,
        started: station.started === true,
        elapsed_ms: elapsed,
        cue_enabled: cue.enabled,
        button: cue.button,
        rules_accepted: accepted,
        agree: cue.enabled === accepted,
        ...(accepted ? {} : { reason: answer.error?.reason, revision_kept: revision === before }),
      });
      if (accepted) {
        reply = answer;
        break;
      }
    }
  }
  return { layout, checks };
}

const results = [run(5), run(7)];
const disagreements = results.flatMap((r) => r.checks.filter((c) => !c.agree));
const refusedChanged = results.flatMap((r) => r.checks.filter((c) => c.revision_kept === false));
const report = { results, pass: disagreements.length === 0 && refusedChanged.length === 0 };
if (out) writeFileSync(out, `${JSON.stringify(report, null, 1)}\n`);
for (const { layout, checks } of results)
  console.log(
    `layout ${String(layout)}: ${String(checks.length)} probes, ${String(checks.filter((c) => c.agree).length)} agree`,
  );
console.log(report.pass ? 'PASS station check' : 'FAIL station check');
process.exit(report.pass ? 0 : 1);
