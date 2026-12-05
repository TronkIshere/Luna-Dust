// Drives the built client (dist/) in Chrome against the real Java service, through a front server that serves dist/
// and forwards /api to Java, with fault injection: lost replies, expired tokens, delays, corrupt bodies, 426 and 503.
// Usage: npm run build && node tools/e2e.mjs [--out dir] [--dist dir] [--only name,name]
// Env: LUNA_API (default http://127.0.0.1:18095), CHROME (default: the installed Chrome on Windows).
import { fillAccount } from './e2e-account.mjs';
import { createHash, randomUUID } from 'node:crypto';
import { existsSync, mkdirSync, readFileSync, statSync, writeFileSync } from 'node:fs';
import { createServer, request as httpRequest } from 'node:http';
import { extname, join, resolve } from 'node:path';
import { chromium } from 'playwright-core';

const args = Object.fromEntries(
  process.argv
    .slice(2)
    .join(' ')
    .split('--')
    .filter(Boolean)
    .map((a) => {
      const [key, ...values] = a.trim().split(/\s+/);
      return [key, values];
    }),
);
const DIST = resolve(args.dist?.[0] ?? 'dist');
const OUT = resolve(args.out?.[0] ?? 'results');
const ONLY = args.only?.[0]?.split(',');
const API = new URL(process.env.LUNA_API ?? 'http://127.0.0.1:18095');
const CHROME = process.env.CHROME ?? 'C:/Program Files/Google/Chrome/Application/chrome.exe';
const PASSWORD = 'correct horse battery 7';
const TYPES = {
  '.html': 'text/html',
  '.js': 'text/javascript',
  '.css': 'text/css',
  '.json': 'application/json',
  '.png': 'image/png',
  '.map': 'application/json',
};

// ---- front server with faults ----------------------------------------------------------------------------------
const log = [];
const faults = []; // { match: 'PUT /sanctuary/guild', action, count, ... }
const expired = new Set(); // access tokens answered with 401 as if they had expired
const seenTokens = new Set();
let versionOverride;

const arm = (fault) => faults.push({ count: 1, ...fault });
const take = (route) => {
  const fault = faults.find((f) => f.match === route && f.count > 0);
  if (fault) fault.count--;
  return fault;
};

function forward(req, res, body, route, entry) {
  const fault = take(route);
  entry.fault = fault?.action;
  if (fault?.action === 'status') {
    entry.status = fault.status;
    res.writeHead(fault.status, { 'Content-Type': 'application/problem+json' });
    res.end(JSON.stringify({ code: fault.code, retryable: false, status: fault.status }));
    return;
  }
  const headers = { ...req.headers, host: API.host };
  const upstream = httpRequest(
    { host: API.hostname, port: API.port, method: req.method, path: req.url.replace(/^\/api/, ''), headers },
    (reply) => {
      const chunks = [];
      reply.on('data', (c) => chunks.push(c));
      reply.on('end', () => {
        let bytes = Buffer.concat(chunks);
        entry.status = reply.statusCode;
        entry.replyAt = Date.now();
        if (fault?.action === 'drop') {
          // Java committed and answered; the reply is held until the client's 5 s timeout gives up on it. (Resetting the
          // socket instead would let Chrome resend the PUT by itself, hiding whether the client retried.)
          entry.dropped = true;
          setTimeout(() => req.socket.destroy(), 8000);
          return;
        }
        if (fault?.action === 'corrupt') bytes = Buffer.from(JSON.stringify(fault.body));
        const send = () => {
          res.writeHead(reply.statusCode, { 'Content-Type': reply.headers['content-type'] ?? 'application/json' });
          res.end(bytes);
          entry.deliveredAt = Date.now();
        };
        if (fault?.action === 'delay') setTimeout(send, fault.ms);
        else send();
      });
    },
  );
  upstream.on('error', () => {
    entry.status = 502;
    res.writeHead(502);
    res.end();
  });
  upstream.end(body);
}

