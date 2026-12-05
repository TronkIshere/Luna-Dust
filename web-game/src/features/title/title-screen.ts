// Title (Godot boot.tscn menu over title_backdrop.tscn). Continue opens the single-player Sanctuary and New Game the
// Canto I story, as on desktop; both need a signed-in account (#503).
import { audio } from '../../render/audio';
import { h } from '../../shared/dom';
import { t } from '../../shared/i18n';
import type { Screen } from '../../shared/screen';
import { player } from '../../shared/player';

const screen: Screen = async ({ root, signal, api, go }) => {
  audio().place('title');
  // runtime_boot.gd `_choose`: the menu confirm cue.
  const choose = (route: Parameters<typeof go>[0]) => () => {
    audio().play('ui/u02-confirm.wav');
    go(route);
  };
  const stage = h('div', { class: 'stage', 'aria-hidden': 'true' });
  // Playing needs an account (#503): signed out, the menu offers only sign-in, settings and credits.
  const play = api.signedIn
    ? [
        h('p', { class: 'signed-in', id: 'signed-in' }, t('web.account.signed_in_as', player.name)),
        h('button', { click: choose('local') }, t('ui.title.continue')),
        h('button', { click: choose('campaign') }, t('ui.title.new_game')),
        h('button', { click: choose('guild') }, t('ui.title.online')),
      ]
    : [h('button', { id: 'title-sign-in', click: choose('sign-in') }, t('web.account.sign_in_to_play'))];
  const signOut = api.signedIn
    ? h(
        'button',
        {
          id: 'sign-out',
          click: () => {
            api.signOut();
            player.name = '';
            go('title');
          },
        },
        t('web.account.sign_out'),
      )
    : null;
  const menu = h(
    'nav',
    { class: 'menu panel', 'aria-label': 'Luna Dust' },
    ...play,
    h('button', { click: choose('settings') }, t('ui.title.settings')),
    h('button', { click: choose('credits') }, t('ui.title.credits')),
    signOut,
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
