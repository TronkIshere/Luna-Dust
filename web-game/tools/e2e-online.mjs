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
  if (ONLY?.includes('cave-traces') || ONLY?.includes('well-canto'))
    await context.addInitScript(() => {
      localStorage.setItem('luna.settings', JSON.stringify({ master: 0 }));
    });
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
// A new party after different outcomes. The earlier leader is now helping the player who retreated.
async function regroupStory(a, b) {
  const leader = await account(a),
    guest = await account(b);
  for (const c of [a, b])
    await c.page.waitForFunction(() => document.body.dataset.party === 'none', null, { timeout: 15000 });
  await a.page.click('[data-invite="' + guest + '"]', { timeout: 10000 });
  await b.page.click('#accept-invite', { timeout: 10000 });
  for (const c of [a, b]) {
    await c.page.waitForSelector('[data-canto-account="' + leader + '"][data-role=support]', { timeout: 9000 });
    await c.page.waitForSelector('[data-canto-account="' + guest + '"][data-role=story]', { timeout: 9000 });
    assert(
      (await c.page.locator('.travel-terms').getAttribute('data-route')) === 'canto1:root_mother',
      'wrong shared route',
    );
  }
  await a.page.locator('.coop-ready').screenshot({ path: join(OUT, 'mixed-party.png') });
  const posted = a.page.waitForResponse((r) => r.url().endsWith('/posts') && r.request().method() === 'POST');
  await a.page.click('#recruit-party');
  const paper = (await (await posted).json()).id;
  await b.page.click('#open-board');
  await b.page.click('#board-papers [data-paper="' + paper + '"]', { timeout: 7000 });
  await b.page.waitForSelector('#board-detail [data-role=support]', { timeout: 6000 });
  await b.page.waitForSelector('#board-detail [data-role=story]', { timeout: 6000 });
  await b.page.waitForSelector('#board-prepare', { state: 'detached', timeout: 6000 });
  assert((await b.page.locator('#board-detail [data-action=applications]').count()) === 0, 'existing member can apply');
  assert(!(await b.page.locator('#board-detail').innerText()).includes('Moonwatch'), 'future objective leaked');
  await b.page.locator('#quest-board').screenshot({ path: join(OUT, 'mixed-paper.png') });
  return { members: 2, story: 1, support: 1, route: 'canto1:root_mother' };
}
if (ONLY?.includes('canto-return'))
  scenarios['canto-return'] = async () => {
    const tag = arg('--crew');
    if (!/^[a-f0-9]{8}$/.test(tag)) throw new Error('Expected a local well-canto fixture tag');
    const a = await client('0', 'crew-' + tag + '-0@example.test', false);
    const b = await client('1', 'crew-' + tag + '-1@example.test', false);
    try {
      return await regroupStory(a, b);
    } finally {
      await a.context.close();
      await b.context.close();
    }
  };
if (ONLY?.includes('living-contract'))
  scenarios['living-contract'] = async () => {
    const a = await client('Scout', 'scout-' + randomUUID() + '@example.test', true);
    const page = a.page;
    page.setDefaultTimeout(9000);
    try {
      await page.click('#open-board');
      await page.selectOption('#board-filter', 'expedition');
      await page.waitForSelector('#board-filter:enabled');
      const card = page.locator('#board-papers .paper', { hasText: 'Hunt' }).first();
      await card.focus();
      await page.keyboard.press('Enter');
      await page.waitForSelector('[data-writ=hunt]');
      await page.locator('#quest-board').screenshot({ path: join(OUT, 'hunt.png') });
      await page.keyboard.press('Escape');
      assert((await page.inputValue('#board-filter')) === 'expedition', 'lost filter');
      await card.click();
      await page.click('#board-prepare');
      await page.click('#board-launch');
      await page.waitForSelector('#run');
      await settled(a);
      const initial = await legal(a);
      await page.reload();
      await enter(page, a.email, false);
      await settled(a);
      assert(initial.room === (await legal(a)).room, 'solo session changed');
      await page.waitForSelector('#coop-turn:has-text("Reward protected")');
      await page.click('#retreat');
      await page.waitForSelector('#run[data-mode=ended]');
      await page.waitForSelector('#coop-turn:has-text("Failed")');
      await page.reload();
      await enter(page, a.email, false);
      await page.click('#open-board');
      await page.click('#board-activity');
      await page.waitForSelector('[data-contract]:has-text("Failed")');
      assert(!a.errors.length, a.errors);
      return { resumed: true, failed: true };
    } catch (e) {
      await page.screenshot({ path: join(OUT, 'failure.png') });
      console.log(a.errors, await page.locator('#notice').textContent());
      throw e;
    } finally {
      await a.context.close();
    }
  };
if (ONLY?.includes('living-board'))
  scenarios['living-board'] = async () => {
    const tag = randomUUID().slice(0, 8);
    const leader = await client('Leader', 'board-lead-' + tag + '@example.test', true);
    const guest = await client('Guest', 'board-guest-' + tag + '@example.test', true);
    const a = leader.page,
      b = guest.page;
    try {
      await a.click('#open-board');
      await a.click('#board-activity');
      await a.click('[data-action=parties]');
      await a.waitForSelector('#party', { state: 'attached', timeout: 8000 });
      await a.click('#board-close');
      const posted = a.waitForResponse((r) => r.url().endsWith('/posts') && r.request().method() === 'POST');
      await a.click('#recruit-party');
      const reply = await posted;
      if (!reply.ok()) throw new Error((await reply.text()).slice(0, 160));
      const paper = (await reply.json()).id;
      for (const page of [a, b]) {
        await page.click('#open-board');
        await page.click('#board-papers [data-paper="' + paper + '"]', { timeout: 6000 });
      }
      await b.click('[data-action=applications]');
      await a.click('[data-action=approve]', { timeout: 10000 });
      await b.waitForSelector('[data-action=confirm]', { timeout: 10000 });
      await b.locator('#quest-board').screenshot({ path: join(OUT, 'seat.png') });
      await b.click('[data-action=confirm]');
      await a.waitForSelector('#party[data-size="2"]', { state: 'attached', timeout: 8000 });
      await b.click('#board-close');
      await a.click('#board-prepare');
      await a.waitForSelector('#cancel-preparation', { timeout: 8000 });
      await b.waitForSelector('.travel-terms[data-route="canto1:root_mother"]');
      await a.click('#cancel-preparation');
      await a.waitForSelector('#cancel-preparation', { state: 'detached' });
      await a.click('#open-board');
      await a.locator('#board-papers .paper', { hasText: 'Hunt' }).first().click();
      await a.click('#board-prepare');
      for (const page of [a, b]) {
        // A previous vote is intentionally refused until the new plan reaches this member.
        await page.waitForSelector('.coop-ready .travel-terms[data-objective="hunt"]', { timeout: 10000 });
        for (let i = 0; i < 4; i++) await page.locator('[data-roster]').nth(i).check();
        const ready = page.waitForResponse((r) => r.url().endsWith('/ready'));
        await page.click('#coop-ready');
        assert((await ready).ok(), 'failed to approve hunt');
      }
      await a.waitForSelector('.travel-terms[data-ready="2"]', { timeout: 10000 });
      await a.click('#coop-embark');
      for (const page of [a, b]) {
        await page.waitForSelector('#run', { timeout: 10000 });
        await page.waitForSelector('#notice:has-text("Reward protected")', { timeout: 10000 });
      }
      assert((await legal(leader)).room === (await legal(guest)).room, 'different destinations');
      assert(!leader.errors.length && !guest.errors.length, 'board errors ' + leader.errors + guest.errors);
      return { members: 2, reviewed: true, prepared: true };
    } finally {
      await leader.context.close();
      await guest.context.close();
    }
  };
