import '@fontsource/barlow/latin-400.css';
import '@fontsource/barlow/latin-600.css';
import '@fontsource/barlow/latin-700.css';
import '@fontsource/cinzel/latin-600.css';
import './style.css';
import { release } from './release.js';

const menu = document.querySelector('.menu-toggle');
const nav = document.querySelector('#site-navigation');

function closeMenu() {
  menu.setAttribute('aria-expanded', 'false');
}

menu.addEventListener('click', () => {
  menu.setAttribute('aria-expanded', String(menu.getAttribute('aria-expanded') !== 'true'));
});
nav.addEventListener('click', (event) => {
  if (event.target.closest('a')) closeMenu();
});
document.addEventListener('keydown', (event) => {
  if (event.key === 'Escape' && menu.getAttribute('aria-expanded') === 'true') {
    closeMenu();
    menu.focus();
  }
});

const dialog = document.querySelector('.gallery-dialog');
const tiles = [...document.querySelectorAll('[data-gallery]')];
const enlarged = dialog.querySelector('.gallery-image');
const caption = dialog.querySelector('#gallery-caption');
let activeTile = 0;
let galleryOpener;

function showTile(number) {
  activeTile = (number + tiles.length) % tiles.length;
  const tile = tiles[activeTile];
  const image = tile.querySelector('img');
  enlarged.src = image.currentSrc || image.src;
  enlarged.alt = image.alt;
  caption.textContent = tile.querySelector('span').firstChild.textContent.trim();
}

tiles.forEach((tile, number) => {
  tile.addEventListener('click', () => {
    galleryOpener = tile;
    showTile(number);
    dialog.showModal();
    dialog.querySelector('.dialog-close').focus();
  });
});
dialog.querySelector('.dialog-close').addEventListener('click', () => dialog.close());
dialog.querySelectorAll('[data-step]').forEach((button) => {
  button.addEventListener('click', () => showTile(activeTile + Number(button.dataset.step)));
});
dialog.addEventListener('keydown', (event) => {
  if (event.key === 'ArrowLeft') showTile(activeTile - 1);
  if (event.key === 'ArrowRight') showTile(activeTile + 1);
});
dialog.addEventListener('click', (event) => {
  if (event.target === dialog) dialog.close();
});
dialog.addEventListener('close', () => galleryOpener?.focus());

const platformList = document.querySelector('.platforms');
const platformTemplate = document.querySelector('#platform-template');

for (const platform of release.platforms) {
  const card = platformTemplate.content.cloneNode(true);
  const publicArtifact = release.status === 'public'
    && platform.url?.startsWith('https://')
    && platform.filename
    && Number.isSafeInteger(platform.sizeBytes) && platform.sizeBytes > 0
    && /^[a-fA-F0-9]{64}$/.test(platform.sha256 ?? '');

  card.querySelector('[data-platform]').textContent = [platform.name, platform.architecture].join(' ');
  card.querySelector('[data-status]').textContent = publicArtifact ? 'Available' : 'Package pending';
  card.querySelector('[data-version]').textContent = release.version;
  card.querySelector('[data-notes]').textContent = platform.note;
  card.querySelector('[data-size]').textContent = publicArtifact
    ? new Intl.NumberFormat('en', { maximumFractionDigits: 1 }).format(platform.sizeBytes / 1_000_000) + ' MB'
    : 'Pending public archive';
  card.querySelector('[data-hash]').textContent = publicArtifact ? platform.sha256 : 'Pending public archive';
  card.querySelector('[data-install]').textContent = release.install;

  const action = card.querySelector('[data-download]');
  if (publicArtifact) {
    const link = document.createElement('a');
    link.className = 'button button-gold';
    link.href = platform.url;
    link.textContent = 'Download for ' + platform.name;
    action.replaceWith(link);
  } else {
    action.textContent = 'Public download unavailable';
  }
  platformList.append(card);
}

if (platformList.querySelector('a[href]')) {
  document.querySelector('[data-release-summary]').textContent = 'Download the hosted demo and choose Online on the title screen.';
  const releaseLink = document.querySelector('[data-release-link]');
  releaseLink.href = release.pageUrl;
  releaseLink.firstElementChild.textContent = 'View the GitHub release';
}

const trailer = release.trailer;
if (trailer.status === 'public' && trailer.url?.startsWith('https://')) {
  const player = document.querySelector('.trailer-player');
  const video = document.createElement('video');
  video.controls = true;
  video.preload = 'none';
  video.playsInline = true;
  video.poster = document.querySelector('.combat-frame img').src;
  video.src = trailer.url;
  video.setAttribute('aria-label', 'Luna Dust Canto I trailer');
  player.append(video);
  player.hidden = false;
  document.querySelector('.trailer-status').hidden = true;
  document.querySelector('.hero-trailer').textContent = 'Watch trailer';
}
