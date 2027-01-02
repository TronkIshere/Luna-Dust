import { h } from '../shared/dom';
import { display, t } from '../shared/i18n';
import { getSetting } from '../shared/settings';
import { combatArt } from '../render/combat-art';
import catalogue from '../../../game/assets/art/ui/ui_art.json';
import { statusName, stressTier, tierName } from './cues';
import type { Stats } from './notebook';

export interface Vitals {
  id: string;
  hp: number;
  max_hp: number;
  stress: number;
}
const aliases: Record<string, string> = catalogue.item_aliases;
const clean = (id: string) => id.replace(/^\d+:/, '').replace(/^(core|canto1):/, '');
const images = '/generated/hud/';
export const icon = (src: string, cls = '', alt = '') => h('img', { class: cls, src, alt, draggable: 'false' });
export const heart = () => icon(images + 'heart.png', 'heart', 'HP');
export const lantern = () => h('span', { class: 'lantern' });
export function itemIcon(id: string) {
  const name = clean(id).toLowerCase();
  const key = aliases[name] ?? name;
  if (key.startsWith('mineral_')) return icon('/generated/dungeon/' + key + '.png', 'item-art');
  return Object.hasOwn(catalogue.items, key)
    ? icon(images + 'items/' + key + '.png', 'item-art')
    : h('span', { class: 'unknown-item' }, '◇');
}
export function skillIcon(id: string) {
  const key = clean(id);
  return Object.hasOwn(catalogue.skills, key)
    ? icon(images + 'skills/' + key + '.png', 'skill-art')
    : h('span', {}, display(id).slice(0, 2));
}
export function effect(id: string, remaining?: number, stacks?: number) {
  const key = clean(id);
  const title = [
    statusName(key),
    remaining === undefined ? '' : t('ui.combat.turns_left', remaining),
    stacks === undefined ? '' : t('ui.combat.stacks', stacks),
  ]
    .filter(Boolean)
    .join('\n');
  const folder = getSetting('colorblind_icons') && Object.hasOwn(catalogue.status_cb, key) ? 'status_cb' : 'status';
  return h(
    'span',
    { class: 'condition', title, 'data-status': id },
    Object.hasOwn(catalogue.status, key)
      ? icon(images + folder + '/' + key + '.png', '', title)
      : h('b', {}, title.slice(0, 2)),
  );
}
export function figure(id: string) {
  const role = combatArt({ id, side: 'party' })
    .slice(8)
    .replace(/^barber$/, 'barber_surgeon');
  const recruit = /_r[12]$/.test(role);
  return h(
    'span',
    { class: 'body-frame' + (recruit ? ' recruit' : '') },
    icon('/world/combat/' + role + (recruit ? '/states.png' : '/rest.png')),
  );
}
export function portrait(id: string, enemy = false, type?: string) {
  if (!enemy) {
    const role = combatArt({ id, side: 'party' }).slice(8);
    return h('span', { class: 'portrait' }, icon(images + 'portraits/' + role + '.png', '', display(id)));
  }
  const key = combatArt({ id, type_id: type ?? id, side: 'enemy' }).slice(4);
  return h(
    'span',
    { class: 'portrait foe', 'data-portrait': key },
    icon(
      key === 'moonwatch_beast' ? '/world/actors/moonwatch_beast.png' : '/world/combat/' + key + '/rest.png',
      '',
      display(id),
    ),
  );
}
export function meter(n: number, max: number, cls = '') {
  return h(
    'span',
    { class: 'meter ' + cls, style: '--amount:' + String(Math.min(100, (100 * n) / Math.max(1, max))) + '%' },
    h('i'),
  );
}
export function vitals(unit: Vitals, mode: 'mini' | 'book' | 'combat') {
  const stress = unit.stress;
  return h(
    'div',
    { class: 'vitals ' + mode },
    heart(),
    meter(unit.hp, unit.max_hp),
    h('span', { class: 'hp' }, String(unit.hp) + '/' + String(unit.max_hp)),
    h('span', { class: 'brain' }),
    meter(stress, 100, 'strain'),
    h(
      'span',
      { class: 'stress' },
      mode === 'combat' ? String(stress) + '/100' : mode === 'book' ? tierName(stressTier(stress)) : '',
    ),
  );
}
export function statBlock(stats: Stats = {}, brief = false) {
  const dmg = stats.damage_min === undefined ? '–' : String(stats.damage_min) + '–' + String(stats.damage_max);
  const cell = (name: string, value: number | string | undefined, glyph: string) =>
    h(
      'div',
      {},
      h('i', {}, glyph),
      h('span', {}, t(brief ? 'ui.combat.' + name + '_short' : 'ui.explore.notebook_' + name)),
      h('strong', {}, String(value ?? '–')),
    );
  return h(
    'div',
    { class: 'stat-grid' },
    cell('damage', dmg, '◆'),
    cell('dodge', stats.dodge, '≋'),
    cell('speed', stats.speed, '◢'),
    cell('protection', stats.protection === undefined ? '–' : String(stats.protection) + '%', '▼'),
  );
}
export const keycap = (key: string, label: string) =>
  h('span', { class: 'shortcut' }, h('kbd', {}, key), h('span', {}, label));