if (ONLY?.includes('living-sanctuary'))
  scenarios['living-sanctuary'] = async () => {
    const tag = randomUUID().slice(0, 8);
    const a = await client('A', 'street-a-' + tag + '@example.test', true);
    const b = await client('B', 'street-b-' + tag + '@example.test', true);
    try {
      const who = await account(b);
      await a.page.click('[data-account="' + who + '"] .street-name');
      await a.page.locator('.street-profile button').first().click();
      await b.page.click('#accept-invite');
      for (const c of [a, b]) {
        await c.page.waitForSelector('.travel-terms');
        await c.page.click('[data-channel=party]');
        for (const i of [0, 1, 2, 3]) await c.page.locator('[data-roster]').nth(i).check();
        const sent = c.page.waitForResponse((r) => r.url().endsWith('/ready'));
        await c.page.click('#coop-ready');
        assert((await sent).ok(), 'ready');
      }
      await a.page.waitForSelector('.travel-terms[data-ready="2"]');
      const box = a.page.locator('.sanctuary-chat form input');
      await box.fill('Take oil for the Well');
      await box.press('Enter');
      await b.page
        .locator('.chat-log')
        .getByText('Take oil for the Well', { exact: false })
        .waitFor({ timeout: 10000 });
      await b.page.click('.chat-log summary');
      await b.page.locator('.chat-log button').filter({ hasText: 'Block' }).click();
      await b.page.waitForSelector('.chat-log strong', { state: 'detached', timeout: 6000 });
      await a.page.selectOption('#coop-tier', 'medium');
      for (const c of [a, b]) {
        await c.page.waitForSelector('.travel-terms[data-tier="medium"][data-ready="0"]');
        assert((await c.page.locator('.travel-terms s').count()) >= 1, 'old value missing');
      }
      assert(await a.page.isDisabled('#coop-embark'), 'can launch before review');
      await b.page.click('.sanctuary-chat > details > summary');
      await b.page.click('.chat-settings button');
      await b.page.waitForSelector('.chat-log strong', { timeout: 7000 });
      await b.page.click('.sanctuary-chat > details > summary');
      await b.page.locator('.town').screenshot({ path: join(OUT, 'reconfirm.png') });
      for (const c of [a, b]) {
        await c.page.click('#coop-ready');
        await c.page.waitForFunction(() => Number(document.body.dataset.coopReady) > 0);
      }
      const launch = a.page.waitForResponse((r) => r.url().endsWith('/embark'), { timeout: 8000 });
      await a.page.click('#coop-embark');
      const result = await launch;
      if (!result.ok()) throw new Error('Launch ' + (await result.text()).slice(0, 240));
      for (const c of [a, b]) {
        await c.page.waitForSelector('#run', { timeout: 20000 });
        await c.page.click('.sanctuary-chat > summary');
        assert((await c.page.locator('[data-channel=party]').getAttribute('aria-pressed')) === 'true', 'party default');
      }
      await a.page.click('.chat-danger');
      await b.page.waitForSelector('.chat-ping', { timeout: 10000 });
      assert(!a.errors.length && !b.errors.length, 'page errors ' + a.errors + b.errors);
      return { clients: 2, readyAfterChange: 0, partyChat: true, danger: true };
    } finally {
      await a.context.close();
      await b.context.close();
    }
  };
