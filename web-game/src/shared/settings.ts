// The 21 player settings of game/src/settings/game_settings.gd, with the same keys, defaults and ranges.
// Stored in localStorage: preferences only, nothing private. Screens apply the keys they own.
import { LOCALES, type Locale } from './i18n';

const DEFS = {
  window_mode: ['windowed', ['windowed', 'fullscreen']],
  scale: [3, [1, 2, 3, 4]],
  brightness: [1.0, [0.5, 1.5]],
  master: [1.0, [0, 1]],
  music: [0.8, [0, 1]],
  sfx: [0.8, [0, 1]],
  ambience: [0.7, [0, 1]],
  language: ['en', LOCALES],
  hints: [true, null],
  closeups: [true, null],
  cinematic_intensity: ['full', ['full', 'reduced']],
  shake: [true, null],
  fast_combat: [false, null],
  reduced_combat_motion: [false, null],
  distortion_off: [false, null],
  flicker_reduction: [false, null],
  colorblind_icons: [false, null],
  text_size: ['normal', ['normal', 'large']],
  plain_warning: [false, null],
  playtest_consent: [false, null],
  consent_asked: [false, null],
} as const;

// Sliders: the pair is [min, max]. Every other list is the set of allowed values.
const RANGES = new Set<string>(['brightness', 'master', 'music', 'sfx', 'ambience']);

type Defs = typeof DEFS;
export type SettingKey = keyof Defs;
type Widen<T> = T extends boolean ? boolean : T extends number ? number : T;
// A string setting takes one of its listed values; numbers and booleans take any value of their type.
export type SettingValue<K extends SettingKey> = K extends 'language'
  ? Locale
  : Defs[K][1] extends readonly (infer U)[]
    ? U extends string
      ? U
      : Widen<Defs[K][0]>
    : Widen<Defs[K][0]>;

const STORE = 'luna.settings';
const listeners = new Set<(key: SettingKey) => void>();

function valid(key: SettingKey, value: unknown): boolean {
  const [fallback, allowed] = DEFS[key];
  if (typeof value !== typeof fallback) return false;
  if (allowed === null) return true;
  if (RANGES.has(key)) {
    const [low, high] = allowed as readonly [number, number];
    return typeof value === 'number' && value >= low && value <= high;
  }
  return (allowed as readonly unknown[]).includes(value);
}

function stored(): Record<string, unknown> {
  try {
    const parsed: unknown = JSON.parse(localStorage.getItem(STORE) ?? '{}');
    return typeof parsed === 'object' && parsed !== null ? (parsed as Record<string, unknown>) : {};
  } catch {
    return {};
  }
}

export function getSetting<K extends SettingKey>(key: K): SettingValue<K> {
  const value = stored()[key];
  return (valid(key, value) ? value : DEFS[key][0]) as SettingValue<K>;
}

export function setSetting<K extends SettingKey>(key: K, value: SettingValue<K>): void {
  if (!valid(key, value)) throw new RangeError(`${key} does not accept ${String(value)}`);
  localStorage.setItem(STORE, JSON.stringify({ ...stored(), [key]: value }));
  for (const listener of listeners) listener(key);
}

/** Listens until the signal aborts, so a screen's listener never outlives the screen. */
export function onSettingChange(listener: (key: SettingKey) => void, signal: AbortSignal): void {
  listeners.add(listener);
  signal.addEventListener('abort', () => listeners.delete(listener), { once: true });
}
