// The language and text-size rows of the Godot settings panel. The full panel is SYSTEMS work.
import { h } from '../../shared/dom';
import { LOCALES, t, useLocale, type Locale } from '../../shared/i18n';
import { onAction } from '../../shared/input';
import type { Screen } from '../../shared/screen';
import { getSetting, setSetting } from '../../shared/settings';

const LANGUAGE_NAMES: Record<Locale, string> = { en: 'English', vi: 'Tiếng Việt' };

const screen: Screen = ({ root, signal, go, announce }) => {
  const language = h(
    'select',
    { id: 'language' },
    ...LOCALES.map((l) => h('option', { value: l, selected: l === getSetting('language') }, LANGUAGE_NAMES[l])),
  );
  const size = h(
    'select',
    { id: 'text-size' },
    ...(['normal', 'large'] as const).map((s) =>
      h('option', { value: s, selected: s === getSetting('text_size') }, t(`ui.settings.text_${s}`)),
    ),
  );
  language.addEventListener(
    'change',
    () => {
      const locale = language.value as Locale;
      setSetting('language', locale);
      void useLocale(locale).then(() => {
        go('settings');
      });
    },
    { signal },
  );
  size.addEventListener(
    'change',
    () => {
      const value = size.value === 'large' ? 'large' : 'normal';
      setSetting('text_size', value);
      document.documentElement.dataset['textSize'] = value;
      announce(t(`ui.settings.text_${value}`));
    },
    { signal },
  );
  onAction('ui_cancel', () => go('title'), signal);
  root.append(
    h(
      'section',
      { class: 'panel form', 'aria-labelledby': 'settings-title' },
      h('h1', { id: 'settings-title' }, t('ui.settings.title')),
      h('label', { for: 'language' }, t('ui.settings.language')),
      language,
      h('label', { for: 'text-size' }, t('ui.settings.text_size')),
      size,
      h('button', { click: () => go('title') }, t('ui.common.back')),
    ),
  );
  language.focus();
};

export default screen;