async function raidJourney(team) {
  const lead = team[0];
  let revision = 0;
  const sync = async (c) => {
    await c.page.waitForSelector('#run[data-revision="' + String(revision) + '"]', { timeout: 12000 });
    await settled(c);
  };
  const send = async (c, selector) => {
    await sync(c);
    await c.page.locator(selector).first().click({ timeout: 6000 });
    revision++;
    await sync(c);
  };
  const capture = (c, name) => c.page.locator('#run').screenshot({ path: join(OUT, name + '.png') });
  const route = ['east', 'east', 'south', 'east', 'east', 'east'];
  for (const c of team) {
    for (const exit of route) {
      await send(c, '[data-exit=' + exit + ']');
      if (c === lead && (await c.page.$('#approach'))) {
        await send(c, '#approach');
        for (let i = 0; i < 70 && (await legal(c)).mode === 'combat'; i++) {
          const skills = c.page.locator('[data-skill][aria-disabled=false]');
          let hit = false;
          for (let k = 0; k < (await skills.count()); k++) {
            await skills.nth(k).click({ timeout: 4000 });
            if (await c.page.$('[data-target^=foe_]')) {
              await send(c, '[data-target^=foe_]');
              hit = true;
              break;
            }
          }
          assert(hit, 'solo patrol stalled');
        }
      }
    }
    assert((await legal(c)).room === 'b1', 'did not reach boss');
  }
  for (const c of team) await c.page.waitForSelector('.trace-scene[data-trace=ossuary_well]', { timeout: 7000 });
  await lead.page.waitForSelector('.room-signs[data-risk=certain]', { timeout: 5000 });
  await lead.page.waitForTimeout(1750);
  await lead.page.screenshot({ path: join(OUT, 'first-sighting.png') });
  await lead.page.keyboard.press('Escape');
  await lead.page.waitForSelector('.trace-scene', { state: 'detached', timeout: 3000 });
  await lead.page.click('.room-signs [data-read=ossuary_well]');
  await lead.page.waitForSelector('.trace-scene[open]');
  await lead.page.click('.trace-close');
  await send(lead, '#boss_ready');
  await sync(team[1]);
  assert(await team[1].page.$('.trace-scene[open]'), 'partner lost their private scene');
  assert((await legal(lead)).mode === 'exploration', 'battle timer started before everyone was ready');
  for (const c of team.slice(1)) await c.page.click('.trace-close');

  const ids = await Promise.all(team.map(account));
  const ordered = team.slice().sort((a, b) => Number(ids[team.indexOf(a)]) - Number(ids[team.indexOf(b)]));
  for (const [rank, c] of ordered.entries()) {
    if (rank % 4 === 0) continue;
    await sync(c);
    await c.page.selectOption('#formation-pick', testLoot ? '8' : String(rank % 4), { timeout: 7000 });
    revision++;
    await sync(c);
  }
  for (const c of team) {
    if (c === team.at(-1)) {
      await sync(c);
      await capture(c, 'muster');
    }
    await send(c, '#formation-ready');
  }
  await Promise.all(team.map(sync));
  if (testLoot) {
    const start = Date.now();
    assert(await lead.page.$('.enemy[data-max="188"]'), 'two-player boss hp');
    for (let n = 0; n < 120 && (await legal(lead)).mode === 'combat'; n++) {
      const actor =
        team[(await Promise.all(team.map((c) => c.page.locator('#coop-turn[data-owner=you]').count()))).indexOf(1)];
      assert(actor, 'no active controller');
      const skills = actor.page.locator('[data-skill][aria-disabled=false]');
      let picked = false;
      for (let i = 0; i < (await skills.count()); i++) {
        await skills.nth(i).click({ timeout: 4000 });
        if (await actor.page.$('.enemy[data-target]')) {
          picked = true;
          break;
        }
      }
      await send(actor, picked ? '.enemy[data-target]' : '#pass');
      await Promise.all(team.map(sync));
    }
    const seconds = (Date.now() - start) / 1000;
    await lead.page.waitForSelector('#loot-greed', { timeout: 8000 });
    await capture(lead, 'vote');
    await send(lead, (await lead.page.isEnabled('#loot-need')) ? '#loot-need' : '#loot-greed');
    await lead.page.reload();
    await enter(lead.page, lead.email, false);
    await sync(lead);
    assert(!(await lead.page.$('#loot-greed')), 'rejoin offered a second vote');
    await send(team[1], '#loot-pass');
    await Promise.all(team.map(sync));
    for (const c of team) assert((await c.page.getAttribute('[data-winner]', 'data-winner')) === ids[0], 'wrong owner');
    await capture(lead, 'winner');
    await capture(team[1], 'peer');
    if (testStory) {
      await send(team[1], '#retreat');
      await capture(team[1], 'incomplete');
      for (let i = 0; i < 4; i++) await send(lead, '[data-exit=east]');
      dropNext = /\/explore$/;
      await lead.page.click('#extract');
      await lead.page
        .waitForFunction(() => document.querySelector('#run')?.dataset.mode === 'ended', null, { timeout: 12000 })
        .catch(() => {});
      assert(dropNext === null, 'no lost extraction reply');
      for (const c of team) {
        await c.page.reload();
        await enter(c.page, c.email, false);
        const route = c === lead ? 'canto1:moonwatch_beast' : 'canto1:root_mother';
        await c.page.waitForSelector('#canto-journal[data-route="' + route + '"]', { timeout: 9000 });
        await c.page.click('#canto-journal > summary');
        await c.page.waitForSelector('[data-chosen="' + c.label + '"]', { state: 'attached' });
        assert((await c.page.locator('#canto-journal [data-entry]').count()) === 1, 'journal settlement count');
        await c.page.locator('#canto-journal').screenshot({ path: join(OUT, 'journal-' + c.label + '.png') });
      }
      await lead.page.click('#open-legacy');
      await lead.page.waitForSelector('#legacy [data-character] .legacy-stats', { timeout: 6000 });
      assert((await lead.page.locator('#legacy [data-life]').count()) >= 4, 'missing records');
      for (const button of await lead.page.locator('#legacy [data-life]').all()) {
        await button.click();
        if (await lead.page.isVisible('[data-memory=boss]')) break;
      }
      const share = lead.page.locator('[data-memory=boss] button');
      await share.click({ timeout: 5000 });
      await lead.page.waitForSelector('[data-memory=boss] button[aria-pressed=true]', { timeout: 5000 });
      await lead.page.locator('#legacy').screenshot({ path: join(OUT, 'memories.png') });
      await share.click();
      await lead.page.waitForSelector('[data-memory=boss] button[aria-pressed=false]', { timeout: 5000 });
      await lead.page.click('#legacy .close');
      await regroupStory(lead, team[1]);
      return { players: 2, seconds, lostReply: true, firstClears: 1, retreated: 1 };
    }
    console.log('LOOT PASS players=2 active_battle_seconds=' + seconds);
    return { players: team.length, seconds, revision };
  }
  const fronts = await Promise.all(
    team.map((c) => c.page.getAttribute('.fight-status', 'data-front', { timeout: 7000 })),
  );
  assert(fronts.filter((f) => f === 'A').length === 4 && fronts.filter((f) => f === 'B').length === 4, 'raid fronts');
  const observer = team[fronts.indexOf('A')];
  const hp = (c) => c.page.locator('.fight-status span').nth(1).textContent();
  const before = await hp(observer);
  assert(before === '525 HP', 'eight-player shared boss HP');
  for (let n = 1; n <= 2; n++) {
    const striker =
      team[(await Promise.all(team.map((c) => c.page.locator('#raid-break:enabled').count()))).indexOf(1)];
    assert(striker, 'no B controller');
    if (n === 1) {
      await striker.page.waitForSelector('#arena[data-ready=true] canvas');
      await striker.page.waitForSelector('[data-skill] img');
      await striker.page.waitForFunction(() =>
        [...document.querySelectorAll('[data-skill] img')].every((img) => img.complete),
      );
      await capture(striker, 'raid');
    }
    await send(striker, '#raid-break');
    await Promise.all(team.map(sync));
    assert((await hp(observer)) === before && (await hp(striker)) === before, 'auxiliary damaged boss');
    assert((await observer.page.textContent('.fight-status')).includes(String(n) + '/2'), 'other front stale');
  }
  await capture(observer, 'shared');
  const acting = (
    await Promise.all(team.map(async (c) => ((await c.page.$('#coop-turn[data-owner=you]')) ? c : null)))
  ).filter(Boolean);
  assert(acting.length === 2, 'expected two active controllers');
  await Promise.all(
    acting.map(async (c) => {
      const skills = c.page.locator('[data-skill][aria-disabled=false]');
      for (let k = 0; k < (await skills.count()); k++) {
        await skills.nth(k).click({ timeout: 4000 });
        if (await c.page.$('.enemy[data-target]')) return;
      }
      throw new Error('missing attack');
    }),
  );
  await Promise.all(acting.map((c) => c.page.locator('.enemy[data-target]').first().click({ timeout: 5000 })));
  revision += 2;
  await Promise.all(team.map(sync));
  assert(new Set(await Promise.all(team.map(hp))).size === 1, 'boss hp differs across clients');
  assert(
    team.every((c) => !c.errors.length),
    'raid page error ' + team.flatMap((c) => c.errors).join(','),
  );
  return { players: team.length, fronts: 2, revision };
}
const testStory = ONLY?.includes('well-canto');
const testLoot = testStory || ONLY?.includes('well-loot');
const testRaid = testLoot || ONLY?.includes('well-raid');
if (testRaid || ONLY?.includes('well-crew'))
  scenarios[testStory ? 'well-canto' : testLoot ? 'well-loot' : testRaid ? 'well-raid' : 'well-crew'] = async () => {
    const tag = randomUUID().slice(0, 8);
    const team = [];
    try {
      for (let i = 0; i < (testLoot ? 2 : 8); i += 2) {
        team.push(
          ...(await Promise.all(
            [i, i + 1].map((n) => client(String(n), 'crew-' + tag + '-' + String(n) + '@example.test', true)),
          )),
        );
      }
      if (testStory)
        for (const c of team) {
          const page = c.page;
          await page.click('#open-hall');
          await page.fill('#guild-name', 'Vesper ' + tag + c.label);
          await page.click('form button[type=submit]');
          await page.waitForSelector('#guild-current[data-state^="Vesper"]', { timeout: 9000 });
          await page.click('#enter-sanctuary');
          await page.waitForSelector('#canto-journal[data-route="canto1:root_mother"]');
          await page.click('#canto-journal > summary');
          await page.click('#canto-journal details summary');
          await page.click('[data-answer="' + c.label + '"]');
          await page.waitForSelector('[data-chosen="' + c.label + '"]', { state: 'attached' });
        }
      const host = team[0].page;
      if (testStory) {
        for (const place of ['town_talk', 'julian_inn', 'alice_chapel']) {
          await host.click('[data-place=' + place + ']', { timeout: 5000 });
          await host.waitForSelector('.trace-scene[data-trace=' + place + ']');
          if (place === 'julian_inn') {
            await host.waitForTimeout(1750);
            await host.screenshot({ path: join(OUT, 'inn.png') });
          }
          await host.keyboard.press('Escape');
        }
      }
      for (let i = 1; i < team.length; i++) {
        const id = await account(team[i]);
        await host.click('[data-invite="' + id + '"]', { timeout: 15000 });
        await team[i].page.click('#accept-invite', { timeout: 12000 });
        await host.waitForSelector('#party[data-size="' + String(i + 1) + '"]', { timeout: 12000 });
      }
      await Promise.all(
        team.map(async ({ page }) => {
          await page.waitForSelector('#party[data-size="' + team.length + '"]');
          for (const index of [0, 1, 2, 3]) await page.locator('[data-roster]').nth(index).check();
          const sent = page.waitForResponse((r) => r.url().endsWith('/ready'));
          await page.click('#coop-ready');
          assert((await sent).ok(), 'ready failed');
        }),
      );
      if (testRaid) assert((await host.inputValue('#coop-route')) === 'canto1:root_mother', 'wrong raid plan');
      if (testStory) assert((await host.locator('[data-role=story]').count()) === 2, 'missing story roles');
      await host.locator('.coop-ready').screenshot({ path: join(OUT, 'prepare.png') });
      const launch = host.waitForResponse((r) => r.url().endsWith('/embark'));
      await host.click('#coop-embark');
      const response = await launch;
      assert(response.ok(), 'embark failed ' + String(response.status()));
      await Promise.all(
        team.map(async (c) => {
          await c.page.waitForSelector('#run');
          await settled(c);
        }),
      );
      if (testStory) {
        await host.keyboard.press('Tab');
        await host.click('[data-tab="0"]', { timeout: 8000 });
        await host.click('#notebook-legacy', { timeout: 8000 });
        await host.waitForSelector('#legacy [data-character]', { timeout: 8000 });
        await host.keyboard.press('Escape');
        await host.waitForSelector('#legacy', { state: 'detached', timeout: 4000 });
        assert(await host.isVisible('#notebook'), 'closing memories also closed Party');
        await host.keyboard.press('Tab');
      }
      if (testRaid) return await raidJourney(team);
      const openBook = async (page) => {
        await page.keyboard.press('Tab');
        await page.click('[data-tab="2"]', { timeout: 8000 });
        await page.waitForSelector('#crew-group', { timeout: 8000 });
        assert((await page.locator('[data-crew]').count()) === 8, 'wrong crew size');
      };
      await openBook(host);
      await host.locator('#notebook').screenshot({ path: join(OUT, 'crew.png') });
      await host.selectOption('#crew-group', '3');
      await host.waitForFunction(() => document.querySelector('#run')?.dataset.revision === '1');
      await host.reload();
      await enter(host, team[0].email, false);
      await host.waitForSelector('#run');
      await settled(team[0]);
      await openBook(host);
      assert((await host.inputValue('#crew-group')) === '3', 'squad lost on rejoin');
      await host.locator('#notebook').screenshot({ path: join(OUT, 'rejoin.png') });
      assert(
        await host.locator('#expedition-crew').evaluate((el) => el.scrollHeight <= el.clientHeight + 1),
        'crew panel overflow',
      );
      await host.click('[data-vote=withdraw_offer]');
      await team[1].page.waitForSelector('#run[data-revision="2"]');
      await openBook(team[1].page);
      await team[1].page.locator('#notebook').screenshot({ path: join(OUT, 'vote.png') });
      await team[1].page.click('[data-vote=withdraw_decline]');
      await host.waitForSelector('#run[data-revision="3"]');
      for (const c of team.slice(0, 2)) if (await c.page.$('#notebook')) await c.page.keyboard.press('Tab');
      const ids = await Promise.all(team.map(account));
      const front = team
        .slice(1)
        .sort((a, b) => Number(ids[team.indexOf(a)]) - Number(ids[team.indexOf(b)]))
        .slice(0, 3);
      let revision = 3;
      async function dispatch(c, selector, value) {
        await c.page.waitForSelector('#run[data-revision="' + String(revision) + '"]');
        await settled(c);
        if (value) await c.page.selectOption(selector, value, { timeout: 7000 });
        else await c.page.click(selector, { timeout: 7000 });
        revision++;
        await c.page.waitForSelector('#run[data-revision="' + String(revision) + '"]', { timeout: 8500 });
      }
      for (const c of front) await dispatch(c, '[data-exit=east]');
      await dispatch(front[0], '#approach');
      assert(await front[0].page.isDisabled('#formation-ready'), 'missing agreement');
      await dispatch(front[0], '#formation-extra', ids[team.indexOf(front[1])]);
      await dispatch(front[2], '#formation-pick', '2');
      await dispatch(front[0], '#formation-ready');
      await dispatch(front[1], '#formation-ready');
      await front[2].page.waitForSelector('#run[data-revision="' + String(revision) + '"]');
      await front[2].page.locator('#run').screenshot({ path: join(OUT, 'formation.png') });
      await dispatch(front[2], '#formation-ready');
      for (const c of front) await c.page.waitForSelector('#run[data-mode=combat]');
      await host.waitForSelector('#run[data-revision="' + String(revision) + '"][data-mode=exploration]');
      await front[0].page.locator('#run').screenshot({ path: join(OUT, 'deployed.png') });
      assert(
        team.every((c) => !c.errors.length),
        'page error ' + team.flatMap((c) => c.errors).join(','),
      );
      return { accounts: team.length, heroes: 32, rejoinedGroup: 3 };
    } catch (e) {
      if (team.length) await team[0].page.screenshot({ path: join(OUT, 'failed.png') });
      throw e;
    } finally {
      await Promise.all(team.map((c) => c.context.close()));
    }
  };
