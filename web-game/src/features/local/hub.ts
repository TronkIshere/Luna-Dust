// The local Sanctuary hub (#450 R11), ported from sanctuary_screen.gd and ranked_combat.gd _present_sanctuary,
// _hub_action and _embark: tabs Sanctuary (company, recruits, rest, stores), Prep (rank order, difficulty, route,
// embark), Results (the latest settlement) and Memorial. It draws the rules' get_sanctuary view and sends the hub
// commands (recruit, dismiss, rest) on the "sanctuary" session; the rules decide every outcome.
import { h } from '../../shared/dom';
import { display, t } from '../../shared/i18n';

export interface Member {
  readonly id: string;
  readonly role: string;
  readonly status: string;
  readonly stress: number;
  readonly mind: string;
  readonly level: number;
  readonly xp: number;
  readonly xp_next: number;
  readonly willingness?: Record<string, string>;
}
interface Death {
  readonly character: string;
  readonly cause: string;
  readonly place: string;
}
interface Receipt {
  readonly deaths?: readonly Death[];
  readonly burns?: readonly { item: string; quantity: number }[];
  readonly secured_loot?: readonly string[];
  readonly returned_pack?: readonly { id: string; kind: string; quantity: number }[];
}
export interface HubView {
  readonly week: number;
  readonly dust: number;
  readonly gold?: number;
  readonly roster: readonly Member[];
  readonly roster_limit?: number;
  readonly recruits: readonly { id: string; role: string }[];
  readonly rest_cost: number;
  readonly settlements: readonly Receipt[];
  readonly routes?: readonly string[];
  readonly tiers?: readonly { id: string; xp: number; death_risk_target_percent?: number }[];
  readonly modifier?: { light_decay_per_move?: number };
  readonly mineral_stash?: readonly { id: string; quantity: number; expires_in_runs?: number }[];
}
export interface Embark {
  readonly scenario_id: string;
  readonly tier: string;
  readonly party_ids: readonly string[];
}
export interface HubHost {
  /** Sends recruit, dismiss or rest, then draws the hub again. */
  act(command: Record<string, unknown>): void;
  embark(choice: Embark): void;
}

const TABS = ['sanctuary', 'prep', 'settlement', 'memorial'] as const;
const TIERS = ['easy', 'medium', 'hard', 'hell'];
const serial = (id: string) => /_(\d+)$/.exec(id)?.[1] ?? '';
/** sanctuary_screen.gd member_option: the class name and its serial. */
export const memberName = (id: string): string => `${display(id)} ${serial(id)}`.trim();

function routeName(id: string): string {
  if (id === 'expedition') return t('ui.sanctuary.route_prototype');
  if (id === 'canto1:quest_ruins') return t('ui.sanctuary.route_canto', t('canto1:quest.ruins.title'));
  if (id === 'canto1:quest_ruins_well') return t('ui.sanctuary.route_canto', t('canto1:quest.ruins.well'));
  return t('ui.sanctuary.route_canto', t(`canto1:enemy.${id.replace(/^canto1:/, '')}.name`));
}

const itemRows = (items: readonly { id: string; quantity: number }[]) =>
  items.length
    ? h('ul', {}, ...items.map((i) => h('li', {}, `${display(i.id)} ×${String(i.quantity)}`)))
    : h('p', { class: 'muted' }, t('ui.sanctuary.none'));

const deathRows = (deaths: readonly Death[], empty: string) =>
  deaths.length
    ? h(
        'ul',
        { class: 'memorial' },
        ...deaths.map((d) =>
          h('li', {}, h('strong', {}, memberName(d.character)), ` · ${display(d.cause)} · ${display(d.place)}`),
        ),
      )
    : h('p', { class: 'muted' }, t(empty));

