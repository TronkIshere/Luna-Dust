// Credits (#450 R04), ported from credits_screen.gd: who made the game and the licences of what it bundles.
import { h } from '../../shared/dom';
import { t } from '../../shared/i18n';
import { onAction } from '../../shared/input';
import type { Screen } from '../../shared/screen';

const LINES: readonly (readonly [string, string, string?])[] = [
  ['heading', 'ui.credits.team'],
  ['body', 'ui.credits.team_body'],
  ['heading', 'ui.credits.fonts'],
  ['body', 'ui.credits.font_ark'],
  ['body', 'ui.credits.font_unifont'],
  ['heading', 'ui.credits.tools'],
  ['body', 'ui.credits.tool_godot'],
  ['body', 'ui.credits.tool_pxl'],
  ['heading', 'ui.credits.audio'],
  ['body', 'ui.credits.audio_body'],
  ['link', 'ui.credits.audio_wind', 'https://opengameart.org/node/101110'],
  [
    'link',
    'ui.credits.audio_town',
    'https://commons.wikimedia.org/wiki/File:Restaurant_in_Leeuwarden_at_grachten_leeuwarden_-_SoundCloud_-_lottebelice.ogg',
  ],
  ['link', 'ui.credits.audio_combat', 'https://opengameart.org/content/orchestral-battle-music-0'],
  ['link', 'ui.credits.audio_license', 'https://creativecommons.org/licenses/by/3.0/'],
];

const screen: Screen = ({ root, signal, go }) => {
  onAction('ui_cancel', () => go('title'), signal);
  const back = h('button', { click: () => go('title') }, t('ui.common.back'));
  root.append(
    h(
      'section',
      { class: 'panel form credits', id: 'credits', 'aria-labelledby': 'credits-title' },
      h('h1', { id: 'credits-title' }, t('ui.title.credits')),
      ...LINES.map(([kind, id, url]) =>
        kind === 'heading'
          ? h('h2', {}, t(id))
          : kind === 'link'
            ? h('p', {}, h('a', { href: url ?? '', target: '_blank', rel: 'noopener noreferrer' }, t(id)))
            : h('p', {}, t(id)),
      ),
      back,
    ),
  );
  back.focus();
};

export default screen;