/** Two fresh accounts that meet in the Sanctuary, form a party, ready four Wayfarers each and embark. */
async function pairUp(route = 'expedition', buyOil = false, tier = 'easy') {
  const tag = randomUUID().slice(0, 8);
  const a = await client('A', `web-coop-a-${tag}@example.test`, true);
  const b = await client('B', `web-coop-b-${tag}@example.test`, true);
  const [ida, idb] = [await account(a), await account(b)];
  // Optional funded local fixture. Buy through the normal counter before packing.
  if (buyOil) {
    await a.page.click('#open-provisions');
    const offer = a.page.locator('[data-provision="lantern_oil"]');
    await offer.waitFor({ timeout: 5000 });
    const gold = await a.page.getAttribute('#provisions', 'data-gold');
    assert(Number(gold) >= 20, 'well-race requires 20 test gold on the fresh leader');
    await offer.click();
    await a.page.waitForSelector('#provisions[data-gold="' + String(Number(gold) - 20) + '"]', { timeout: 6000 });
    await a.page.click('#provisions .close');
  }
  // Presence: each sees the other on the street.
  await a.page.waitForSelector(`#players li[data-account="${idb}"]`, { timeout: 15000 });
  await b.page.waitForSelector(`#players li[data-account="${ida}"]`, { timeout: 15000 });
  // Party: A invites, B accepts; both show the party.
  await a.page.click(`[data-invite="${idb}"]`);
  await b.page.waitForSelector('#accept-invite', { timeout: 15000 });
  await b.page.click('#accept-invite');
  for (const c of [a, b])
    await c.page.waitForFunction(() => document.body.dataset.party === 'forming', null, { timeout: 15000 });
  await a.page.waitForSelector('.travel-terms');
  if ((await a.page.inputValue('#coop-route')) !== route) await a.page.selectOption('#coop-route', route);
  await a.page.waitForSelector('.travel-terms[data-route="' + route + '"]');
  if (tier !== 'easy') await a.page.selectOption('#coop-tier', tier);
  for (const c of [a, b])
    await c.page.waitForSelector('.travel-terms[data-route="' + route + '"][data-tier="' + tier + '"]');
  // Ready: four Wayfarers each; then the leader embarks.
  for (const c of [a, b]) {
    await c.page.waitForSelector('[data-roster]');
    if (route === 'canto1:root_mother') {
      const oil = c.page.locator('[data-supply="lantern_oil"]');
      if (buyOil && c === a) await oil.waitFor({ timeout: 5000 });
      if (await oil.count()) {
        await oil.fill('1');
        await oil.blur();
      }
    }
    for (const index of [0, 1, 2, 3]) await c.page.locator('[data-roster]').nth(index).check();
    if (route === 'canto1:root_mother' && c === b) {
      for (const index of [0, 1]) await c.page.locator('[data-preferred]').nth(index).uncheck();
      for (const index of [2, 3]) await c.page.locator('[data-preferred]').nth(index).check();
    }
    if (route === 'canto1:root_mother' && c === b) {
      await c.page.locator('.coop-ready').screenshot({ path: join(OUT, 'roster.png') });
    }
    await c.page.click('#coop-ready');
    await c.page.waitForFunction(() => Number(document.body.dataset.coopReady ?? 0) >= 1, null, { timeout: 15000 });
  }
  await a.page.waitForSelector('#coop-embark');
  await a.page.waitForSelector('.travel-terms[data-ready="2"]');
  const launch = a.page.waitForResponse((r) => r.url().endsWith('/embark'), { timeout: 12000 });
  await a.page.click('#coop-embark');
  const reply = await launch;
  if (!reply.ok())
    throw new Error('Embark failed: ' + String(reply.status()) + ' ' + (await reply.text()).slice(0, 140));
  for (const c of [a, b]) {
    await c.page.waitForSelector('#run', { timeout: 30000 });
    await settled(c);
  }
  return { a, b, ida, idb };
}

