import assert from 'node:assert/strict';
import { mkdir, readFile, writeFile } from 'node:fs/promises';
import { existsSync } from 'node:fs';
import path from 'node:path';
import { chromium } from 'playwright';
import { release } from '../src/release.js';

const url = process.env.LUNA_QA_URL ?? 'http://127.0.0.1:4175/Luna-Dust/';
const output = path.resolve('../build/luna-dust-landing-qa');
const chrome = process.env.CHROME_PATH ?? 'C:/Program Files/Google/Chrome/Application/chrome.exe';
const browser = await chromium.launch({ headless: true, executablePath: existsSync(chrome) ? chrome : undefined });
const sizes = [
  { name: 'desktop', width: 1440, height: 900 },
  { name: 'tablet', width: 768, height: 1024 },
  { name: 'mobile', width: 390, height: 844 },
];
const contrastTargets = ['.hero .button-gold', '.release-strip-inner > span:nth-child(2)', '.section-copy p:nth-of-type(2)',
  '.expedition-stages dd', '.gallery-tile > span', '.chain-record p:not(.eyebrow)', '.platform-state',
  '.download-note', '.footer p'];
const results = [];
await mkdir(output, { recursive: true });

try {
  for (const { name, width, height } of sizes) {
    const page = await browser.newPage({ viewport: { width, height }, reducedMotion: 'reduce' });
    const errors = [];
    const failures = [];
    page.on('pageerror', (error) => errors.push(error.message));
    page.on('console', (message) => {
      if (message.type() === 'error') errors.push(message.text());
    });
    page.on('response', (response) => {
      if (response.status() >= 400) failures.push(response.url() + ' ' + response.status());
    });
    const response = await page.goto(url, { waitUntil: 'networkidle' });
    assert.equal(response.status(), 200);
    await page.locator('.platform').first().waitFor();
    await page.evaluate(() => document.fonts.ready);

    assert.equal(await page.locator('.platform').count(), 2);
    assert.deepEqual(await page.locator('[data-status]').allTextContents(), ['Available', 'Available']);
    assert.deepEqual(await page.locator('.platform a[href]').evaluateAll(links => links.map(link => link.href)),
      release.platforms.map(platform => platform.url));
    assert.deepEqual(await page.locator('[data-hash]').allTextContents(), release.platforms.map(platform => platform.sha256));
    assert.equal(await page.locator('[data-release-link]').getAttribute('href'), release.pageUrl);
    assert.equal(await page.locator('video').count(), 0);
    assert.match(await page.locator('.trailer-status').innerText(), /pending approval/);
    assert.equal(await page.locator('img[loading="lazy"]').count(), 6);

    const anchors = await page.locator('a[href^="#"]').evaluateAll(links => links.map(link => link.getAttribute('href')));
    for (const href of anchors) assert.equal(await page.locator(href).count(), 1, href);

    const nav = page.locator('#site-navigation');
    const menu = page.getByRole('button', { name: 'Menu' });
    if (width <= 880) {
      assert.equal(await nav.isVisible(), false);
      await menu.focus();
      await page.keyboard.press('Enter');
      assert.equal(await nav.isVisible(), true);
      await page.keyboard.press('Escape');
      assert.equal(await nav.isVisible(), false);
      assert.equal(await menu.evaluate(el => el === document.activeElement), true);
    }
    for (const text of ['About', 'Gameplay', 'World', 'Solana', 'Docs']) {
      if (width <= 880) await menu.click();
      const link = nav.getByRole('link', { name: text, exact: true });
      const target = await link.getAttribute('href');
      await link.click();
      await page.waitForURL(new RegExp(target + '$'));
      if (width <= 880) assert.equal(await nav.isVisible(), false);
    }
    await page.locator('.action-row').getByRole('link', { name: /Download demo/ }).click();
    await page.waitForURL(/#download$/);
    const details = page.locator('.platform details').first();
    await details.locator('summary').click();
    assert.equal(await details.evaluate(el => el.open), true);
    await details.locator('summary').click();

    await page.locator('.hero-trailer').click();
    await page.waitForURL(/#trailer$/);
    const galleryFrames = await page.locator('.gallery-tile img').evaluateAll(images => images.map(image => {
      const { x, y, width, height } = image.getBoundingClientRect();
      return { x, y, width, height };
    }));
    assert.equal(galleryFrames.length, 3);
    const firstFrame = galleryFrames[0];
    for (const frame of galleryFrames) {
      assert.ok(Math.abs(frame.width - firstFrame.width) < .1, 'Gallery image widths align');
      assert.ok(Math.abs(frame.height - firstFrame.height) < .1, 'Gallery image heights align');
      assert.ok(Math.abs(frame.width / frame.height - 16 / 9) < .01, 'Gallery thumbnail uses a 16:9 frame');
      assert.equal(width <= 608 ? frame.x : frame.y, width <= 608 ? firstFrame.x : firstFrame.y);
    }
    const firstTile = page.locator('[data-gallery]').first();
    await firstTile.focus();
    await page.keyboard.press('Enter');
    const dialog = page.getByRole('dialog');
    assert.equal(await dialog.isVisible(), true);
    await page.keyboard.press('ArrowRight');
    assert.equal(await dialog.locator('#gallery-caption').innerText(), 'Fallen Shrine');
    await page.keyboard.press('Escape');
    assert.equal(await dialog.isVisible(), false);
    assert.equal(await firstTile.evaluate(el => el === document.activeElement), true);
    await page.locator('[data-gallery]').nth(2).click();
    await dialog.getByRole('button', { name: 'Next screenshot' }).click();
    assert.equal(await dialog.locator('#gallery-caption').innerText(), 'Sanctuary Guild Hall');
    await dialog.getByRole('button', { name: 'Close gallery' }).click();

    for (const img of await page.locator('img').all()) {
      if (await img.isVisible()) await img.scrollIntoViewIfNeeded();
    }
    await page.waitForFunction(() =>
      [...document.images].filter(img => img.getClientRects().length > 0).every(img => img.complete && img.naturalWidth > 0)
    );
    assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), true);

    await page.evaluate(() => { history.replaceState(null, '', location.pathname); scrollTo(0, 0); });
    const heroBottom = await page.locator('.release-strip').evaluate(strip => Math.floor(strip.getBoundingClientRect().bottom));
    const contrastRegion = `:is(${contrastTargets.join(', ')})`;
    const backdrop = await page.screenshot({ fullPage: true, animations: 'disabled',
      style: `${contrastRegion}, ${contrastRegion} * { color: transparent !important; }` });
    const contrast = await page.evaluate(async ({ selectors, backdropData }) => {
      const image = new Image();
      image.src = 'data:image/png;base64,' + backdropData;
      await image.decode();
      const canvas = document.createElement('canvas');
      canvas.width = image.naturalWidth;
      canvas.height = image.naturalHeight;
      const context = canvas.getContext('2d', { willReadFrequently: true });
      context.drawImage(image, 0, 0);
      const swatch = document.createElement('canvas');
      swatch.width = swatch.height = 1;
      const swatchContext = swatch.getContext('2d', { willReadFrequently: true });
      function rgb(color) {
        swatchContext.clearRect(0, 0, 1, 1);
        swatchContext.fillStyle = color;
        swatchContext.fillRect(0, 0, 1, 1);
        return [...swatchContext.getImageData(0, 0, 1, 1).data].slice(0, 3);
      }
      function luminance(rgbValues) {
        const [red, green, blue] = rgbValues.map(value => {
          const channel = value / 255;
          return channel <= .04045 ? channel / 12.92 : ((channel + .055) / 1.055) ** 2.4;
        });
        return .2126 * red + .7152 * green + .0722 * blue;
      }
      return selectors.map(selector => {
        const foreground = document.querySelector(selector);
        const foregroundLight = luminance(rgb(getComputedStyle(foreground).color));
        const bounds = foreground.getBoundingClientRect();
        const ratios = [.25, .5, .75].flatMap(row => [.05, .25, .5, .75, .95].map(column => {
          const x = Math.floor(bounds.x + bounds.width * column);
          const y = Math.floor(bounds.y + bounds.height * row);
          const rgbValues = [...context.getImageData(x, y, 1, 1).data].slice(0, 3);
          const backgroundLight = luminance(rgbValues);
          return (Math.max(foregroundLight, backgroundLight) + .05) / (Math.min(foregroundLight, backgroundLight) + .05);
        }));
        return { selector, ratio: Math.min(...ratios) };
      });
    }, { selectors: contrastTargets, backdropData: backdrop.toString('base64') });
    for (const { selector, ratio } of contrast) assert.ok(ratio >= 4.5, selector + ' ' + ratio);

    await page.screenshot({ path: path.join(output, name + '.png'), fullPage: true, animations: 'disabled' });
    assert.deepEqual(errors, []);
    assert.deepEqual(failures, []);
    results.push({ name, width, height, anchors: anchors.length, visibleImagesLoaded: true,
      galleryFrame: { width: firstFrame.width, height: firstFrame.height },
      heroBottom,
      minimumSampledContrast: Math.min(...contrast.map(c => c.ratio)), errors, failures });
    await page.close();
  }

  const actual = await readFile('dist/index.html', 'utf8');
  assert.match(actual, /Hosted demo prerelease/);
  assert.doesNotMatch(actual, /\.zip|keypair|127\.0\.0\.1|build\/final-handoff/);
  await writeFile(path.join(output, 'results.json'), JSON.stringify(results, null, 2) + '\n');
  console.log(JSON.stringify(results, null, 2));
} finally {
  await browser.close();
}
