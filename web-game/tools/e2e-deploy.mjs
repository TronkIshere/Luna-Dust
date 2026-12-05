// Deploy rehearsal (#454) against the real host (deploy/serve.mjs) and the Java service: two builds published in turn,
// the headers of every kind of file, a fresh session with its startup measurements, a hard reload, an old tab across a
// deploy, the update banner, rollback with warm caches, monitoring (/healthz, /readyz, /client-log) and memory after
// repeated scene changes. Builds two releases itself (A with `npm run build`, B with `vite build` only).
// Usage: node tools/e2e-deploy.mjs [--out dir] [--skip-build]
// Env: LUNA_API (default http://127.0.0.1:18095), CHROME (default: the installed Chrome on Windows).
import { execSync, spawn } from 'node:child_process';
import { mkdirSync, readFileSync, readdirSync, rmSync, writeFileSync } from 'node:fs';
import { join, resolve } from 'node:path';
import { chromium } from 'playwright-core';

const arg = (name) => {
  const i = process.argv.indexOf(name);
  return i < 0 ? undefined : process.argv[i + 1];
};
const OUT = resolve(arg('--out') ?? 'results');
const RELEASES = resolve(OUT, 'deploy-releases');
const API = process.env.LUNA_API ?? 'http://127.0.0.1:18095';
const CHROME = process.env.CHROME ?? 'C:/Program Files/Google/Chrome/Application/chrome.exe';
const PORT = Number(process.env.LUNA_DEPLOY_PORT ?? 18096);
const ORIGIN = `http://127.0.0.1:${PORT}`;
const stamp = new Date()
  .toISOString()
  .replace(/[-:.TZ]/g, '')
  .slice(0, 14);
const BUILD_A = `deploy-a-${stamp}`;
const BUILD_B = `deploy-b-${stamp}`;
const assert = (condition, message) => {
  if (!condition) throw new Error(message);
};
const env = { ...process.env, LUNA_RELEASES: RELEASES };
const release = (...args) => execSync(`node deploy/release.mjs ${args.join(' ')}`, { env, encoding: 'utf8' }).trim();
const report = { commit: execSync('git rev-parse --short HEAD', { encoding: 'utf8' }).trim(), api: API };

mkdirSync(OUT, { recursive: true });
rmSync(RELEASES, { recursive: true, force: true });
const build = (id, full) => {
  const started = Date.now();
  execSync(full ? 'npm run build' : 'npx vite build', { env: { ...process.env, LUNA_BUILD: id }, stdio: 'ignore' });
  return Date.now() - started;
};

// ---- release A -------------------------------------------------------------------------------------------------
report.build_ms = { a: build(BUILD_A, !process.argv.includes('--skip-build')) };
assert(release('publish') === `live: ${BUILD_A}`, 'release A was not published');
const sizes = (dir) => {
  let total = 0;
  let audio = 0;
  const walk = (d) => {
    for (const name of readdirSync(d, { withFileTypes: true })) {
      const path = join(d, name.name);
      if (name.isDirectory()) walk(path);
      else {
        const size = readFileSync(path).length;
        total += size;
        if (path.includes(`${'generated'}${process.platform === 'win32' ? '\\' : '/'}audio`)) audio += size;
      }
    }
  };
  walk(dir);
  return {
    total_bytes: total,
    audio_bytes: audio,
    pinned_files: JSON.parse(readFileSync(join(dir, 'offline.json'), 'utf8')).files.length,
  };
};
report.release_a = sizes(join(RELEASES, BUILD_A));

const log = [];
const server = spawn(process.execPath, ['deploy/serve.mjs'], { env: { ...env, LUNA_API: API, PORT: String(PORT) } });
server.stdout.on('data', (chunk) => {
  for (const line of String(chunk).split('\n').filter(Boolean)) log.push(JSON.parse(line));
});
await new Promise((ok) => {
  const wait = () => (log.some((l) => l.event === 'listening') ? ok() : setTimeout(wait, 50));
  wait();
});

