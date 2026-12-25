// Plays the P15 parity fixtures through the expedition surface in Chrome (#445). Each case opens the built client
// (dist/) with the fixture's test seed, chooses every command with the same buttons a player uses, and compares what
// the page shows with the reference: the event stream of the Godot-era trace, and the settlement, roster and next
// action that the same rules bundle produces in Node for the same commands.
// Usage: npm run build && node tools/e2e-play.mjs [--out dir] [--only name,name]
// Env: LUNA_API (default http://127.0.0.1:18095: sign-in and the save, #503), CHROME (default: the installed Chrome).
import { randomUUID } from 'node:crypto';
import { signInFromTitle } from './e2e-account.mjs';
import { existsSync, mkdirSync, readFileSync, statSync, writeFileSync } from 'node:fs';
import { createServer, request as httpRequest } from 'node:http';
import { extname, join, resolve } from 'node:path';
import { isDeepStrictEqual } from 'node:util';
import { pathToFileURL } from 'node:url';
import { chromium } from 'playwright-core';
import { packFiles } from './pack.mjs';

const arg = (name) => (process.argv.includes(name) ? process.argv[process.argv.indexOf(name) + 1] : undefined);
const DIST = resolve('dist');
const OUT = resolve(arg('--out') ?? 'results');
const ONLY = arg('--only')?.split(',');
const CHROME = process.env.CHROME ?? 'C:/Program Files/Google/Chrome/Application/chrome.exe';
const REPO = resolve('..');
const BASELINE = join(REPO, 'docs/planning/phases/evidence/p15-baseline/expedition');
const TYPES = { '.html': 'text/html', '.js': 'text/javascript', '.css': 'text/css', '.json': 'application/json' };

