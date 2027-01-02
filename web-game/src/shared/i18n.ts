// Player text comes from the Godot string tables (game/i18n/ui.<locale>.json, same IDs), plus a few web.* strings
// that only the browser shell uses. Each locale loads on demand.
const tables = import.meta.glob<{ strings: Record<string, string> }>(
  '../../../game/i18n/{ui,core,canto1}.{en,vi}.json',
  { import: 'default' },
);
const webTables = import.meta.glob<Record<string, string>>('./strings/web.*.json', { import: 'default' });

export const LOCALES = ['en', 'vi'] as const;
export type Locale = (typeof LOCALES)[number];

let strings: Record<string, string> = {};

export async function useLocale(locale: Locale): Promise<void> {
  const load = ['ui', 'core', 'canto1'].map((name) => {
    const table = tables[`../../../game/i18n/${name}.${locale}.json`];
    if (!table) throw new Error(`No ${name} string table for ${locale}`);
    return table();
  });
  const web = webTables[`./strings/web.${locale}.json`];
  if (!web) throw new Error(`No string table for ${locale}`);
  const [games, shell] = await Promise.all([Promise.all(load), web()]);
  strings = Object.assign({}, ...games.map((table) => table.strings), shell) as Record<string, string>;
  document.documentElement.lang = locale;
}

/** Looks up a string ID; %s and %d are filled in order, as in the Godot tables. A missing ID shows the ID. */
/** The language in use (set by useLocale on <html lang>). */
export const currentLocale = (): Locale => (document.documentElement.lang === 'vi' ? 'vi' : 'en');

export function t(id: string, ...args: (string | number)[]): string {
  let text = strings[id] ?? id;
  for (const arg of args)
    text = text.replace(/%(0(\d))?[sd]/, (_, pad?: string, width?: string) =>
      pad ? String(arg).padStart(Number(width), '0') : String(arg),
    );
  return args.length ? text.replace(/%%/g, '%') : text;
}

/** Whether the current language has this string. */
export const hasText = (id: string): boolean => Object.hasOwn(strings, id);

const CLASS_NAMES: Record<string, string> = {
  knight: 'ui.role.knight',
  knight_heavy: 'ui.role.knight_heavy',
  rogue: 'ui.role.rogue',
  barber: 'ui.role.barber_surgeon',
  barber_surgeon: 'ui.role.barber_surgeon',
  dustreader: 'ui.role.dustreader',
  priestess: 'ui.role.priestess',
};

const named = (id: string): string | undefined => strings[id];

/**
 * A content ID shown to the player, as Godot `Localization.display`: a party member by class ("knight_1" → Knight),
 * then the canto or core pack name, then a numbered name ("foe_watchman_2" → Watchman 2), else the ID made readable.
 */
export function display(raw: string): string {
  const id = raw.replace(/^\d+:/, '').replace(/^foe_/, '');
  const local = id.replace(/^core:/, '').replace(/^canto1:/, '');
  const role = /^(.+)_(\d+|r1|r2)$/.exec(local)?.[1] ?? local;
  const title = CLASS_NAMES[role];
  if (title && strings[title]) return t(title);
  const content = (key: string): string | undefined =>
    (key.includes(':') ? named(key) : undefined) ??
    (key.startsWith('canto1:')
      ? (named(`canto1:item.${key.slice(7)}.name`) ?? named(`canto1:enemy.${key.slice(7)}.name`))
      : undefined) ??
    named(`core:${key.replace(/^canto1:/, '')}`);
  const key = id.replace(/^core:/, '');
  const exact = content(key);
  if (exact) return exact;
  const numbered = /^(.+)_(\d+)$/.exec(key);
  const base = numbered ? content(numbered[1] ?? '') : undefined;
  if (numbered && base) return `${base} ${numbered[2] ?? ''}`;
  return key
    .replace(/^canto1:/, '')
    .replace(/[_-]/g, ' ')
    .replace(/\b\w/g, (c) => c.toUpperCase());
}
