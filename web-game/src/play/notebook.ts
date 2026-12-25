import { portrait, figure, lantern, meter, vitals, statBlock, keycap, itemIcon, effect } from './hud';
import { h } from '../shared/dom';
import type { WellView } from './room';
import { currentLocale, display, t } from '../shared/i18n';

interface Member {
  readonly id: string;
  readonly hp: number;
  readonly max_hp: number;
  readonly stress: number;
}
export interface Stats {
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
  readonly well?: WellView | undefined;
  readonly crewName?: ((account: string) => string) | undefined;
  readonly companion?: string;
  readonly location: string;
  readonly prompt: string;
  readonly mode: string;
  readonly actions: readonly string[];
  readonly chart: HTMLElement | null;
  readonly usable: ReadonlySet<string>;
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

const n = (key: string, ...values: (string | number)[]) => t('ui.notebook.' + key, ...values);
const title = (key: string) => t('ui.explore.notebook_' + key);
const heading = (label: string) => h('h4', {}, label);
const choice = (selected: boolean) => ({ 'aria-pressed': String(selected) });
const itemId = (item: PackItem) => item.template_id ?? item.id;
export interface NotebookState {
  tab: number;
  member: string;
  leader: string;
  slot: number;
  filter: string;
  map: boolean;
}
interface Actions {
  legacy?: (id: string) => void;
  lead: (id: string) => void;
  close: () => void;
  redraw: () => void;
  send: (cmd: Record<string, unknown>) => void;
  record: () => void;
  room: () => void;
}
function partyPage(data: NotebookData, meta: Presentation, state: NotebookState, on: Actions) {
  const party = data.party;
  const index = Math.max(
    0,
    party.findIndex((m) => m.id === state.member),
  );
  const member = party[index];
  if (!member) return h('p', {}, t('ui.sanctuary.none'));
  const dossier = meta.dossiers?.[member.id] ?? {};
  const stats = dossier.stats ?? {},
    gear = meta.equipment?.[member.id] ?? {},
    xp = dossier.experience;
  const select = (i: number) => {
    state.member = party[(i + party.length) % party.length]?.id ?? '';
    on.redraw();
  };
  const level = (m: Member) => t('ui.combat.level_short', meta.dossiers?.[m.id]?.stats?.level ?? 1);
  const leading = state.leader === member.id;
  const formation = h(
    'section',
    { class: 'formation' },
    heading(title('formation')),
    ...party.map((m, i) =>
      h(
        'button',
        { ...choice(i === index), click: () => select(i) },
        h('span', { class: 'ordinal' }, String(i + 1)),
        portrait(m.id),
        h('span', {}, display(m.id), h('small', {}, level(m))),
        vitals(m, 'mini'),
      ),
    ),
    h(
      'button',
      { id: 'notebook-lead', disabled: leading, click: () => on.lead(member.id) },
      n(leading ? 'leading' : 'lead'),
    ),
  );
  const details = h(
    'section',
    { class: 'notebook-member', 'data-member': member.id },
    h(
      'div',
      { class: 'select-member' },
      h('button', { id: 'notebook-prev', 'aria-label': title('prev'), click: () => select(index - 1) }, '◀'),
      h('strong', { class: 'engraved' }, display(member.id)),
      h('button', { id: 'notebook-next', 'aria-label': title('next'), click: () => select(index + 1) }, '▶'),
    ),
    h('small', {}, level(member)),
    xp
      ? h(
          'div',
          { class: 'progress' },
          meter(xp.current, xp.next, 'experience'),
          xp.next ? String(xp.current) + '/' + String(xp.next) : title('max'),
        )
      : '',
    h('div', { class: 'arch' }, figure(member.id)),
    h(
      'ul',
      { id: 'notebook-gear' },
      ...SLOTS.map((slot) => {
        const item = gear[slot];
        const label = t('ui.inspect.equipment_' + slot);
        const stat =
          slot === 'weapon' && stats.damage_min !== undefined
            ? t('ui.combat.damage_short') + ' ' + String(stats.damage_min) + '–' + String(stats.damage_max)
            : slot === 'armour' && stats.protection !== undefined
              ? t('ui.combat.protection_short') + ' ' + String(stats.protection) + '%'
              : '';
        return h(
          'li',
          { 'data-slot': slot },
          item ? itemIcon(itemId(item)) : h('span', { class: 'empty' }, '◇'),
          h('div', {}, item ? display(itemId(item)) : label, h('small', {}, item ? label : title('empty'))),
          h('span', {}, stat),
        );
      }),
    ),
  );
  const statuses = dossier.statuses ?? [];
  return h(
    'div',
    { class: 'book-columns company' },
    formation,
    details,
    h(
      'section',
      { class: 'dossier' },
      heading(title('vitals')),
      vitals(member, 'book'),
      heading(title('combat')),
      h('div', { id: 'notebook-stats' }, statBlock(stats)),
      heading(title('attributes')),
      h(
        'div',
        { class: 'attributes' },
        ...(['strength', 'dexterity', 'intelligence', 'wisdom'] as const).map((key) =>
          h('div', {}, key.slice(0, 3).toUpperCase(), h('strong', {}, String(stats[key] ?? '–'))),
        ),
      ),
      heading(title('effects')),
      h(
        'div',
        { class: 'effects' },
        member.hp === 0 ? t('ui.combat.last_breath') : '',
        ...statuses.map((id) => h('span', {}, effect(id), display(id))),
        !statuses.length && member.hp > 0 ? t('ui.explore.no_effects') : '',
      ),
      on.legacy
        ? h(
            'button',
            { id: 'notebook-legacy', click: () => on.legacy?.(member.id) },
            currentLocale() === 'vi' ? 'Ký ức nhân vật' : 'Character memories',
          )
        : null,
    ),
  );
}

function stores(data: NotebookData, state: NotebookState, on: Actions) {
  const { pack, party, actions, light } = data;
  const has = (key: string) => actions.includes(key);
  const count = (key: string) => pack.reduce((sum, item) => sum + (itemId(item) === key ? (item.quantity ?? 1) : 0), 0);
  const oil = count('lantern_oil');
  const refuel = has('use_oil') && oil > 0 && light < 100;
  const current = pack[state.slot];
  const discard = () => on.send({ type: 'discard', slot: state.slot });
  const drop = () =>
    h(
      'button',
      {
        id: 'book-discard',
        'data-command': JSON.stringify({ type: 'discard', slot: state.slot }),
        class: 'danger',
        disabled: !current || !has('discard'),
        click: discard,
      },
      keycap('X', n('discard')),
    );
  const slots = String(pack.length) + ' / 16' + (pack.length >= 16 ? '  ' + n('full') : '');
  const mapButton = () =>
    h(
      'button',
      {
        id: 'book-map',
        click: () => {
          state.map = state.tab !== 2 || !state.map;
          state.tab = 2;
          on.redraw();
        },
      },
      keycap('M', n(state.tab === 2 && state.map ? 'fold' : 'open')),
    );
  const target = party.find((m) => m.id === state.member) ?? party[0];
  if (state.tab === 1) {
    const list = pack.map((item, i) => ({ item, i, g: group(itemId(item)) }));
    const filtered = list.filter((entry) => state.filter === 'all' || entry.g === state.filter);
    const filters = h(
      'div',
      { class: 'filters' },
      ...['all', ...GROUPS].map((g) => {
        const matches = list.filter((entry) => g === 'all' || entry.g === g);
        return h(
          'button',
          {
            ...choice(g === state.filter),
            click: () => {
              state.filter = g;
              state.slot = matches[0]?.i ?? -1;
              on.redraw();
            },
          },
          n(g) + ' ' + String(matches.length),
        );
      }),
    );
    const grid = h(
      'div',
      { class: 'pack-grid' },
      ...filtered.map(({ item, i, g }) =>
        h(
          'button',
          {
            title: display(itemId(item)),
            'data-slot': String(i),
            class: g,
            ...choice(state.slot === i),
            click: () => {
              state.slot = i;
              on.redraw();
            },
          },
          itemIcon(itemId(item)),
        ),
      ),
      ...Array.from({ length: Math.max(0, 16 - filtered.length) }, () => h('span')),
    );
    const left = h(
      'section',
      {},
      h('div', { class: 'between' }, heading(n('all_pack')), slots),
      meter(pack.length, 16, 'capacity'),
      filters,
      grid,
      heading(n('key_items')),
      data.mode === 'none'
        ? n('no_map')
        : h('div', { class: 'map-item' }, h('span', {}, n('paper_map'), h('small', {}, n('no_slot'))), mapButton()),
      heading(n('how_to')),
      h('div', { class: 'tips' }, ...['pick_hint', 'field_hint', 'full_hint'].map((k) => h('div', {}, n(k)))),
    );
    const right = h('section', { class: 'item-info' });
    if (current) {
      const id = itemId(current),
        kind = group(id);
      const useOil = id === 'lantern_oil';
      const canUse = useOil ? refuel : data.usable.has(id) && has('use_field_item') && !!target;
      const description =
        kind === 'medicine'
          ? n('bandage')
          : ['ration', 'key', 'tool', 'lantern_oil'].includes(id)
            ? n('item_' + id)
            : display(id);
      right.append(
        h(
          'div',
          { class: 'item-intro' },
          itemIcon(id),
          h(
            'div',
            {},
            h('strong', { class: 'engraved', title: display(id) }, display(id)),
            h('small', {}, n(kind) + '   ' + n('in_pack', count(id))),
            h('small', {}, n('slot', state.slot + 1)),
          ),
        ),
        heading(n('effect')),
        h('div', { class: 'description' }, description),
        heading(n('recipient')),
        h(
          'div',
          { class: 'recipients' },
          ...party.map((m) =>
            h(
              'button',
              {
                ...choice(target === m),
                click: () => {
                  state.member = m.id;
                  on.redraw();
                },
                title: display(m.id),
              },
              portrait(m.id),
              meter(m.hp, m.max_hp),
              h('small', {}, display(m.id)),
            ),
          ),
        ),
        h(
          'div',
          { class: 'hint' },
          kind === 'medicine'
            ? n('combat_only')
            : useOil && light === 100
              ? n('light_full')
              : canUse
                ? n('field_hint')
                : '',
        ),
        h(
          'div',
          { class: 'between' },
          h(
            'button',
            {
              id: 'book-use',
              disabled: !canUse,
              click: () =>
                on.send(useOil ? { type: 'use_oil' } : { type: 'use_field_item', member_id: target?.id, item_id: id }),
            },
            keycap('U', useOil ? n('refuel') : target ? n('use_on', display(target.id)) : n('use_item')),
          ),
          drop(),
        ),
      );
    } else right.append(heading(n('effect')), n('pick_hint'));
    return h('div', { class: 'book-columns', id: 'notebook-pack' }, left, right);
  }
  const meal = data.hunger.rooms_until_meal ?? 0;
  const lightName = t('ui.combat.light.' + data.band);
  const roomActions = h(
    'div',
    { class: 'room-actions' },
    h(
      'div',
      { class: 'between' },
      heading(n('actions')),
      h(
        'button',
        {
          click: () => {
            state.tab = 0;
            on.redraw();
          },
        },
        n('acting') + '  ◂ ' + display(state.leader) + ' ▸',
      ),
    ),
    h(
      'button',
      { id: 'book-oil', disabled: !refuel, click: () => on.send({ type: 'use_oil' }) },
      itemIcon('lantern_oil'),
      h('div', {}, n('refuel'), h('small', {}, n('oil_left', oil))),
      String(light) + ' → ' + String(Math.min(100, light + 25)),
      h('kbd', {}, 'O'),
    ),
    h(
      'button',
      {
        id: 'book-discard',
        'data-command': JSON.stringify({ type: 'discard', slot: state.slot }),
        disabled: !has('discard') || !current,
        click: discard,
      },
      current ? itemIcon(itemId(current)) : '◇',
      h('div', {}, n('discard'), h('small', {}, current ? display(itemId(current)) : n('pick_to_discard'))),
      h('kbd', {}, 'X'),
    ),
    h(
      'button',
      { id: 'book-retreat', class: 'danger', disabled: !has('desperate_retreat') },
      '╲╲╲',
      h('div', {}, n('retreat'), h('small', {}, n('retreat_hint'))),
      h('kbd', {}, n('hold')),
    ),
    h('div', { class: 'between' }, h('small', {}, n('hold_hint')), h('button', { click: on.room }, n('room_actions'))),
  );
  const crew = data.well?.crew;
  const vi = currentLocale() === 'vi';
  const roster = h('div', { id: 'expedition-crew' });
  if (crew?.length) {
    const me = crew.find((r) => r.self);
    const active = crew.filter((r) => !r.left);
    const votes = active.filter((r) => r.voted).length;
    const group = h(
      'select',
      { id: 'crew-group', 'aria-label': vi ? 'Đổi nhóm' : 'Change group' },
      ...Array.from({ length: 8 }, (_, i) => {
        const members = active.filter((r) => r.group === i + 1);
        return h(
          'option',
          { value: String(i + 1), selected: me?.group === i + 1, disabled: members.length >= 4 && me?.group !== i + 1 },
          (vi ? 'Nhóm ' : 'Group ') + String(i + 1) + '   ' + String(members.length) + '/4',
        );
      }),
    );
    group.addEventListener('change', () => on.send({ type: 'change_group', group: group.value }));
    roster.append(
      h(
        'div',
        { class: 'between' },
        group,
        h(
          'span',
          {},
          votes
            ? (vi ? 'Đồng ý ' : 'Votes ') + String(votes) + '/' + String(active.length)
            : (vi ? 'Đang đi ' : 'Active ') + String(active.length) + '/8',
        ),
      ),
    );
    roster.append(
      h(
        'div',
        { class: 'crew-legend' },
        ...(vi ? ['Tổ', 'Thành viên', 'Còn', 'Tình trạng'] : ['Grp', 'Member', 'Alive', 'Status']).map((x) =>
          h('span', {}, x),
        ),
      ),
    );
    for (const p of crew) {
      const status = p.left
        ? vi
          ? 'Đã rời'
          : 'Left'
        : p.calling
          ? vi
            ? 'Cầu viện'
            : 'Help'
          : p.danger
            ? vi
              ? 'Nguy cấp'
              : 'In danger'
            : p.voted
              ? vi
                ? 'Đồng ý'
                : 'Voted'
              : (p.room?.toUpperCase() ?? '');
      roster.append(
        h(
          'div',
          { 'data-crew': p.account, class: p.self ? 'is-me' : p.danger || p.calling ? 'danger' : '' },
          h('span', {}, String(p.group)),
          h(
            'span',
            { title: data.crewName?.(p.account) ?? p.account },
            p.self ? (vi ? 'Bạn' : 'You') : (data.crewName?.(p.account) ?? '#' + p.account),
          ),
          h('span', {}, p.alive !== undefined && !p.left ? String(p.alive) + '/4' : ''),
          h('span', {}, status),
        ),
      );
    }
    const labels: Record<string, string> = vi
      ? { withdraw_offer: 'Đề nghị rút', withdraw_accept: 'Đồng ý', withdraw_decline: 'Hủy' }
      : { withdraw_offer: 'Propose retreat', withdraw_accept: 'Agree', withdraw_decline: 'Cancel' };
    const actions = h('div', { class: 'crew-vote' });
    for (const type of data.well?.options ?? []) {
      const label = labels[type];
      if (label) actions.append(h('button', { 'data-vote': type, click: () => on.send({ type }) }, label));
    }
    roster.append(actions);
  }
  const chart = h(
    'section',
    { class: 'paper' },
    h(
      'div',
      { class: 'between' },
      heading(crew && !state.map ? (vi ? 'Đoàn' : 'Crew') : n('map')),
      data.mode !== 'none' ? mapButton() : '',
    ),
    crew && (!state.map || data.mode === 'none')
      ? roster
      : data.mode === 'none'
        ? n('no_map')
        : !state.map
          ? n('map_folded')
          : (data.chart ?? t('ui.explore.chart_blank')),
    state.map && data.mode === 'sketch'
      ? h('button', { id: 'book-record', click: on.record }, keycap('G', n('record')))
      : '',
  );
  const card = (key: string, amount: string, caption: string, bar: HTMLElement, foot: HTMLElement) =>
    h(
      'div',
      {},
      heading(n(key)),
      h('div', { class: 'reading' }, h('strong', { class: 'engraved' }, amount), caption),
      bar,
      foot,
    );
  return h(
    'div',
    { id: 'notebook-expedition' },
    h(
      'div',
      { class: 'objective', title: data.prompt },
      h('strong', {}, '◆ ' + n('objective')),
      data.prompt,
      data.companion ? h('strong', { class: 'well-peer' }, data.companion) : '',
    ),
    h(
      'div',
      { class: 'supplies' },
      card(
        'lantern',
        String(light),
        lightName,
        meter(light, 100, 'fuel'),
        h('div', { class: 'between' }, lantern(), n('oil_count', oil)),
      ),
      card(
        'food',
        String(meal),
        n('next_meal'),
        meter(meal, Math.max(meal, 6), 'strain'),
        h(
          'div',
          { class: 'between' },
          itemIcon('ration'),
          n('ration_stock', count('ration'), data.hunger.rations_required ?? 0),
        ),
      ),
      card(
        'all_pack',
        String(pack.length) + '/16',
        pack.length === 16 ? n('full') : '',
        meter(pack.length, 16, 'capacity'),
        h(
          'div',
          { class: 'between' },
          ...['ration', 'bandage', 'lantern_oil', 'tool'].map((k) => h('span', {}, itemIcon(k), String(count(k)))),
        ),
      ),
    ),
    h('div', { class: 'book-columns itinerary' }, roomActions, chart),
  );
}
export function notebookPanel(data: NotebookData, meta: Presentation, state: NotebookState, on: Actions) {
  const tabs = ['company', 'pack', 'expedition'].map((key, i) =>
    h(
      'button',
      {
        'data-tab': String(i),
        role: 'tab',
        'aria-selected': String(i === state.tab),
        click: () => {
          state.tab = i;
          on.redraw();
        },
      },
      t('ui.explore.tab_' + key),
    ),
  );
  const header = h(
    'header',
    { role: 'tablist' },
    h('kbd', {}, 'Q'),
    ...tabs,
    h('kbd', {}, 'E'),
    h('span', {}, '♦ ' + data.location),
    h('button', { id: 'notebook-close', click: on.close }, keycap('Tab', title('close'))),
  );
  return h(
    'div',
    { id: 'notebook', role: 'dialog', 'aria-label': t('web.play.notebook') },
    header,
    state.tab === 0 ? partyPage(data, meta, state, on) : stores(data, state, on),
  );
}