if (ONLY?.includes('cave-traces'))
  scenarios['cave-traces'] = async () => {
    const { a, b } = await pairUp('canto1:tide_eye_matriarch');
    try {
      const entry = '.room-signs [data-read=tidecaves_entry]';
      for (const c of [a, b]) await c.page.waitForSelector(entry, { timeout: 6000 });
      for (const c of [a, b]) {
        const clear = await c.page.evaluate(() => {
          const note = document.querySelector('.room-signs').getBoundingClientRect();
          return ['.oil', '.field-book', '.well-bar'].every(
            (s) => document.querySelector(s).getBoundingClientRect().bottom <= note.top,
          );
        });
        assert(clear, 'room warning overlaps the lantern or notebook');
      }
      await a.page.locator('.dungeon').screenshot({ path: join(OUT, 'mouth.png') });
      await b.page.click(entry);
      await b.page.waitForSelector('.trace-scene[open]');
      const send = async (selector) => {
        const before = (await legal(a)).revision;
        await a.page.locator(selector).first().click({ timeout: 6000 });
        await a.page.waitForFunction((n) => Number(document.querySelector('#run').dataset.revision) > n, before, {
          timeout: 15000,
        });
        await settled(a);
      };
      for (let r = 0; r < 7; r++) {
        await send('[data-exit=east]');
        if (!r) {
          assert(
            (await legal(b)).room === 'a1' && !!(await b.page.$('.trace-scene[open]')),
            'partner lost private reading',
          );
          await b.page.screenshot({ path: join(OUT, 'claw-marks.png') });
          await b.page.keyboard.press('Escape');
        }
        if (await a.page.$('#approach')) {
          await send('#approach');
          for (let n = 0; n < 80 && (await legal(a)).mode === 'combat'; n++) {
            const buttons = a.page.locator('[data-skill][aria-disabled=false]');
            let found = false;
            for (let i = 0; i < (await buttons.count()); i++) {
              await buttons.nth(i).click({ timeout: 5000 });
              if (await a.page.$('[data-target^=foe_]')) {
                await send('[data-target^=foe_]');
                found = true;
                break;
              }
            }
            assert(found, 'no attack available');
          }
        }
      }
      assert((await legal(a)).room === 'g1', 'deep clue needs both channels to meet');
      await a.page.click('.room-signs [data-read=tidecaves_deep]', { timeout: 4000 });
      await a.page.waitForTimeout(1750);
      await a.page.screenshot({ path: join(OUT, 'broken-charm.png') });
      await a.page.keyboard.press('Escape');
      assert(!(await b.page.$('.trace-scene[open]')), 'shared an observation');
      assert(!a.errors.length && !b.errors.length, 'browser errors ' + a.errors + b.errors);
      return { players: 2, rooms: ['a1', 'g1'], independent: true };
    } finally {
      await Promise.all([a.context.close(), b.context.close()]);
    }
  };

