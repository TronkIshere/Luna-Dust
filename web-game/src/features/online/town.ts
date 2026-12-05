// The town services (#450 R26, R28–R30): the hosted Quest Board source, the provisions counter, the forge (crafting
// and maintenance) and the material market with guild crafting orders. Ported from hosted_quest_board.gd,
// canto_campaign.gd _buy_provisions, sanctuary_forge.gd and sanctuary_market.gd. Each panel reads the service, sends
// one idempotent write and reads again; the service owns stock, Gold, LD, wear, unlocks and every refusal.
import type { ApiClient } from '../../shared/api';
import { h } from '../../shared/dom';
import { currentLocale, display, t } from '../../shared/i18n';
import type { BoardDetail, BoardPage, BoardSource } from '../../shared/quest-board';
import { call, code, list, panel, record, text, type Json, type Panel } from './services';

const num = (value: unknown): number => (typeof value === 'number' ? value : 0);

// ---- Quest Board (hosted_quest_board.gd) ----------------------------------------------------------------------------
const BOARD = '/sanctuary/quest-board/v1';
export function hostedBoard(api: ApiClient, signal: AbortSignal): BoardSource {
  const read = async <T>(path: string): Promise<T | null> => {
    const result = await call(api, 'GET', BOARD + path, signal);
    return result.ok ? (result.value as unknown as T) : null;
  };
  return {
    page: (kind, locale, cursor) =>
      read<BoardPage>(
        `?kind=${encodeURIComponent(kind)}&locale=${encodeURIComponent(locale)}${cursor ? `&cursor=${encodeURIComponent(cursor)}` : ''}`,
      ),
    post: (id, locale) => read<BoardDetail>(`/posts/${encodeURIComponent(id)}?locale=${encodeURIComponent(locale)}`),
    hosted: {
      async request(path, method) {
        const result = await call(api, method, BOARD + path, signal, method === 'POST' ? {} : undefined);
        return result.ok ? { ok: true, body: result.value } : { ok: false, code: code(result.failure) };
      },
    },
  };
}

// ---- Provisions (R30) -----------------------------------------------------------------------------------------------
const PROVISIONS = '/sanctuary/provisions/v1';
/** The quartermaster: prices, owned stock and Gold; one item per purchase, as the Godot counter. */
export function provisionsPanel(api: ApiClient, signal: AbortSignal, onClose: () => void): Panel {
  const p = panel('provisions', 'ui.shop.gold', signal, onClose);
  p.element.querySelector('h2')?.replaceChildren(t('ui.sanctuary.supplies'));
  let busy = false;
  const refresh = async (): Promise<void> => {
    const result = await call(api, 'GET', PROVISIONS, signal);
    if (signal.aborted) return;
    if (!result.ok || !record(result.value['prices'])) {
      p.notice.textContent = t('ui.shop.unavailable');
      p.body.replaceChildren();
      return;
    }
    const view = result.value;
    const prices = view['prices'] as Json;
    const stock = record(view['stock']) ? view['stock'] : {};
    p.element.dataset['gold'] = String(num(view['gold']));
    p.body.replaceChildren(
      h('p', { id: 'provisions-gold' }, t('ui.shop.gold', num(view['gold']))),
      ...Object.keys(prices)
        .sort()
        .map((item) =>
          h(
            'button',
            { 'data-provision': item, disabled: busy, click: () => void buy(item) },
            t('ui.shop.offer', display(item), num(prices[item]), num(stock[item])),
          ),
        ),
    );
  };
  async function buy(item: string): Promise<void> {
    if (busy) return;
    busy = true;
    const result = await call(api, 'POST', PROVISIONS, signal, { item, quantity: 1 });
    busy = false;
    if (signal.aborted) return;
    p.notice.textContent = result.ok
      ? t('ui.shop.purchased', display(item))
      : t('ui.sanctuary.refused', code(result.failure));
    await refresh();
  }
  void refresh();
  return p;
}

