// The expedition notebook (#450 R17), ported from expedition_notebook.gd, expedition_notebook_pages.gd and the data
// exploration_hud.gd gives them: Party (the selected member's vitals, gear, combat stats, attributes and effects, and
// who leads), Pack (items by group) and Expedition (lantern, oil, meals). It reads the view and the rules'
// presentation metadata only; the actions stay on the expedition surface.
import { h } from '../shared/dom';
import { display, t } from '../shared/i18n';

interface Member {
  readonly id: string;
  readonly hp: number;
  readonly max_hp: number;
  readonly stress: number;
}
interface Stats {
  readonly level?: number;
  readonly damage_min?: number;
  readonly damage_max?: number;
  readonly speed?: number;
  readonly dodge?: number;
  readonly protection?: number;
  readonly strength?: number;
  readonly dexterity?: number;
  readonly intelligence?: number;
  readonly wisdom?: number;
}
interface Dossier {
  readonly stats?: Stats;
  readonly statuses?: readonly string[];
  readonly experience?: { current: number; next: number };
}
export interface Presentation {
  readonly equipment?: Record<string, Record<string, { id: string; template_id?: string }>>;
  readonly dossiers?: Record<string, Dossier>;
}
interface PackItem {
  readonly id: string;
  readonly template_id?: string;
  readonly quantity?: number;
}
export interface NotebookData {
  readonly party: readonly Member[];
  readonly pack: readonly PackItem[];
  readonly light: number;
  readonly band: string;
  readonly hunger: { readonly rations_required?: number; readonly rooms_until_meal?: number };
}

const SLOTS = ['weapon', 'armour', 'trinket_1', 'trinket_2'] as const;
const GROUPS = ['food', 'medicine', 'light', 'tools', 'loot'] as const;
/** exploration_hud.gd _pack_group, without the item catalogue: unknown items count as loot. */
function group(id: string): (typeof GROUPS)[number] {
  if (id === 'ration' || id === 'canto1:hard_bread') return 'food';
  if (id === 'bandage' || id === 'canto1:clean_bandage') return 'medicine';
  if (id === 'lantern_oil') return 'light';
  if (id === 'tool' || id === 'key') return 'tools';
  return 'loot';
}

const row = (label: string, value: string) => h('div', { class: 'stat' }, h('span', {}, label), h('strong', {}, value));