// Real two-minute shift, seed 0 puts the moving junction just beyond the entry.
if (ONLY?.includes('well-hell'))
  scenarios['well-hell'] = async () => {
    const { a, b } = await pairUp('canto1:root_mother', false, 'hell');
    const shot = async (c, id) => c.page.locator('.dungeon').screenshot({ path: join(OUT, id + '.png') });
    const pos = async (c) => c.page.locator('.dungeon canvas').evaluate((e) => [e.dataset.x, e.dataset.y]);
    async function go(c, dir) {
      const rev = (await legal(c)).revision;
      await c.page
        .locator('[data-exit=' + dir + ']')
        .first()
        .click({ timeout: 5000 });
      for (const t of [a, b]) {
        await t.page.waitForFunction((n) => Number(document.querySelector('#run')?.dataset.revision) > n, rev, {
          timeout: 7000,
        });
        await settled(t);
      }
    }
    try {
      await go(a, 'east');
      assert(
        (await legal(a)).room === 'gen_0_junction' && (await legal(b)).room === 'a1',
        'expected split at junction',
      );
      await a.page.waitForSelector('[data-exit=north]', { state: 'attached', timeout: 3500 });
      await a.page.keyboard.down('KeyD');
      await a.page.waitForTimeout(230);
      await a.page.keyboard.up('KeyD');
      await a.page.waitForTimeout(400);
      const before = await pos(a);
      await shot(a, 'hell-before');
      const rev = (await legal(a)).revision;
      await a.page.waitForSelector('[data-exit=east]', { state: 'attached', timeout: 132000 });
      assert(
        !(await a.page.$('[data-exit=north]')) && (await legal(a)).revision === rev,
        'door shift requires no command',
      );
      const after = await pos(a);
      assert(JSON.stringify(before) === JSON.stringify(after), 'door shift reset actor');
      await shot(a, 'hell-after');
      const entry = await b.page.locator('[data-exit]').first().getAttribute('data-exit');
      await go(b, entry);
      await a.page.waitForSelector('canvas[data-peer]', { timeout: 5500 });
      assert((await legal(a)).room === (await legal(b)).room, 'did not reunite');
      await shot(a, 'hell-reunited');
      for (const c of [a, b]) await go(c, 'east');
      assert((await legal(a)).room === 'gen_0_east' && (await legal(b)).room === 'gen_0_east', 'new door mismatch');
      assert(!a.errors.length && !b.errors.length, 'page error');
      return { before, after, rev, exit: 'east', room: (await legal(a)).room };
    } finally {
      await a.context.close();
      await b.context.close();
    }
  };
