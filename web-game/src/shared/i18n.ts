// Player text comes from the Godot string tables (game/i18n/ui.<locale>.json, same IDs), plus a few web.* strings
// that only the browser shell uses. Each locale loads on demand.
const tables = import.meta.glob<{ strings: Record<string, string> }>('../../../game/i18n/ui.{en,vi}.json', {
  import: 'default',
});
const webTables = import.meta.glob<Record<string, string>>('./strings/web.*.json', { import: 'default' });

export const LOCALES = ['en', 'vi'] as const;
export type Locale = (typeof LOCALES)[number];

let strings: Record<string, string> = {};

export async function useLocale(locale: Locale): Promise<void> {
  const ui = tables[`../../../game/i18n/ui.${locale}.json`];
  const web = webTables[`./strings/web.${locale}.json`];
  if (!ui || !web) throw new Error(`No string table for ${locale}`);
  const [game, shell] = await Promise.all([ui(), web()]);
  strings = { ...game.strings, ...shell };
  document.documentElement.lang = locale;
}

/** Looks up a string ID; %s and %d are filled in order, as in the Godot tables. A missing ID shows the ID. */
export function t(id: string, ...args: (string | number)[]): string {
  let text = strings[id] ?? id;
  for (const arg of args) text = text.replace(/%[sd]/, String(arg));
  return text;
}
