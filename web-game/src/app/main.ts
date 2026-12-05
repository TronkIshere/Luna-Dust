// Boot: settings, locale, the shared API client, the update banner and the first route.
import './styles.css';
import { ApiClient } from '../shared/api';
import { h } from '../shared/dom';
import { t, useLocale } from '../shared/i18n';
import { getSetting } from '../shared/settings';
import { applyPageSettings } from '../shared/settings-panel';
import { newBuildLive } from '../shared/update';
import { createRouter } from './router';

function element(id: string): HTMLElement {
  const found = document.getElementById(id);
  if (!found) throw new Error(`index.html is missing #${id}`);
  return found;
}
const root = element('screen');
const live = element('announce');
const banner = element('banner');

function showUpdate(): void {
  banner.replaceChildren(
    h('p', {}, t('web.update_available'), ' ', t('ui.error.update_required')),
    h('button', { click: () => void reloadToNewBuild() }, t('web.reload')),
  );
  banner.hidden = false;
}

/** Lets a waiting service worker of the new build take over, then reloads into that build. */
async function reloadToNewBuild(): Promise<void> {
  const waiting = (await navigator.serviceWorker.getRegistration())?.waiting;
  if (waiting) {
    navigator.serviceWorker.addEventListener('controllerchange', () => location.reload(), { once: true });
    waiting.postMessage('activate');
    return;
  }
  location.reload();
}

async function boot(): Promise<void> {
  applyPageSettings();
  await useLocale(getSetting('language'));
  document.body.append(h('p', { class: 'layout-notice', role: 'note' }, t('web.layout_unsupported')));
  const manifest = (await (await fetch('/generated/manifest.json')).json()) as { packs?: unknown };
  const api = new ApiClient({
    ...(typeof manifest.packs === 'string' ? { packs: manifest.packs } : {}),
    onUpdateRequired: showUpdate,
  });
  const router = createRouter(root, api, (text) => {
    live.textContent = text;
  });
  const check = async () => {
    if (await newBuildLive(AbortSignal.timeout(5000))) showUpdate();
  };
  document.addEventListener('visibilitychange', () => {
    if (document.visibilityState === 'visible') void check();
  });
  void check();
  // Pins this build for offline local play (public/sw.js). Development serves files that change, so it stays off.
  if (import.meta.env.PROD && 'serviceWorker' in navigator) {
    navigator.serviceWorker.register('/sw.js').catch((error: unknown) => {
      console.warn('offline cache unavailable', error);
    });
  }
  await router.go('title');
}

boot().catch((error: unknown) => {
  console.error(error);
  root.replaceChildren(
    h('p', { role: 'alert' }, String(error)),
    h('button', { click: () => location.reload() }, 'Reload'),
  );
});
