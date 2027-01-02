// The Canto I region map (#450 R31), ported from canto_region_map.gd: the authored sites on the 640×360 sheet, the
// roads between them and where the player is. Read only; opened from the Canto map and the shared Sanctuary.
import { h } from '../shared/dom';
import { t } from '../shared/i18n';

export const SITES: Readonly<Record<string, readonly [number, number]>> = {
  'canto1:z0_cliff_outcrop': [106, 120],
  'canto1:z1a_ruin_court': [248, 120],
  'canto1:z1b_fallen_shrine': [390, 120],
  'canto1:z1c_collapsed_corridor': [532, 120],
  'canto1:z2_hill_road': [532, 196],
  'canto1:z3_hill_foot': [390, 196],
  'canto1:z4_poor_quarter': [248, 196],
  'canto1:z5_guild_hall': [106, 196],
  expedition: [248, 272],
};
/** The roads: each zone's exits to another site, once per pair (canto_region_map.gd reads them from the maps). */
export const LINKS: readonly (readonly [string, string])[] = [
  ['canto1:z0_cliff_outcrop', 'canto1:z1a_ruin_court'],
  ['canto1:z1a_ruin_court', 'canto1:z1b_fallen_shrine'],
  ['canto1:z1b_fallen_shrine', 'canto1:z1c_collapsed_corridor'],
  ['canto1:z1c_collapsed_corridor', 'canto1:z2_hill_road'],
  ['canto1:z2_hill_road', 'canto1:z3_hill_foot'],
  ['canto1:z3_hill_foot', 'canto1:z4_poor_quarter'],
  ['canto1:z4_poor_quarter', 'canto1:z5_guild_hall'],
  ['canto1:z4_poor_quarter', 'expedition'],
];
const INK = '#cfc4ad';
const BRASS = '#d8af73';
const IRON = '#615747';
const SVG = 'http://www.w3.org/2000/svg';

function svg(tag: string, attrs: Record<string, string | number>): SVGElement {
  const node = document.createElementNS(SVG, tag);
  for (const [k, v] of Object.entries(attrs)) node.setAttribute(k, String(v));
  return node;
}

/** The map over the page, `location` marked and an optional `note` under it; Escape, M or Close dismisses it and gives focus back. */
export function openRegionMap(parent: HTMLElement, location: string, signal: AbortSignal, note?: HTMLElement): void {
  const back = document.activeElement instanceof HTMLElement ? document.activeElement : null;
  const sheet = svg('svg', { viewBox: '30 22 580 316', role: 'img', 'aria-label': t('ui.region_map.title') });
  sheet.append(svg('rect', { x: 30, y: 22, width: 580, height: 316, fill: '#191714', stroke: IRON }));
  for (const [from, to] of LINKS) {
    const [a, b] = [SITES[from], SITES[to]];
    if (!a || !b) continue;
    // A road between two sites in one column bends out to the side, as the Godot sheet draws it.
    const points = a[0] === b[0] && to !== 'expedition' ? [a, [a[0] + 62, a[1]], [a[0] + 62, b[1]], b] : [a, b];
    sheet.append(svg('polyline', { points: points.join(' '), fill: 'none', stroke: IRON, 'stroke-width': 2 }));
  }
  for (const [id, [x, y]] of Object.entries(SITES)) {
    const here = id === location;
    const r = here ? 7 : 4;
    sheet.append(
      svg('polygon', {
        points: `${String(x)},${String(y - r)} ${String(x + r)},${String(y)} ${String(x)},${String(y + r)} ${String(x - r)},${String(y)}`,
        fill: here ? BRASS : INK,
        'data-site': id,
        ...(here ? { 'data-here': 'true' } : {}),
      }),
    );
    if (here) sheet.append(svg('circle', { cx: x, cy: y, r: 12, fill: 'none', stroke: BRASS }));
    const label = svg('text', {
      x,
      y: id === 'canto1:z4_poor_quarter' ? y - 18 : y + 22,
      'text-anchor': 'middle',
      fill: here ? BRASS : INK,
      'font-size': 12,
    });
    label.textContent = t(`ui.region_map.${id.replace(/^canto1:/, '')}`);
    sheet.append(label);
  }
  const close = h('button', { id: 'region-close' }, t('ui.region_map.close'));
  const box = h(
    'section',
    { class: 'region-map', id: 'region-map', role: 'dialog', 'aria-labelledby': 'region-title' },
    h('h2', { id: 'region-title' }, t('ui.region_map.title')),
    close,
    sheet,
    note ?? '',
  );
  const done = new AbortController();
  const dismiss = () => {
    done.abort();
    box.remove();
    back?.focus();
  };
  close.addEventListener('click', dismiss);
  addEventListener(
    'keydown',
    (event) => {
      if (event.code === 'Escape' || event.code === 'KeyM' || event.code === 'Pad1') {
        event.preventDefault();
        event.stopImmediatePropagation();
        dismiss();
      }
    },
    { capture: true, signal: AbortSignal.any([signal, done.signal]) },
  );
  parent.append(box);
  close.focus();
}
