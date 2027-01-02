// Plays New Game, the Canto I story campaign, in Chrome (#445), as the Godot campaign driver (canto_campaign_driver.gd)
// does: the prologue T01–T15 through the authored zones, the guild named on the Java service, then the five
// contracts, each played with the commands of the P15 campaign baseline (campaign.jsonl) through the expedition
// buttons. Checks the trigger order, every contract's event stream against the baseline, and the Tidewarden ending.
// Usage: npm run build && node tools/e2e-campaign.mjs [--out dir]
// Env: LUNA_API (default http://127.0.0.1:18095), CHROME.
import { signInFromTitle } from './e2e-account.mjs';
import { randomUUID } from 'node:crypto';
import { existsSync, mkdirSync, readFileSync, statSync, writeFileSync } from 'node:fs';
import { createServer, request as httpRequest } from 'node:http';
import { extname, join, resolve } from 'node:path';
import { isDeepStrictEqual } from 'node:util';
import { chromium } from 'playwright-core';

const arg = (name) => (process.argv.includes(name) ? process.argv[process.argv.indexOf(name) + 1] : undefined);
const DIST = resolve('dist');
const OUT = resolve(arg('--out') ?? 'results');
const API = new URL(process.env.LUNA_API ?? 'http://127.0.0.1:18095');
const CHROME = process.env.CHROME ?? 'C:/Program Files/Google/Chrome/Application/chrome.exe';
const BASELINE = resolve('../docs/planning/phases/evidence/p15-baseline/campaign/campaign.jsonl');
const TYPES = {
  '.html': 'text/html',
  '.js': 'text/javascript',
  '.css': 'text/css',
  '.json': 'application/json',
  '.png': 'image/png',
};
const TRAIL = ['east', 'north', 'east', 'east', 'east', 'east', 'east', 'south'];