const server = createServer((req, res) => {
  const chunks = [];
  req.on('data', (c) => chunks.push(c));
  req.on('end', () => {
    const body = Buffer.concat(chunks);
    const path = req.url.split('?')[0];
    if (path.startsWith('/api/')) {
      const route = `${req.method} ${path.slice(4)}`;
      const token = (req.headers.authorization ?? '').replace('Bearer ', '');
      const entry = {
        at: Date.now(),
        route,
        key: req.headers['idempotency-key'],
        packs: req.headers['x-content-packs'],
        token: token ? createHash('sha256').update(token).digest('hex').slice(0, 8) : undefined,
        body: body.length ? createHash('sha256').update(body).digest('hex').slice(0, 12) : undefined,
      };
      log.push(entry);
      if (token) seenTokens.add(token);
      if (token && expired.has(token)) {
        entry.status = 401;
        entry.fault = 'expired';
        res.writeHead(401, { 'Content-Type': 'application/problem+json' });
        res.end(JSON.stringify({ code: 'unauthenticated', retryable: false, status: 401 }));
        return;
      }
      forward(req, res, body, route, entry);
      return;
    }
    if (path === '/version.json' && versionOverride) {
      res.writeHead(200, { 'Content-Type': 'application/json', 'Cache-Control': 'no-store' });
      res.end(JSON.stringify({ build: versionOverride }));
      return;
    }
    let file = join(DIST, decodeURIComponent(path));
    if (!file.startsWith(DIST) || !existsSync(file) || statSync(file).isDirectory()) file = join(DIST, 'index.html');
    res.writeHead(200, {
      'Content-Type': TYPES[extname(file)] ?? 'application/octet-stream',
      'Cache-Control': 'no-store',
    });
    res.end(readFileSync(file));
  });
});
await new Promise((r) => server.listen(0, '127.0.0.1', r));
const ORIGIN = `http://127.0.0.1:${server.address().port}`;

// ---- browser helpers --------------------------------------------------------------------------------------------
const browser = await chromium.launch({ executablePath: CHROME });
const results = { date: new Date().toISOString(), chrome: browser.version(), api: API.origin, scenarios: {} };
let page;
let context;

async function freshPage() {
  await context?.close();
  context = await browser.newContext({ viewport: { width: 1280, height: 720 } });
  page = await context.newPage();
  page.on('pageerror', (e) => console.error('page error:', e.message));
}
const route = () => page.evaluate(() => document.body.dataset.route);
const entries = () => page.evaluate(() => Number(document.body.dataset.entries));
const state = () => page.locator('#guild-current').getAttribute('data-state');
const waitRoute = (name) =>
  page.waitForFunction((n) => document.body.dataset.route === n && !document.querySelector('.loading'), name);
async function waitState(expected) {
  await page.waitForFunction((e) => document.querySelector('#guild-current')?.dataset.state === e, expected, {
    timeout: 15000,
  });
}
/** Signed out, the title offers only sign-in (#503): open it. */
async function openGuild() {
  await page.goto(ORIGIN);
  await waitRoute('title');
  await page.click('#title-sign-in');
}
/** On the sign-in screen: sign in (or sign up), then open the guild from the title. */
async function signIn(email, create = false) {
  await fillAccount(page, email, PASSWORD, create);
  await waitRoute('title');
  await page.getByRole('button', { name: 'Online (Sanctuary)' }).click();
  await waitRoute('guild');
}
async function claim(name, emblem) {
  await page.fill('#guild-name', name);
  await page.selectOption('#guild-emblem', emblem);
  await page.getByRole('button', { name: 'Confirm guild' }).click();
}
const assert = (condition, message) => {
  if (!condition) throw new Error(message);
};
const since = (mark) => log.slice(mark);

// Guild names are global in Java: each run claims its own (letters only, within 3–24 characters).
const tag = Array.from(
  randomUUID()
    .replace(/[^a-f]/g, '')
    .slice(0, 4),
  (c) => c.toUpperCase(),
).join('');
const NAMES = { a: `Ash Wardens ${tag}`, b: `Lantern Keepers ${tag}` };
const accounts = {
  a: `web-a-${randomUUID().slice(0, 8)}@example.test`,
  b: `web-b-${randomUUID().slice(0, 8)}@example.test`,
};