scenarios['well-split'] = () => wellSplit(false);
// Only run explicitly against a seeded test service, never expect gold on normal new accounts.
if (ONLY?.includes('well-race')) scenarios['well-race'] = () => wellSplit(true);
if (ONLY?.includes('well-dust-race')) scenarios['well-dust-race'] = () => wellSplit(true, false, false);
scenarios['well-fights'] = () => wellSplit(false, true);
async function wellSplit(race, fights = false, buyOil = race) {
  const { a, b } = await pairUp('canto1:root_mother', buyOil);
  const party = [a, b];
  const read = (c) => c.page.locator('.well-bar').evaluate((bar) => ({ ...bar.dataset }));
  const shot = (c, name) => c.page.locator('.dungeon').screenshot({ path: join(OUT, name + '.png'), timeout: 3500 });
  async function sync(r) {
    for (const c of party) {
      await c.page.waitForFunction((n) => Number(document.querySelector('#run')?.dataset.revision) >= n, r, {
        timeout: 7500,
      });
      await settled(c);
    }
  }
  async function click(c, selector) {
    const rev = (await legal(c)).revision;
    await c.page.locator(selector).first().click({ timeout: 4000 });
    await sync(rev + 1);
  }
  async function clear() {
    if (await a.page.$('#approach')) await click(a, '#approach');
    if (await a.page.$('#formation-ready')) {
      await click(a, '#formation-ready');
      await click(b, '#formation-ready');
    }
    for (let i = 0; i < 70 && (await legal(a)).mode === 'combat'; i++) {
      const owner = (await turn(a)).owner === 'you' ? a : b;
      await owner.page.waitForSelector('#coop-turn[data-owner=you]', { timeout: 5500 });
      const skill = owner.page.locator('[data-skill][aria-disabled=false]');
      let picked = false;
      for (let k = 0; k < (await skill.count()); k++) {
        await skill.nth(k).click({ timeout: 2500 });
        if (await owner.page.$('[data-target^=foe_]')) {
          await click(owner, '[data-target^=foe_]');
          picked = true;
          break;
        }
      }
      assert(picked, 'no available attack');
    }
    assert((await legal(a)).mode === 'exploration', 'battle did not end safely');
  }
  try {
    await a.page.waitForSelector('canvas[data-peer]', { timeout: 6000 });
    if (fights) {
      const status = async (c) => c.page.locator('#run').evaluate((run) => ({ ...run.dataset }));
      const capture = async (c, name) => c.page.locator('#run').screenshot({ path: join(OUT, name + '.png') });
      const walk = async (c, ...dirs) => {
        for (const d of dirs) await click(c, '[data-exit=' + d + ']');
      };
      dropNext = /\/coop\/v1\/expeditions\/\d+\/explore$/;
      await walk(a, 'east');
      assert(dropNext === null && (await legal(a)).room === 'a2', 'lost door reply changed position');
      await click(a, '#approach');
      const beforeCall = await status(a);
      dropNext = /\/coop\/v1\/expeditions\/\d+\/explore$/;
      await click(a, '#call_support');
      assert(dropNext === null && (await status(a)).turn === beforeCall.turn, 'lost signal reply spent turn');
      await b.page.waitForSelector('.rescue-calls [data-caller]', { timeout: 6000 });
      await capture(b, 'call-for-aid');
      await click(a, '#recall_support');
      assert(!(await b.page.$('.rescue-calls')), 'recalled signal remained');
      await click(a, '#call_support');
      await walk(b, 'east');
      await capture(b, 'helper');
      await click(b, '#support');
      await b.page.reload();
      await enter(b.page, b.email, false);
      await b.page.waitForSelector('#formation-ready', { timeout: 13000 });
      await capture(a, 'choose-pair');
      await click(b, '#formation-ready');
      await click(a, '#formation-ready');
      for (let i = 0; i < 5 && (await legal(b)).mode === 'exploration'; i++) await click(a, '#pass');
      assert((await legal(b)).mode === 'combat', 'support did not enter combat');
      const joined = await status(b);
      await b.page.reload();
      await enter(b.page, b.email, false);
      await b.page.waitForSelector('#run[data-mode=combat]', { timeout: 13000 });
      await settled(b);
      assert(
        (await status(b)).fight === joined.fight && (await status(b)).turn === joined.turn,
        'round changed on reconnect',
      );
      const observer = (await turn(a)).owner === 'you' ? b : a;
      const jointTurn = (await status(a)).turn;
      await click(observer, '#allow_retreat');
      assert((await status(a)).turn === jointTurn, 'consent consumed action');
      await capture(b, 'reinforcement');
      await clear();
      await walk(a, 'east', 'west', 'east', 'east');
      await click(a, '#approach');
      const first = await status(a);
      await a.page.locator('[data-skill][aria-disabled=false]').first().click();
      const beforeArrival = await a.page.locator('[data-target]').count();
      await walk(b, 'east', 'east', 'east');
      await click(b, '#approach');
      const second = await status(b);
      assert(
        beforeArrival > 0 && (await a.page.locator('[data-target]').count()) === beforeArrival,
        'opening another fight erased targets',
      );
      assert(
        first.room === 'w3' &&
          second.room === 'e2' &&
          first.fight !== second.fight &&
          (await status(a)).turn === first.turn,
        'shared wrong combat',
      );
      for (const c of party) await c.page.waitForSelector('#coop-turn[data-owner=you]', { timeout: 4500 });
      await capture(a, 'west');
      await capture(b, 'east');
      await a.page.reload();
      await enter(a.page, a.email, false);
      await a.page.waitForSelector('#run[data-mode=combat]', { timeout: 14000 });
      await settled(a);
      assert((await status(a)).fight === first.fight && (await status(a)).turn === first.turn, 'rejoined wrong combat');
      await a.page.locator('[data-skill][aria-disabled=false]').first().click();
      const targets = await a.page.locator('[data-target]').count();
      await click(b, '#pass');
      assert(
        targets > 0 &&
          (await a.page.locator('[data-target]').count()) === targets &&
          (await status(a)).turn === first.turn,
        'peer erased selection',
      );
      await click(a, '[data-target]');
      assert((await status(b)).turn !== second.turn, 'second fight did not advance');
      assert(!a.errors.length && !b.errors.length, 'page error');
      return { first, second, afterA: await status(a), afterB: await status(b) };
    }
    const fuel = Number((await read(b)).fuel);
    const oilA = Number((await read(a)).oil),
      oilB = Number((await read(b)).oil);
    if (buyOil) assert(oilA === 1 && oilB === 0, 'provisions not packed by owner');
    if (oilA) {
      await shot(a, 'oil-before');
      await click(a, '#give-oil');
      assert(
        Number((await read(b)).oil) === oilB + 1 && Number((await read(a)).oil) === oilA - 1,
        'transfer lost a bottle',
      );
      await shot(b, 'oil-received');
    }
    await shot(a, 'together');
    await click(b, '#toggle-lamp');
    await click(a, '[data-exit=east]');
    assert((await legal(a)).room === 'a2' && (await legal(b)).room === 'a1', 'partner pulled through door');
    assert(
      (await read(b)).lit === 'false' && (await read(a)).together === 'false' && !(await b.page.$('canvas[data-peer]')),
      'peer visible from different room',
    );
    await shot(a, 'split-a');
    await shot(b, 'split-b');
    await b.page.reload();
    await enter(b.page, b.email, false);
    await b.page.waitForSelector('.well-bar[data-lit=false]', { timeout: 15000 });
    assert((await legal(b)).room === 'a1', 'wrong room after reconnect');
    if (buyOil) {
      assert((await read(b)).oil === '1' && (await read(a)).oil === '0', 'oil changed after rejoin');
      assert(await b.page.isDisabled('#give-oil'), 'offered transfer across rooms');
    }
    await click(b, '[data-exit=east]');
    await click(b, '#toggle-lamp');
    assert(Number((await read(b)).fuel) === fuel && Number((await read(a)).fuel) < fuel, 'lamps not independent');
    await clear();
    for (const dir of ['east', 'west', 'east', 'north', 'east']) {
      for (const c of party) await click(c, '[data-exit=' + dir + ']');
      await clear();
    }
    assert((await legal(a)).room === 'p3', 'did not reach Dust chamber');
    await shot(a, 'before-mining');
    async function walk(c, key, axis, stop) {
      await c.page.keyboard.down(key);
      try {
        await c.page.waitForFunction(
          ([axis, stop]) => {
            const value = Number(document.querySelector('.dungeon canvas').dataset[axis]);
            return axis === 'x' ? value >= stop : value <= stop;
          },
          [axis, stop],
          { timeout: 5500 },
        );
      } finally {
        await c.page.keyboard.up(key);
      }
    }
    for (const c of party) {
      await walk(c, 'KeyD', 'x', c === a ? 404 : 432);
      await walk(c, 'KeyW', 'y', c === a ? 71 : 83);
      await c.page.waitForSelector('.near-action:visible', { timeout: 2500 });
    }
    const hits = [];
    const start = requests.length;
    for (const c of party) {
      const other = c === a ? b : a;
      for (let i = 0; i < (race && c === b ? 3 : 4); i++) {
        const before = Number((await read(c)).fuel);
        const previous = Number((await read(other)).fuel);
        const rev = (await legal(c)).revision;
        if (!race && c === b && i === 3) dropNext = /\/coop\/v1\/expeditions\/\d+\/explore$/;
        await c.page.keyboard.press('KeyE');
        await sync(rev + 1);
        hits.push((await legal(c)).revision);
        if ((await legal(c)).mode === 'combat') await clear();
        else
          assert(
            Number((await read(c)).fuel) === Math.max(0, before - 2) && Number((await read(other)).fuel) === previous,
            'wrong light after strike',
          );
      }
      if (c === a) await shot(a, 'four-hits');
    }
    let carrier = b;
    let raceStatus = [];
    if (race) {
      // Hold both actual browser requests until both explorers have committed to strike eight.
      const rev = (await legal(a)).revision;
      const fuel = await Promise.all(party.map(async (c) => Number((await read(c)).fuel)));
      let release;
      const gate = new Promise((resolve) => {
        release = resolve;
      });
      const arriving = [];
      const send = async (c) => {
        await c.page.route(
          '**/explore',
          async (route) => {
            const body = route.request().postDataJSON();
            arriving.push(body);
            if (arriving.length === 2) release();
            await gate;
            await route.continue();
          },
          { times: 1 },
        );
        const response = c.page.waitForResponse((r) => r.url().endsWith('/explore'), { timeout: 8500 });
        await c.page.keyboard.press('KeyE');
        return (await response).status();
      };
      const timeout = setTimeout(release, 4500);
      try {
        raceStatus = await Promise.all(party.map(send));
      } finally {
        clearTimeout(timeout);
        release();
      }
      assert(
        arriving.length === 2 &&
          arriving.every((v) => v.revision === rev && v.action.deposit_id === arriving[0].action.deposit_id),
        'strikes did not race',
      );
      assert([...raceStatus].sort().join(',') === '200,409', 'unexpected race ' + raceStatus);
      await sync(rev + 1);
      carrier = party[raceStatus.indexOf(200)];
      for (const [i, c] of party.entries()) {
        assert((await legal(c)).revision === rev + 1, 'duplicate strike');
        assert(Number((await read(c)).fuel) === fuel[i] - (c === carrier ? 2 : 0), 'charge on refused strike');
      }
      hits.push(rev + 1);
    }
    for (const c of party) {
      const haul = await c.page.locator('.dust-haul').textContent();
      assert(
        haul.includes('Party 2 LD') && haul.includes(c === carrier ? 'You 2 LD' : 'You 0 LD'),
        'incorrect Dust carrier: ' + haul,
      );
      await shot(c, 'dust-' + c.label);
    }
    const final = await legal(a);
    // Other loot may now be the closest action. The spent vein must not get another strike.
    const miningDust = (r) => r.body.includes('"deposit_id":"luna_dust_vein_');
    const next = requests.length;
    const strikes = requests.slice(start).filter(miningDust);
    assert(new Set(strikes.map((r) => r.key)).size === (race ? 9 : 8), 'incorrect number of distinct Dust commands');
    if (!race) {
      const sent = strikes.slice(-2);
      assert(
        dropNext === null && sent[0].key && sent[0].key === sent[1].key && sent[0].body === sent[1].body,
        'lost final reply must retry the same command exactly',
      );
    }
    await a.page.keyboard.press('KeyE');
    await a.page.waitForTimeout(750);
    await settled(a);
    assert(!requests.slice(next).some(miningDust), 'reused exhausted vein');
    for (const c of party)
      assert((await c.page.locator('.dust-haul').textContent()).includes('Party 2 LD'), 'double payout');
    assert(!a.errors.length && !b.errors.length, 'page error');
    return {
      oilA,
      oilB,
      hits,
      room: final.room,
      totalDust: 2,
      carrier: carrier.label,
      raceStatus,
      a: await read(a),
      b: await read(b),
    };
  } catch (error) {
    console.log(
      'current',
      JSON.stringify(await legal(a)).slice(0, 500),
      JSON.stringify(await legal(b)).slice(0, 320),
      a.errors,
      b.errors,
    );
    await a.page.screenshot({ path: join(OUT, 'failure.png') });
    throw error;
  } finally {
    for (const c of party) await c.context.close();
  }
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
  await c.page.click('[data-skill]:not([aria-disabled="true"])');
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