const browser = await chromium.launch({ executablePath: CHROME });
try {
  // ---- headers ---------------------------------------------------------------------------------------------------
  const head = async (path, init) => {
    const r = await fetch(ORIGIN + path, init);
    await r.arrayBuffer();
    return {
      status: r.status,
      type: r.headers.get('content-type'),
      cache: r.headers.get('cache-control'),
      range: r.headers.get('content-range'),
      id: r.headers.get('x-request-id'),
    };
  };
  const live = join(RELEASES, BUILD_A);
  const offline = JSON.parse(readFileSync(join(live, 'offline.json'), 'utf8')).files;
  const pick = (re) => offline.find((f) => re.test(f));
  const manifest = JSON.parse(readFileSync(join(live, 'generated/manifest.json'), 'utf8'));
  const audio = Object.values(manifest.audio)[0];
  const paths = {
    index: '/',
    navigation: '/some/route',
    version: '/version.json',
    sw: '/sw.js',
    offline: '/offline.json',
    manifest: '/generated/manifest.json',
    script: pick(/^\/assets\/index-.*\.js$/),
    style: pick(/\.css$/),
    image: pick(/^\/generated\/.*\.png$/),
    missing: '/assets/missing-00000000.js',
  };
  report.headers = {};
  for (const [name, path] of Object.entries(paths)) report.headers[name] = { path, ...(await head(path)) };
  report.headers.audio_range = {
    path: `/${audio}`,
    ...(await head(`/${audio}`, { headers: { Range: 'bytes=0-1023' } })),
  };
  report.headers.api = { path: '/api/actuator/health', ...(await head('/api/actuator/health')) };
  const h = report.headers;
  assert(
    /immutable/.test(h.script.cache) && /immutable/.test(h.image.cache) && /immutable/.test(h.style.cache),
    'hashed files are not immutable',
  );
  for (const name of ['index', 'navigation', 'version', 'sw', 'offline', 'manifest'])
    assert(h[name].cache === 'no-cache' && h[name].status === 200, `${name} must be revalidated`);
  assert(
    h.index.type.startsWith('text/html') &&
      h.script.type.startsWith('text/javascript') &&
      h.manifest.type === 'application/json',
    'content types',
  );
  assert(h.missing.status === 404, 'a missing hashed file must be a 404, not the app');
  assert(h.audio_range.status === 206 && h.audio_range.range?.startsWith('bytes 0-1023/'), 'audio ranges');
  assert(
    h.api.status === 200 && h.api.cache && /no-store|no-cache/.test(h.api.cache) && h.api.id,
    'the API is proxied uncached',
  );

  // ---- fresh session: startup, bytes, first controllable play -------------------------------------------------
  const context = await browser.newContext({ viewport: { width: 1280, height: 720 } });
  const page = await context.newPage();
  const errors = [];
  page.on('pageerror', (e) => errors.push(e.message));
  const cdp = await context.newCDPSession(page);
  await cdp.send('Network.enable');
  let bytes = 0;
  cdp.on('Network.loadingFinished', (e) => (bytes += e.encodedDataLength));
  const t0 = Date.now();
  await page.goto(ORIGIN);
  await page.waitForFunction(() => document.body.dataset.route === 'title');
  const titleMs = Date.now() - t0;
  const titleBytes = bytes;
  await page.getByRole('button', { name: 'New Game' }).click();
  await page.waitForSelector('.campaign canvas', { timeout: 30000 });
  // The first story panel is the first thing the player controls (Next / a choice).
  await page.waitForSelector('#story:not([hidden]) button, .campaign:not([data-busy])', { timeout: 30000 });
  const controllableMs = Date.now() - t0;
  const controllableBytes = bytes;
  await page.evaluate(() => navigator.serviceWorker.ready);
  await page.waitForFunction(() => navigator.serviceWorker.controller !== null || document.readyState === 'complete');
  // Heavy scene: the Canto map's canvas for 3 s of frames (rAF deltas), with the story dismissed where possible.
  const frames = () =>
    page.evaluate(
      () =>
        new Promise((done) => {
          const deltas = [];
          let last = performance.now();
          const end = last + 3000;
          const tick = (now) => {
            deltas.push(now - last);
            last = now;
            if (now < end) requestAnimationFrame(tick);
            else {
              deltas.sort((a, b) => a - b);
              const at = (q) =>
                Math.round(deltas[Math.min(deltas.length - 1, Math.floor(q * deltas.length))] * 10) / 10;
              done({ frames: deltas.length, p50_ms: at(0.5), p95_ms: at(0.95), max_ms: at(1) });
            }
          };
          requestAnimationFrame(tick);
        }),
    );
  report.fresh = {
    title_ms: titleMs,
    title_bytes: titleBytes,
    first_controllable_ms: controllableMs,
    first_controllable_bytes: controllableBytes,
    canto_map_frames: await frames(),
    service_worker: await page.evaluate(async () => (await caches.keys()).filter((k) => k.startsWith('luna-static-'))),
  };
  await page.screenshot({ path: join(OUT, 'deploy-fresh.png') });

  // ---- hard reload: the network, not the worker, serves the page; same build ---------------------------------
  await cdp.send('Network.setCacheDisabled', { cacheDisabled: true });
  await cdp.send('Page.reload', { ignoreCache: true });
  await page.waitForFunction(() => document.body.dataset.route === 'title', null, { timeout: 30000 });
  await cdp.send('Network.setCacheDisabled', { cacheDisabled: false });
  const script = () => page.$eval('script[type=module]', (s) => new URL(s.src).pathname);
  const scriptA = await script();
  report.hard_reload = { route: 'title', script: scriptA };

  // ---- memory after repeated scene changes (local hub ↔ expedition, 5 rounds) -------------------------------
  const heap = async () => {
    await cdp.send('HeapProfiler.collectGarbage');
    return Math.round(((await cdp.send('Runtime.getHeapUsage')).usedSize / 1024 / 1024) * 10) / 10;
  };
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.waitForSelector('#sanctuary', { timeout: 30000 });
  const heapMb = [await heap()];
  let runFrames = null;
  for (let round = 0; round < 5; round++) {
    await page.click('#hub-tab-prep');
    await page.click('#start-run');
    await page.waitForFunction(() => document.querySelector('#run')?.dataset.revision !== undefined, null, {
      timeout: 30000,
    });
    await page.waitForFunction(() => !document.querySelector('#run [data-presenting]'), null, { timeout: 30000 });
    if (round === 0) runFrames = await frames();
    await page.click('#retreat');
    await page.waitForSelector('#to-sanctuary', { timeout: 30000 });
    await page.click('#to-sanctuary');
    await page.waitForSelector('#sanctuary', { timeout: 30000 });
    heapMb.push(await heap());
  }
  report.scene_changes = { rounds: 5, js_heap_mb_after_gc: heapMb, expedition_frames: runFrames };

  // ---- release B while this tab stays open ---------------------------------------------------------------------
  report.build_ms.b = build(BUILD_B, false);
  assert(release('publish') === `live: ${BUILD_B}`, 'release B was not published');
  // The old tab notices on its next visibility check and keeps playing its own build.
  await page.evaluate(() => document.dispatchEvent(new Event('visibilitychange')));
  await page.waitForSelector('#banner:not([hidden])', { timeout: 15000 });
  await page.click('#hub-tab-prep');
  await page.click('#start-run');
  await page.waitForFunction(() => document.querySelector('#run')?.dataset.revision !== undefined, null, {
    timeout: 30000,
  });
  await page.click('#retreat');
  await page.waitForSelector('#to-sanctuary', { timeout: 30000 });
  await page.click('#to-sanctuary');
  await page.waitForSelector('#sanctuary', { timeout: 30000 });
  // A second tab in the same browser opens while the old build's tab is alive: the old worker still controls it.
  const second = await context.newPage();
  second.on('pageerror', (e) => errors.push(e.message));
  await second.goto(ORIGIN);
  await second.waitForFunction(() => document.body.dataset.route === 'title');
  const secondScript = await second.$eval('script[type=module]', (s) => new URL(s.src).pathname);
  const secondBanner = await second.$eval('#banner', (b) => !b.hidden);
  // The player chooses Reload in the second tab: the new worker takes over and that tab runs B.
  if (!secondBanner) await second.evaluate(() => document.dispatchEvent(new Event('visibilitychange')));
  await second.waitForSelector('#banner:not([hidden]) button', { timeout: 15000 });
  // B's worker has installed its own cache and waits for the old tabs (public/sw.js).
  const waiting = () =>
    second.evaluate(async () => Boolean((await navigator.serviceWorker.getRegistration())?.waiting));
  for (let tries = 0; !(await waiting()); tries++) {
    assert(tries < 120, "B's worker never reached waiting");
    await new Promise((ok) => setTimeout(ok, 500));
  }
  await second.click('#banner button');
  await second
    .waitForFunction((a) => document.querySelector('script[type=module]')?.src.endsWith(a) === false, scriptA, {
      timeout: 30000,
    })
    .catch(() => undefined);
  await second.waitForFunction(() => document.body.dataset.route === 'title', null, { timeout: 30000 });
  const reloadedScript = await second.$eval('script[type=module]', (s) => new URL(s.src).pathname);
  // The first tab, still on A, opens a screen whose code it has not loaded yet (lazy chunk) after the switch.
  // Credits was never opened in this tab, so its chunk comes from the host now serving B (served from release A).
  await page.getByRole('button', { name: 'Back' }).last().click();
  await page.waitForFunction(() => document.body.dataset.route === 'title');
  await page.getByRole('button', { name: 'Credits' }).click();
  await page.waitForFunction(() => document.body.dataset.route === 'credits', null, { timeout: 15000 });
  const oldTabRoute = await page.evaluate(() => document.body.dataset.route);
  const servedFromA = log.some((l) => l.build === BUILD_B && /credits-screen/.test(l.path) && l.status === 200);
  report.update = {
    old_tab_banner: true,
    old_tab_played_after_deploy: true,
    old_tab_script: scriptA,
    old_tab_route_after_switch: oldTabRoute,
    old_tab_lazy_chunk_after_switch: servedFromA,
    second_tab_before_reload: { script: secondScript, banner: secondBanner },
    second_tab_after_reload: reloadedScript,
    caches_after: await second.evaluate(async () => (await caches.keys()).filter((k) => k.startsWith('luna-static-'))),
  };
  assert(secondScript === scriptA, 'a new tab mixed builds while the old build was still open');
  assert(reloadedScript !== scriptA, 'Reload did not move the tab to the new build');
  await second.close();

  // ---- rollback with warm caches -------------------------------------------------------------------------------
  assert(release('rollback') === `live: ${BUILD_A}`, 'rollback did not repoint to A');
  const rolled = await browser.newContext();
  const fresh = await rolled.newPage();
  await fresh.goto(ORIGIN);
  await fresh.waitForFunction(() => document.body.dataset.route === 'title');
  const version = await (await fetch(`${ORIGIN}/version.json`)).json();
  report.rollback = {
    live: version.build,
    fresh_script: await fresh.$eval('script[type=module]', (s) => new URL(s.src).pathname),
  };
  assert(report.rollback.fresh_script === scriptA, 'a fresh visitor after rollback does not get build A');
  // The tab that moved to B (warm caches) is told a different build is live.
  const warm = await context.newPage();
  await warm.goto(ORIGIN);
  await warm.waitForFunction(() => document.body.dataset.route === 'title');
  await warm.evaluate(() => document.dispatchEvent(new Event('visibilitychange')));
  report.rollback.warm_tab_banner = await warm
    .waitForSelector('#banner:not([hidden])', { timeout: 15000 })
    .then(() => true)
    .catch(() => false);
  await rolled.close();

  // ---- unsupported browser: a clear notice, reported to the host log ------------------------------------------
  const old = await browser.newContext();
  const legacy = await old.newPage();
  await legacy.addInitScript(() => {
    const original = HTMLCanvasElement.prototype.getContext;
    HTMLCanvasElement.prototype.getContext = function (kind, ...rest) {
      return kind === 'webgl2' ? null : original.call(this, kind, ...rest);
    };
  });
  await legacy.goto(ORIGIN);
  report.unsupported = { notice: await (await legacy.waitForSelector('#unsupported')).textContent() };
  await old.close();
  assert(report.unsupported.notice.includes('WebGL 2'), 'the unsupported notice does not name what is missing');

  // ---- monitoring ------------------------------------------------------------------------------------------------
  report.monitoring = {
    healthz: await (await fetch(`${ORIGIN}/healthz`)).json(),
    readyz: await (await fetch(`${ORIGIN}/readyz`)).json(),
  };
  await warm.evaluate(() =>
    setTimeout(() => {
      throw new Error('deploy rehearsal probe');
    }),
  );
  await new Promise((r) => setTimeout(r, 1000));
  report.monitoring.client_error = log.find((l) => l.type === 'client_error' && l.kind === 'error') ?? null;
  report.monitoring.unsupported_report = log.find((l) => l.type === 'client_error' && l.kind === 'unsupported') ?? null;
  assert(report.monitoring.unsupported_report, 'the unsupported browser was not reported');
  assert(
    report.monitoring.client_error?.message?.includes('deploy rehearsal probe'),
    'the client error did not reach the log',
  );
  // No release live: the host says so (503), and /healthz reports the frontend down.
  writeFileSync(join(RELEASES, 'current'), 'deleted-build\n');
  report.monitoring.no_release = {
    page: (await fetch(ORIGIN)).status,
    healthz: await (await fetch(`${ORIGIN}/healthz`)).json(),
  };
  release('rollback');
  const logged = JSON.stringify(log);
  assert(!/authorization|bearer|refresh_token|password/i.test(logged), 'the host log holds a secret');
  report.log_sample = log.filter((l) => l.path).slice(0, 5);
  report.page_errors = errors.filter((e) => !e.includes('deploy rehearsal probe'));
  assert(report.page_errors.length === 0, `page errors: ${report.page_errors.join(' | ')}`);
  await context.close();
  report.pass = true;
} catch (error) {
  report.pass = false;
  report.error = String(error.stack ?? error);
} finally {
  await browser.close();
  server.kill();
  writeFileSync(join(OUT, 'e2e-deploy.json'), JSON.stringify(report, null, 1) + '\n');
}
console.log(report.pass ? 'PASS e2e deploy' : `FAIL e2e deploy: ${report.error}`);
process.exit(report.pass ? 0 : 1);