const scenarios = {
  async startup() {
    // AC10: cold start to a usable title, the bytes it needed, and when the Phaser backdrop drew.
    const bytes = { total: 0, requests: 0 };
    context.on('requestfinished', async (r) => {
      const s = await r.sizes().catch(() => null);
      if (s) {
        bytes.total += s.responseBodySize + s.responseHeadersSize;
        bytes.requests++;
      }
    });
    await page.goto(ORIGIN);
    await page.waitForSelector('nav.menu button:not([disabled])');
    const menuMs = await page.evaluate(() => Math.round(performance.now()));
    const menuBytes = bytes.total;
    await page.waitForSelector('.stage canvas');
    await page.waitForTimeout(500);
    const canvasMs = await page.evaluate(() =>
      Math.round(performance.getEntriesByType('resource').reduce((m, e) => Math.max(m, e.responseEnd), 0)),
    );
    await page.screenshot({ path: join(OUT, 'title.png') });
    return {
      menu_usable_ms: menuMs,
      bytes_before_menu: menuBytes,
      backdrop_loaded_ms: canvasMs,
      bytes_with_backdrop: bytes.total,
      requests: bytes.requests,
    };
  },

  async 'sign-in'() {
    await openGuild();
    await page.waitForSelector('#account-submit');
    await page.fill('#email', accounts.a);
    await page.fill('#password', 'not the password 1234');
    await page.click('#account-submit');
    await page.waitForFunction(() => document.querySelector('.notice')?.textContent !== 'Connecting…');
    const wrongPassword = await page.locator('.notice').textContent();
    assert(wrongPassword === 'Email or password is incorrect.', `a wrong password showed "${String(wrongPassword)}"`);
    await signIn(accounts.a, true);
    await waitState('unnamed');
    await page.screenshot({ path: join(OUT, 'guild-unnamed.png') });
    return { wrong_password: wrongPassword, account_a: 'created', state: await state() };
  },

  async 'lost-response'() {
    // AC12: Java commits the claim but the reply is lost; the transport resends the same key and payload.
    await openGuild();
    await signIn(accounts.a);
    await waitState('unnamed');
    const mark = log.length;
    arm({ match: 'PUT /sanctuary/guild', action: 'drop' });
    await claim(NAMES.a, 'royal');
    await waitState(`${NAMES.a}|royal`);
    const puts = since(mark).filter((e) => e.route === 'PUT /sanctuary/guild');
    assert(
      puts.length === 2 && puts[0].dropped,
      `expected a dropped claim and one resend, saw ${JSON.stringify(puts)}`,
    );
    assert(puts[1].key === puts[0].key, 'the resend used a different Idempotency-Key');
    assert(puts[1].body === puts[0].body, 'the resend changed the payload');
    await page.screenshot({ path: join(OUT, 'guild-claimed.png') });
    return {
      attempts: puts.map(({ key, body, status, dropped }) => ({ key, body, status, dropped: !!dropped })),
      state: await state(),
    };
  },

  async 'expired-token'() {
    // AC11/AC12: the access token expires; the two concurrent reads of the screen share one refresh.
    await openGuild();
    await signIn(accounts.a);
    await waitState(`${NAMES.a}|royal`);
    // Java's JWTs carry second-resolution timestamps: a refresh in the same second as the sign-in would return the
    // very same token string, which this proxy would then also treat as expired.
    await page.waitForTimeout(1100);
    for (const token of seenTokens) expired.add(token);
    const mark = log.length;
    await page.getByRole('button', { name: 'Back' }).click();
    await waitRoute('title');
    await page.getByRole('button', { name: 'Online (Sanctuary)' }).click();
    await waitState(`${NAMES.a}|royal`);
    const window = since(mark);
    const refreshes = window.filter((e) => e.route === 'POST /auth/refresh');
    const rejected = window.filter((e) => e.fault === 'expired');
    assert(rejected.length === 2, `expected both reads to meet the expired token, saw ${rejected.length}`);
    assert(refreshes.length === 1 && refreshes[0].status === 200, `expected one refresh, saw ${refreshes.length}`);
    return {
      expired_replies: rejected.map((e) => e.route),
      refreshes: refreshes.length,
      retried: window.filter((e) => e.status === 200 && e.route.startsWith('GET')).map((e) => e.route),
    };
  },

  async 'unknown-outcome'() {
    // AC12: every attempt of a claim loses its reply; the screen reads Java's state before allowing a repeat.
    await openGuild();
    await signIn(accounts.b, true);
    await waitState('unnamed');
    const mark = log.length;
    arm({ match: 'PUT /sanctuary/guild', action: 'drop', count: 4 });
    await claim(NAMES.b, 'church');
    await page.waitForFunction(() => document.querySelector('.notice')?.textContent?.includes('Checking'), null, {
      timeout: 40000,
    });
    const notice = await page.locator('.notice').textContent();
    await waitState(`${NAMES.b}|church`);
    const after = since(mark);
    const puts = after.filter((e) => e.route === 'PUT /sanctuary/guild');
    const lastPut = Math.max(...puts.map((e) => e.at));
    const reread = after.find((e) => e.route === 'GET /sanctuary/guild' && e.at > lastPut);
    assert(
      puts.length === 4 && puts.every((e) => e.dropped && e.key === puts[0].key),
      'expected four dropped attempts with one key',
    );
    assert(reread, 'no authoritative read after the unknown outcome');
    assert(
      !(await page.getByRole('button', { name: 'Confirm guild' }).isDisabled()),
      'claim stayed disabled after the read',
    );
    return { attempts: puts.length, notice, reread_status: reread.status, state: await state() };
  },

  async 'account-switch'() {
    // AC11: a slow read of account B is in flight when B signs out and A signs in; it must not reach A's screen.
    await openGuild();
    await signIn(accounts.b);
    await waitState(`${NAMES.b}|church`);
    await page.getByRole('button', { name: 'Back' }).click();
    await waitRoute('title');
    arm({ match: 'GET /sanctuary/guild', action: 'delay', ms: 2500 });
    const mark = log.length;
    await page.getByRole('button', { name: 'Online (Sanctuary)' }).click();
    await waitRoute('guild');
    await page.getByRole('button', { name: 'Sign out' }).click();
    await waitRoute('title');
    await page.click('#title-sign-in');
    await signIn(accounts.a);
    await waitState(`${NAMES.a}|royal`);
    await page.waitForTimeout(3000); // B's delayed reply is delivered meanwhile
    const slow = since(mark).find((e) => e.fault === 'delay');
    assert(slow?.deliveredAt, 'the delayed read was never delivered');
    assert((await state()) === `${NAMES.a}|royal`, `A's screen changed to ${String(await state())}`);
    return { delayed_read_delivered_after_ms: slow.deliveredAt - slow.at, state_after: await state() };
  },

  async lifecycle() {
    // AC9: enter, leave and re-enter; one Escape is one navigation. Leaving during a slow load leaves no trace.
    await openGuild();
    await signIn(accounts.a);
    await waitState(`${NAMES.a}|royal`);
    await page.getByRole('button', { name: 'Back' }).click();
    await waitRoute('title');
    await page.getByRole('button', { name: 'Online (Sanctuary)' }).click();
    await waitState(`${NAMES.a}|royal`);
    const before = await entries();
    await page.keyboard.press('Escape');
    await waitRoute('title');
    await page.waitForTimeout(300);
    const escapeEntries = (await entries()) - before;
    assert(escapeEntries === 1, `one Escape caused ${escapeEntries} navigations (a listener outlived its screen)`);
    arm({ match: 'GET /sanctuary/guild', action: 'delay', ms: 1500 });
    await page.getByRole('button', { name: 'Online (Sanctuary)' }).click();
    await waitRoute('guild');
    await page.getByRole('button', { name: 'Back' }).click();
    await waitRoute('title');
    await page.waitForTimeout(2000);
    assert(
      (await route()) === 'title' && (await page.locator('#guild-current').count()) === 0,
      'a late reply changed the title screen',
    );
    return { escape_navigations: escapeEntries, after_late_reply: await route() };
  },

  async 'invalid-response'() {
    // AC7: a reply that does not match the documented shape is rejected at the transport, not drawn.
    await openGuild();
    await signIn(accounts.a);
    await waitState(`${NAMES.a}|royal`);
    await page.getByRole('button', { name: 'Back' }).click();
    arm({ match: 'GET /sanctuary/guild', action: 'corrupt', body: { named: 'yes', name: 'Forged' } });
    await page.getByRole('button', { name: 'Online (Sanctuary)' }).click();
    await page.waitForFunction(
      () =>
        document.querySelector('.notice')?.textContent !== '' ||
        document.querySelector('#guild-current')?.dataset.state,
    );
    const shown = await page.locator('#guild-current').getAttribute('data-state');
    assert(!shown, `the forged reply was drawn as ${shown}`);
    const notice = await page.locator('.notice').textContent();
    await page.screenshot({ path: join(OUT, 'guild-invalid-response.png') });
    await page.getByRole('button', { name: 'Try again' }).click();
    await waitState(`${NAMES.a}|royal`);
    return { notice, after_retry: await state() };
  },

  async 'server-unavailable'() {
    // AC4/AC8: 503 on every attempt gives an actionable message; Try again recovers once the service answers.
    await openGuild();
    await signIn(accounts.a);
    await waitState(`${NAMES.a}|royal`);
    await page.getByRole('button', { name: 'Back' }).click();
    const mark = log.length;
    arm({ match: 'GET /sanctuary/guild', action: 'status', status: 503, code: 'unavailable', count: 4 });
    await page.getByRole('button', { name: 'Online (Sanctuary)' }).click();
    await page.getByRole('button', { name: 'Try again' }).waitFor();
    const notice = await page.locator('.notice').textContent();
    const attempts = since(mark).filter((e) => e.route === 'GET /sanctuary/guild').length;
    await page.getByRole('button', { name: 'Try again' }).click();
    await waitState(`${NAMES.a}|royal`);
    return { attempts, notice, after_retry: await state() };
  },

  async 'update-required'() {
    // AC4: a 426 from Java and a newer live build both show the update banner with a reload action.
    await openGuild();
    await signIn(accounts.a);
    await waitState(`${NAMES.a}|royal`);
    await page.getByRole('button', { name: 'Back' }).click();
    arm({ match: 'GET /sanctuary/guild', action: 'status', status: 426, code: 'update_required' });
    await page.getByRole('button', { name: 'Online (Sanctuary)' }).click();
    await page.locator('#banner').waitFor({ state: 'visible' });
    const banner426 = await page.locator('#banner').textContent();
    assert(banner426?.includes('out of date'), `the 426 banner says "${String(banner426)}"`);
    await freshPage();
    versionOverride = 'a-newer-build';
    await page.goto(ORIGIN);
    await page.locator('#banner').waitFor({ state: 'visible' });
    versionOverride = undefined;
    await page.screenshot({ path: join(OUT, 'update-banner.png') });
    return { banner_on_426: banner426, banner_on_new_build: await page.locator('#banner').textContent() };
  },

  async locale() {
    // AC4: the saved language applies at boot; Vietnamese comes from the same Godot string IDs.
    await page.goto(ORIGIN);
    await waitRoute('title');
    await page.getByRole('button', { name: 'Settings' }).click();
    await waitRoute('settings');
    await page.click('#tab-language');
    await page.selectOption('#setting-language', 'vi');
    await page.waitForFunction(() => document.documentElement.lang === 'vi');
    await page.reload();
    await waitRoute('title');
    const online = await page.locator('nav.menu button').nth(2).textContent();
    await page.screenshot({ path: join(OUT, 'title-vi.png') });
    return { lang: await page.evaluate(() => document.documentElement.lang), online_button: online };
  },
};

mkdirSync(OUT, { recursive: true });
let failed = 0;
try {
  for (const [name, run] of Object.entries(scenarios)) {
    if (ONLY && !ONLY.includes(name)) continue;
    await freshPage();
    try {
      results.scenarios[name] = { pass: true, ...(await run()) };
    } catch (error) {
      failed++;
      results.scenarios[name] = { pass: false, reason: error.message.split('\n')[0] };
    }
    console.log(
      `${results.scenarios[name].pass ? 'PASS' : 'FAIL'} ${name}${results.scenarios[name].pass ? '' : ': ' + results.scenarios[name].reason}`,
    );
  }
} finally {
  await context?.close();
  await browser.close();
  server.close();
}
results.packs_header = [...new Set(log.map((e) => e.packs).filter(Boolean))];
writeFileSync(join(OUT, 'e2e.json'), JSON.stringify(results, null, 1) + '\n');
writeFileSync(join(OUT, 'e2e-requests.json'), JSON.stringify(log, null, 1) + '\n');
process.exit(failed ? 1 : 0);