/** The hub for one view; every command button is disabled once one is sent, until the hub is drawn again. */
export function drawHub(view: HubView, host: HubHost, firstRoute: string | null, tab: string): HTMLElement {
  const ready = view.roster.filter((m) => m.status === 'ready');
  const settled = view.settlements.length;
  const memorial = view.settlements.flatMap((r) => r.deaths ?? []);
  const buttons: HTMLButtonElement[] = [];
  const command = (label: string, cmd: Record<string, unknown>, extra: Record<string, string> = {}) => {
    const button = h(
      'button',
      {
        ...extra,
        click: () => {
          for (const b of buttons) b.disabled = true;
          host.act(cmd);
        },
      },
      label,
    );
    buttons.push(button);
    return button;
  };

  // Sanctuary: the company, the selected member, recruits, rest and the stores.
  const detail = h('p', { id: 'member-detail' });
  const show = (member: Member) => {
    const level = `${t('ui.sanctuary.level', member.level)}${member.xp_next > 0 ? ` ${t('ui.sanctuary.xp_progress', member.xp, member.xp_next)}` : ''}`;
    const facts = [t(`ui.member_status.${member.status}`), level, t('ui.sanctuary.stress_value', member.stress)];
    if (member.mind !== 'steady') facts.push(t(`ui.mind.${member.mind}`));
    const goes = TIERS.filter((tier) => (member.willingness?.[tier] ?? 'refuses') !== 'refuses').map(
      (tier) => t(`ui.tier.${tier}`) + (member.willingness?.[tier] === 'afraid' ? ` ${t('ui.sanctuary.afraid')}` : ''),
    );
    detail.replaceChildren(
      h('strong', {}, memberName(member.id)),
      h('br'),
      facts.join(' · '),
      h('br'),
      goes.length ? t('ui.sanctuary.travel_tiers', goes.join(', ')) : t('ui.sanctuary.travel_none'),
    );
  };
  const company = h(
    'ul',
    { class: 'company', id: 'company' },
    ...view.roster.map((m) =>
      h(
        'li',
        {},
        h(
          'button',
          { 'data-member': m.id, 'data-status': m.status, click: () => show(m) },
          `${memberName(m.id)} · ${m.status === 'ready' ? t('ui.sanctuary.level', m.level) : t(`ui.member_status.${m.status}`)} · ${t('ui.sanctuary.stress_value', m.stress)}`,
        ),
      ),
    ),
  );
  if (view.roster[0]) show(view.roster[0]);
  else detail.textContent = t('ui.sanctuary.no_members');
  const rest = ready
    .filter((m) => m.stress > 0 || m.mind !== 'steady')
    .map((m) =>
      command(
        t('ui.sanctuary.rest', memberName(m.id), view.rest_cost),
        { type: 'rest', member_id: m.id },
        { 'data-rest': m.id },
      ),
    );
  const stash = view.mineral_stash ?? [];
  const sanctuary = h(
    'div',
    {},
    h(
      'p',
      { id: 'hub-heading' },
      `${t('ui.sanctuary.week')} ${String(view.week)} · ${t('ui.sanctuary.dust')} ${String(view.dust)} · ${t('ui.sanctuary.gold')} ${String(view.gold ?? 0)} · ${t('ui.sanctuary.roster_size')} ${String(view.roster.length)} / ${String(view.roster_limit ?? view.roster.length)}`,
    ),
    h('p', { id: 'settled' }, t('web.local.settled', settled)),
    h('h3', {}, t('ui.sanctuary.roster')),
    company,
    detail,
    h('h3', {}, t('ui.sanctuary.recruit')),
    view.recruits.length
      ? h(
          'div',
          { class: 'row' },
          ...view.recruits.flatMap((offer) => [
            command(
              t('ui.sanctuary.hire', display(offer.role)),
              { type: 'recruit', recruit_id: offer.id },
              { 'data-recruit': offer.id },
            ),
            command(
              t('ui.sanctuary.dismiss', display(offer.role)),
              { type: 'dismiss', recruit_id: offer.id },
              { 'data-dismiss': offer.id },
            ),
          ]),
        )
      : h('p', { class: 'muted' }, t('ui.sanctuary.no_recruits')),
    h('h3', {}, t('ui.sanctuary.recovery')),
    rest.length ? h('div', { class: 'row' }, ...rest) : h('p', { class: 'muted' }, t('ui.sanctuary.no_recovery')),
    h('h3', {}, t('ui.sanctuary.inventory_short')),
    stash.length
      ? h(
          'ul',
          { id: 'mineral-stash' },
          ...stash.map((i) =>
            h(
              'li',
              {},
              `${display(i.id)} ×${String(i.quantity)}`,
              i.expires_in_runs === undefined ? '' : ` · ${t('ui.sanctuary.mineral_expires', i.expires_in_runs)}`,
            ),
          ),
        )
      : h('p', { class: 'muted' }, t('ui.sanctuary.no_inventory')),
  );

  // Prep: four ranks, front first; the difficulty with its experience and risk; the route; Embark.
  const notice = h('p', { class: 'notice', id: 'prep-notice' });
  const ranks = [0, 1, 2, 3].map((rank) => {
    const select = h(
      'select',
      { id: `rank-${String(rank + 1)}`, 'data-rank': String(rank + 1) },
      h('option', { value: '' }, t('ui.sanctuary.empty')),
      ...ready.map((m) => h('option', { value: m.id, selected: ready[rank]?.id === m.id }, memberName(m.id))),
    );
    return select;
  });
  const tiers: NonNullable<HubView['tiers']> = view.tiers ?? TIERS.map((id) => ({ id, xp: 0 }));
  const tier = h(
    'select',
    { id: 'tier' },
    ...tiers.map((x) => h('option', { value: x.id }, t('ui.sanctuary.tier_xp', t(`ui.tier.${x.id}`), x.xp))),
  );
  const risk = h('p', { id: 'tier-risk', class: 'muted' });
  const updateRisk = () => {
    const chosen = tiers.find((x) => x.id === tier.value);
    const lines = [];
    if (chosen?.death_risk_target_percent !== undefined && chosen.death_risk_target_percent >= 0)
      lines.push(t('ui.sanctuary.death_target', chosen.death_risk_target_percent));
    if (view.modifier?.light_decay_per_move !== undefined)
      lines.push(t('ui.sanctuary.world_modifier', view.modifier.light_decay_per_move));
    risk.textContent = lines.join(' · ');
  };
  tier.addEventListener('change', updateRisk);
  updateRisk();
  const routes = view.routes ?? [];
  const route = h(
    'select',
    { id: 'route' },
    ...routes.map((id) => h('option', { value: id, selected: id === firstRoute }, routeName(id))),
  );
  const start = h(
    'button',
    {
      id: 'start-run',
      click: () => {
        const ids = ranks.map((s) => s.value).filter(Boolean);
        if (ids.length === 0) notice.textContent = t('ui.sanctuary.choose_character');
        else if (new Set(ids).size !== ids.length) notice.textContent = t('ui.sanctuary.one_rank_each');
        else {
          for (const b of buttons) b.disabled = true;
          host.embark({ scenario_id: route.value, tier: tier.value, party_ids: ids });
        }
      },
    },
    t('web.local.start'),
  );
  start.disabled = ready.length === 0 || routes.length === 0;
  buttons.push(start);
  const prep = h(
    'div',
    {},
    h('h3', {}, t('ui.sanctuary.party')),
    ...ranks.flatMap((select, i) => [h('label', { for: select.id }, t('ui.sanctuary.rank', i + 1)), select]),
    h('label', { for: 'tier' }, t('ui.sanctuary.difficulty')),
    tier,
    risk,
    h('label', { for: 'route' }, t('web.local.route')),
    route,
    notice,
    start,
  );

  // Results: the latest settlement, as ranked_combat.gd counts secured loot and returned minerals.
  const last = view.settlements.at(-1);
  const counts = new Map<string, number>();
  for (const id of last?.secured_loot ?? []) counts.set(id, (counts.get(id) ?? 0) + 1);
  for (const stack of last?.returned_pack ?? [])
    if (stack.kind === 'mineral') counts.set(stack.id, (counts.get(stack.id) ?? 0) + stack.quantity);
  const settlement = last
    ? h(
        'div',
        { id: 'receipt' },
        h('h3', {}, t('ui.sanctuary.last_run')),
        h('h4', {}, t('ui.sanctuary.deaths')),
        deathRows(last.deaths ?? [], 'ui.sanctuary.none'),
        h('h4', {}, t('ui.sanctuary.burns')),
        itemRows((last.burns ?? []).map((b) => ({ id: b.item, quantity: b.quantity }))),
        h('h4', {}, t('ui.sanctuary.secured_loot')),
        itemRows([...counts].map(([id, quantity]) => ({ id, quantity }))),
      )
    : h('p', { class: 'muted' }, t('ui.sanctuary.no_runs'));

  const memorialPage = h(
    'div',
    {},
    h('h3', {}, t('ui.sanctuary.remembered', memorial.length)),
    deathRows(memorial, 'ui.sanctuary.no_memorial'),
  );

  const pages: Record<(typeof TABS)[number], HTMLElement> = {
    sanctuary,
    prep,
    settlement,
    memorial: memorialPage,
  };
  const tabs = h('div', { role: 'tablist', class: 'tabs' });
  const body = h('div', { class: 'pages' });
  const select = (name: string) => {
    for (const b of tabs.children) b.setAttribute('aria-selected', String((b as HTMLElement).dataset['tab'] === name));
    for (const [key, page] of Object.entries(pages)) page.hidden = key !== name;
  };
  for (const name of TABS) {
    tabs.append(
      h(
        'button',
        { role: 'tab', id: `hub-tab-${name}`, 'data-tab': name, click: () => select(name) },
        t(`ui.sanctuary.tab.${name}`),
      ),
    );
    body.append(h('div', { role: 'tabpanel', 'data-tab': name, 'aria-labelledby': `hub-tab-${name}` }, pages[name]));
    pages[name] = body.lastElementChild as HTMLElement;
  }
  select(TABS.includes(tab as (typeof TABS)[number]) ? tab : 'sanctuary');
  return h(
    'section',
    {
      class: 'panel form hub',
      id: 'sanctuary',
      'data-dust': String(view.dust),
      'data-settled': String(settled),
      'data-roster': String(view.roster.length),
    },
    tabs,
    body,
  );
}
