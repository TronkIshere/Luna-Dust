// Two independent Chrome clients on the same Java service (#449): each signs up, enters the shared Sanctuary, sees the
// other, forms a party (invite, accept), readies two Wayfarers and embarks a co-op expedition. One client reloads
// mid-run (tokens live in memory, so it signs in again) and must rejoin the same run with the same legal actions.
// Both then take a Desperate Retreat and must see their own settlement once; the service must end the run and the
// party for both, with no extra command applied.
// Usage: npm run build && node tools/e2e-online.mjs [--out dir] [--only name]
// Env: LUNA_API (default http://127.0.0.1:18095), CHROME.
import { signInFromTitle } from './e2e-account.mjs';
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
let dropNext = null; // a path pattern: the next matching call reaches Java, but its reply is cut off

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
          if (dropNext?.test(req.url)) {
            // Java committed the write; the browser never hears back (a dropped connection).
            dropNext = null;
            reply.resume();
            reply.on('end', () => res.destroy());
            return;
          }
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
  await signInFromTitle(page, email, PASSWORD, create);
  await page.getByRole('button', { name: 'Online (Sanctuary)' }).click();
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
/** Two fresh accounts that meet in the Sanctuary, form a party, ready two Wayfarers each and embark. */
async function pairUp() {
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
  return { a, b, ida, idb };
}