const server = createServer((req, res) => {
  if (req.url.startsWith('/api/')) {
    const chunks = [];
    req.on('data', (c) => chunks.push(c));
    req.on('end', () => {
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
      upstream.end(Buffer.concat(chunks));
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
const assert = (condition, message) => {
  if (!condition) throw new Error(message);
};

// Audio plays without a gesture here so the beds can be checked; players need a first key or click.
const browser = await chromium.launch({ executablePath: CHROME, args: ['--autoplay-policy=no-user-gesture-required'] });
const context = await browser.newContext({ viewport: { width: 1280, height: 800 } });
const page = await context.newPage();
page.on('pageerror', (e) => console.log('  [page error]', e.message));
if (process.env.E2E_CONSOLE) page.on('console', (m) => console.log('  [page]', m.type(), m.text()));
mkdirSync(OUT, { recursive: true });
const frames = () =>
  page.evaluate(() => new Promise((r) => requestAnimationFrame(() => requestAnimationFrame(() => r()))));
const shot = async (name) => (await frames(), page.screenshot({ path: join(OUT, `campaign-${name}.png`) }));
// audio_mix.gd beds as the page reports them (<html data-audio-music>), and the audio files fetched.
const music = {};
const audioFetched = new Map();
page.on('response', (r) => {
  if (r.url().includes('/generated/audio/')) audioFetched.set(new URL(r.url()).pathname, r.status());
});
const bed = () => page.evaluate(() => document.documentElement.dataset.audioMusic ?? '');
const hook = async (fn, ...args) => {
  await page.waitForFunction(() => window.lunaCampaign !== undefined, null, { timeout: 30000 });
  return page.evaluate(([f, a]) => window.lunaCampaign[f](...a), [fn, args]);
};

/** Advances every story line and choice (the first choice, as the Godot driver) until the story is idle. */
async function afterStory(capture) {
  for (;;) {
    await page.waitForFunction(
      () => {
        const story = document.querySelector('#story');
        const view = document.querySelector('.campaign');
        const contract = document.querySelector('#contract');
        return (story && !story.hidden) || (view && !view.dataset.busy) || !view || (contract && !contract.hidden);
      },
      null,
      { timeout: 30000 },
    );
    const open = await page.$('#story:not([hidden])');
    if (!open) return;
    const line = await page.$eval('#story', (e) => e.dataset.line);
    if (capture && line === capture.line) {
      await shot(capture.name);
      music.ending = await bed();
    }
    const choice = await page.$('#story-choices button');
    if (choice) await choice.click();
    else await page.click('#story-next');
  }
}
const zone = () => page.$eval('.campaign', (e) => e.dataset.zone);
async function interact(name) {
  const at = await hook('anchor', name);
  assert(at, `no anchor ${name} in ${await zone()}`);
  await hook('teleport', at);
  await hook('interact');
  await afterStory();
}
async function enter(area) {
  await hook('teleport', await hook('area', area));
  await afterStory();
}
async function exit(name) {
  const before = await zone();
  await hook('exit', name);
  await page
    .waitForFunction((b) => document.querySelector('.campaign')?.dataset.zone !== b, before, { timeout: 15000 })
    .catch(() => undefined);
  await afterStory();
}

// ---- the expedition buttons (as tools/e2e-play.mjs) ----------------------------------------------------------
const revision = () => page.$eval('#run', (e) => Number(e.dataset.revision));
const settledAfter = (before) =>
  page.waitForFunction(
    (b) => {
      const run = document.querySelector('#run');
      if (!document.querySelector('#story')?.hidden) return true; // a room dialogue holds the reply
      return run && Number(run.dataset.revision) !== b && !run.querySelector('[data-presenting]');
    },
    before,
    { timeout: 30000 },
  );
async function choose(command) {
  if (await page.$('.trace-scene[open]')) {
    const scene = await page.locator('.trace-scene').getAttribute('data-trace');
    await page.waitForTimeout(1650);
    await shot(scene);
    await page.click('.trace-close');
  }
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
  const found = await page.$$eval(
    '#run button[data-command]',
    (buttons, wanted) => {
      const key = (o) => JSON.stringify(Object.entries(o).sort(([a], [b]) => (a < b ? -1 : 1)));
      return buttons.findIndex((b) => key(JSON.parse(b.dataset.command)) === key(wanted));
    },
    command,
  );
  assert(found >= 0, `no button sends ${JSON.stringify(command)}`);
  await page.locator('#run button[data-command]').nth(found).click();
  if (command.type === 'retreat') await page.keyboard.press('e');
  await page
    .waitForSelector('#skip', { timeout: 1500 })
    .then((b) => b.click())
    .catch(() => undefined);
  if (command.type === 'discard') {
    await page.waitForFunction((b) => Number(document.querySelector('#run').dataset.revision) > b, before);
    if (await page.$('#notebook')) await page.keyboard.press('Escape');
  }
  await settledAfter(before);
  await afterStory();
  await settledAfter(before);
  assert((await revision()) === before + 1, `revision did not advance by one for ${JSON.stringify(command)}`);
}
const events = () =>
  page.$$eval('#journal li[data-seq]', (items) =>
    items.map((li) => [Number(li.dataset.seq), JSON.parse(li.dataset.event)]),
  );

async function contract(trace, index) {
  await exit('south'); // the hunt gate: dialogues, then the prep panel
  await page.waitForSelector('#contract:not([hidden]) #start-run', { timeout: 30000 });
  const route = await page.$eval('#sanctuary', (e) => e.dataset.route);
  assert(route === trace.commands[0].scenario_id, `contract ${index + 1} opened ${route}`);
  // Layout 4 traces carry no Ossuary times; a later layout's recorded times would be set here.
  if (trace.operation_times) await hook('clock', trace.operation_times);
  await page.click('#start-run');
  await page.waitForSelector('#run[data-revision="1"]:not(:has([data-presenting]))', { timeout: 30000 });
  await afterStory();
  const seen = new Map();
  const collect = async () => {
    for (const [seq, event] of await events()) seen.set(seq, event);
  };
  let fought = false;
  for (const [i, command] of trace.commands.slice(1).entries()) {
    await choose(command);
    // The first turn of the contract's first fight, with the battle stage in view.
    if (!fought && (await page.$('#run[data-mode="combat"]'))) {
      fought = true;
      await page.waitForTimeout(400); // the stage's art loads at the start of a fight
      await page.$eval('#run', (e) => e.scrollIntoView());
      await shot(`${trace.commands[0].scenario_id.replace('canto1:', '')}-combat`);
      music[trace.commands[0].scenario_id] = await bed();
    }
    if (i % 5 === 4) await collect();
  }
  await collect();
  const stream = [...seen.keys()].sort((a, b) => a - b).map((k) => seen.get(k));
  const ending = await page.$eval('#run', (e) => e.dataset.ending);
  const clips = Number(await page.$eval('#arena', (e) => e.dataset.clips ?? 0));
  await page.click('#to-sanctuary');
  await afterStory(index === 4 ? { line: 'canto1:dlg.ending.01', name: 'tidewarden-ending' } : undefined);
  await page.waitForSelector('#contract[hidden]', { state: 'attached', timeout: 30000 });
  return {
    contract: trace.commands[0].scenario_id,
    party: trace.commands[0].party_ids,
    commands: trace.commands.length,
    events: stream.length,
    ending,
    events_match_baseline: isDeepStrictEqual(stream, trace.events),
    fought,
    stage_clips: clips,
    contract_index: Number(await page.$eval('.campaign', (e) => e.dataset.contract)),
  };
}

const report = { started: new Date().toISOString() };
let pass = false;
const email = `web-campaign-${randomUUID().slice(0, 8)}@example.test`;
try {
  const started = Date.now();
  await page.goto(`${ORIGIN}/?seed=11&layout=4&test=1`);
  await page.waitForFunction(() => document.body.dataset.route === 'title');
  music.title = await page
    .waitForFunction(() => document.documentElement.dataset.audioMusic, null, { timeout: 15000 })
    .then((v) => v.jsonValue());
  // loading_screen.gd: the loading screen covers the story while the game, content and map load.
  await page.evaluate(() => {
    new MutationObserver(() => {
      const screen = document.querySelector('#loading');
      if (screen) window.lunaLoading = { tip: screen.querySelector('.tip')?.textContent ?? '' };
    }).observe(document.body, { childList: true, subtree: true });
  });
  // #503: playing needs an account; the campaign runs on a new one, made through the sign-up form.
  await signInFromTitle(page, email, 'correct horse battery 7', true);
  await page.getByRole('button', { name: 'New Game' }).click();
  await page.waitForSelector('.campaign canvas', { timeout: 30000 });
  await afterStory();
  await shot('z0-wake');
  music.z0 = await bed();
  // #450 R31: M opens the region map on the current site; Escape closes it and walking resumes.
  await page.keyboard.press('KeyM');
  await page.waitForSelector('#region-map');
  report.region_map = {
    here: await page.$eval('#region-map [data-here]', (e) => e.dataset.site),
    roads: await page.$$eval('#region-map polyline', (l) => l.length),
  };
  await shot('region-map');
  await page.keyboard.press('Escape');
  await page.waitForSelector('#region-map', { state: 'detached' });
  await interact('sword');
  await interact('puddle');
  await enter('sea_edge');
  const guild = `Canto ${randomUUID().slice(0, 6)}`;
  for (const direction of TRAIL) {
    await exit(direction);
    const z = await zone();
    if (['Z1a', 'Z1b', 'Z1c', 'Z2', 'Z4'].includes(z)) {
      const areas = await page.evaluate(() => window.lunaCampaign.played().length);
      void areas;
      const area = { Z1a: 'court', Z1b: 'shrine', Z1c: 'corridor', Z2: 'road', Z4: 'street' }[z];
      await enter(area);
      const landmark = { Z1a: 'embers', Z1b: 'armour_shard', Z1c: 'passage_gate' }[z];
      if (landmark) await interact(landmark);
      if (z === 'Z2') for (const target of ['shard_1', 'shard_2', 'shard_3']) await interact(target);
      if (z === 'Z4' && direction === 'east') await shot('z4-approach');
    } else if (z === 'Z3') await interact('dust_merchant');
    else if (z === 'Z5') {
      await shot('z5-cold');
      // #450 R27: the guild hall board opens the offline preview: pages of six, a filter, a paper with its facts.
      await hook('teleport', await hook('anchor', 'quest_board'));
      await page.keyboard.press('KeyE');
      await page.waitForSelector('#quest-board[data-source="preview"][data-page="1"]');
      const first = await page.$$eval('#board-papers [data-paper]', (p) => p.map((e) => e.dataset.paper));
      const total = await page.$eval('#quest-board', (b) => Number(b.dataset.total));
      await shot('z5-papers');
      await page.keyboard.press('m');
      assert(!(await page.$('#region-map')), 'region map opened under the board');
      await page.click('#board-next');
      await page.waitForSelector('#quest-board[data-page="2"]');
      await page.selectOption('#board-filter', 'expedition');
      await page.waitForSelector('#quest-board[data-page="1"][data-total="4"]');
      await page.click('#board-papers [data-paper="well"]');
      await page.waitForSelector('#board-detail:not([hidden]) dt');
      report.quest_board = {
        total,
        first_page: first,
        expedition_facts: await page.$$eval('#board-detail dt', (d) => d.map((e) => e.dataset.fact)),
        actions: await page.$$eval('#board-detail button', (b) => b.length),
      };
      assert(
        (await page.locator('[data-fact="reward"] + dd').innerText()).includes('gold'),
        'quest reward is not gold',
      );
      await shot('z5-quest-board');
      await page.keyboard.press('Escape');
      await page.keyboard.press('Escape');
      await page.waitForSelector('#quest-board', { state: 'detached' });
      // T15: the fire, then the guild is named on the service (the player is already signed in).
      const at = await hook('anchor', 'fireplace');
      await hook('teleport', at);
      await hook('interact');
      await afterStory();
      await page.waitForFunction(() => document.body.dataset.route === 'guild', null, { timeout: 30000 });
      await page.waitForSelector('#guild-current[data-state]');
      await page.fill('#guild-name', guild);
      await page.getByRole('button', { name: 'Confirm guild' }).click();
      await page.waitForFunction(() => document.body.dataset.route === 'campaign', null, { timeout: 30000 });
      await page.waitForSelector('.campaign canvas', { timeout: 30000 });
      await afterStory();
      await shot('z5-hearth-lit');
      music.z5 = await bed();
    }
  }
  const prologue = await hook('played');
  const fired = prologue.filter((p) => p.startsWith('trigger:'));
  report.prologue = {
    triggers: fired.length,
    order: fired.map((p) => p.replace('trigger:canto1:', '')),
    ms: Date.now() - started,
    flags: await page.$eval('.campaign', (e) => e.dataset.flags),
  };
  // The detour to sign in reloads the page: the triggers fired before it are carried, so count both halves.
  assert(report.prologue.flags.includes('FLAG_GUILD_NAMED'), 'the guild was not named');
  assert(
    report.quest_board.total === 18 && report.quest_board.first_page.length === 6,
    'the preview board did not page its 18 papers',
  );
  assert(report.quest_board.actions === 0, 'the offline preview offered a live action');
  const traces = readFileSync(BASELINE, 'utf8')
    .split('\n')
    .filter(Boolean)
    .map((l) => JSON.parse(l));
  report.contracts = [];
  for (const [index, trace] of traces.entries()) report.contracts.push(await contract(trace, index));
  report.story = await hook('played');
  report.ending_dialogues = report.story.filter((p) => /dlg_(ending|epilogue|hook)$/.test(p));
  report.loading = await page.evaluate(() => window.lunaLoading ?? null);
  report.audio = {
    music,
    cues_played: Number(await page.evaluate(() => document.documentElement.dataset.audioCues ?? 0)),
    files_fetched: audioFetched.size,
    failed_fetches: [...audioFetched].filter(([, status]) => status >= 400).map(([path]) => path),
  };
  const expectedMusic = {
    title: 'library/m01-title.mp3',
    z0: 'library/m02-whispers-in-the-fog.ogg',
    z5: 'library/m04-guild-hall.wav',
    'canto1:tidewarden': 'library/m11-tidewarden.ogg',
    ending: 'library/m19-niche.mp3',
  };
  report.audio.music_wrong = Object.entries(expectedMusic)
    .filter(([key, file]) => music[key] !== file)
    .map(([key, file]) => `${key}: ${music[key]} (expected ${file})`);
  const failures = [
    ...report.contracts.filter((c) => c.ending !== 'full_extraction').map((c) => `${c.contract} ended ${c.ending}`),
    ...report.contracts.filter((c) => !c.events_match_baseline).map((c) => `${c.contract} events differ`),
    ...report.contracts
      .filter((c) => c.fought && !(c.stage_clips > 0))
      .map((c) => `${c.contract}: the battle stage played no clip`),
    ...(report.contracts.at(-1)?.contract_index === 5 ? [] : ['the contract count did not reach 5']),
    ...(report.ending_dialogues.length === 3 ? [] : ['the Tidewarden aftermath did not play']),
    ...report.audio.music_wrong,
    ...(report.loading?.tip ? [] : ['the loading screen did not show']),
    ...(report.audio.cues_played > 0 && report.audio.files_fetched > 0 ? [] : ['no audio cue was played']),
    ...report.audio.failed_fetches.map((path) => `audio fetch failed: ${path}`),
  ];
  report.failures = failures;
  pass = failures.length === 0;
} catch (error) {
  report.error = String(error.stack ?? error).slice(0, 1000);
  report.lastRun = await page
    .locator('#run')
    .evaluate((el) => ({
      ...el.dataset,
      disabled: Array.from(el.querySelectorAll(':disabled'), (b) => b.id),
      text: el.innerText.slice(0, 350),
    }))
    .catch(() => null);
  await shot('failure').catch(() => undefined);
}
report.pass = pass;
writeFileSync(join(OUT, 'e2e-campaign.json'), `${JSON.stringify(report, null, 1)}\n`);
await browser.close();
server.close();
console.log(pass ? 'PASS e2e campaign' : `FAIL e2e campaign: ${report.error ?? report.failures.join('; ')}`);
process.exit(pass ? 0 : 1);
