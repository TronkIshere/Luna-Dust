// Render board proofs with the same fonts, assets and DOM as the game.
import { createServer } from 'vite';
import { chromium } from 'playwright-core';
import { mkdirSync } from 'node:fs';
const out = '../build/p124/papers';
mkdirSync(out, { recursive: true });
const server = await createServer({ server: { host: '127.0.0.1', port: 5197 }, logLevel: 'error' });
await server.listen();
const browser = await chromium.launch({
  executablePath: process.env.CHROME ?? 'C:/Program Files/Google/Chrome/Application/chrome.exe',
});
try {
  const page = await browser.newPage();
  await page.route('**/paper-proof', (r) =>
    r.fulfill({ contentType: 'text/html', body: '<!doctype html><html><body></body></html>' }),
  );
  await page.goto(server.resolvedUrls.local[0] + 'paper-proof');
  for (const width of [1280, 1920])
    for (const lang of ['vi', 'en'])
      for (const state of ['hunt', 'rescue', 'changed']) {
        await page.setViewportSize({ width, height: (width * 9) / 16 });
        await page.evaluate(
          async ({ lang, state }) => {
            await import('/src/app/styles.css');
            await import('/src/shared/quest-board.css');
            const { contractPaper } = await import('/src/shared/contract-paper.ts');
            const { useLocale, t } = await import('/src/shared/i18n.ts');
            await useLocale(lang);
            const vi = lang === 'vi',
              rescue = state === 'rescue';
            const w = {
              type: rescue ? 'rescue' : 'hunt',
              location: vi ? 'Giếng Hài Cốt' : 'Ossuary Well',
              publisher: vi ? 'Hội Quán' : 'Guild Hall',
              deadline: '2026-12-23T18:00:00Z',
              reward: rescue ? 30 : state === 'changed' ? 75 : 50,
              difficulty: vi ? 'Dễ' : 'Easy',
              hazard:
                state === 'changed'
                  ? vi
                    ? 'Dầu hao nhanh'
                    : 'Heavy oil drain'
                  : vi
                    ? 'Rễ cây cản lối'
                    : 'Root patrols',
              required: rescue
                ? vi
                  ? 'Tìm mảnh thẻ sau một trận thắng và mang về qua lối rút.'
                  : 'Find the tag after a victory and extract safely.'
                : vi
                  ? 'Hạ Root-Mother, lấy vật chứng và rời giếng qua cửa chính.'
                  : 'Slay Root-Mother, take the evidence and use the main exit.',
              optional: vi ? 'Ghi lại đường về trại nghỉ.' : 'Chart the path back to camp.',
            };
            const post = {
              status: 'open',
              subject_id: 'canto1:root_mother',
              title: rescue
                ? vi
                  ? 'Chiếc thẻ đồng cuối cùng'
                  : 'The last brass tag'
                : state === 'changed'
                  ? vi
                    ? 'Mệnh lệnh cuối của Hội Quán dành cho những người trở lại đáy Giếng Hài Cốt'
                    : 'The last orders of the Guild for those returning to the depths of the Ossuary Well'
                  : vi
                    ? 'Tiếng gõ dưới lòng giếng'
                    : 'A knocking beneath the well',
              body: rescue
                ? vi
                  ? 'Có người buộc một sợi chỉ đỏ vào dây gàu. Đầu kia đứt ngang.'
                  : 'Someone tied red thread to the rope. The other end is torn.'
                : vi
                  ? 'Ba tiếng gõ vọng lên mỗi lần thả gàu. Đêm qua, chiếc gàu trở về đầy rễ non.'
                  : 'Three knocks each time the bucket drops. Last night it came up full of young roots.',
            };
            document.body.innerHTML =
              '<dialog id="quest-board" class="panel quest-board"><div class="board-surface"><div class="row"><h2 id="board-title"></h2><button id="board-activity"></button><button id="board-back"></button><button id="board-close"></button></div><div id="board-detail" data-paper="proof"><button id="board-prepare"></button></div><div id="board-status"></div></div></dialog>';
            for (const [id, key] of Object.entries({
              title: 'quest_board.title',
              activity: 'quest_board.activity',
              back: 'common.back',
              close: 'quest_board.close',
              prepare: 'quest_board.prepare',
            }))
              document.querySelector('#board-' + id).textContent = t('ui.' + key);
            if (state === 'changed')
              document.querySelector('#board-prepare').textContent = vi ? 'Xác nhận lại' : 'Reconfirm';
            document
              .querySelector('#board-detail')
              .prepend(
                contractPaper(
                  post,
                  w,
                  state === 'changed'
                    ? { ...w, reward: 50, hazard: vi ? 'Rễ cây cản lối' : 'Root patrols' }
                    : undefined,
                ),
              );
            document.querySelector('dialog').showModal();
            await document.fonts.ready;
            await Promise.all([...document.images].map((img) => img.decode()));
          },
          { lang, state },
        );
        await page.waitForTimeout(140);
        await page.screenshot({ path: out + '/' + state + '-' + lang + '-' + width + '.png' });
        const errors = await page.evaluate(() =>
          [
            ...document.querySelectorAll(
              '.writ-head,.writ-body section,.writ-terms, #board-prepare,.writ-change,#board-detail,.writ h3',
            ),
          ]
            .filter((el) => el.scrollHeight > el.clientHeight + 2 || el.scrollWidth > el.clientWidth + 2)
            .map((el) => el.className || el.id || el.tagName),
        );
        console.log(state, lang, width, errors);
        if (errors.length) process.exitCode = 1;
      }
} finally {
  await browser.close();
  await server.close();
}