// ---- Forge (R28, sanctuary_forge.gd) -------------------------------------------------------------------------------
const FORGE = '/sanctuary/forge';
const GROUPS = ['L', 'K', 'S', 'V', 'T', 'D'];
export function forgePanel(api: ApiClient, signal: AbortSignal, onClose: () => void): Panel {
  const p = panel('forge', 'ui.forge.title', signal, onClose);
  let data: Json = {};
  let maintenance = false;
  let group = GROUPS[0] ?? 'L';
  let recipe = '';
  let gear = '';
  let recipient = '';
  let batches = 1;
  let busy = false;
  const names = new Map<string, string>();
  const recipes = () => list(data['recipes']);
  const stock = () => (record(data['stock']) ? data['stock'] : {});
  const gold = () => num(data['gold']);
  const name = (id: string) => names.get(id) ?? display(id);
  const material = (id: string, owned: number, needed: number, operation = '') =>
    h(
      'li',
      { 'data-material': id, class: owned < needed ? 'short' : '' },
      `${operation ? `${operation} / ` : ''}${name(id)} — ${t('ui.forge.material_count', owned, needed)}`,
    );

  async function refresh(): Promise<void> {
    const result = await call(api, 'GET', FORGE, signal);
    if (signal.aborted) return;
    data = result.ok ? result.value : {};
    names.clear();
    for (const r of recipes())
      names.set(text(r['code']), text(currentLocale() === 'vi' ? r['name_vi'] : (r['name_en'] ?? r['name_vi'])));
    p.notice.textContent = recipes().length ? '' : t('ui.forge.unavailable');
    draw();
  }

  async function post(path: string, body: Json, done: string): Promise<void> {
    if (busy) return;
    busy = true;
    draw();
    const result = await call(api, 'POST', path, signal, body);
    await refresh();
    busy = false;
    if (signal.aborted) return;
    draw();
    p.notice.textContent = t(result.ok ? done : 'ui.forge.failed');
  }

  function draw(): void {
    p.element.dataset['gold'] = String(gold());
    const modes = h(
      'div',
      { class: 'row', role: 'tablist' },
      h(
        'button',
        {
          id: 'forge-craft-tab',
          'aria-selected': String(!maintenance),
          click: () => {
            maintenance = false;
            draw();
          },
        },
        t('ui.forge.craft'),
      ),
      h(
        'button',
        {
          id: 'forge-maintenance-tab',
          'aria-selected': String(maintenance),
          click: () => {
            maintenance = true;
            draw();
          },
        },
        t('ui.forge.maintenance'),
      ),
    );
    p.body.replaceChildren(modes, maintenance ? drawGear() : drawCraft());
  }

  function drawCraft(): HTMLElement {
    const groupSelect = h(
      'select',
      { id: 'forge-group' },
      ...GROUPS.map((g) => h('option', { value: g, selected: g === group }, t(`ui.forge.group.${g.toLowerCase()}`))),
    );
    groupSelect.addEventListener('change', () => {
      group = groupSelect.value;
      recipe = '';
      draw();
    });
    const shown = recipes().filter((r) => text(r['code']).startsWith(group));
    if (!shown.some((r) => text(r['code']) === recipe)) recipe = text(shown[0]?.['code']);
    const choice = h(
      'select',
      { id: 'forge-recipe' },
      ...shown.map((r) => {
        const id = text(r['code']);
        return h(
          'option',
          { value: id, selected: id === recipe },
          id.startsWith('V') ? name(id) : `${id}  ${name(id)}`,
        );
      }),
    );
    choice.addEventListener('change', () => {
      recipe = choice.value;
      draw();
    });
    const count = h('input', { id: 'forge-batches', type: 'number', min: '1', max: '99', value: String(batches) });
    count.addEventListener('change', () => {
      batches = Math.min(99, Math.max(1, Math.floor(Number(count.value) || 1)));
      draw();
    });
    const selected = shown.find((r) => text(r['code']) === recipe);
    const craft = h(
      'button',
      { id: 'forge-confirm', click: () => void post(FORGE, { recipe, batches }, 'ui.forge.done') },
      t('ui.forge.craft'),
    );
    craft.disabled = true;
    const lines: HTMLElement[] = [];
    if (selected) {
      const cost = batches * num(selected['gold']);
      const availability = text(selected['availability']);
      lines.push(h('p', { id: 'forge-quote' }, t('ui.forge.quote', batches * num(selected['quantity']), cost, gold())));
      const gate = [t(`ui.forge.unlock.${text(selected['unlock'])}`)];
      if (availability !== 'available') gate.push(t(`ui.forge.${availability}`));
      if (selected['rarity'] !== undefined) gate.push(display(text(selected['rarity'])));
      lines.push(h('p', { id: 'forge-gate' }, gate.join(' · ')));
      let enough = gold() >= cost;
      const ingredients = record(selected['ingredients']) ? selected['ingredients'] : {};
      const mats = Object.keys(ingredients).map((id) => {
        const needed = batches * num(ingredients[id]);
        const owned = num(stock()[id]);
        enough &&= owned >= needed;
        return material(id, owned, needed);
      });
      lines.push(h('ul', { id: 'forge-materials' }, ...mats));
      craft.disabled = busy || availability !== 'available' || !enough;
    }
    return h('div', {}, groupSelect, choice, h('label', { for: 'forge-batches' }, '×'), count, ...lines, craft);
  }

  function drawGear(): HTMLElement {
    const equipment = list(data['equipment']);
    const roster = list(data['roster']);
    if (!equipment.some((g) => text(g['id']) === gear)) gear = text(equipment[0]?.['id']);
    if (!roster.some((m) => text(m['id']) === recipient)) recipient = text(roster[0]?.['id']);
    const choice = h(
      'select',
      { id: 'forge-gear' },
      ...equipment.map((g) => {
        const wear = record(g['wear']) ? g['wear'] : {};
        const holder = text(g['member']);
        const shown = names.get(text(wear['recipe'])) ?? display(text(g['template']));
        return h(
          'option',
          { value: text(g['id']), selected: text(g['id']) === gear },
          holder ? `${shown}    ${display(holder)}` : shown,
        );
      }),
    );
    choice.addEventListener('change', () => {
      gear = choice.value;
      draw();
    });
    const who = h(
      'select',
      { id: 'forge-recipient' },
      ...roster.map((m) =>
        h('option', { value: text(m['id']), selected: text(m['id']) === recipient }, display(text(m['id']))),
      ),
    );
    who.addEventListener('change', () => {
      recipient = who.value;
      draw();
    });
    const row = equipment.find((g) => text(g['id']) === gear);
    const buttons: Record<string, HTMLButtonElement> = {};
    for (const op of ['equip', 'unequip', 'patch', 'overhaul', 'salvage']) {
      buttons[op] = h(
        'button',
        {
          'data-maintain': op,
          disabled: true,
          click: () =>
            void post(
              `${FORGE}/maintenance`,
              { operation: op, item: gear, ...(op === 'equip' ? { member: recipient } : {}) },
              'ui.forge.updated',
            ),
        },
        t(`ui.forge.${op}`),
      );
    }
    const lines: HTMLElement[] = [];
    if (row) {
      const wear = record(row['wear']) ? row['wear'] : {};
      const durability = num(wear['durability']);
      const maximum = num(wear['maximum']);
      const patches = num(wear['patches']);
      const overhauls = num(wear['overhauls']);
      const broken = wear['broken'] === true;
      const code_ = text(wear['recipe']);
      lines.push(
        h(
          'p',
          { id: 'forge-wear', class: durability === 0 ? 'short' : '' },
          t('ui.forge.wear', durability, maximum, patches, overhauls < 0 ? t('ui.forge.unlimited') : String(overhauls)),
        ),
      );
      const r = recipes().find((x) => text(x['code']) === code_) ?? {};
      const parts: string[] = [];
      if (broken) parts.push(t('ui.forge.broken'));
      else if (durability === 0) parts.push(t('ui.forge.chipped'));
      // sanctuary_forge.gd: the wear of one standard expedition by gear family.
      const loss = code_.startsWith('V') ? 12 : maximum <= 12 ? 1 : 10;
      parts.push(t('ui.forge.projected', Math.max(0, durability - loss)));
      const profile = record(r['maintenance']) ? r['maintenance'] : {};
      const fee = num(profile['overhaul_gold']);
      parts.push(t('ui.forge.overhaul_cost', fee));
      const kit = text(wear['kit']);
      const mats = [material(kit, num(stock()[kit]), 1, t('ui.forge.patch'))];
      let canOverhaul = gold() >= fee && r['availability'] === 'available';
      const needs = record(profile['overhaul_ingredients']) ? profile['overhaul_ingredients'] : {};
      for (const id of Object.keys(needs)) {
        const owned = num(stock()[id]);
        mats.push(material(id, owned, num(needs[id]), t('ui.forge.overhaul')));
        canOverhaul &&= owned >= num(needs[id]);
      }
      lines.push(h('p', {}, parts.join(' · ')), h('ul', { id: 'forge-materials' }, ...mats));
      const member = roster.find((m) => text(m['id']) === recipient);
      const role = text(member?.['role']);
      const allowed = Array.isArray(r['classes']) ? (r['classes'] as unknown[]).map(text) : [];
      const fits =
        allowed.includes(role) ||
        allowed.includes('all') ||
        (allowed.includes('frontline') && ['knight', 'barber_surgeon'].includes(role));
      const set = (op: string, on: boolean) => {
        const b = buttons[op];
        if (b) b.disabled = busy || !on;
      };
      set('equip', !broken && member !== undefined && text(row['member']) !== recipient && fits);
      set('unequip', text(row['member']) !== '');
      set('patch', !broken && patches !== 0 && durability !== maximum && num(stock()[kit]) > 0);
      set(
        'overhaul',
        !broken && overhauls !== 0 && canOverhaul && !(durability === maximum && patches === num(wear['patch_limit'])),
      );
      set('salvage', broken);
    }
    return h(
      'div',
      {},
      choice,
      h('label', { for: 'forge-recipient' }, t('ui.forge.equip')),
      who,
      ...lines,
      h('div', { class: 'row' }, ...Object.values(buttons)),
    );
  }

  p.notice.textContent = t('ui.forge.loading');
  void refresh();
  return p;
}

