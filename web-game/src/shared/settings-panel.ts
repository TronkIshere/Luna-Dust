// The settings panel (#450), ported from settings_screen.gd: the same tabs, rows and string IDs; every change applies
// at once and is saved. Used by the Settings route and by the pause menu inside a run.
// Differences from Godot (recorded in docs/planning/phases/evidence/p15-systems/README.md): window scale caps the
// game canvases at that multiple of 640×360 inside the browser window, and there is no Privacy tab (the browser
// writes no playtest log, so there is nothing to consent to).
import { h } from './dom';
import { LOCALES, t, useLocale, type Locale } from './i18n';
import { ACTIONS, binding, isPad, keyName, onBindingsChange, rebind, resetBindings, type Action } from './input';
import { getSetting, setSetting, type SettingKey, type SettingValue } from './settings';

const LANGUAGE_NAMES: Record<Locale, string> = { en: 'English', vi: 'Tiếng Việt' };
type Kind = 'toggle' | 'slider' | 'select';
const TABS: readonly [string, readonly (readonly [SettingKey, Kind])[]][] = [
  [
    'display',
    [
      ['window_mode', 'select'],
      ['scale', 'select'],
      ['brightness', 'slider'],
    ],
  ],
  [
    'audio',
    [
      ['master', 'slider'],
      ['music', 'slider'],
      ['sfx', 'slider'],
      ['ambience', 'slider'],
    ],
  ],
  ['language', [['language', 'select']]],
  [
    'gameplay',
    [
      ['hints', 'toggle'],
      ['closeups', 'toggle'],
      ['cinematic_intensity', 'select'],
      ['shake', 'toggle'],
      ['fast_combat', 'toggle'],
    ],
  ],
  [
    'accessibility',
    [
      ['distortion_off', 'toggle'],
      ['flicker_reduction', 'toggle'],
      ['reduced_combat_motion', 'toggle'],
      ['colorblind_icons', 'toggle'],
      ['text_size', 'select'],
      ['plain_warning', 'toggle'],
    ],
  ],
  ['controls', []],
];
const CHOICES: Partial<Record<SettingKey, readonly (readonly [string, string])[]>> = {
  cinematic_intensity: [
    ['full', 'ui.settings.cinematic_full'],
    ['reduced', 'ui.settings.cinematic_reduced'],
  ],
  window_mode: [
    ['windowed', 'ui.settings.windowed'],
    ['fullscreen', 'ui.settings.fullscreen'],
  ],
  scale: [
    ['1', 'ui.settings.scale_1'],
    ['2', 'ui.settings.scale_2'],
    ['3', 'ui.settings.scale_3'],
    ['4', 'ui.settings.scale_4'],
  ],
  text_size: [
    ['normal', 'ui.settings.text_normal'],
    ['large', 'ui.settings.text_large'],
  ],
};

/** Applies the settings the page itself owns (the rest are read by the screens that use them). */
export function applyPageSettings(key?: SettingKey): void {
  const root = document.documentElement;
  if (!key || key === 'text_size') root.dataset['textSize'] = getSetting('text_size');
  if (!key || key === 'brightness') root.style.setProperty('--brightness', String(getSetting('brightness')));
  if (!key || key === 'scale') root.style.setProperty('--scale', String(getSetting('scale')));
  if (key === 'window_mode') {
    // Full screen needs the click that changed the setting (a browser rule), so it is applied only on change.
    if (getSetting('window_mode') === 'fullscreen') void root.requestFullscreen().catch(() => undefined);
    else if (document.fullscreenElement) void document.exitFullscreen().catch(() => undefined);
  }
}

function set<K extends SettingKey>(key: K, value: SettingValue<K>): void {
  setSetting(key, value);
  applyPageSettings(key);
}