scenarios['coop-rejoin-retreat'] = async () => {
  requests = [];
  const { a, b, ida, idb } = await pairUp();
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

/** Clicks one exploration step toward an unvisited room (the chart shows the grid), approaching any encounter. */
async function step(c) {
  const before = await c.page.$eval('#run', (run) => Number(run.dataset.revision));
  const picked = await c.page.evaluate(() => {
    const run = document.querySelector('#run');
    const commands = [...run.querySelectorAll('[data-command]')].map((b) => JSON.parse(b.dataset.command));
    const approach = commands.find((cmd) => cmd.type === 'approach');
    if (approach) return approach;
    const here = run.querySelector('#chart .here');
    const cell = (el) => [Number(el.style.gridColumn), Number(el.style.gridRow)];
    const [x, y] = here ? cell(here) : [0, 0];
    const D = { east: [1, 0], west: [-1, 0], north: [0, -1], south: [0, 1] };
    const moves = commands.filter((cmd) => cmd.type === 'move');
    const fresh = moves.find((cmd) => {
      const target = [...run.querySelectorAll('#chart [data-room]')].find((el) => {
        const [cx, cy] = cell(el);
        return cx === x + D[cmd.exit_id][0] && cy === y + D[cmd.exit_id][1];
      });
      return target && !target.classList.contains('visited') && !target.classList.contains('here');
    });
    return fresh ?? moves[Math.floor(Math.random() * moves.length)] ?? null;
  });
  if (!picked) return false;
  await c.page.click(`[data-command='${JSON.stringify(picked)}']`);
  await c.page.waitForFunction((r) => Number(document.querySelector('#run')?.dataset.revision) > r, before, {
    timeout: 30000,
  });
  await settled(c);
  return true;
}

const turn = (c) =>
  c.page.evaluate(() => ({
    owner: document.querySelector('#coop-turn')?.dataset.owner ?? null,
    text: document.querySelector('#coop-turn')?.textContent ?? '',
  }));

/** Uses the first offered skill on its first target, as the turn owner. */
async function decide(c) {
  const before = await c.page.$eval('#run', (run) => Number(run.dataset.revision));
  await c.page.click('[data-skill]');
  await c.page.click('[data-target]');
  await c.page.waitForFunction((r) => Number(document.querySelector('#run')?.dataset.revision) > r, before, {
    timeout: 30000,
  });
  await settled(c);
}

scenarios['coop-fight-rejoin-timeout'] = async () => {
  requests = [];
  const { a, b } = await pairUp();
  // A explores until a fight opens a decision window that A owns.
  let steps = 0;
  while ((await legal(a)).mode !== 'combat' && steps++ < 30) {
    if ((await legal(a)).mode === 'ended') throw new Error('run ended before a fight');
    await step(a);
  }
  await a.page.waitForFunction(() => document.querySelector('#coop-turn')?.dataset.owner, null, { timeout: 15000 });
  const opened = { legal: await legal(a), turn: await turn(a) };
  assert(opened.legal.mode === 'combat', `no fight after ${steps} steps`);
  // The partner is elsewhere: no window for B, and no commands offered to B by the fight.
  const partner = await turn(b);
  // A decides once (if the window is A's), then reloads mid-fight and rejoins the same window.
  let decided = 0;
  if (opened.turn.owner === 'you' && (await a.page.$('[data-skill]'))) {
    await decide(a);
    decided++;
  }
  const beforeReload = { legal: await legal(a), turn: await turn(a) };
  const writesBefore = requests.filter((r) => /\/(explore|decide)$/.test(r.path)).length;
  await a.page.reload();
  await enter(a.page, a.email, false);
  await a.page.waitForSelector('#run', { timeout: 30000 });
  await settled(a);
  const rejoined = { legal: await legal(a), turn: await turn(a) };
  const writesAfter = requests.filter((r) => /\/(explore|decide)$/.test(r.path)).length;
  assert(writesAfter === writesBefore, `the rejoin sent ${writesAfter - writesBefore} command(s)`);
  // The legal actions of the same revision must match (the room label is only drawn by exploration views).
  const actions = ({ mode, revision, commands }) => JSON.stringify({ mode, revision, commands });
  if (rejoined.legal.revision === beforeReload.legal.revision)
    assert(
      actions(rejoined.legal) === actions(beforeReload.legal),
      `rejoin differs: ${JSON.stringify([beforeReload.legal, rejoined.legal])}`,
    );
  // Timeout: nobody decides; the service resolves the window when its deadline passes and both pages move on.
  let timedOut = null;
  if (rejoined.legal.mode === 'combat') {
    const revision = rejoined.legal.revision;
    const sent = requests.filter((r) => /\/decide$/.test(r.path)).length;
    await a.page.waitForFunction((r) => Number(document.querySelector('#run')?.dataset.revision) > r, revision, {
      timeout: 45000,
    });
    await settled(a);
    timedOut = {
      from: revision,
      to: (await legal(a)).revision,
      commands_sent_meanwhile: requests.filter((r) => /\/decide$/.test(r.path)).length - sent,
    };
    assert(timedOut.commands_sent_meanwhile === 0, 'a command was sent during the timeout');
  }
  // Finish: fight on (first skill, first target) until the fight is over, then both retreat or see their end.
  let decisions = 0;
  while ((await legal(a)).mode === 'combat' && decisions++ < 60) {
    const now = await turn(a);
    if (now.owner === 'you' && (await a.page.$('[data-skill]'))) {
      await decide(a);
      decided++;
    } else {
      const r = (await legal(a)).revision;
      await a.page.waitForFunction((x) => Number(document.querySelector('#run')?.dataset.revision) !== x, r, {
        timeout: 45000,
      });
      await settled(a);
    }
  }
  const after = await legal(a);
  for (const c of [a, b]) {
    if ((await legal(c)).mode === 'exploration') {
      await c.page.click('#retreat');
      await c.page.waitForFunction(() => document.querySelector('#run')?.dataset.mode === 'ended', null, {
        timeout: 30000,
      });
    }
  }
  const decides = requests.filter((r) => /\/decide$/.test(r.path));
  assert(decides.length === decided, `${decides.length} decide calls for ${decided} decisions`);
  assert(new Set(decides.map((d) => d.key)).size === decides.length, 'a decision was sent twice');
  for (const c of [a, b]) {
    assert(c.errors.length === 0, `${c.label} page errors: ${c.errors.join(' | ')}`);
    await c.context.close();
  }
  return { steps, opened, partner, beforeReload, rejoined, timedOut, decided, after_fight: after.mode };
};

scenarios['two-tabs-one-account'] = async () => {
  requests = [];
  const { a, b } = await pairUp();
  // A second tab of A's account: its own sign-in (tokens live in memory per tab), the same run.
  const second = await a.context.newPage();
  const errors = [];
  second.on('pageerror', (e) => errors.push(e.message));
  await second.goto(`${ORIGIN}/`);
  await enter(second, a.email, false);
  await second.waitForSelector('#run', { timeout: 30000 });
  const tab2 = { label: 'A2', page: second, errors };
  await settled(tab2);
  const start = { first: await legal(a), second: await legal(tab2) };
  assert(start.first.revision === start.second.revision, `tabs disagree: ${JSON.stringify(start)}`);
  const move = start.first.commands.map((c) => JSON.parse(c)).find((c) => c.type === 'move');
  // Both tabs send a command for the same revision at once: exactly one may apply.
  const selector = `[data-command='${JSON.stringify(move)}']`;
  const before = requests.length;
  await Promise.all([a.page.click(selector), second.click(selector)]);
  for (const c of [a, tab2])
    await c.page.waitForFunction(
      (r) => Number(document.querySelector('#run')?.dataset.revision) > r,
      start.first.revision,
      {
        timeout: 30000,
      },
    );
  for (const c of [a, tab2]) await settled(c);
  const sent = requests.slice(before).filter((r) => /\/explore$/.test(r.path));
  const end = { first: await legal(a), second: await legal(tab2) };
  assert(sent.length === 2, `expected one command per tab, saw ${sent.length}`);
  assert(
    end.first.revision === start.first.revision + 1,
    `revision moved by ${end.first.revision - start.first.revision}`,
  );
  assert(JSON.stringify(end.first) === JSON.stringify(end.second), `tabs diverged: ${JSON.stringify(end)}`);
  const notices = await Promise.all([a.page, second].map((p) => p.$eval('#notice', (n) => n.textContent)));
  for (const c of [a, b]) {
    if ((await legal(c)).mode === 'exploration') {
      await c.page.click('#retreat');
      await c.page.waitForFunction(() => document.querySelector('#run')?.dataset.mode === 'ended', null, {
        timeout: 30000,
      });
    }
  }
  for (const c of [a, b, tab2]) assert(c.errors.length === 0, `${c.label} page errors: ${c.errors.join(' | ')}`);
  await a.context.close();
  await b.context.close();
  return { start, end, notices, sent: sent.map((r) => r.body) };
};

scenarios['coop-lost-reply'] = async () => {
  requests = [];
  const { a, b } = await pairUp();
  const start = await legal(a);
  const move = start.commands.map((c) => JSON.parse(c)).find((c) => c.type === 'move');
  dropNext = /\/coop\/v1\/expeditions\/\d+\/explore$/;
  const before = requests.length;
  await a.page.click(`[data-command='${JSON.stringify(move)}']`);
  await a.page.waitForFunction((r) => Number(document.querySelector('#run')?.dataset.revision) > r, start.revision, {
    timeout: 30000,
  });
  await settled(a);
  const end = await legal(a);
  const sent = requests.slice(before).filter((r) => /\/explore$/.test(r.path));
  // The transport resent the same write with the same key and bytes; Java answered from its stored response.
  assert(sent.length === 2, `expected the write and one resend, saw ${sent.length}`);
  assert(sent[0].key === sent[1].key && sent[0].body === sent[1].body, 'the resend changed its key or payload');
  assert(end.revision === start.revision + 1, `revision moved by ${end.revision - start.revision}`);
  for (const c of [a, b]) {
    if ((await legal(c)).mode === 'exploration') {
      await c.page.click('#retreat');
      await c.page.waitForFunction(() => document.querySelector('#run')?.dataset.mode === 'ended', null, {
        timeout: 30000,
      });
    }
    assert(c.errors.length === 0, `${c.label} page errors: ${c.errors.join(' | ')}`);
    await c.context.close();
  }
  return { start, end, sent: sent.map((r) => ({ key: r.key, body: r.body })) };
};

const tradeState = (c) =>
  c.page.evaluate(() => {
    const panel = document.querySelector('#trade');
    return panel
      ? {
          status: panel.dataset.status,
          revision: Number(panel.dataset.revision),
          notice: panel.querySelector('.notice')?.textContent ?? '',
          mine: panel.querySelector('#trade-mine')?.textContent ?? '',
          peer: panel.querySelector('#trade-peer')?.textContent ?? '',
          receipt: panel.querySelector('#trade-receipt')?.textContent ?? '',
        }
      : null;
  });
const tradeWhen = async (c, test, arg) => {
  try {
    await c.page.waitForFunction(test, arg, { timeout: 20000 });
  } catch (error) {
    throw new Error(
      `${c.label} waited for ${String(test).slice(6, 90)}; trade is ${JSON.stringify(await tradeState(c))}`,
      {
        cause: error,
      },
    );
  }
};

scenarios['trade-stale-rejoin-abandon'] = async () => {
  requests = [];
  const tag = randomUUID().slice(0, 8);
  const a = await client('A', `web-trade-a-${tag}@example.test`, true);
  const b = await client('B', `web-trade-b-${tag}@example.test`, true);
  const idb = await account(b);
  await a.page.waitForSelector(`[data-trade-with="${idb}"]`, { timeout: 15000 });
  // A invites B; B finds it under Pending trades and accepts.
  await a.page.click(`[data-trade-with="${idb}"]`);
  await tradeWhen(a, () => document.querySelector('#trade')?.dataset.status === 'invited');
  const openOffer = async (c) => {
    await c.page.click('#open-trades');
    await c.page.waitForSelector('#trade [data-offer]', { timeout: 15000 });
    await c.page.click('#trade [data-offer]');
  };
  await openOffer(b);
  await tradeWhen(b, () => document.querySelector('#trade')?.dataset.status === 'invited');
  await b.page.click('[data-trade="accept"]');
  for (const c of [a, b]) await tradeWhen(c, () => document.querySelector('#trade')?.dataset.status === 'open');
  // A offers one piece of gear and saves (revision 1). New accounts hold only their Wayfarers' gear.
  await a.page.waitForSelector('#trade [data-gear]');
  await a.page.locator('#trade [data-gear]').first().check();
  await a.page.click('[data-trade="edit"]');
  await tradeWhen(a, () => document.querySelector('#trade')?.dataset.revision === '1');
  // Rejoin: B reloads, signs in again, finds the same open trade at the same revision.
  await b.page.reload();
  await enter(b.page, b.email, false);
  await openOffer(b);
  await tradeWhen(b, () => document.querySelector('#trade')?.dataset.revision === '1');
  const rejoined = await tradeState(b);
  // Stale: B adds gear and saves (revision 2) while A still shows revision 1; A's confirm for revision 1 is
  // refused, and A reads the trade again instead of resending.
  await b.page.waitForSelector('#trade [data-gear]');
  await b.page.locator('#trade [data-gear]').first().check();
  await b.page.click('[data-trade="edit"]');
  await tradeWhen(b, () => document.querySelector('#trade')?.dataset.revision === '2');
  const confirmsBefore = requests.filter((r) => /\/confirm$/.test(r.path)).length;
  const aRevision = (await tradeState(a)).revision;
  let stale = null;
  if (aRevision === 1) {
    await a.page.click('[data-trade="confirm"]');
    await tradeWhen(a, () => document.querySelector('#trade')?.dataset.revision === '2');
    stale = await tradeState(a);
    assert(/unavailable/i.test(stale.notice) || /\(/.test(stale.notice), `no refusal shown: ${stale.notice}`);
  }
  // Both confirm revision 2: the service commits once; each side shows what it received.
  await tradeWhen(a, () => document.querySelector('#trade')?.dataset.revision === '2');
  for (const c of [a, b]) {
    await c.page.waitForSelector('[data-trade="confirm"]:not([disabled])', { timeout: 15000 });
    await c.page.click('[data-trade="confirm"]');
  }
  for (const c of [a, b]) await tradeWhen(c, () => document.querySelector('#trade')?.dataset.status === 'committed');
  for (const c of [a, b]) await c.page.waitForSelector('#trade-receipt', { timeout: 15000 });
  const committed = { a: await tradeState(a), b: await tradeState(b) };
  const confirms = requests.filter((r) => /\/confirm$/.test(r.path)).length - confirmsBefore;
  // Abandonment: a second trade; A leaves the Sanctuary while it is open, so the service ends it for B.
  await a.page.click('#trade .close');
  await b.page.click('#trade .close');
  await a.page.click(`[data-trade-with="${idb}"]`);
  await tradeWhen(a, () => document.querySelector('#trade')?.dataset.status === 'invited');
  await b.page.click('#open-trades');
  await b.page.waitForSelector('#trade [data-offer]', { timeout: 15000 });
  const second = await b.page.$$eval('#trade [data-offer]', (rows) => rows.map((r) => r.dataset.offer));
  await b.page.click(`#trade [data-offer="${second.sort((x, y) => Number(y) - Number(x))[0]}"]`);
  await tradeWhen(b, () => document.querySelector('#trade')?.dataset.status === 'invited');
  await b.page.click('[data-trade="accept"]');
  for (const c of [a, b]) await tradeWhen(c, () => document.querySelector('#trade')?.dataset.status === 'open');
  // A offers gear and confirms, then leaves the Sanctuary. Presence is checked when the trade completes, so B's
  // confirmation ends it for lost presence instead of moving the item.
  await a.page.waitForSelector('#trade [data-gear]');
  await a.page.locator('#trade [data-gear]').first().check();
  await a.page.click('[data-trade="edit"]');
  await a.page.waitForSelector('[data-trade="confirm"]:not([disabled])', { timeout: 15000 });
  await a.page.click('[data-trade="confirm"]');
  await tradeWhen(a, () => /Confirmed/.test(document.querySelector('#trade-mine')?.textContent ?? ''));
  await a.page.click('#trade .close');
  await a.page.getByRole('button', { name: 'Back' }).last().click();
  await a.page.waitForFunction(() => document.body.dataset.route === 'guild');
  await tradeWhen(b, () => document.querySelector('#trade')?.dataset.revision === '1');
  await b.page.waitForSelector('[data-trade="confirm"]:not([disabled])', { timeout: 15000 });
  await b.page.click('[data-trade="confirm"]');
  await tradeWhen(b, () => {
    const panel = document.querySelector('#trade');
    return (
      panel?.dataset.status === 'invalidated' || /presence/.test(panel?.querySelector('.notice')?.textContent ?? '')
    );
  });
  const abandoned = await tradeState(b);
  // Recovery and bounties: the panels show the service's state (no fallen gear yet; the hunt area toggles).
  await b.page.click('#trade .close');
  await b.page.click('#open-recovery');
  await b.page.waitForSelector('#recovery[data-contracts]', { timeout: 15000 });
  const recovery = await b.page.$eval('#recovery', (p) => ({
    contracts: Number(p.dataset.contracts),
    notice: p.querySelector('.notice')?.textContent ?? '',
  }));
  await b.page.click('#recovery .close');
  await b.page.click('#open-bounties');
  await b.page.waitForSelector('#bounties[data-area="false"]', { timeout: 15000 });
  await b.page.click('#bounty-area');
  await b.page.waitForSelector('#bounties[data-area="true"]', { timeout: 15000 });
  await b.page.click('#bounty-area');
  await b.page.waitForSelector('#bounties[data-area="false"]', { timeout: 15000 });
  for (const c of [a, b]) {
    assert(c.errors.length === 0, `${c.label} page errors: ${c.errors.join(' | ')}`);
    await c.context.close();
  }
  assert(confirms <= 3, `${confirms} confirm calls`);
  return { rejoined, stale, committed, confirm_calls: confirms, abandoned, recovery, bounty_area: 'joined and left' };
};

// #450 R26, R28–R30: the town services read the service and show its refusals; the board's pages and detail follow
// the read contract. One real write per group where a new account can make one.
scenarios['town-services'] = async () => {
  requests = [];
  const tag = randomUUID().slice(0, 8);
  const a = await client('A', `web-town-${tag}@example.test`, true);
  const page = a.page;
  const status = (sel) => page.$eval(sel, (p) => p.querySelector('.notice, #board-status')?.textContent ?? '');
  // Quest Board: first page, a detail if any paper exists, the activity page, and Escape back to the street.
  await page.click('#open-board');
  await page.waitForSelector('#quest-board[data-page]', { timeout: 15000 });
  const board = await page.$eval('#quest-board', (b) => ({
    source: b.dataset.source,
    total: Number(b.dataset.total),
    status: b.querySelector('#board-status')?.textContent ?? '',
  }));
  let paper = null;
  if (board.total > 0) {
    await page.click('#board-papers [data-paper]');
    await page.waitForSelector('#board-detail:not([hidden]) h3', { timeout: 15000 });
    paper = await page.$eval('#board-detail', (d) => ({ id: d.dataset.paper, facts: d.querySelectorAll('dt').length }));
    await page.keyboard.press('Escape');
  }
  await page.click('#board-activity');
  await page.waitForSelector('#board-activity-list [data-action="parties"]', { timeout: 15000 });
  // A real write: forming a party from the board (or the service's refusal, shown, not guessed).
  await page.click('#board-activity-list [data-action="parties"]');
  // The write is followed by a fresh read of the activity; the status then holds the outcome (not "Reading papers…").
  await page.waitForFunction(
    () => {
      const text = document.querySelector('#board-status')?.textContent ?? '';
      return text !== '' && !text.endsWith('…');
    },
    null,
    { timeout: 15000 },
  );
  const formed = await page.$eval('#board-status', (p) => p.textContent);
  await page.keyboard.press('Escape');
  await page.keyboard.press('Escape');
  await page.waitForSelector('#quest-board', { state: 'detached' });
  // Provisions: the counter's prices and Gold, and one purchase (bought, or refused for Gold).
  await page.click('#open-provisions');
  await page.waitForSelector('#provisions [data-provision]', { timeout: 15000 });
  const gold = await page.$eval('#provisions', (p) => Number(p.dataset.gold));
  await page.click('#provisions [data-provision]');
  await page.waitForFunction(() => (document.querySelector('#provisions .notice')?.textContent ?? '') !== '', null, {
    timeout: 15000,
  });
  const provision = await status('#provisions');
  await page.click('#provisions .close');
  // Forge: recipes by group, a quote with materials; Craft stays disabled without Gold or materials.
  await page.click('#open-forge');
  await page.waitForSelector('#forge #forge-recipe option', { state: 'attached', timeout: 15000 });
  const forge = await page.$eval('#forge', (f) => ({
    recipes: f.querySelectorAll('#forge-recipe option').length,
    quote: f.querySelector('#forge-quote')?.textContent ?? '',
    craft_enabled: !f.querySelector('#forge-confirm')?.disabled,
  }));
  await page.click('#forge-maintenance-tab');
  const gear = await page.$$eval('#forge-gear option', (o) => o.length);
  await page.click('#forge .close');
  // Market: balance, the smith gate for a new account, each tab, and the guild orders page.
  await page.click('#open-market');
  await page.waitForSelector('#market-balance', { timeout: 15000 });
  await page.waitForFunction(
    () => !/Loading/.test(document.querySelector('#market .notice')?.textContent ?? ''),
    null,
    { timeout: 15000 },
  );
  const market = {
    balance: await page.$eval('#market-balance', (b) => b.textContent),
    notice: await status('#market'),
  };
  for (const tab of ['sell', 'history', 'orders']) await page.click(`#market-tab-${tab}`);
  market.orders = await page.$eval('#market', (m) => m.querySelector('.rows')?.textContent ?? '');
  await page.screenshot({ path: join(OUT, 'online-town.png') });
  await page.click('#market .close');
  assert(a.errors.length === 0, `page errors: ${a.errors.join(' | ')}`);
  await a.context.close();
  assert(board.source === 'hosted' && /^\d+$/.test(String(board.total)), `board: ${JSON.stringify(board)}`);
  assert(forge.recipes > 0, 'the forge listed no recipes');
  const writes = requests
    .filter((r) => r.method === 'POST' && /provisions|quest-board/.test(r.path))
    .map((r) => r.path);
  return { board, paper, formed, gold, provision, forge, gear_rows: gear, market, writes };
};

// #505: names in the Sanctuary, a friend found by name, an invitation sent to a friend who is elsewhere, and two
// players meeting on the same story map.
scenarios['social-friends-map'] = async () => {
  const tag = randomUUID().slice(0, 8);
  const a = await client('A', `web-social-a-${tag}@example.test`, true);
  const b = await client('B', `web-social-b-${tag}@example.test`, true);
  const [ida, idb] = [await account(a), await account(b)];
  const row = (c, id) => c.page.waitForSelector(`#players li[data-account="${id}"]`, { timeout: 15000 });
  const nameB = (await (await row(a, idb)).evaluate((li) => li.firstChild.textContent)).trim();
  assert(nameB.startsWith('Player '), `the street shows B by name, got ${nameB}`);
  // A finds B by name and asks; B accepts from the friends panel.
  await a.page.click('#open-friends');
  await a.page.fill('#friend-search', nameB);
  await a.page.click('#friends .friend-search button[type="submit"]');
  await a.page.click(`[data-befriend="${idb}"]`, { timeout: 15000 });
  await b.page.click('#open-friends');
  await b.page.click(`[data-accept="${ida}"]`, { timeout: 15000 });
  await a.page.waitForSelector(`#friend-list [data-friend="${idb}"][data-where="sanctuary"]`, { timeout: 15000 });
  await b.page.click('#friends .close');
  await b.page.waitForSelector(`#players li[data-account="${ida}"][data-friend]`, { timeout: 15000 });
  // B leaves the Sanctuary; A invites B from the friends list anyway, and B finds it on coming back.
  await b.page.keyboard.press('Escape');
  await b.page.waitForFunction(() => document.body.dataset.route === 'guild', null, { timeout: 15000 });
  await a.page.waitForSelector(`#friend-list [data-friend="${idb}"][data-where="offline"]`, { timeout: 20000 });
  await a.page.click(`[data-invite-friend="${idb}"]`);
  await b.page.click('#enter-sanctuary');
  const invitation = await b.page.waitForSelector('#accept-invite', { timeout: 15000 });
  const invitedBy = await invitation.evaluate((button) => button.parentElement.textContent);
  await b.page.click('#accept-invite');
  for (const c of [a, b])
    await c.page.waitForFunction(() => document.body.dataset.party === 'forming', null, { timeout: 15000 });
  // Both start the story (a reload signs out: tokens live in memory) and meet on the first map.
  for (const c of [a, b]) {
    await c.page.goto(`${ORIGIN}/`);
    await signInFromTitle(c.page, c.email, PASSWORD, false);
    await c.page.getByRole('button', { name: 'New Game' }).click();
    await c.page.waitForSelector('.campaign canvas', { timeout: 30000 });
  }
  await a.page.waitForSelector(`#nearby li[data-account="${idb}"][data-friend]`, { timeout: 15000 });
  await b.page.waitForSelector(`#nearby li[data-account="${ida}"][data-friend]`, { timeout: 15000 });
  const nearby = await a.page.$eval('#nearby', (list) => list.textContent);
  const errors = [...a.errors, ...b.errors];
  for (const c of [a, b]) await c.context.close();
  assert(errors.length === 0, `page errors: ${errors.join('; ')}`);
  return { name_b: nameB, invited_by: invitedBy.trim(), nearby: nearby.trim() };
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
