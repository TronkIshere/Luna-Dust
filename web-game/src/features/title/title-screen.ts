// Title (Godot boot.tscn menu over title_backdrop.tscn). Continue opens the local Sanctuary and New Game the Canto I story, as on desktop.
import { audio } from '../../render/audio';
import { h } from '../../shared/dom';
import { t } from '../../shared/i18n';
import type { Screen } from '../../shared/screen';

const screen: Screen = async ({ root, signal, go }) => {
  audio().place('title');
  // runtime_boot.gd `_choose`: the menu confirm cue.
  const choose = (route: Parameters<typeof go>[0]) => () => {
    audio().play('ui/u02-confirm.wav');
    go(route);
  };
  const stage = h('div', { class: 'stage', 'aria-hidden': 'true' });
  const menu = h(
    'nav',
    { class: 'menu panel', 'aria-label': 'Luna Dust' },
    h('button', { click: choose('local') }, t('ui.title.continue')),
    h('button', { click: choose('campaign') }, t('ui.title.new_game')),
    h('button', { click: choose('guild') }, t('ui.title.online')),
    h('button', { click: choose('settings') }, t('ui.title.settings')),
    h('button', { click: choose('credits') }, t('ui.title.credits')),
  );
  root.append(stage, menu);
  menu.querySelector<HTMLButtonElement>('button:not([disabled])')?.focus();
  // Phaser loads only when the title is shown; the menu is usable before the art arrives.
  const [{ loadManifest }, { mountTitleBackdrop }] = await Promise.all([
    import('../../render/assets'),
    import('../../render/title-backdrop'),
  ]);
  const manifest = await loadManifest(signal);
  if (signal.aborted) return;
  mountTitleBackdrop(stage, manifest, matchMedia('(prefers-reduced-motion: reduce)').matches, signal);
};

export default screen;