const API = new URL(process.env.LUNA_API ?? 'http://127.0.0.1:18095');
const server = createServer((req, res) => {
  if (req.url.startsWith('/api/')) {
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
    req.pipe(upstream);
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
const assert = (condition, message) => {
  if (!condition) throw new Error(message);
};

// ---- the reference: the same TeaVM bundle in Node, test-seed mode ---------------------------------------------
const VERSIONS = { contract: 'v2', rules: 'p3', content: 'p3' };
let instance = 0;
async function reference(seed, commands, next) {
  const rules = await import(`${pathToFileURL(resolve('rules/target/js/rules.js')).href}?ref${instance++}`);
  for (const file of packFiles(REPO)) rules.putFile(`/pkg/${file}`, readFileSync(join(REPO, file), 'utf8'));
  rules.start(seed);
  let revision = 0;
  const sent = [];
  const events = [];
  let reply;
  const send = (command) => {
    reply = JSON.parse(
      rules.reply(
        JSON.stringify({
          type: 'command_request',
          session_id: 'ref',
          versions: VERSIONS,
          request_id: `r${revision}`,
          idempotency_key: `c${revision}`,
          expected_revision: revision,
          command,
        }),
      ),
    );
    assert(reply.type === 'command_result', `reference refused ${JSON.stringify(command)}: ${JSON.stringify(reply)}`);
    revision = reply.revision;
    sent.push(command);
    events.push(...reply.events);
  };
  for (const command of commands) send(command);
  // `next` continues a run past the given commands (the defeat case): it picks each command from the view.
  while (next && reply.view.ending === undefined) send(next(reply.view));
  const sanctuary = JSON.parse(
    rules.reply(
      JSON.stringify({
        type: 'query_request',
        session_id: 'sanctuary',
        versions: VERSIONS,
        request_id: 'q',
        query: { type: 'get_sanctuary' },
      }),
    ),
  ).view;
  return { commands: sent, events, view: reply.view, sanctuary, revision };
}

// ---- the page --------------------------------------------------------------------------------------------------
const browser = await chromium.launch({ executablePath: CHROME });
let context;
let page;
async function open(seed) {
  await context?.close();
  context = await browser.newContext({ viewport: { width: 1280, height: 800 } });
  page = await context.newPage();
  if (process.env.E2E_CONSOLE) page.on('console', (m) => console.log('  [page]', m.type(), m.text()));
  page.on('pageerror', (e) => console.log('  [page error]', e.message));
  newAccount(seed);
  await page.goto(`${ORIGIN}/?seed=${seed}`);
  await continueGame();
}
/** Each seed plays on a new account (#503: sign-in is required and the save lives on the account). */
let account;
const newAccount = (seed) => {
  account = {
    email: `web-play-${seed}-${randomUUID().slice(0, 8)}@example.test`,
    password: 'correct horse battery 7',
    fresh: true,
  };
};
async function continueGame() {
  await signInFromTitle(page, account.email, account.password, account.fresh);
  account.fresh = false;
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.waitForSelector('#sanctuary, #run', { timeout: 30000 });
}
const revision = () => page.$eval('#run', (e) => Number(e.dataset.revision));
/** Waits until the reply after `before` is fully presented: a new revision and no presentation running. */
const settledAfter = (before) =>
  page.waitForFunction(
    (b) => {
      const run = document.querySelector('#run');
      return (
        run &&
        Number(run.dataset.revision) !== b &&
        !run.querySelector('[data-presenting]') &&
        !run.querySelector('button[disabled]')
      );
    },
    before,
    { timeout: 30000 },
  );
const events = () =>
  page.$$eval('#journal li[data-seq]', (items) =>
    items.map((li) => [Number(li.dataset.seq), JSON.parse(li.dataset.event)]),
  );
/** The legal choices the page offers: every command button and every choice that leads to one. */
const offered = () =>
  page.$$eval('#run .actions button, #run [data-pick-member], #run [data-slot]', (buttons) =>
    buttons.map(
      (b) =>
        b.dataset.command ??
        b.dataset.skill ??
        b.dataset.item ??
        b.dataset.move ??
        b.dataset.pickMember ??
        `slot:${b.dataset.slot}`,
    ),
  );

async function clickCommand(command) {
  const found = await page
    .$$eval(
      '#run button[data-command]',
      (buttons, wanted) => {
        // Commands are flat objects: equal when their sorted entries are.
        const key = (o) => JSON.stringify(Object.entries(o).sort(([a], [b]) => (a < b ? -1 : 1)));
        return buttons.findIndex((b) => b.dataset.command && key(JSON.parse(b.dataset.command)) === key(wanted));
      },
      command,
    )
    .catch(() => -1);
  assert(found >= 0, `no button sends ${JSON.stringify(command)}; offered ${JSON.stringify(await offered())}`);
  await page.locator('#run button[data-command]').nth(found).click();
  if (command.type === 'retreat') await page.keyboard.press('e');
}

/** Makes the same choices a player makes for `command`, then sends it with its button. */
async function choose(command, { skip }) {
  const before = await revision();
  if (command.member_id && command.type !== 'use_field_item') {
    const pick = await page.$(`[data-pick-member="${command.member_id}"]`);
    if (pick && (await pick.getAttribute('aria-pressed')) !== 'true') await pick.click();
  }
  if (command.type === 'discard') await page.keyboard.press('i');
  if (command.type === 'discard') await page.click(`[data-slot="${command.slot}"]`);
  if (command.type === 'use_skill') await page.click(`[data-skill="${command.skill_id}"]`);
  if (command.type === 'use_item') await page.keyboard.press('i');
  if (command.type === 'use_item') await page.click(`[data-item="${command.item_id}"]`);
  if (command.type === 'move_rank') await page.click('[data-move]');
  await clickCommand(command);
  if (skip) {
    const button = await page.waitForSelector('#skip', { timeout: 2000 }).catch(() => null);
    await button?.click().catch(() => undefined);
  }
  if (command.type === 'discard') {
    await page.waitForFunction((b) => Number(document.querySelector('#run').dataset.revision) > b, before);
    if (await page.$('#notebook')) await page.keyboard.press('Escape');
  }
  await settledAfter(before);
  const after = await revision();
  // One command, one revision: presentation and skips never send a second command.
  assert(after === before + 1, `revision went ${before} → ${after} for ${JSON.stringify(command)}`);
}

async function startRun(first) {
  const party = await page.$$eval('#company [data-member]', (items) => items.map((b) => b.dataset.member));
  await page.click('#hub-tab-prep');
  await page.selectOption('#route', first.scenario_id);
  await page.click('#start-run');
  await page.waitForSelector('#run[data-revision="1"]:not(:has([data-presenting]))', { timeout: 30000 });
  return party;
}

async function sanctuaryState() {
  await page.click('#to-sanctuary');
  await page.waitForSelector('#sanctuary');
  return page.$eval('#sanctuary', (e) => ({
    dust: Number(e.dataset.dust),
    settled: Number(e.dataset.settled),
    roster: [...e.querySelectorAll('#company [data-member]')].map((b) => `${b.dataset.member}:${b.dataset.status}`),
    start_enabled: !e.querySelector('#start-run').disabled,
  }));
}
const expectedSanctuary = (view) => ({
  dust: view.dust,
  settled: view.settlements.length,
  roster: view.roster.map((m) => `${m.id}:${m.status}`),
  start_enabled: view.roster.some((m) => m.status === 'ready') && view.routes.length > 0,
});

function streamOf(collected) {
  const bySeq = new Map(collected);
  return [...bySeq.keys()].sort((a, b) => a - b).map((k) => bySeq.get(k));
}

/** Plays `ref.commands` in the page and compares the result with the reference and, when given, the fixture. */
async function play(name, seed, ref, fixture, { skipEvery = 2, reloadAt = -1 } = {}) {
  await open(seed);
  const [first, ...rest] = ref.commands;
  await startRun(first);
  let stream = [];
  const collect = async () => (stream = [...stream, ...(await events())]);
  let reload = null;
  const shot = new Set();
  for (const [index, command] of rest.entries()) {
    if (index + 1 === reloadAt) {
      // A mid-turn reload: the page must come back with the same revision and the same legal choices.
      const before = {
        revision: await revision(),
        offered: await offered(),
        mode: await page.$eval('#run', (e) => e.dataset.mode),
      };
      await collect();
      const shown = streamOf(stream).length;
      await page.reload();
      await continueGame();
      await page.waitForSelector('#run:not(:has([data-presenting]))');
      const after = {
        revision: await revision(),
        offered: await offered(),
        mode: await page.$eval('#run', (e) => e.dataset.mode),
      };
      assert(isDeepStrictEqual(before, after), `reload changed the run: ${JSON.stringify({ before, after })}`);
      reload = { at_command: reloadAt, ...after, events_before: shown };
      // Seq numbers start again after a reload; keep what was shown before it.
      const kept = streamOf(stream);
      stream = [];
      await choose(command, { skip: index % skipEvery === 0 });
      const next = streamOf(await events());
      stream = [...kept.map((e, i) => [i - kept.length, e]), ...next.map((e, i) => [i, e])];
      continue;
    }
    await choose(command, { skip: index % skipEvery === 0 });
    const mode = await page.$eval('#run', (e) => e.dataset.mode);
    if (name === 'seed-11' && !shot.has(mode)) {
      shot.add(mode);
      await page.screenshot({ path: join(OUT, `play-${name}-${mode}.png`), fullPage: true });
    }
    // The journal keeps 120 lines; read it often enough that none is dropped unread.
    if (index % 5 === 4) await collect();
  }
  await collect();
  const shownEvents = streamOf(stream);
  const final = await page.$eval('#run', (e) => ({ ending: e.dataset.ending, gold: Number(e.dataset.gold) }));
  await page.screenshot({ path: join(OUT, `play-${name}-result.png`) });
  const sanctuary = await sanctuaryState();
  const checks = {
    events_match_reference: isDeepStrictEqual(shownEvents, ref.events),
    events_match_fixture: fixture ? isDeepStrictEqual(shownEvents, fixture.events) : null,
    ending: final.ending === ref.view.ending && (!fixture || final.ending === fixture.ending),
    gold: final.gold === (ref.view.settlement?.gold_awarded ?? 0),
    sanctuary: isDeepStrictEqual(sanctuary, expectedSanctuary(ref.sanctuary)),
  };
  const failed = Object.entries(checks)
    .filter(([, v]) => v === false)
    .map(([k]) => k);
  if (failed.length) {
    const firstDiff = shownEvents.findIndex((e, i) => !isDeepStrictEqual(e, ref.events[i]));
    console.log('  diff at', firstDiff, JSON.stringify(shownEvents[firstDiff]), JSON.stringify(ref.events[firstDiff]));
    console.log('  sanctuary', JSON.stringify(sanctuary), JSON.stringify(expectedSanctuary(ref.sanctuary)));
  }
  assert(failed.length === 0, `${name}: ${failed.join(', ')} differ`);
  return {
    seed,
    commands: ref.commands.length,
    events: shownEvents.length,
    revision: ref.revision,
    ending: final.ending,
    fixture_state_hash: fixture?.state_hash ?? null,
    settlement: {
      gold_awarded: ref.view.settlement?.gold_awarded ?? 0,
      dust_awarded: ref.view.settlement?.dust_awarded ?? 0,
      deaths: ref.view.settlement?.deaths?.length ?? 0,
      burns: ref.view.settlement?.burns?.length ?? 0,
      survivors: ref.view.settlement?.survivors ?? [],
      returned_pack: (ref.view.settlement?.returned_pack ?? []).map((i) => i.id),
    },
    sanctuary_after: sanctuary,
    ...(reload ? { reload } : {}),
    checks,
  };
}

const fixture = (name) => JSON.parse(readFileSync(join(BASELINE, name, 'trace.json'), 'utf8'));
const results = {};
const scenarios = {};
for (const name of ['seed-11', 'seed-29', 'seed-47', 'seed-65', 'seed-83', 'desperate-retreat']) {
  scenarios[name] = async () => {
    const trace = fixture(name);
    return play(name, trace.seed, await reference(trace.seed, trace.commands), trace);
  };
}
// The desktop HUD projects a revision. Opening a tab, hovering or cancelling never spends a turn.
scenarios['desktop-hud'] = async () => {
  const trace = fixture('seed-11');
  await open(11);
  await startRun(trace.commands[0]);
  await choose(trace.commands[1], { skip: false });
  const roomRevision = await revision();
  const press = (code) => page.keyboard.press(code);
  const screenshot = async (selector, name) => {
    const node = page.locator(selector);
    await node.evaluate(async (el) => {
      await document.fonts.ready;
      await Promise.all([...el.querySelectorAll('img')].map((img) => img.decode()));
    });
    await node.screenshot({ path: join(OUT, name + '.png') });
  };
  await press('Tab');
  await page.waitForSelector('#notebook-stats');
  await page.mouse.move(5, 5);
  await screenshot('#notebook', 'party');
  await press('e');
  await page.locator('.pack-grid button').nth(6).click();
  assert(await page.isDisabled('#book-use'), 'a combat-only bandage was offered in the field');
  await screenshot('#notebook', 'pack');
  await press('m');
  await page.waitForSelector('#chart canvas');
  await screenshot('#notebook', 'expedition');
  await page.keyboard.down('r');
  await page.waitForTimeout(150);
  await page.keyboard.up('r');
  await page.waitForTimeout(950);
  assert((await revision()) === roomRevision, 'brief retreat press left the expedition');
  await press('Tab');
  for (const cmd of trace.commands.slice(2, 6)) await choose(cmd, { skip: true });
  const battleRevision = await revision();
  await page.waitForSelector('.loadout span:not(:empty)');
  await press('1');
  await page.waitForSelector('.chance:not(:empty)');
  const inspect = () => page.locator('.hud-target .engraved').innerText();
  const name = await inspect();
  await press('ArrowRight');
  assert((await inspect()) !== name, 'keyboard aim did not move to the next legal target');
  await page.waitForSelector('.chance:not(:empty)');
  await page.waitForTimeout(600);
  await screenshot('#run', 'combat');
  await press('Escape');
  await press('j');
  await page.waitForSelector('#journal:visible');
  await press('Escape');
  assert(!(await page.$('#pause')) && (await revision()) === battleRevision, 'HUD browsing sent a command or paused');
  await press('Escape');
  await page.waitForSelector('#pause-resume');
  await press('1');
  await press('e');
  assert(
    (await page.$('#run .scene[inert]')) && !(await page.$('[data-target]')) && (await revision()) === battleRevision,
    'pause did not block the combat controls',
  );
  await press('Escape');
  await press('1');
  await press('e');
  await settledAfter(battleRevision);
  assert((await revision()) === battleRevision + 1, 'confirm should send exactly one turn');
  return { roomRevision, battleRevision };
};
scenarios['walk-door'] = async () => {
  const trace = fixture('seed-11');
  await open(11);
  await startRun(trace.commands[0]);
  const room = () => page.getAttribute('#run', 'data-room');
  const origin = await room();
  await choose(trace.commands[1], { skip: false });
  const before = await revision();
  assert((await room()) !== origin, 'did not enter the Ossuary');
  await page.keyboard.down('KeyW');
  try {
    await page.waitForFunction(
      () => document.querySelector('.near-action:not([hidden])')?.textContent.includes('north'),
      null,
      { timeout: 4000 },
    );
  } finally {
    await page.keyboard.up('KeyW');
  }
  await page.keyboard.down('KeyE');
  try {
    await settledAfter(before);
    await page.keyboard.down('KeyE');
    await page.waitForTimeout(350);
    assert((await room()) === origin && (await revision()) === before + 1, 'holding E bounced across the doorway');
    assert(!(await page.$('.near-action:visible')), 'arrival overlaps an interaction');
  } finally {
    await page.keyboard.up('KeyE');
  }
  return { origin, before };
};
// Take a physical route to the first vein, without clicking any of the remote action buttons.
async function reachSeam() {
  const trace = fixture('seed-11');
  await open(11);
  await startRun(trace.commands[0]);
  await choose(trace.commands[1], { skip: false });
  const field = page.locator('.dungeon');
  await field.scrollIntoViewIfNeeded();
  await page.keyboard.press('Tab');
  await page.click('#notebook-next');
  await page.click('#notebook-lead');
  await page.waitForSelector('.dungeon canvas[data-leader="rogue"]');
  await page.keyboard.press('Escape');
  // Seed 11, Ossuary. Stop above the seam at (176,272).
  for (const [key, axis, end] of [
    ['KeyA', 'x', 184],
    ['KeyS', 'y', 240],
  ]) {
    await page.keyboard.down(key);
    try {
      await page.waitForFunction(
        ([axis, end]) => {
          const at = Number(document.querySelector('.dungeon canvas').dataset[axis]);
          return axis === 'x' ? at <= end : at >= end;
        },
        [axis, end],
        { timeout: 5000 },
      );
    } finally {
      await page.keyboard.up(key);
    }
  }
  await page.waitForSelector('.near-action:visible');
  const fuel = async () => Number(await page.getAttribute('#run', 'data-light'));
  const initial = await fuel();
  return { field, fuel, initial };
}
scenarios['rapid-mining'] = async () => {
  const { field, fuel, initial } = await reachSeam();
  const before = await revision();
  await page.keyboard.down('KeyE');
  await page.keyboard.down('KeyE');
  await page.keyboard.up('KeyE');
  await settledAfter(before);
  await page.waitForTimeout(400);
  assert((await revision()) === before + 1, 'held E repeated the strike');
  for (let i = 1; i < 8; i++) await page.keyboard.press('KeyE');
  await page.waitForFunction(() => document.querySelector('.dust-haul')?.textContent.includes('2 Luna Dust'), null, {
    timeout: 10000,
  });
  assert(
    (await revision()) === before + 8 && (await fuel()) === initial - 16,
    'rapid strikes did not each resolve exactly once',
  );
  await field.screenshot({ path: join(OUT, 'rapid-dust.png') });
  return { strikes: 8, dust: 2 };
};
scenarios['lantern-mining'] = async () => {
  const { field, fuel, initial } = await reachSeam();
  for (let i = 1; i <= 8; i++) {
    const before = await revision();
    await page.keyboard.press('KeyE');
    await settledAfter(before);
    assert(
      (await revision()) === before + 1 && (await fuel()) === initial - 2 * i,
      'strike ' + i + ' was not applied exactly once',
    );
    await page.waitForTimeout(300);
  }
  assert((await field.locator('.dust-haul').innerText()).includes('2 Luna Dust'), 'missing Dust credit');
  const mined = await revision();
  await page.keyboard.press('KeyE');
  await page.waitForTimeout(400);
  assert((await revision()) === mined, 'depleted seam was mined again');
  await field.screenshot({ path: join(OUT, 'play-mined.png') });
  await page.keyboard.press('KeyO');
  await settledAfter(mined);
  const after = await fuel();
  assert(after === initial - 16 + 25, 'refuel failed');
  return { initial, after };
};
// AC4: reload in the middle of the first fight (after the Dustreader's opening bolt) and finish the fixture run.
scenarios['reload-mid-turn'] = async () => {
  const trace = fixture('seed-11');
  return play('reload', 11, await reference(11, trace.commands), trace, { reloadAt: 7 });
};
// AC3/AC5 state after failure: seed 11 up to the first fight, then the party only passes until it is lost.
scenarios['defeat'] = async () => {
  const trace = fixture('seed-11');
  const ref = await reference(11, trace.commands.slice(0, 6), () => ({ type: 'pass_turn' }));
  assert(ref.view.ending === 'party_wipe', `the defeat reference ended ${ref.view.ending}`);
  return play('defeat', 11, ref, null, { skipEvery: 1 });
};
// AC4: a hidden tab does not wait on presentation timers; the same reply is shown whole at once.
scenarios['hidden-tab'] = async () => {
  const trace = fixture('seed-11');
  await open(11);
  await startRun(trace.commands[0]);
  const timed = async (command, hidden) => {
    await page.evaluate((h) => {
      Object.defineProperty(document, 'hidden', { configurable: true, get: () => h });
      document.dispatchEvent(new Event('visibilitychange'));
    }, hidden);
    const before = await revision();
    const started = Date.now();
    await choose(command, { skip: false });
    return { ms: Date.now() - started, revision: before + 1 };
  };
  for (const command of trace.commands.slice(1, 5)) await choose(command, { skip: true });
  const visible = await timed(trace.commands[5], false); // approach: battle_started, round, turn
  const hidden = await timed(trace.commands[6], true); // the bolt: action, hp, next turn
  const shown = streamOf(await events()).length;
  const expected = (await reference(11, trace.commands.slice(0, 7))).events.length;
  assert(shown === expected, `hidden tab showed ${shown} of ${expected} events`);
  assert(hidden.ms < visible.ms, `hidden ${hidden.ms} ms is not shorter than visible ${visible.ms} ms`);
  return { visible_ms: visible.ms, hidden_ms: hidden.ms, events_shown: shown, events_expected: expected };
};

// #445: a timed Ossuary station (review layout 5) counts down on the page and holds its button until it opens.
scenarios['ossuary-station'] = async () => {
  await context?.close();
  context = await browser.newContext({ viewport: { width: 1280, height: 800 } });
  page = await context.newPage();
  page.on('pageerror', (e) => console.log('  [page error]', e.message));
  newAccount(11);
  await page.goto(`${ORIGIN}/?seed=11&layout=5`);
  await continueGame();
  await startRun({ scenario_id: 'canto1:quest_ruins_well' });
  const station = () =>
    page.$eval('#run', (run) => ({
      prompt: run.querySelector('#station')?.textContent ?? '',
      button: run.querySelector('[data-station]')?.textContent ?? '',
      disabled: run.querySelector('[data-station]')?.disabled ?? null,
    }));
  const before = await station();
  assert(before.button === 'Start' && before.disabled === false, `station before start: ${JSON.stringify(before)}`);
  await page.click('[data-station]');
  await page.waitForSelector('#run[data-revision="2"]');
  await page.waitForTimeout(1500);
  const counting = await station();
  assert(/\d\d:\d\d/.test(counting.prompt), `no countdown: ${JSON.stringify(counting)}`);
  assert(
    counting.button === 'Finish station' && counting.disabled === true,
    `finish not held: ${JSON.stringify(counting)}`,
  );
  await page.waitForTimeout(1200);
  const later = await station();
  assert(later.prompt !== counting.prompt, `countdown did not move: ${counting.prompt}`);
  return { before, counting, later };
};

mkdirSync(OUT, { recursive: true });
let failed = 0;
for (const [name, run] of Object.entries(scenarios)) {
  if (ONLY && !ONLY.includes(name)) continue;
  const started = Date.now();
  try {
    results[name] = { pass: true, ...(await run()), ms: Date.now() - started };
    console.log(`PASS ${name} (${Date.now() - started} ms)`);
  } catch (error) {
    failed++;
    results[name] = { pass: false, error: String(error.message ?? error).slice(0, 600) };
    console.log(`FAIL ${name}: ${results[name].error}`);
    await page?.screenshot({ path: join(OUT, `play-${name}-failure.png`) }).catch(() => undefined);
    if (process.env.E2E_CONSOLE)
      console.log(await page?.$eval('#run', (e) => e.outerHTML.slice(0, 1200)).catch(() => ''));
  }
}
writeFileSync(join(OUT, 'e2e-play.json'), `${JSON.stringify(results, null, 1)}\n`);
await browser.close();
server.close();
console.log(failed === 0 ? 'PASS e2e play' : `FAIL ${failed} scenario(s)`);
process.exit(failed === 0 ? 0 : 1);