// ---- Market and orders (R29, sanctuary_market.gd) ------------------------------------------------------------------
const MARKET = '/sanctuary/market/v1';
const ORDERS = '/sanctuary/orders/v1';
const MINOR_PER_CENT = 10000;
const MINOR_PER_LD = 1000000;

/** LD minor units for display: at least two decimals, a comma in Vietnamese (sanctuary_market.gd _amount). */
export function amount(minor: number): string {
  const whole = Math.floor(minor / MINOR_PER_LD);
  let rest = String(minor % MINOR_PER_LD).padStart(6, '0');
  while (rest.length > 2 && rest.endsWith('0')) rest = rest.slice(0, -1);
  const shown = `${String(whole)}.${rest}`;
  return currentLocale() === 'vi' ? shown.replace('.', ',') : shown;
}

/** A typed total price ("2", "2.5", "2,50") in minor units, or 0 when it is not a valid price (_price_minor). */
export function priceMinor(typed: string): number {
  const parts = typed.trim().replace(',', '.').split('.');
  const [whole = '', cents = ''] = parts;
  if (parts.length > 2 || whole.length > 9 || !/^\d+$/.test(whole)) return 0;
  if (parts.length === 2 && (cents.length > 2 || !/^\d+$/.test(cents))) return 0;
  const w = Number(whole);
  const c = parts.length === 2 ? Number(cents) * (cents.length === 1 ? 10 : 1) : 0;
  if (w > 100000000 || (w === 100000000 && c > 0)) return 0;
  return w * MINOR_PER_LD + c * MINOR_PER_CENT;
}

