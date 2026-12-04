// Compiles server/rules and server/runtime to rules/target/js/rules.js with TeaVM (ADR-14), through the server's
// Maven wrapper. Needs a JDK (21 or later) on PATH or JAVA_HOME.
import { spawnSync } from 'node:child_process';
import { join } from 'node:path';

const web = join(import.meta.dirname, '..');
const windows = process.platform === 'win32';
const wrapper = join(web, '../server', windows ? 'mvnw.cmd' : 'mvnw');
const args = ['-q', '-B', '-f', join(web, 'rules/pom.xml'), 'package'];
// A .cmd file only runs through the shell on Windows, so the command goes as one quoted string there.
const run = windows
  ? spawnSync([wrapper, ...args].map((part) => `"${part}"`).join(' '), { stdio: 'inherit', shell: true })
  : spawnSync(wrapper, args, { stdio: 'inherit' });
if (run.status !== 0) {
  console.error('rules build failed: TeaVM could not compile the Java rules');
  process.exit(run.status ?? 1);
}
