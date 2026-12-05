// Publish and roll back browser builds (#454). A release is a copy of dist/ under RELEASES/<build id>; going live
// only rewrites RELEASES/current, so every earlier build stays servable (ADR-14). The history file records each switch.
//
//   node deploy/release.mjs publish [dist]   copy dist as its build id and make it live
//   node deploy/release.mjs rollback         make the previous live build live again
//   node deploy/release.mjs list             releases on disk, the live one marked
import {
  appendFileSync,
  cpSync,
  existsSync,
  mkdirSync,
  readFileSync,
  readdirSync,
  renameSync,
  writeFileSync,
} from 'node:fs';
import { join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const RELEASES = resolve(process.env.LUNA_RELEASES ?? 'deploy/releases');
const SAFE = /^[A-Za-z0-9._:-]{1,64}$/;

const live = () =>
  existsSync(join(RELEASES, 'current')) ? readFileSync(join(RELEASES, 'current'), 'utf8').trim() : '';
const history = () =>
  existsSync(join(RELEASES, 'history'))
    ? readFileSync(join(RELEASES, 'history'), 'utf8').split('\n').filter(Boolean)
    : [];

/** Atomic switch: write a temp file, then rename over current (a reader sees the old or the new id, never half). */
function point(build) {
  if (!existsSync(join(RELEASES, build, 'index.html'))) throw new Error(`release ${build} is not on disk`);
  const temp = join(RELEASES, `current.${process.pid}`);
  writeFileSync(temp, build + '\n');
  renameSync(temp, join(RELEASES, 'current'));
  appendFileSync(join(RELEASES, 'history'), build + '\n');
}

export function publish(dist = 'dist') {
  const { build } = JSON.parse(readFileSync(join(dist, 'version.json'), 'utf8'));
  // The build id is also the cache name in sw.js; ':' is fine there but not in a Windows directory name.
  const dir = String(build).replaceAll(':', '-');
  if (!SAFE.test(dir)) throw new Error(`unsafe build id ${build}`);
  mkdirSync(RELEASES, { recursive: true });
  if (!existsSync(join(RELEASES, dir))) cpSync(dist, join(RELEASES, dir), { recursive: true });
  point(dir);
  return dir;
}

export function rollback() {
  const now = live();
  const previous = history()
    .reverse()
    .find((b) => b !== now && existsSync(join(RELEASES, b, 'index.html')));
  if (!previous) throw new Error('no earlier release to roll back to');
  point(previous);
  return previous;
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  const [command, arg] = process.argv.slice(2);
  if (command === 'publish') console.log(`live: ${publish(arg)}`);
  else if (command === 'rollback') console.log(`live: ${rollback()}`);
  else if (command === 'list')
    for (const name of readdirSync(RELEASES).filter((n) => existsSync(join(RELEASES, n, 'index.html'))))
      console.log(`${name === live() ? '*' : ' '} ${name}`);
  else {
    console.error('usage: node deploy/release.mjs publish [dist] | rollback | list');
    process.exit(2);
  }
}