function row(key: SettingKey, kind: Kind, onLanguage: () => void): HTMLElement {
  const id = `setting-${key}`;
  const label = h('label', { for: id }, t(`ui.settings.${key}`));
  let control: HTMLElement;
  if (kind === 'toggle') {
    const box = h('input', { type: 'checkbox', id });
    box.checked = Boolean(getSetting(key));
    box.addEventListener('change', () => set(key, box.checked as never));
    control = box;
  } else if (kind === 'slider') {
    const slider = h('input', { type: 'range', id, min: key === 'brightness' ? '0.5' : '0', step: '0.05' });
    slider.max = key === 'brightness' ? '1.5' : '1';
    slider.value = String(getSetting(key));
    const number = h('output', { for: id, class: 'number' }, `${String(Math.round(Number(slider.value) * 100))} %`);
    slider.addEventListener('input', () => {
      number.textContent = `${String(Math.round(Number(slider.value) * 100))} %`;
      set(key, Number(slider.value) as never);
    });
    return h('div', { class: 'setting' }, label, slider, number);
  } else {
    const language = key === 'language';
    const choices = language ? LOCALES.map((l) => [l, LANGUAGE_NAMES[l]] as const) : (CHOICES[key] ?? []);
    const select = h(
      'select',
      { id },
      ...choices.map(([value, text]) =>
        h('option', { value, selected: value === String(getSetting(key)) }, language ? text : t(text)),
      ),
    );
    select.addEventListener('change', () => {
      set(key, (key === 'scale' ? Number(select.value) : select.value) as never);
      if (language) void useLocale(select.value as Locale).then(onLanguage);
    });
    control = select;
  }
  return h('div', { class: 'setting' }, label, control);
}

function controls(signal: AbortSignal): HTMLElement {
  const table = h('table', { class: 'bindings' });
  // "action:key" or "action:pad" while waiting for the next key or controller button (settings_screen.gd _listening).
  let listening = '';
  const slot = (action: Action, kind: 'key' | 'pad') => {
    const id = `${action}:${kind}`;
    const bound = binding(action).filter((code) => isPad(code) === (kind === 'pad'));
    return h(
      'td',
      {},
      h(
        'button',
        {
          'data-rebind': id,
          click: () => {
            listening = id;
            draw();
          },
        },
        listening === id
          ? t('ui.settings.press_key')
          : bound.length
            ? bound.map(keyName).join(' / ')
            : t('ui.settings.unbound'),
      ),
    );
  };
  const draw = () => {
    table.replaceChildren(
      h(
        'tr',
        {},
        h('th', {}, t('ui.settings.action')),
        h('th', {}, t('ui.settings.keyboard')),
        h('th', {}, t('ui.settings.controller')),
      ),
      ...ACTIONS.map((action) =>
        h('tr', {}, h('td', {}, t(`ui.settings.action_${action}`)), slot(action, 'key'), slot(action, 'pad')),
      ),
    );
    if (listening) table.querySelector<HTMLButtonElement>(`[data-rebind="${listening}"]`)?.focus();
  };
  // While listening, the next key (keyboard slot) or button (controller slot) becomes the binding; Escape cancels.
  addEventListener(
    'keydown',
    (event) => {
      if (!listening) return;
      const [action, kind] = listening.split(':') as [Action, 'key' | 'pad'];
      if (event.code !== 'Escape' && isPad(event.code) !== (kind === 'pad')) return;
      event.preventDefault();
      event.stopImmediatePropagation();
      listening = '';
      if (event.code !== 'Escape') rebind(action, event.code);
      draw();
    },
    { signal, capture: true },
  );
  onBindingsChange(draw, signal);
  draw();
  return h(
    'div',
    {},
    table,
    h('button', { id: 'reset-bindings', click: () => resetBindings() }, t('web.settings.reset_controls')),
  );
}

/** The panel; `onLanguage` redraws the caller after the language changed. */
export function settingsPanel(signal: AbortSignal, onLanguage: () => void, onClose: () => void): HTMLElement {
  const tabs = h('div', { role: 'tablist', class: 'tabs' });
  const pages = h('div', { class: 'pages' });
  const show = (name: string) => {
    for (const tab of tabs.querySelectorAll<HTMLButtonElement>('[role="tab"]'))
      tab.setAttribute('aria-selected', String(tab.dataset['tab'] === name));
    for (const page of pages.querySelectorAll<HTMLElement>('[role="tabpanel"]'))
      page.hidden = page.dataset['tab'] !== name;
  };
  for (const [name, rows] of TABS) {
    tabs.append(
      h(
        'button',
        { role: 'tab', id: `tab-${name}`, 'data-tab': name, 'aria-controls': `page-${name}`, click: () => show(name) },
        t(`ui.settings.tab_${name}`),
      ),
    );
    pages.append(
      h(
        'div',
        { role: 'tabpanel', id: `page-${name}`, 'data-tab': name, 'aria-labelledby': `tab-${name}` },
        ...(name === 'controls' ? [controls(signal)] : rows.map(([key, kind]) => row(key, kind, onLanguage))),
      ),
    );
  }
  show('display');
  return h(
    'section',
    { class: 'panel form settings', id: 'settings', 'aria-labelledby': 'settings-title' },
    h('h1', { id: 'settings-title' }, t('ui.settings.title')),
    tabs,
    pages,
    h('button', { id: 'settings-back', click: onClose }, t('ui.common.back')),
  );
}
