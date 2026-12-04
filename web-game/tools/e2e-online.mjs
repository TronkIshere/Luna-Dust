// Two independent Chrome clients on the same Java service (#449): each signs up, enters the shared Sanctuary, sees the
// other, forms a party (invite, accept), readies two Wayfarers and embarks a co-op expedition. One client reloads
// mid-run (tokens live in memory, so it signs in again) and must rejoin the same run with the same legal actions.
// Both then take a Desperate Retreat and must see their own settlement once; the service must end the run and the
// party for both, with no extra command applied.
// Usage: npm run build && node tools/e2e-online.mjs [--out dir] [--only name]
// Env: LUNA_API (default http://127.0.0.1:18095), CHROME.
import { randomUUID } from 'node:crypto';
import { existsSync, mkdirSync, readFileSync, statSync, writeFileSync } from 'node:fs';
import { createServer, request as httpRequest } from 'node:http';
import { extname, join, resolve } from 'node:path';
import { chromium } from 'playwright-core';

const arg = (name) => (process.argv.includes(name) ? process.argv[process.argv.indexOf(name) + 1] : undefined);
const DIST = resolve('dist');
const OUT = resolve(arg('--out') ?? 'results');
const ONLY = arg('--only')?.split(',');
const API = new URL(process.env.LUNA_API ?? 'http://127.0.0.1:18095');
const CHROME = process.env.CHROME ?? 'C:/Program Files/Google/Chrome/Application/chrome.exe';
const PASSWORD = 'correct horse battery 7';
const TYPES = {
  '.html': 'text/html',
  '.js': 'text/javascript',
  '.css': 'text/css',
  '.json': 'application/json',
  '.png': 'image/png',
};
let requests = []; // every /api call, for counting the writes the clients sent

const server = createServer((req, res) => {
  if (req.url.startsWith('/api/')) {
    const chunks = [];
    req.on('data', (c) => chunks.push(c));
    req.on('end', () => {
      const body = Buffer.concat(chunks);
      requests.push({ method: req.method, path: req.url, key: req.headers['idempotency-key'], body: body.toString() });
      const upstream = httpRequest(
        {
          host: API.hostname,
          port: API.port,
          method: req.method,
          path: req.url.replace(/^\/api/, ''),
          headers: { ...req.headers, host: API.host },
        },
        (reply) => {
          res.writeHead(reply.statusCode, reply.headers);
          reply.pipe(res);
        },
      );
      upstream.on('error', () => res.writeHead(502).end());
      upstream.end(body);
    });
    return;
  }
  const path = decodeURIComponent(new URL(req.url, 'http://x').pathname);
  let file = join(DIST, path);
  if (!file.startsWith(DIST) || !existsSync(file) || statSync(file).isDirectory()) file = join(DIST, 'index.html');
  res.writeHead(200, {
    'Content-Type': TYPES[extname(file)] ?? 'application/octet-stream',
    'Cache-Control': 'no-cache',
  });
  res.end(readFileSync(file));
});
await new Promise((r) => server.listen(0, '127.0.0.1', r));
const ORIGIN = `http://127.0.0.1:${server.address().port}`;
const browser = await chromium.launch({ executablePath: CHROME });
const assert = (condition, message) => {
  if (!condition) throw new Error(message);
};

/** A client: its own browser context (no shared storage), signed in and standing in the Sanctuary. */
async function client(label, email, create) {
  const context = await browser.newContext({ viewport: { width: 1280, height: 900 } });
  const page = await context.newPage();
  const errors = [];
  page.on('pageerror', (e) => errors.push(e.message));
  await page.goto(`${ORIGIN}/`);
  await enter(page, email, create);
  return { label, page, context, errors, email };
}

async function enter(page, email, create) {
  await page.waitForFunction(() => document.body.dataset.route === 'title');
  await page.getByRole('button', { name: 'Online (Sanctuary)' }).click();
  await page.waitForFunction(() => document.body.dataset.route === 'sign-in');
  await page.fill('#email', email);
  await page.fill('#password', PASSWORD);
  await page.getByRole('button', { name: create ? 'Create account' : 'Sign in' }).click();
  await page.waitForFunction(() => document.body.dataset.route === 'guild', null, { timeout: 30000 });
  await page.click('#enter-sanctuary');
  await page.waitForFunction(() => document.body.dataset.route === 'sanctuary' && document.body.dataset.account, null, {
    timeout: 30000,
  });
}

const account = (c) => c.page.evaluate(() => document.body.dataset.account);
/** What a client can do now: the expedition's room, revision, mode and every offered command. */
const legal = (c) =>
  c.page.$eval('#run', (run) => ({
    mode: run.dataset.mode,
    room: run.dataset.room,
    revision: Number(run.dataset.revision),
    commands: [...run.querySelectorAll('[data-command]')].map((b) => b.dataset.command).sort(),
  }));
const settled = (c) =>
  c.page.waitForFunction(
    () => {
      const run = document.querySelector('#run');
      return run && run.dataset.revision !== '' && !run.querySelector('[data-presenting]');
    },
    null,
    { timeout: 30000 },
  );

