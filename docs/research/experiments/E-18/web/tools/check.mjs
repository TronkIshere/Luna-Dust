// Runs the built spike in the installed Chrome: the passing run, then the two deliberate failures
// (a tampered wire response and a broken sprite mapping). Writes spike-result.json and screenshots.
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { join, resolve } from 'node:path';
import { preview } from 'vite';
import { chromium } from 'playwright-core';
import { exportSpriteFrames } from './export-sprite.mjs';

const out = resolve(process.argv[2] ?? 'results');
const chrome = process.env.CHROME ?? 'C:/Program Files/Google/Chrome/Application/chrome.exe';
mkdirSync(out, { recursive: true });
const server = await preview({ preview: { port: 4317, strictPort: true }, logLevel: 'silent' });
const browser = await chromium.launch({ executablePath: chrome, args: ['--use-angle=swiftshader', '--enable-unsafe-swiftshader'] });
const result = { chrome: browser.version() };
try {
  for (const [name, query] of [['pass', ''], ['tampered-response', '?tamper=1']]) {
    const page = await browser.newPage({ viewport: { width: 1280, height: 720 } });
    const errors = [];
    page.on('pageerror', (e) => errors.push(String(e)));
    await page.goto(new URL(query, server.resolvedUrls.local[0]).href);
    await page.waitForFunction(() => window.spike !== undefined, null, { timeout: 30000 });
    await page.waitForTimeout(500);
    result[name] = { ...(await page.evaluate(() => window.spike)), pageErrors: errors };
    await page.screenshot({ path: join(out, name + '.png') });
    await page.close();
  }
} finally {
  await browser.close();
  await server.close();
}
// Deliberate converter failure: a frame region outside its texture must fail with the source path.
const broken = join(out, 'broken.tres');
const gameDir = resolve('../../../../../game');
const tres = readFileSync(join(gameDir, 'assets/art/characters/base/walk/barber.tres'), 'utf8')
  .replace('region = Rect2(0, 0, 64, 64)', 'region = Rect2(0, 0, 64, 9999)')
writeFileSync(broken, tres);
try {
  exportSpriteFrames(gameDir, 'res://assets/art/characters/base/walk/barber.tres', { x: 0, y: -26 }, broken);
  result.converter_failure = 'not raised';
} catch (failure) {
  result.converter_failure = String(failure.message).replace(out, '<results>');
}
writeFileSync(join(out, 'spike-result.json'), JSON.stringify(result, null, 1) + '\n');
console.log(JSON.stringify(result, null, 1));
