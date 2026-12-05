// Drives single-player in the built client (dist/) in Chrome (#444, #503): sign-in, the rules Worker, the save kept
// on the account (/saves/v1) and every recovery path. The front server serves dist/ and forwards /api to Java; it
// records every /api request. Every scenario plays on a new account, signed in through the page.
// Usage: npm run build && node tools/e2e-local.mjs [--out dir] [--only name,name]
// Env: LUNA_API (default http://127.0.0.1:18095), CHROME (default: the installed Chrome on Windows).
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
const TYPES = {
  '.html': 'text/html',
  '.js': 'text/javascript',
  '.css': 'text/css',
  '.json': 'application/json',
  '.png': 'image/png',
  '.map': 'application/json',
};

// ---- front server ----------------------------------------------------------------------------------------------
const apiLog = [];
const server = createServer((req, res) => {
  if (req.url.startsWith('/api/')) {
    const chunks = [];
    req.on('data', (c) => chunks.push(c));
    req.on('end', () => {
      const body = Buffer.concat(chunks);
      apiLog.push({ at: Date.now(), route: `${req.method} ${req.url.replace(/^\/api/, '')}`, bytes: body.length });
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

// ---- helpers ---------------------------------------------------------------------------------------------------
const assert = (condition, message) => {
  if (!condition) throw new Error(message);
};
const browser = await chromium.launch({ executablePath: CHROME });
let context;
let page;
const call = async (method, path, body, token, headers = {}) => {
  const reply = await fetch(`${ORIGIN}/api${path}`, {
    method,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...headers,
    },
    body: body ? JSON.stringify(body) : undefined,
  });
  return { status: reply.status, body: await reply.json().catch(() => null) };
};
/** The scenario's account: made through the API with a complete profile (#503); the page signs in to it. */
let account;
async function newAccount() {
  const id = randomUUID().slice(0, 8);
  account = { email: `web-local-${id}@example.test`, password: 'correct horse battery 7', token: '' };
  const made = await call('POST', '/auth/register', {
    email: account.email,
    password: account.password,
    displayName: `Local ${id}`,
    birthDate: '2000-01-01',
    acceptTerms: true,
  });
  assert(made.status === 201, `register: ${made.status} ${JSON.stringify(made.body)}`);
}
/** A token of the scenario's account for reading the stored save from Node (the page keeps its own). */
async function apiToken() {
  if (!account.token) {
    const login = await call('POST', '/auth/login', { email: account.email, password: account.password });
    account.token = login.body.accessToken;
  }
  return account.token;
}
async function fresh() {
  await context?.close();
  context = await browser.newContext({ viewport: { width: 1280, height: 720 } });
  page = await context.newPage();
  if (process.env.E2E_CONSOLE) page.on('console', (m) => console.log('  [page]', m.type(), m.text()));
  await newAccount();
}
/** Loads the title and signs in through the page; tokens live in memory, so every load signs in again. */
async function signIn(target = page) {
  await target.goto(ORIGIN);
  await target.waitForFunction(() => document.body.dataset.route === 'title');
  await target.click('#title-sign-in');
  await target.fill('#email', account.email);
  await target.fill('#password', account.password);
  await target.click('#account-submit');
  await target.waitForSelector('#signed-in', { timeout: 30000 });
}
async function openLocal(target = page) {
  await signIn(target);
  await target.getByRole('button', { name: 'Continue' }).click();
  await target.waitForSelector('#sanctuary, #run, #local-recovery', { timeout: 30000 });
}
const settled = () => page.$eval('#sanctuary', (e) => Number(e.dataset.settled));
const dust = () => page.$eval('#sanctuary', (e) => Number(e.dataset.dust));
const notice = () => page.$eval('#local-notice', (e) => e.textContent);
const runState = () =>
  page.$eval('#run', (e) => ({ room: e.dataset.room, revision: e.dataset.revision, ending: e.dataset.ending }));
/** Waits for the run panel to show a revision other than `before` (or an ending). */
const nextRun = (before) =>
  page.waitForFunction(
    (b) => {
      const run = document.querySelector('#run');
      // The expedition surface (#445) presents a reply's events before it draws the view and its revision.
      return (
        run &&
        run.dataset.revision !== undefined &&
        !run.querySelector('[data-presenting], button[disabled]') &&
        (run.dataset.ending || run.dataset.revision !== b)
      );
    },
    before,
    { timeout: 20000 },
  );
async function startRun() {
  await page.click('#hub-tab-prep');
  await page.click('#start-run');
  await nextRun('');
}
/** Moves through `steps` rooms, avoiding encounters when it can. */
async function walk(steps) {
  for (let i = 0; i < steps; i++) {
    const before = (await runState()).revision;
    const avoid = await page.$('#avoid');
    const exit = await page.$('[data-exit]');
    if (avoid) await avoid.click();
    else if (exit) await exit.click();
    else return;
    await nextRun(before);
    if ((await runState()).ending) return;
  }
}
async function retreat() {
  const before = (await runState()).revision;
  await page.click('#retreat');
  await nextRun(before);
  assert((await runState()).ending === 'desperate_retreat', 'the retreat did not end the run');
  await page.click('#to-sanctuary');
  await page.waitForSelector('#sanctuary');
}
/** Both slots of the account's save as the service stores them. */
const decode = (text) => {
  if (typeof text !== 'string') return undefined;
  try {
    return JSON.parse(text);
  } catch {
    return text;
  }
};
const slots = async () => {
  const got = await call('GET', '/saves/v1', null, await apiToken());
  assert(got.status === 200, `GET /saves/v1: ${got.status}`);
  return { current: decode(got.body.current), previous: decode(got.body.previous), revision: got.body.revision };
};
/** Writes one slot as another device would: at the stored revision, so the open page's next write is a conflict. */
const putSlot = async (key, value) => {
  const got = await call('GET', '/saves/v1', null, await apiToken());
  const body = {
    revision: got.body.revision,
    current: got.body.current,
    previous: got.body.previous,
    [key]: JSON.stringify(value),
  };
  const put = await call('PUT', '/saves/v1', body, await apiToken(), { 'Idempotency-Key': randomUUID() });
  assert(put.status === 200, `PUT /saves/v1: ${put.status} ${JSON.stringify(put.body)}`);
};
/** Lets every /saves/v1 request through, or answers it as `fail` says (a status and body, or 'abort'). */
let saveFault = null;
const routeSaves = (target = context) =>
  target.route('**/api/saves/v1', (route) => {
    const fault = saveFault?.(route.request());
    if (!fault) return route.continue();
    if (fault === 'abort') return route.abort('connectionfailed');
    return route.fulfill({
      status: fault.status,
      contentType: 'application/problem+json',
      body: JSON.stringify(fault.body),
    });
  });
async function exportSave() {
  const download = page.waitForEvent('download');
  await page.click('#export-save');
  const file = await (await download).path();
  return readFileSync(file, 'utf8');
}
async function importText(name, text) {
  const file = join(OUT, 'local-files', name);
  mkdirSync(join(OUT, 'local-files'), { recursive: true });
  writeFileSync(file, text);
  await page.$eval('#local-notice', (e) => (e.textContent = ''));
  await page.setInputFiles('#save-file', file);
  await page.waitForFunction(() => document.querySelector('#local-notice')?.textContent, null, { timeout: 30000 });
  await page.waitForSelector('#sanctuary, #local-recovery');
}
const shots = (name) => page.screenshot({ path: join(OUT, `local-${name}.png`) });

// ---- scenarios -------------------------------------------------------------------------------------------------
const results = {};
const exported = {};
const scenarios = {
  // AC1/AC2: the Worker answers, a run in progress survives a reload, and the settled result persists.
  async journey() {
    await fresh();
    const started = Date.now();
    await openLocal();
    const firstOpenMs = Date.now() - started;
    assert((await settled()) === 0 && (await dust()) === 0, 'a new browser did not start with an empty save');
    const route = await page.$eval('#route', (e) => e.value);
    await startRun();
    await walk(3);
    const before = await runState();
    await shots('run');
    await openLocal();
    const after = await runState();
    assert(
      after.room === before.room && after.revision === before.revision,
      `the run came back at ${JSON.stringify(after)}, not ${JSON.stringify(before)}`,
    );
    const resumedNotice = await notice();
    assert(resumedNotice === 'Your expedition in progress was restored.', `resume notice was "${resumedNotice}"`);
    await walk(1);
    await retreat();
    assert((await settled()) === 1, 'the retreat was not settled into the Sanctuary');
    // Another browser on the same account opens the same save (#503: it lives on the service).
    await context.close();
    context = await browser.newContext({ viewport: { width: 1280, height: 720 } });
    page = await context.newPage();
    await openLocal();
    assert((await settled()) === 1, 'the settled expedition did not survive a reload');
    await shots('sanctuary');
    return {
      route,
      first_open_ms: firstOpenMs,
      before_reload: before,
      after_reload: after,
      resumed_notice: resumedNotice,
      settled_in_another_browser: 1,
    };
  },

  // #450 R17: the notebook reads the run: gear and stats from the rules' presentation, the pack by group, the
  // lantern and meals; choosing who leads changes only the selection, and Escape closes it before pausing.
  async notebook() {
    await fresh();
    await openLocal();
    await startRun();
    const before = (await runState()).revision;
    await page.click('#open-notebook');
    await page.waitForSelector('#notebook .notebook-member');
    const company = await page.$eval('#notebook', (n) => ({
      member: n.querySelector('.notebook-member')?.dataset.member,
      gear: [...n.querySelectorAll('#notebook-gear li')].map((li) => li.textContent),
      stats: n.querySelector('#notebook-stats')?.textContent ?? '',
    }));
    assert(company.gear.length === 4 && /\d/.test(company.stats), `notebook company: ${JSON.stringify(company)}`);
    await page.click('#notebook-next');
    const next = await page.$eval('#notebook .notebook-member', (n) => n.dataset.member);
    await page.click('#notebook-lead');
    await page.waitForSelector('#notebook-lead[disabled]');
    await shots('notebook');
    await page.click('#notebook [data-tab="1"]');
    const pack = await page.$eval('#notebook-pack', (p) => p.textContent);
    await page.click('#notebook [data-tab="2"]');
    const trip = await page.$eval('#notebook-expedition', (p) => p.textContent);
    await page.keyboard.press('Escape');
    await page.waitForSelector('#notebook', { state: 'detached' });
    const paused = await page.$('#pause');
    const after = (await runState()).revision;
    assert(after === before, `the notebook changed the revision ${before} → ${after}`);
    assert(!paused, 'Escape paused instead of closing the notebook');
    await retreat();
    return { company, next_member: next, pack, trip, revision_unchanged: after === before };
  },

  // #450 R11: the hub's four tabs; hire and decline offers; rank order rules; a retreat leaves stress, and resting
  // without Dust is refused by the rules and said so; the receipt and memorial read the settled run.
  async hub() {
    await fresh();
    await openLocal();
    const hubState = () =>
      page.$eval('#sanctuary', (e) => ({
        roster: Number(e.dataset.roster),
        offers: e.querySelectorAll('[data-recruit]').length,
        rest: e.querySelectorAll('[data-rest]').length,
        settled: Number(e.dataset.settled),
      }));
    const start = await hubState();
    const tabs = await page.$$eval('#sanctuary [role="tab"]', (b) => b.map((x) => x.dataset.tab));
    let hired = null;
    if (start.offers > 0) {
      hired = await page.$eval('[data-recruit]', (b) => b.dataset.recruit);
      await page.click(`[data-recruit="${hired}"]`);
      await page.waitForFunction(
        (n) => Number(document.querySelector('#sanctuary')?.dataset.roster) === n + 1,
        start.roster,
      );
    }
    const afterHire = await hubState();
    let declined = false;
    if (afterHire.offers > 0) {
      await page.click('[data-dismiss]');
      await page.waitForFunction((n) => document.querySelectorAll('[data-recruit]').length === n - 1, afterHire.offers);
      declined = true;
    }
    // Prep: the same character in two ranks is refused before anything is sent.
    await page.click('#hub-tab-prep');
    const first = await page.$eval('#rank-1', (s) => s.value);
    await page.selectOption('#rank-2', first);
    await page.click('#start-run');
    const duplicate = await page.$eval('#prep-notice', (p) => p.textContent);
    await page.click('#hub-tab-settlement');
    const noRuns = await page.$eval('#sanctuary [data-tab="settlement"][role="tabpanel"]', (p) => p.textContent);
    await page.click('#hub-tab-memorial');
    const memorial = await page.$eval('#sanctuary [data-tab="memorial"][role="tabpanel"]', (p) => p.textContent);
    await shots('hub');
    // A run ended by a Desperate Retreat: survivors come back with stress, so Rest is offered.
    await page.click('#hub-tab-prep');
    await page.selectOption('#rank-2', '');
    await startRun();
    await retreat();
    const back = await hubState();
    await page.click('#hub-tab-sanctuary');
    let rest = null;
    if (back.rest > 0) {
      const dustBefore = await dust();
      const restBefore = back.rest;
      await page.click('[data-rest]');
      // The hub is drawn again: a rest that the rules took, or a refusal said in the notice.
      await page.waitForFunction(
        (n) =>
          document.querySelector('#local-notice')?.textContent !== '' ||
          document.querySelectorAll('[data-rest]').length !== n,
        restBefore,
      );
      rest = { dust_before: dustBefore, notice: await notice(), after: await hubState() };
    }
    await page.click('#hub-tab-settlement');
    const receipt = await page.$eval('#receipt', (r) => r.textContent);
    assert(back.settled === 1 && receipt.length > 0, 'the retreat was not shown as the latest expedition');
    assert(/only one rank/i.test(duplicate), `duplicate rank notice: ${duplicate}`);
    return { tabs, start, hired, afterHire, declined, duplicate, noRuns, memorial, back, rest };
  },

  // #450 SYSTEMS: settings tabs and key rebinding, credits, onboarding on a new Sanctuary, and the pause menu.
  async systems() {
    await fresh();
    await page.goto(ORIGIN);
    await page.waitForFunction(() => document.body.dataset.route === 'title');
    await page.getByRole('button', { name: 'Settings' }).click();
    await page.waitForSelector('#settings');
    const tabs = await page.$$eval('#settings [role="tab"]', (b) => b.map((x) => x.dataset.tab));
    await page.click('#tab-controls');
    await page.click('[data-rebind="walk_up:key"]');
    await page.keyboard.press('KeyI');
    const rebound = await page.$eval('[data-rebind="walk_up:key"]', (b) => b.textContent);
    await page.click('#tab-display');
    await page.$eval('#setting-brightness', (s) => {
      s.value = '1.25';
      s.dispatchEvent(new Event('input'));
    });
    await page.click('#tab-accessibility');
    await page.check('#setting-flicker_reduction');
    await shots('settings');
    await page.reload();
    await page.waitForFunction(() => document.body.dataset.route === 'title');
    const kept = await page.evaluate(() => ({
      brightness: getComputedStyle(document.documentElement).getPropertyValue('--brightness'),
      controls: localStorage.getItem('luna.controls'),
      settings: JSON.parse(localStorage.getItem('luna.settings') ?? '{}'),
    }));
    assert(kept.brightness === '1.25', `brightness after reload: ${kept.brightness}`);
    assert(JSON.parse(kept.controls).walk_up[0] === 'KeyI', `controls after reload: ${kept.controls}`);
    await page.getByRole('button', { name: 'Credits' }).click();
    await page.waitForSelector('#credits a');
    const credits = await page.$$eval('#credits a', (a) => a.length);
    await page.keyboard.press('Escape');
    await page.waitForFunction(() => document.body.dataset.route === 'title');
    // Onboarding opens over a Sanctuary with no settled expedition, once.
    await openLocal();
    await page.waitForSelector('#onboarding');
    for (let i = 0; i < 5; i++) await page.click('#onboarding-next');
    const last = await page.$eval('#onboarding-next', (b) => b.textContent);
    await page.click('#onboarding-next');
    await page.reload();
    await openLocal();
    const again = await page.$('#onboarding');
    assert(!again, 'onboarding showed again after it was finished');
    // Pause: Escape opens it; Journal and Settings are sub-pages Escape backs out of; Leave confirms a retreat.
    await startRun();
    await page.keyboard.press('Escape');
    await page.waitForSelector('#pause');
    await page.click('#pause-journal');
    const journal = await page.$eval('#pause', (p) => p.querySelectorAll('li').length);
    await page.keyboard.press('Escape');
    await page.click('#pause-settings');
    await page.waitForSelector('#pause #settings');
    await page.keyboard.press('Escape');
    await page.waitForSelector('#pause-resume');
    await shots('pause');
    const before = (await runState()).revision;
    await page.click('#pause-leave');
    await page.click('#pause-confirm-leave');
    await nextRun(before);
    const ending = (await runState()).ending;
    assert(ending === 'desperate_retreat', `leaving from pause ended as ${ending}`);
    return { tabs, rebound, kept, credit_links: credits, onboarding_last_button: last, journal_lines: journal, ending };
  },

  // #503: there is no offline mode: no service worker or build cache stays, and without the network nobody plays.
  async 'online-only'() {
    await fresh();
    await openLocal();
    const kept = await page.evaluate(async () => ({
      workers: (await navigator.serviceWorker.getRegistrations()).length,
      caches: await caches.keys(),
      indexeddb: (await indexedDB.databases()).map((d) => d.name),
    }));
    assert(kept.workers === 0 && kept.caches.length === 0, `offline leftovers: ${JSON.stringify(kept)}`);
    assert(!kept.indexeddb.includes('luna-local'), 'the save was written to IndexedDB');
    await context.setOffline(true);
    const reloaded = await page.reload().then(
      () => true,
      () => false,
    );
    await context.setOffline(false);
    assert(!reloaded, 'the game loaded with the network off');
    await shots('online-only');
    return { ...kept, loads_offline: reloaded };
  },

  // AC2/AC4/AC5: export, reset, import; desktop saves (pre-#70 receipts only, and current) open; bad files change nothing.
  async 'export-import'() {
    await fresh();
    await openLocal();
    await startRun();
    await retreat();
    const text = await exportSave();
    const record = JSON.parse(text);
    assert(record.format === 'luna-local-save' && record.save === 1, 'the export is not a save record');
    exported.record = record;
    await page.getByRole('button', { name: 'Start a new save', exact: true }).click();
    await page.getByRole('button', { name: 'Confirm: start a new save', exact: true }).click();
    await page.waitForFunction(() => document.querySelector('#sanctuary')?.dataset.settled === '0', null, {
      timeout: 30000,
    });
    const restored = await (async () => {
      await importText('export.json', text);
      return settled();
    })();
    assert(restored === 1, 'the exported save did not import');
    const desktop = record.files['settlements-v1.json'];
    const legacy = JSON.parse(desktop);
    delete legacy.company;
    const outcomes = {};
    for (const [name, file, expected] of [
      [
        'desktop-current',
        desktop,
        'Save imported. The save it replaced can be brought back with Restore previous save.',
      ],
      [
        'desktop-receipts-only',
        JSON.stringify(legacy),
        'Save imported. The save it replaced can be brought back with Restore previous save.',
      ],
      [
        'newer-version',
        JSON.stringify({ ...record, save: 2 }),
        'That save is from a newer version of the game. Update before opening it.',
      ],
      ['not-a-save', '{"hello":1}', 'That file is not a Luna Dust save.'],
      [
        'rules-reject',
        JSON.stringify({
          ...record,
          files: {
            'settlements-v1.json':
              '{"format":"p3-local-settlement-v1","receipts":[{"id":"x","result":{"dust_awarded":-5}}]}',
          },
        }),
        'The rules could not read that save, so nothing was changed.',
      ],
    ]) {
      const settledBefore = await settled();
      await importText(`${name}.json`, file);
      const said = await notice();
      assert(said === expected, `${name}: "${said}"`);
      outcomes[name] = { notice: said, settled: await settled(), settled_before: settledBefore };
    }
    assert(outcomes['desktop-receipts-only'].settled === 1, 'the receipts-only desktop save lost its receipt');
    assert(
      outcomes['newer-version'].settled === outcomes['newer-version'].settled_before,
      'a refused import changed the save',
    );
    return { export_bytes: text.length, outcomes };
  },

  // AC4 measurement: kill the tab while a write is in flight; every reopen must find a readable save.
  async 'interrupted-writes'() {
    await fresh();
    await openLocal();
    const trials = [];
    for (let i = 0; i < 20; i++) {
      if (await page.$('#sanctuary')) await startRun();
      const before = await runState();
      const avoid = (await page.$('#avoid')) ?? (await page.$('[data-exit]')) ?? (await page.$('#retreat'));
      const delay = (i * 7) % 40;
      await avoid.click();
      await page.waitForTimeout(delay);
      await page.close({ runBeforeUnload: false });
      page = await context.newPage();
      await openLocal();
      const recovery = await page.$('#local-recovery');
      const state = recovery ? 'unreadable' : (await page.$('#run')) ? 'run' : 'sanctuary';
      const { current } = await slots();
      const after = state === 'run' ? (await runState()).revision : null;
      trials.push({
        delay_ms: delay,
        before: before.revision,
        reopened: state,
        revision_after: after,
        record_ok: current?.format === 'luna-local-save',
      });
      if ((await page.$('#run')) && (await runState()).ending) await page.click('#to-sanctuary');
    }
    const bad = trials.filter((t) => t.reopened === 'unreadable' || !t.record_ok);
    assert(bad.length === 0, `${bad.length} of ${trials.length} interrupted writes left no readable save`);
    return {
      trials: trials.length,
      readable_after_kill: trials.length - bad.length,
      unreadable: bad.length,
      detail: trials,
    };
  },

  // AC5: a save too large for the account is shown, play continues, and saving resumes; the stored save stays whole.
  async 'storage-full'() {
    await fresh();
    await routeSaves();
    await openLocal();
    await startRun();
    await retreat();
    const before = await slots();
    saveFault = (r) => r.method() === 'PUT' && { status: 413, body: { code: 'save_too_large', retryable: false } };
    await startRun();
    await walk(1);
    await page.waitForFunction(() => document.querySelector('#local-storage')?.dataset.problem === 'full', null, {
      timeout: 15000,
    });
    const shown = await page.$eval('#local-storage', (e) => e.textContent);
    await shots('storage-full');
    const during = await slots();
    assert(JSON.stringify(during) === JSON.stringify(before), 'a refused write changed the stored slots');
    const exportedText = await exportSave();
    assert(JSON.parse(exportedText).run !== null, 'the export during a storage failure lost the run in progress');
    saveFault = null;
    await walk(1);
    await page.waitForFunction(() => document.querySelector('#local-storage')?.dataset.problem === '', null, {
      timeout: 15000,
    });
    const recovered = await notice();
    const after = await slots();
    assert(after.current.run !== null, 'the run in progress was not saved once writes worked again');
    return {
      simulated: 'PUT /saves/v1 answered 413 save_too_large',
      shown,
      stored_unchanged_during_failure: true,
      export_worked: true,
      recovered_notice: recovered,
    };
  },

  // AC5: the service cannot be reached while playing: the player is told, play goes on, export works, saving resumes.
  async 'save-unreachable'() {
    await fresh();
    await routeSaves();
    await openLocal();
    saveFault = (r) => r.method() === 'PUT' && 'abort';
    await startRun();
    await page.waitForFunction(
      () => document.querySelector('#local-storage')?.dataset.problem === 'unavailable',
      null,
      {
        timeout: 30000,
      },
    );
    const shown = await page.$eval('#local-storage', (e) => e.textContent);
    await retreat();
    const text = await exportSave();
    assert(
      JSON.parse(JSON.parse(text).files['settlements-v1.json']).receipts.length === 1,
      'the export lost the expedition',
    );
    saveFault = null;
    await startRun();
    await page.waitForFunction(() => document.querySelector('#local-storage')?.dataset.problem === '', null, {
      timeout: 30000,
    });
    const stored = JSON.parse((await slots()).current.files['settlements-v1.json']).receipts.length;
    assert(stored === 1, `after reconnecting the account holds ${stored} receipts`);
    await shots('save-unreachable');
    return { shown, played: true, export_receipts: 1, stored_receipts_after_reconnect: stored };
  },

  // #503: the save was changed on another device; this page's next write is refused and nothing is overwritten.
  async 'save-conflict'() {
    await fresh();
    await openLocal();
    await startRun();
    await retreat();
    const elsewhere = { ...(await slots()).current, savedAt: 'another-device' };
    await putSlot('current', elsewhere);
    await startRun();
    await page.waitForFunction(() => document.querySelector('#local-storage')?.dataset.problem === 'conflict', null, {
      timeout: 15000,
    });
    const shown = await page.$eval('#local-storage', (e) => e.textContent);
    const kept = (await slots()).current.savedAt;
    assert(kept === 'another-device', `the other device's save was overwritten (${kept})`);
    await shots('save-conflict');
    return { shown, other_device_save_kept: true };
  },

  // AC5: the save cannot be read when the game opens: nothing is played over it, and Try again opens it.
  async 'open-failure'() {
    await fresh();
    await openLocal();
    await startRun();
    await retreat();
    const kept = await slots();
    await routeSaves();
    let failures = 4; // every attempt of one read
    saveFault = (r) => r.method() === 'GET' && failures-- > 0 && 'abort';
    await openLocal();
    const failure = await page.$eval('#local-recovery', (e) => e.dataset.failure);
    assert(failure === 'save_unavailable', `recovery shows ${failure}`);
    await page.getByRole('button', { name: 'Try again', exact: true }).click();
    await page.waitForSelector('#sanctuary', { timeout: 30000 });
    const after = await slots();
    assert(JSON.stringify(after.current) === JSON.stringify(kept.current), 'the save changed across the failed open');
    assert((await settled()) === 1, 'Try again did not open the stored save');
    saveFault = null;
    return { shown: failure, stored_save_unchanged: true, reopened_settled: 1 };
  },

  // AC4: a save from a newer build is kept unchanged, can be exported, and a new save keeps it restorable.
  async 'newer-save'() {
    await fresh();
    await openLocal();
    await startRun();
    await retreat();
    const { current } = await slots();
    const newer = { ...current, save: 2 };
    await putSlot('current', newer);
    await page.reload();
    await openLocal();
    const failure = await page.$eval('#local-recovery', (e) => e.dataset.failure);
    assert(failure === 'newer_save', `recovery shows ${failure}`);
    await shots('newer-save');
    const backup = await (async () => {
      const download = page.waitForEvent('download');
      await page.getByRole('button', { name: 'Export save', exact: true }).click();
      return JSON.parse(readFileSync(await (await download).path(), 'utf8'));
    })();
    assert(backup.save === 2, 'the backup is not the newer save');
    const untouched = (await slots()).current.save === 2;
    await page.getByRole('button', { name: 'Start a new save', exact: true }).click();
    await page.getByRole('button', { name: 'Confirm: start a new save', exact: true }).click();
    await page.waitForSelector('#sanctuary');
    const kept = (await slots()).previous?.save;
    assert(kept === 2, 'starting a new save dropped the newer save');
    return { failure, backup_save_version: backup.save, untouched_until_choice: untouched, kept_as_previous: kept };
  },

  // AC4: an unreadable current save is kept; the previous readable save can be restored.
  async unreadable() {
    await fresh();
    await openLocal();
    await startRun();
    await retreat();
    await startRun();
    await retreat();
    await putSlot('current', { format: 'something-else' });
    await page.reload();
    await openLocal();
    const failure = await page.$eval('#local-recovery', (e) => e.dataset.failure);
    assert(failure === 'unreadable', `recovery shows ${failure}`);
    await page.getByRole('button', { name: 'Restore previous save', exact: true }).click();
    // Previous is the save before the last settled change: here, the second run just after it started.
    await page.waitForSelector('#sanctuary, #run', { timeout: 30000 });
    const restored = (await page.$('#run')) ? { run: await runState() } : { settled: await settled() };
    const kept = (await slots()).previous;
    assert(kept?.format === 'something-else', 'the unreadable save was not kept as previous');
    return { failure, restored, unreadable_kept_as_previous: true };
  },

  // One Worker owns the save: a second tab is told, and can play once the first one leaves.
  async 'second-tab'() {
    await fresh();
    await openLocal();
    const other = await context.newPage();
    await openLocal(other);
    const failure = await other.$eval('#local-recovery', (e) => e.dataset.failure);
    assert(failure === 'busy', `the second tab shows ${failure}`);
    await page.goto(ORIGIN);
    await other.getByRole('button', { name: 'Try again', exact: true }).click();
    await other.waitForSelector('#sanctuary', { timeout: 30000 });
    await other.close();
    return { second_tab: failure, after_first_left: 'opened' };
  },

  // AC2/AC5: an edited single-player save never reaches the online economy, and no token is kept in the browser.
  async isolation() {
    await fresh();
    await openLocal();
    const forged = structuredClone(exported.record);
    const file = JSON.parse(forged.files['settlements-v1.json']);
    // The most one receipt may carry (DustVeins.MAX_DUST); Java refuses a bigger one as an invalid save.
    file.receipts[0].result.dust_awarded = 110;
    forged.files['settlements-v1.json'] = JSON.stringify(file);
    await importText('forged.json', JSON.stringify(forged));
    const importNotice = await notice();
    const localDust = await dust();
    assert(localDust === 110, `the forged save shows ${localDust} dust in single-player`);
    const balances = await call('GET', '/economy/v1/balances', null, await apiToken());
    const stored = await page.evaluate(() => ({
      local: Object.keys(localStorage),
      session: Object.keys(sessionStorage),
    }));
    const leaked = JSON.stringify(stored).includes('Token') || JSON.stringify(await slots()).includes('accessToken');
    assert(balances.body?.luna_dust === 0, `the online account shows ${JSON.stringify(balances.body)}`);
    assert(!leaked, 'a token was found in browser storage or the save');
    return {
      import_notice: importNotice,
      forged_single_player_dust: localDust,
      online_balances: balances,
      browser_storage_keys: stored,
      token_in_browser_or_save: leaked,
    };
  },
};

// ---- run -------------------------------------------------------------------------------------------------------
mkdirSync(OUT, { recursive: true });
let failed = 0;
for (const [name, run] of Object.entries(scenarios)) {
  if (ONLY && !ONLY.includes(name)) continue;
  try {
    results[name] = { pass: true, ...(await run()) };
    console.log(`PASS ${name}`);
  } catch (error) {
    failed++;
    results[name] = { pass: false, reason: error.message.split('\n')[0] };
    console.log(`FAIL ${name}: ${results[name].reason}`);
    await page?.screenshot({ path: join(OUT, `local-${name}-failure.png`) }).catch(() => undefined);
  }
}
const version = await browser.version();
await browser.close();
server.close();
writeFileSync(
  join(OUT, 'e2e-local.json'),
  `${JSON.stringify({ chrome: version, origin_api_requests: apiLog, scenarios: results }, null, 1)}\n`,
);
process.exit(failed ? 1 : 0);