export function marketPanel(api: ApiClient, signal: AbortSignal, onClose: () => void): Panel {
  const p = panel('market', 'ui.market.title', signal, onClose);
  let view: Json = {};
  let orders: Json = {};
  let tab = 'buy';
  let category = 'all';
  let search = '';
  let sellItem = '';
  let quantity = 1;
  let price = '';
  let quoted: Json | null = null;
  let trace: HTMLElement | null = null;
  let busy = false;
  const hours = (expires: unknown, now: unknown) => Math.ceil(Math.max(0, num(expires) - num(now)) / 3600);

  async function refresh(): Promise<void> {
    const [market, guild] = await Promise.all([call(api, 'GET', MARKET, signal), call(api, 'GET', ORDERS, signal)]);
    if (signal.aborted) return;
    view = market.ok ? market.value : {};
    orders = guild.ok ? guild.value : {};
    p.notice.textContent = !market.ok
      ? t('ui.market.unavailable')
      : view['smith'] === true
        ? p.notice.textContent
        : t('ui.market.smith_required');
    draw();
  }

  async function act(path: string, body: Json | undefined, done: string, base = MARKET, after = 'history') {
    if (busy) return;
    busy = true;
    draw();
    const result = await call(api, 'POST', base + path, signal, body ?? {});
    busy = false;
    if (signal.aborted) return;
    if (result.ok) {
      tab = after;
      p.notice.textContent = t(done);
    } else {
      const key = `ui.market.error.${code(result.failure)}`;
      p.notice.textContent = t(key) === key ? t('ui.market.failed') : t(key);
    }
    quoted = null;
    await refresh();
  }

  async function openTrace(id: number): Promise<void> {
    const result = await call(api, 'GET', `${MARKET}/listings/${String(id)}/trace`, signal);
    if (signal.aborted) return;
    const lots = result.ok ? list(result.value['lots']) : [];
    const named = new Map(lots.map((l) => [num(l['lot']), display(text(l['item']))]));
    trace = h(
      'div',
      { id: 'market-trace', class: 'panel' },
      h('h3', {}, t('ui.market.trace.title')),
      ...(lots.length ? [] : [h('p', {}, t('ui.market.trace.unknown'))]),
      ...lots.map((lot) => {
        const origin = lot['coop'] === true ? 'coop' : text(lot['origin']);
        const inputs = list(lot['inputs']).map(
          (i) => `${named.get(num(i['lot'])) ?? ''} ×${String(num(i['quantity']))} (#${String(num(i['lot']))})`,
        );
        const sales = list(lot['sales']).map((x) => `#${String(num(x['listing']))} ×${String(num(x['quantity']))}`);
        return h(
          'div',
          { 'data-lot': String(num(lot['lot'])) },
          h(
            'strong',
            {},
            t(
              'ui.market.trace.entry',
              num(lot['lot']),
              named.get(num(lot['lot'])) ?? '',
              num(lot['listed_quantity'] ?? lot['quantity']),
            ),
          ),
          h('p', {}, t(`ui.market.trace.${origin}`)),
          inputs.length ? h('p', {}, t('ui.market.trace.inputs', inputs.join(', '))) : '',
          sales.length ? h('p', {}, t('ui.market.trace.sales', sales.join(', '))) : '',
        );
      }),
      h(
        'button',
        {
          click: () => {
            trace = null;
            draw();
          },
        },
        t('ui.common.back'),
      ),
    );
    draw();
  }

  const lotRow = (lot: Json, title: string, detail: string, ...actions: (HTMLElement | '')[]) =>
    h(
      'div',
      { class: 'lot', 'data-listing': String(num(lot['id'])) },
      h('strong', {}, title),
      h('p', {}, detail),
      ...actions,
    );
  const traceButton = (lot: Json) =>
    h('button', { click: () => void openTrace(num(lot['id'])) }, t('ui.market.trace.open'));

  function browse(): HTMLElement[] {
    const pick = h(
      'select',
      { id: 'market-category' },
      ...['all', 'minerals', 'supplies'].map((c) =>
        h('option', { value: c, selected: c === category }, t(`ui.market.${c}`)),
      ),
    );
    pick.addEventListener('change', () => {
      category = pick.value;
      draw();
    });
    const find = h('input', { id: 'market-search', type: 'text', placeholder: t('ui.market.search'), value: search });
    find.addEventListener('change', () => {
      search = find.value.trim().toLowerCase();
      draw();
    });
    const rows = list(view['listings'])
      .filter((lot) => {
        const name = display(text(lot['item']));
        const mineral = text(lot['item']).startsWith('canto1:mineral_');
        if (search && !name.toLowerCase().includes(search)) return false;
        return !((category === 'minerals' && !mineral) || (category === 'supplies' && mineral));
      })
      .map((lot) => {
        const total = num(lot['price_minor']);
        const each = Math.floor(total / Math.max(1, num(lot['quantity'])));
        const buy = h(
          'button',
          {
            'data-buy': String(num(lot['id'])),
            click: () => {
              quoted = lot;
              draw();
            },
          },
          t(lot['mine'] === true ? 'ui.market.own_lot' : 'ui.market.take_lot'),
        );
        buy.disabled = busy || lot['buyable'] !== true;
        if (buy.disabled && lot['mine'] !== true) buy.title = t('ui.market.tier_locked');
        return lotRow(
          lot,
          display(text(lot['item'])),
          `${t('ui.market.offer_details', num(lot['quantity']), amount(each), hours(lot['expires_at'], view['now']))} · ${t('ui.market.amount', amount(total))}`,
          traceButton(lot),
          buy,
        );
      });
    // A whole-lot purchase asks once more (the Godot confirmation dialog), then sends the quoted price.
    const confirm = quoted
      ? h(
          'div',
          { id: 'market-confirm', class: 'panel' },
          h(
            'p',
            {},
            t(
              'ui.market.confirm_text',
              num(quoted['quantity']),
              display(text(quoted['item'])),
              amount(num(quoted['price_minor'])),
            ),
          ),
          h(
            'button',
            {
              id: 'market-confirm-buy',
              click: () => {
                const lot = quoted;
                if (lot)
                  void act(
                    `/listings/${String(num(lot['id']))}/buy`,
                    { price_minor: num(lot['price_minor']) },
                    'ui.market.bought',
                  );
              },
            },
            t('ui.market.take_lot'),
          ),
          h(
            'button',
            {
              click: () => {
                quoted = null;
                draw();
              },
            },
            t('ui.common.back'),
          ),
        )
      : '';
    return [
      h('div', { class: 'row' }, pick, find),
      confirm || h('span'),
      ...(rows.length ? rows : [h('p', {}, t('ui.market.empty'))]),
    ];
  }

  function sell(): HTMLElement[] {
    const stock = list(view['stock']);
    if (!stock.some((s) => text(s['item']) === sellItem)) sellItem = text(stock[0]?.['item']);
    const item = h(
      'select',
      { id: 'market-item' },
      ...stock.map((s) =>
        h(
          'option',
          { value: text(s['item']), selected: text(s['item']) === sellItem },
          `${display(text(s['item']))}  ×${String(num(s['quantity']))}`,
        ),
      ),
    );
    item.addEventListener('change', () => {
      sellItem = item.value;
      draw();
    });
    const chosen = stock.find((s) => text(s['item']) === sellItem);
    const max = Math.min(99, num(chosen?.['quantity']) || 1);
    quantity = Math.min(quantity, max);
    const count = h('input', {
      id: 'market-quantity',
      type: 'number',
      min: '1',
      max: String(max),
      value: String(quantity),
    });
    count.addEventListener('change', () => {
      quantity = Math.min(max, Math.max(1, Math.floor(Number(count.value) || 1)));
      draw();
    });
    const total = h('input', { id: 'market-price', type: 'text', maxlength: '12', placeholder: '2,00', value: price });
    total.addEventListener('change', () => {
      price = total.value;
      draw();
    });
    let waiting = 0;
    let personal = 0;
    for (const lot of list(view['stock_lots'])) {
      if (chosen && text(lot['item']) !== sellItem) continue;
      if (lot['bound'] === true) personal += num(lot['quantity']);
      else if (lot['sale_allowed'] !== true) waiting += num(lot['quantity']);
    }
    const minor = priceMinor(price);
    const cut = Math.floor(minor / 40);
    const post = h(
      'button',
      {
        id: 'market-post',
        click: () => void act('/listings', { item: sellItem, quantity, price_minor: minor }, 'ui.market.posted'),
      },
      t('ui.market.post'),
    );
    post.disabled = busy || !chosen || minor < MINOR_PER_CENT;
    return [
      h('label', { for: 'market-item' }, t('ui.market.from_stock')),
      item,
      waiting || personal ? h('p', {}, t('ui.market.trace.stock_locks', waiting, personal)) : h('span'),
      h('label', { for: 'market-quantity' }, t('ui.market.quantity')),
      count,
      h('label', { for: 'market-price' }, t('ui.market.price')),
      total,
      h(
        'p',
        { id: 'market-quote' },
        chosen ? t('ui.market.sale_terms') : t('ui.market.no_stock'),
        minor > 0 && chosen ? ` ${t('ui.market.sell_quote', amount(minor - 2 * cut), amount(cut), amount(cut))}` : '',
      ),
      post,
    ];
  }

  function history(): HTMLElement[] {
    const rows = list(view['history']).map((lot) => {
      const status = text(lot['status']);
      let detail = t('ui.market.receipt', num(lot['id']), num(lot['quantity']), t(`ui.market.status.${status}`));
      if (status === 'sold')
        detail += ` · ${
          lot['mine'] === true
            ? t(
                'ui.market.seller_receipt',
                amount(num(lot['net_minor'])),
                amount(num(lot['burn_minor'])),
                amount(num(lot['fee_minor'])),
              )
            : t('ui.market.buyer_receipt', amount(num(lot['price_minor'])))
        }`;
      else detail += ` · ${t('ui.market.amount', amount(num(lot['price_minor'])))}`;
      return lotRow(
        lot,
        display(text(lot['item'])),
        detail,
        traceButton(lot),
        status === 'open' && lot['mine'] === true
          ? h(
              'button',
              {
                'data-cancel': String(num(lot['id'])),
                click: () => void act(`/listings/${String(num(lot['id']))}/cancel`, undefined, 'ui.market.cancelled'),
              },
              t('ui.market.cancel_lot'),
            )
          : '',
      );
    });
    return rows.length ? rows : [h('p', {}, t('ui.market.no_receipts'))];
  }

  function guildOrders(): HTMLElement[] {
    const rows = list(orders['orders']).map((order) => {
      const id = String(num(order['id']));
      const [label, path, done] =
        order['mine'] === true
          ? ['ui.orders.cancel', `/${id}/cancel`, 'ui.orders.cancelled']
          : order['supplying'] === true
            ? ['ui.orders.deliver', `/${id}/deliver`, 'ui.orders.delivered']
            : ['ui.orders.accept', `/${id}/accept`, 'ui.orders.accepted'];
      const button = h(
        'button',
        { 'data-order': id, click: () => void act(path, undefined, done, ORDERS, 'orders') },
        t(label),
      );
      button.disabled = busy || (order['supplying'] !== true && order['claimed'] === true);
      return lotRow(
        order,
        display(text(order['item'])),
        t(
          'ui.orders.offer',
          num(order['quantity']),
          amount(num(order['net_minor'])),
          hours(order['expires_at'], orders['now']),
        ),
        button,
      );
    });
    for (const order of list(orders['mine']))
      if (text(order['status']) !== 'open')
        rows.push(
          lotRow(
            order,
            display(text(order['item'])),
            t('ui.orders.closed', num(order['id']), t(`ui.orders.status.${text(order['status'])}`)),
          ),
        );
    return rows.length ? rows : [h('p', {}, t('ui.orders.empty'))];
  }

  function draw(): void {
    p.element.dataset['tab'] = tab;
    const tabs = h(
      'div',
      { class: 'row', role: 'tablist' },
      ...[
        ['buy', 'ui.market.buy'],
        ['sell', 'ui.market.sell'],
        ['history', 'ui.market.history'],
        ['orders', 'ui.orders.tab'],
      ].map(([id = '', key = '']) =>
        h(
          'button',
          {
            role: 'tab',
            id: `market-tab-${id}`,
            'aria-selected': String(tab === id),
            click: () => {
              tab = id;
              quoted = null;
              draw();
            },
          },
          t(key),
        ),
      ),
      h('span', { id: 'market-balance' }, t('ui.market.balance', text(view['balance']) || '0')),
      h('button', { id: 'market-refresh', click: () => void refresh() }, t('ui.market.refresh')),
    );
    const page = tab === 'buy' ? browse() : tab === 'sell' ? sell() : tab === 'history' ? history() : guildOrders();
    p.body.replaceChildren(tabs, ...(trace ? [trace] : page));
  }

  p.notice.textContent = t('ui.market.loading');
  void refresh();
  return p;
}
