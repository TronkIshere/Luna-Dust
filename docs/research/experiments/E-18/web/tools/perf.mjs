// Performance baseline (P15 #437 AC6, reused by DEPLOY-01). Runs the built spike in Chrome over CDP and reports:
// time to first controllable play, downloaded bytes, heavy-scene frame time and heap after repeated scene restarts.
// Usage: npm run build && node tools/perf.mjs [results-dir]. CHROME overrides the browser path.
import { mkdirSync, writeFileSync } from 'node:fs';
import { cpus, totalmem } from 'node:os';
import { join, resolve } from 'node:path';
import { preview } from 'vite';
import { chromium } from 'playwright-core';

const out = resolve(process.argv[2] ?? 'results');
mkdirSync(out, { recursive: true });
const VIEWPORT = { width: 1280, height: 720 };
// Chrome DevTools "Fast 4G" preset; "none" is the loopback run.
const NETWORKS = { none: null, fast4g: { latency: 165, downloadThroughput: (9 * 1024 * 1024) / 8, uploadThroughput: (1.5 * 1024 * 1024) / 8 } };
const HEAVY = 300;
const RESTARTS = 20;

const server = await preview({ preview: { port: 4318, strictPort: true }, logLevel: 'silent' });
const base = server.resolvedUrls.local[0];
const browser = await chromium.launch({ executablePath: process.env.CHROME ?? 'C:/Program Files/Google/Chrome/Application/chrome.exe',
  args: ['--use-angle=d3d11', '--enable-gpu', '--ignore-gpu-blocklist'] });
const result = { date: new Date().toISOString().slice(0, 10), device: { cpu: cpus()[0].model.trim(), threads: cpus().length,
  memory_gb: Math.round(totalmem() / 2 ** 30), os: process.platform }, chrome: browser.version(), viewport: VIEWPORT, runs: {} };

async function open(query, network) {
  const context = await browser.newContext({ viewport: VIEWPORT });
  const page = await context.newPage();
  const cdp = await context.newCDPSession(page);
  await cdp.send('Network.enable');
  await cdp.send('Network.setCacheDisabled', { cacheDisabled: true });
  if (network) await cdp.send('Network.emulateNetworkConditions', { offline: false, ...network });
  // Context events include the rules Worker's fetches, which the page's CDP session does not see.
  let bytes = 0;
  let requests = 0;
  context.on('requestfinished', async (request) => {
    const sizes = await request.sizes().catch(() => null);
    if (sizes) { bytes += sizes.responseBodySize + sizes.responseHeadersSize; requests++; }
  });
  await page.goto(new URL(query, base).href);
  await page.waitForFunction(() => window.spike !== undefined, null, { timeout: 120000 });
  const ready = await page.evaluate(() => performance.now());
  await page.waitForTimeout(500);
  return { context, page, cdp, ready, bytes: () => bytes, requests: () => requests };
}

try {
  for (const [name, network] of Object.entries(NETWORKS)) {
    const run = await open('', network);
    result.runs[name] = { first_controllable_ms: Math.round(run.ready), downloaded_bytes: run.bytes(), requests: run.requests() };
    await run.context.close();
  }
  const heavy = await open(`?heavy=${HEAVY}`, null);
  result.renderer = await heavy.page.evaluate(() => {
    const gl = document.createElement('canvas').getContext('webgl2');
    const info = gl?.getExtension('WEBGL_debug_renderer_info');
    return info ? gl.getParameter(info.UNMASKED_RENDERER_WEBGL) : 'unknown';
  });
  result.heavy_scene = { sprites: HEAVY + 1, ...(await heavy.page.evaluate(() => new Promise((done) => {
    const times = [];
    let last = performance.now();
    const tick = (now) => {
      times.push(now - last); last = now;
      if (times.length < 300) requestAnimationFrame(tick);
      else {
        times.sort((a, b) => a - b);
        const at = (q) => Math.round(times[Math.floor(q * (times.length - 1))] * 100) / 100;
        done({ frames: times.length, p50_ms: at(0.5), p95_ms: at(0.95), max_ms: at(1) });
      }
    };
    requestAnimationFrame(tick);
  }))) };
  const heap = async () => {
    await heavy.cdp.send('HeapProfiler.collectGarbage');
    const { metrics } = await heavy.cdp.send('Performance.getMetrics');
    return metrics.find((m) => m.name === 'JSHeapUsedSize').value;
  };
  await heavy.cdp.send('Performance.enable');
  const before = await heap();
  for (let i = 0; i < RESTARTS; i++) {
    await heavy.page.evaluate(() => new Promise((done) => {
      const scene = window.game.scene.getScene('street');
      scene.events.once('create', done);
      scene.scene.restart();
    }));
  }
  const after = await heap();
  result.scene_restarts = { count: RESTARTS, heap_before_mb: +(before / 2 ** 20).toFixed(1), heap_after_mb: +(after / 2 ** 20).toFixed(1) };
  await heavy.context.close();
} finally {
  await browser.close();
  await server.close();
}
writeFileSync(join(out, 'perf-baseline.json'), JSON.stringify(result, null, 1) + '\n');
console.log(JSON.stringify(result, null, 1));
