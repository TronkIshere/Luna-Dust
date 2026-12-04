// Opens a desktop settlements-v1.json with the browser rules and reports counts only (no save content is printed).
import { readFileSync, readdirSync, statSync } from 'node:fs';
import { join, relative, sep } from 'node:path';
import { pathToFileURL } from 'node:url';
const [repo, bundle, save] = process.argv.slice(2);
const walk = (d) => readdirSync(d).flatMap((n) => statSync(join(d, n)).isDirectory() ? walk(join(d, n)) : [join(d, n)]);
const rules = await import(pathToFileURL(bundle).href);
for (const f of [...walk(join(repo, 'content')), join(repo, 'contracts/wire/schema.json')]) rules.putFile('/pkg/' + relative(repo, f).split(sep).join('/'), readFileSync(f, 'utf8'));
const text = readFileSync(save, 'utf8');
rules.putFile('/save/settlements-v1.json', text);
rules.start(11);
const view = JSON.parse(rules.reply(JSON.stringify({ type: 'query_request', session_id: 'sanctuary', request_id: 'q',
  versions: { contract: 'v2', rules: 'p3', content: 'p3' }, query: { type: 'get_sanctuary' } })));
const stored = JSON.parse(text);
console.log(JSON.stringify({ type: view.type, code: view.code ?? null, receipts: stored.receipts.length,
  roster: stored.company?.roster?.length ?? null, view_keys: Object.keys(view.view ?? {}).length }));
