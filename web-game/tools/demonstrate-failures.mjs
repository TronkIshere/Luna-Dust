// Deliberate failure demonstrations (#442 AC7, AC9, AC12). Each case plants one defect in a copy of the source,
// builds it to dist-mutant/, and runs the e2e scenarios that guard it: they must fail for the stated reason. The
// source is restored afterwards; the normal `npm run e2e` run is the passing run after the revert.
import { execFileSync, spawnSync } from 'node:child_process';
import { readFileSync, writeFileSync } from 'node:fs';
import { join, resolve } from 'node:path';

const OUT = resolve(process.argv[2] ?? 'results');
const CASES = [
  {
    name: 'skip-response-validation',
    ac: 'AC7',
    file: 'src/shared/api.ts',
    from: 'const value = call.parse(reply.body);',
    to: 'const value = (call.parse(reply.body) ?? reply.body) as T;',
    scenarios: ['sign-in', 'lost-response', 'invalid-response'],
    expect: 'invalid-response',
  },
  {
    name: 'listener-outlives-screen',
    ac: 'AC9',
    file: 'src/features/guild/guild-screen.ts',
    from: "onAction('ui_cancel', () => go('title'), signal);",
    to: "onAction('ui_cancel', () => go('title'), new AbortController().signal);",
    scenarios: ['sign-in', 'lost-response', 'lifecycle'],
    expect: 'lifecycle',
  },
  {
    name: 'new-idempotency-key-per-attempt',
    ac: 'AC12',
    file: 'src/shared/api.ts',
    from: "headers['Idempotency-Key'] = key;",
    to: "headers['Idempotency-Key'] = crypto.randomUUID();",
    scenarios: ['sign-in', 'lost-response'],
    expect: 'lost-response',
  },
];

const npx = process.platform === 'win32' ? 'npx.cmd' : 'npx';
const summary = [];
for (const c of CASES) {
  const original = readFileSync(c.file, 'utf8');
  if (!original.includes(c.from)) throw new Error(`${c.file} no longer contains: ${c.from}`);
  try {
    writeFileSync(c.file, original.replace(c.from, c.to));
    execFileSync(npx, ['vite', 'build', '--outDir', 'dist-mutant', '--emptyOutDir', '--logLevel', 'error'], {
      stdio: 'inherit',
      shell: true,
    });
  } finally {
    writeFileSync(c.file, original); // revert
  }
  const out = join(OUT, `mutant-${c.name}`);
  const run = spawnSync(
    process.execPath,
    ['tools/e2e.mjs', '--dist', 'dist-mutant', '--out', out, '--only', c.scenarios.join(',')],
    { encoding: 'utf8' },
  );
  const report = JSON.parse(readFileSync(join(out, 'e2e.json'), 'utf8'));
  const failure = report.scenarios[c.expect];
  const ok = run.status !== 0 && failure && !failure.pass;
  summary.push({
    case: c.name,
    ac: c.ac,
    file: c.file,
    change: { from: c.from, to: c.to },
    scenario: c.expect,
    failed_as_expected: ok,
    reason: failure?.reason,
  });
  console.log(`${ok ? 'FAILED AS EXPECTED' : 'NOT DETECTED'} ${c.name}: ${failure?.reason ?? 'scenario missing'}`);
}
writeFileSync(join(OUT, 'failure-demos.json'), JSON.stringify(summary, null, 1) + '\n');
process.exit(summary.every((s) => s.failed_as_expected) ? 0 : 1);
