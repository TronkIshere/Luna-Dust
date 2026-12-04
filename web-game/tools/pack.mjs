// The files of the local rules package: what the Worker loads into /pkg and what the service worker pins.
import { readdirSync, statSync } from 'node:fs';
import { join, relative, sep } from 'node:path';

const walk = (dir) =>
  readdirSync(dir).flatMap((name) => {
    const path = join(dir, name);
    return statSync(path).isDirectory() ? walk(path) : [path];
  });

/** Repository-relative paths, with forward slashes: every content file plus the wire schema. */
export function packFiles(repo) {
  return [...walk(join(repo, 'content')), join(repo, 'contracts/wire/schema.json')]
    .map((path) => relative(repo, path).split(sep).join('/'))
    .sort();
}
