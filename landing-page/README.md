# Luna Dust landing page

This English single-page site introduces Luna Dust and the Canto I hosted demo. The application uses Vite, vanilla JavaScript and CSS. The five images in `public/media/` are copies of the original project assets. The fonts and their licenses are bundled locally.

## Build and preview

Run these commands from the `landing-page` directory with Node.js 24 and npm.

```sh
npm ci
npm run build
npm run preview -- --host 127.0.0.1 --port 4175 --strictPort
```

Open `http://127.0.0.1:4175/Luna-Dust/`.

In a second terminal, run `npm run qa`. The script uses Chrome when it is installed at the default Windows path. Set `CHROME_PATH` to a different Chrome executable, or install the Playwright browser with `npx playwright install chromium`. Full-page screenshots and the results JSON are written to `../build/luna-dust-landing-qa/`.

## Deploy

In the repository's **Settings → Pages**, select **GitHub Actions** as the publishing source. The **Deploy landing page** workflow builds and publishes `landing-page/dist` when the landing page changes on `master`. It can also be run manually. Vite sets the base path to `/Luna-Dust/` for the [GitHub Pages site](https://tronkishere.github.io/Luna-Dust/).

## Release configuration

`src/release.js` records the hosted demo tag and its GitHub release page, installation notes and the verified URL, filename, byte size and SHA-256 for each package. The `v0.1.0-demo.1` prerelease offers archives for Windows x64 and Linux x86-64. The demo uses the hosted backend with Solana disabled. The full Canto I launch and trailer remain on hold.

For an authorized release, verify that each complete archive contains its runtime dependencies, obtain the exact byte length and SHA-256 from the archive hosted at its approved HTTPS URL, and update the matching platform entry and set the release status to `public`. On Windows, `Get-Item` reports the byte length and `Get-FileHash -Algorithm SHA256` calculates the digest. Use an approved HTTPS media URL and set the trailer status to `public` to enable playback. Rebuild and verify the actual downloads and playback. Verify the demo backend from a separate machine before advertising online availability.