export function notebookPanel(
  data: NotebookData,
  meta: Presentation,
  state: { tab: number; member: string; leader: string },
  on: { lead: (id: string) => void; close: () => void; redraw: () => void },
): HTMLElement {
  const tabs = ['ui.explore.tab_company', 'ui.explore.tab_pack', 'ui.explore.tab_expedition'];
  const party = data.party;
  const index = Math.max(
    0,
    party.findIndex((m) => m.id === state.member),
  );
  const member = party[index];
  let page: HTMLElement;
  if (state.tab === 0) {
    if (!member) page = h('p', {}, t('ui.sanctuary.none'));
    else {
      const dossier = meta.dossiers?.[member.id] ?? {};
      const stats = dossier.stats ?? {};
      const gear = meta.equipment?.[member.id] ?? {};
      const effects = [
        ...(member.hp === 0 ? [t('ui.combat.last_breath')] : []),
        ...(dossier.statuses ?? []).map(display),
      ];
      const measure = (slot: string) =>
        slot === 'weapon' && stats.damage_min !== undefined
          ? ` · ${t('ui.combat.damage_short')} ${String(stats.damage_min)}–${String(stats.damage_max ?? 0)}`
          : slot === 'armour' && stats.protection !== undefined
            ? ` · ${t('ui.combat.protection_short')} ${String(stats.protection)}%`
            : '';
      const leading = state.leader === member.id;
      page = h(
        'div',
        { class: 'notebook-member', 'data-member': member.id },
        h(
          'div',
          { class: 'row' },
          h(
            'button',
            {
              id: 'notebook-prev',
              'aria-label': t('ui.explore.notebook_prev'),
              click: () => {
                state.member = party[(index - 1 + party.length) % party.length]?.id ?? '';
                on.redraw();
              },
            },
            '◀',
          ),
          h('h3', {}, `${display(member.id)} · ${t('ui.sanctuary.level', stats.level ?? 0)}`),
          h(
            'button',
            {
              id: 'notebook-next',
              'aria-label': t('ui.explore.notebook_next'),
              click: () => {
                state.member = party[(index + 1) % party.length]?.id ?? '';
                on.redraw();
              },
            },
            '▶',
          ),
        ),
        h(
          'button',
          { id: 'notebook-lead', disabled: leading, click: () => on.lead(member.id) },
          t(leading ? 'ui.notebook.leading' : 'ui.notebook.lead'),
        ),
        h('h4', {}, t('ui.explore.notebook_vitals')),
        row('HP', `${String(member.hp)}/${String(member.max_hp)}`),
        row(t('ui.sanctuary.stress_value', member.stress), ''),
        dossier.experience ? row('XP', `${String(dossier.experience.current)}/${String(dossier.experience.next)}`) : '',
        h('h4', {}, t('ui.notebook.equipped')),
        h(
          'ul',
          { id: 'notebook-gear' },
          ...SLOTS.map((slot) => {
            const item = gear[slot];
            return h(
              'li',
              { 'data-slot': slot },
              `${t(`ui.inspect.equipment_${slot}`)}: `,
              item ? `${display(item.template_id ?? item.id)}${measure(slot)}` : t('ui.explore.notebook_empty'),
            );
          }),
        ),
        h('h4', {}, t('ui.explore.notebook_combat')),
        stats.damage_min === undefined
          ? h('p', { class: 'muted' }, '–')
          : h(
              'div',
              { class: 'stats', id: 'notebook-stats' },
              row(t('ui.explore.notebook_damage'), `${String(stats.damage_min)}–${String(stats.damage_max ?? 0)}`),
              row(t('ui.explore.notebook_dodge'), String(stats.dodge ?? 0)),
              row(t('ui.explore.notebook_speed'), String(stats.speed ?? 0)),
              row(t('ui.explore.notebook_protection'), `${String(stats.protection ?? 0)}%`),
            ),
        h('h4', {}, t('ui.explore.notebook_attributes')),
        h(
          'div',
          { class: 'stats' },
          ...(['strength', 'dexterity', 'intelligence', 'wisdom'] as const).map((key) =>
            row(key.slice(0, 3).toUpperCase(), stats[key] === undefined ? '–' : String(stats[key])),
          ),
        ),
        h('h4', {}, t('ui.explore.notebook_effects')),
        h('p', {}, effects.length ? effects.join(', ') : t('ui.explore.no_effects')),
      );
    }
  } else if (state.tab === 1) {
    const counts = new Map<string, number>();
    for (const item of data.pack) {
      const id = item.template_id ?? item.id;
      counts.set(id, (counts.get(id) ?? 0) + (item.quantity ?? 1));
    }
    const groups = GROUPS.map((g) => [g, [...counts].filter(([id]) => group(id) === g)] as const).filter(
      ([, items]) => items.length > 0,
    );
    page = h(
      'div',
      { id: 'notebook-pack' },
      groups.length
        ? h(
            'div',
            {},
            ...groups.flatMap(([g, items]) => [
              h('h4', {}, t(`ui.notebook.${g}`)),
              h('ul', {}, ...items.map(([id, n]) => h('li', { 'data-item': id }, `${display(id)} ×${String(n)}`))),
            ]),
          )
        : h('p', { class: 'muted' }, t('ui.sanctuary.none')),
    );
  } else {
    const oil = data.pack
      .filter((i) => (i.template_id ?? i.id) === 'lantern_oil')
      .reduce((n, i) => n + (i.quantity ?? 1), 0);
    const rations = data.pack
      .filter((i) => (i.template_id ?? i.id) === 'ration')
      .reduce((n, i) => n + (i.quantity ?? 1), 0);
    page = h(
      'div',
      { id: 'notebook-expedition' },
      h('h4', {}, t('ui.notebook.lantern')),
      row(t(`ui.combat.light.${data.band}`), String(data.light)),
      row(t('ui.notebook.oil_count', oil), ''),
      h('h4', {}, t('ui.notebook.rations')),
      row(t('ui.notebook.next_meal'), String(data.hunger.rooms_until_meal ?? 0)),
      row(t('ui.notebook.ration_stock', rations, data.hunger.rations_required ?? 0), ''),
    );
  }
  return h(
    'section',
    { class: 'panel notebook', id: 'notebook', role: 'dialog', 'aria-label': t('ui.explore.tab_company') },
    h(
      'div',
      { role: 'tablist', class: 'tabs' },
      ...tabs.map((key, i) =>
        h(
          'button',
          {
            role: 'tab',
            'data-tab': String(i),
            'aria-selected': String(i === state.tab),
            click: () => {
              state.tab = i;
              on.redraw();
            },
          },
          t(key),
        ),
      ),
      h('button', { id: 'notebook-close', click: on.close }, t('ui.explore.notebook_close')),
    ),
    page,
  );
}
