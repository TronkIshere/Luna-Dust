// The loading screen (#445), ported from loading_screen.gd: the region's illustration, a tip that changes every
// 6 s and a bar that shows real progress only (finished steps of the work), never backwards, with no minimum time.
// shortcut: a plain progress bar stands in for the dust vial shader; the art pass of #445 can add it.
import { h } from '../shared/dom';
import { t } from '../shared/i18n';
import { audio } from './audio';
import { loadManifest } from './assets';

const TIPS = 6;
const TIP_MS = 6000;

export interface Loading {
  /** One more of `steps` finished. */
  step(): void;
  /** Removes the screen; `ok` plays the completion cue, as `_finish` does after a successful load. */
  done(ok?: boolean): void;
}

/** Covers `parent` until done; `region` is ruins, sanctuary or tidecaves. */
export function showLoading(parent: HTMLElement, region: string, steps: number): Loading {
  const art = h('img', { class: 'art', alt: '' });
  const tip = h('p', { class: 'tip' }, t('ui.loading.tip_1'));
  const bar = h('progress', { max: String(steps), value: '0', 'aria-label': t('web.loading') });
  const screen = h('div', { class: 'loading', id: 'loading', role: 'status' }, art, tip, bar);
  parent.append(screen);
  let finished = 0;
  let index = 0;
  const timer = setInterval(() => {
    index = (index + 1) % TIPS;
    tip.textContent = t(`ui.loading.tip_${String(index + 1)}`);
  }, TIP_MS);
  void loadManifest().then(
    (manifest) => {
      const entry = manifest.assets[`loading.${region}`] ?? manifest.assets['loading.ruins'];
      if (entry?.kind === 'image') art.setAttribute('src', `/${entry.url}`);
    },
    () => undefined,
  );
  return {
    step() {
      finished = Math.min(steps, finished + 1);
      bar.value = finished;
    },
    done(ok = true) {
      clearInterval(timer);
      if (!screen.isConnected) return;
      screen.remove();
      if (ok) audio().play('ui/u15-loading-complete.wav', -19);
    },
  };
}