const scenarios = {};
scenarios['coop-rejoin-retreat'] = async () => {
  requests = [];
  const tag = randomUUID().slice(0, 8);
  const a = await client('A', `web-coop-a-${tag}@example.test`, true);
  const b = await client('B', `web-coop-b-${tag}@example.test`, true);
  const [ida, idb] = [await account(a), await account(b)];
  // Presence: each sees the other on the street.
  await a.page.waitForSelector(`#players li[data-account="${idb}"]`, { timeout: 15000 });
  await b.page.waitForSelector(`#players li[data-account="${ida}"]`, { timeout: 15000 });
  // Party: A invites, B accepts; both show the party.
  await a.page.click(`[data-invite="${idb}"]`);
  await b.page.waitForSelector('#accept-invite', { timeout: 15000 });
  await b.page.click('#accept-invite');
  for (const c of [a, b])
    await c.page.waitForFunction(() => document.body.dataset.party === 'forming', null, { timeout: 15000 });
  // Ready: two Wayfarers each; then the leader embarks.
  for (const c of [a, b]) {
    await c.page.waitForSelector('[data-roster]');
    for (const index of [0, 1]) await c.page.locator('[data-roster]').nth(index).check();
    await c.page.click('#coop-ready');
    await c.page.waitForFunction(() => Number(document.body.dataset.coopReady ?? 0) >= 1, null, { timeout: 15000 });
  }
  await a.page.waitForSelector('#coop-embark');
  await a.page.selectOption('#coop-route', 'expedition');
  await a.page.click('#coop-embark');
  for (const c of [a, b]) {
    await c.page.waitForSelector('#run', { timeout: 30000 });
    await settled(c);
  }
  const before = { a: await legal(a), b: await legal(b) };
  assert(
    before.a.mode === 'exploration' && before.b.mode === 'exploration',
    `not exploring: ${JSON.stringify(before)}`,
  );
  // Rejoin: B reloads (the session tokens are gone), signs in again and must land in the same run.
  await b.page.reload();
  await enter(b.page, b.email, false);
  await b.page.waitForSelector('#run', { timeout: 30000 });
  await settled(b);
  const rejoined = await legal(b);
  assert(
    JSON.stringify(rejoined) === JSON.stringify(before.b),
    `rejoin differs: ${JSON.stringify([before.b, rejoined])}`,
  );
  // Retreat: A first, then B (who must see A's revision first through polling).
  const retreat = async (c) => {
    await c.page.waitForSelector('#retreat:not([disabled])', { timeout: 15000 });
    await c.page.click('#retreat');
    await c.page.waitForFunction(() => document.querySelector('#run')?.dataset.mode === 'ended', null, {
      timeout: 30000,
    });
    return c.page.$eval('#run', (run) => ({
      revision: Number(run.dataset.revision),
      survivors: run.querySelector('#survivors')?.textContent ?? '',
      text: run.textContent.slice(0, 400),
    }));
  };
  const endA = await retreat(a);
  await b.page.waitForFunction((r) => Number(document.querySelector('#run')?.dataset.revision) >= r, endA.revision, {
    timeout: 15000,
  });
  const endB = await retreat(b);
  const writes = requests.filter((r) => /\/coop\/v1\/expeditions\/\d+\/(explore|decide)$/.test(r.path));
  assert(writes.length === 2, `expected 2 co-op commands, sent ${writes.length}`);
  assert(new Set(writes.map((w) => w.key)).size === 2, 'a command was sent twice with different keys');
  assert(endB.revision === endA.revision + 1, `revisions ${endA.revision} then ${endB.revision}`);
  // Back in the Sanctuary: the run and the party are over for both.
  for (const c of [a, b]) {
    await c.page.click('#to-sanctuary');
    await c.page.waitForFunction(() => document.body.dataset.party === 'none', null, { timeout: 30000 });
  }
  for (const c of [a, b]) {
    assert(c.errors.length === 0, `${c.label} page errors: ${c.errors.join(' | ')}`);
    await c.page.screenshot({ path: join(OUT, `online-${c.label}.png`) });
    await c.context.close();
  }
  return {
    accounts: [ida, idb],
    before,
    rejoined,
    end: { a: endA, b: endB },
    coop_commands: writes.map((w) => ({ path: w.path.replace(/\d+/, 'N'), body: w.body })),
  };
};

mkdirSync(OUT, { recursive: true });
const results = {};
let failed = 0;
for (const [name, run] of Object.entries(scenarios)) {
  if (ONLY && !ONLY.includes(name)) continue;
  const started = Date.now();
  try {
    results[name] = { pass: true, ...(await run()), ms: Date.now() - started };
    console.log(`PASS ${name} (${Date.now() - started} ms)`);
  } catch (error) {
    failed++;
    results[name] = { pass: false, error: String(error.message ?? error).slice(0, 800) };
    console.log(`FAIL ${name}: ${results[name].error}`);
  }
}
writeFileSync(join(OUT, 'e2e-online.json'), `${JSON.stringify(results, null, 1)}\n`);
await browser.close();
server.close();
console.log(failed ? `FAIL ${failed} scenario(s)` : 'PASS e2e online');
process.exit(failed ? 1 : 0);
