// The shared Sanctuary street and co-op (#449), ported from shared_sanctuary.gd and the co-op half of
// ranked_combat.gd (_ready_coop, _start_cooperative, _resume_coop, _coop_command, _poll_coop). The service owns
// presence, invitations, parties and the co-op run; this page shows its snapshots and sends one write at a time.
import { activeWrit, contractLine, prepareSolo, soloTransport } from './board-run';
import { fieldNotes } from '../../play/traces';
import { openLegacy, legacyLabel } from './legacy';
import { cantoJournal, cantoPaper } from './canto';
import { sanctuaryChat } from './chat';
import { landscape } from '../../render/landscape.js';
import maps from '../../render/world.json';
import { getSetting } from '../../shared/settings';
import { audio } from '../../render/audio';
import { playExpedition, type ExpeditionPlay } from '../../play/expedition';
import type { Reply } from '../../local/session';
import type { Failure, Result } from '../../shared/api';
import { h } from '../../shared/dom';
import { currentLocale, display, t } from '../../shared/i18n';
import { claimWalking, matches, onAction, pressed } from '../../shared/input';
import type { Screen } from '../../shared/screen';
import { assistance, company, coop, street, type CoopRun, type Street, type Coop, type Plan } from './api';
import { bountiesPanel, call, recoveryPanel, record, list, text, tradePanel, type Panel } from './services';
import { forgePanel, hostedBoard, marketPanel, provisionsPanel } from './town';
import { friendsPanel } from './friends';
import { watchRegion, worldStatus } from './world';
import { openQuestBoard, type Preparation } from '../../shared/quest-board';
import { openRegionMap } from '../../play/region-map';

const TICK_MS = 200; // shared_sanctuary.gd TICK_SECONDS
const POLL_MS = 600; // ranked_combat.gd _poll_coop
const WALK = 76; // ExplorationRoom.WALK_SPEED, wire px/s (the service allows max_speed)
const RUN = 123; // ExplorationRoom.RUN_SPEED

/** A co-op response as the expedition surface reads it. */
export const coopReply = (run: CoopRun): Reply => ({
  type: 'command_result',
  revision: run.revision,
  events: run.events,
  view: run.view,
});

export const failureCode = (failure: Failure): string => (failure.kind === 'rejected' ? failure.code : failure.kind);

function conditions(plan: Plan, ready: number, count: number) {
  const vi = currentLocale() === 'vi';
  const names: Record<string, string> = vi
    ? {
        route: 'Tuyến',
        tier: 'Độ khó',
        objective: 'Mục tiêu',
        risk: 'Rủi ro',
        fee: 'Phí',
        reward: 'Thưởng',
        eligibility: 'Điều kiện',
        light: 'Hao dầu',
        available: 'Khả dụng',
      }
    : {
        route: 'Route',
        tier: 'Difficulty',
        objective: 'Objective',
        risk: 'Risk',
        fee: 'Fee',
        reward: 'Reward',
        eligibility: 'Eligibility',
        light: 'Oil use',
        available: 'Available',
      };
  const show = (value: string) => {
    if (value === 'hunt') return vi ? 'Hạ thủ lĩnh' : 'Hunt the boss';
    if (value === 'rescue') return vi ? 'Thu hồi thẻ đồng' : 'Recover the tag';
    const pressure = /^(\d+):(true|false)$/.exec(value);
    if (pressure) {
      if (Number(pressure[1]) > 0) return (vi ? 'Hao đèn mỗi bước ' : 'Light per step ') + String(pressure[1]);
      if (pressure[2] === 'true') return vi ? 'Bụi vừa được đưa về' : 'Dust recovered';
      return vi ? 'Quái tuần tra' : 'Roaming enemies';
    }
    return value === 'gold'
      ? vi
        ? 'Vàng'
        : 'Gold'
      : value === 'default'
        ? vi
          ? 'Chuẩn'
          : 'Normal'
        : value.startsWith('canto1:')
          ? display(value)
          : ['easy', 'medium', 'hard', 'hell'].includes(value)
            ? t('ui.tier.' + value)
            : value;
  };
  const changes = Object.entries(plan.facts).flatMap(([k, v]) => {
    const before = plan.previous[k];
    if (before === undefined || v === before) return [];
    if (
      (k === 'objective' && v === plan.scenario && before === plan.previous['route']) ||
      (k === 'risk' && v === plan.tier && before === plan.previous['tier'])
    )
      return [];
    return [h('div', {}, (names[k] ?? k) + '  ', h('s', {}, show(before)), ' → ', h('strong', {}, show(v)))];
  });
  const other = Object.entries(plan.facts).filter(
    ([k, v]) =>
      ['fee', 'reward', 'eligibility'].includes(k) ||
      (k === 'objective' && v !== plan.scenario) ||
      (k === 'risk' && v !== plan.tier) ||
      (k === 'light' && v !== 'default'),
  );
  return h(
    'section',
    {
      class: 'travel-terms',
      'data-objective': plan.facts['objective'] ?? plan.scenario,
      'data-tier': plan.tier,
      'data-route': plan.scenario,
      'data-ready': String(ready),
    },
    h('strong', {}, display(plan.scenario) + '   /   ' + show(plan.tier)),
    h('div', {}, ...other.map(([k, v]) => h('span', {}, (names[k] ?? k) + '  ' + show(v)))),
    ...changes,
    !plan.available
      ? h('strong', {}, vi ? 'Hãy chọn lại nhiệm vụ.' : 'Choose a new mission.')
      : changes.length && ready < count
        ? h(
            'small',
            {},
            vi ? 'Điều kiện đã đổi. Cả đội cần xác nhận lại.' : 'Terms changed. Everyone must ready again.',
          )
        : '',
    h('div', {}, (vi ? 'Sẵn sàng  ' : 'Ready  ') + String(ready) + '/' + String(count)),
  );
}
const screen: Screen = async ({ root, signal, api, go, announce }) => {
  if (!api.signedIn) {
    go('sign-in', 'sanctuary');
    return;
  }
  audio().place('sanctuary');
  const notice = h('p', { id: 'notice', class: 'notice', role: 'status' }, t('ui.shared.solo'));
  const canvas = h('canvas', { id: 'street', class: 'street', width: '640', height: '360', 'aria-hidden': 'true' });
  const players = h('ul', { id: 'players', class: 'players', 'aria-label': t('ui.shared.players') });
  const social = h('div', { id: 'social', class: 'social' });
  const services = h('div', { class: 'services' });
  const chat = sanctuaryChat(api, signal);
  const applications = h('div', { class: 'seat-notices', 'aria-live': 'polite' });
  const profile = h('section', { class: 'street-profile', hidden: true });
  const journal = cantoJournal(api, signal, () => go('guild'));
  const stories = h('div', {});
  let streetNotes: ReturnType<typeof fieldNotes> | undefined;
  function showStories(owner: string) {
    streetNotes ??= fieldNotes(owner, signal, journal.cleared);
    stories.replaceChildren(streetNotes.town(), streetNotes.journal());
  }
  const memorial = h('button', { id: 'open-legacy', click: () => openLegacy(api, signal, roster) }, legacyLabel());
  const streetBox = h('div', {}, canvas, profile, applications, journal.root, memorial, stories, chat.root);
  const town = h('div', { class: 'town', id: 'town' }, streetBox, h('aside', {}, players, social, services));
  const assist = h('div', { id: 'coop-assist', class: 'coop-assist' });
  const turn = h('p', { id: 'coop-turn', class: 'coop-turn', role: 'status' });
  const region = h('p', { id: 'run-region', class: 'world-status', role: 'status' });
  const runBox = h('div', { id: 'coop-run' });
  const back = h('button', { click: () => go('guild') }, t('ui.common.back'));
  root.append(
    h('div', { class: 'online' }, h('h1', {}, t('ui.shared.tab')), notice, town, region, turn, assist, runBox, back),
  );
  const say = (text: string) => {
    notice.textContent = text;
    announce(text);
  };
  const refused = (failure: Failure) => {
    const vi = currentLocale() === 'vi';
    const code = failureCode(failure);
    const reasons: Record<string, string> = {
      coop_member_afraid: vi
        ? 'Có người chưa đủ cấp. Hãy đổi nhân vật hoặc giảm độ khó.'
        : 'A Wayfarer is too inexperienced. Change the roster or lower the difficulty.',
      coop_member_proud: vi
        ? 'Có người từ chối vì nhiệm vụ quá dễ. Hãy đổi nhân vật hoặc tăng độ khó.'
        : 'A Wayfarer refuses this easy mission. Change the roster or increase the difficulty.',
      coop_conditions_changed: vi
        ? 'Điều kiện đã đổi. Kiểm tra lại trước khi xuất phát.'
        : 'Review the changed mission terms before leaving.',
      party_full: t('ui.quest_board.full'),
    };
    say(
      failure.kind === 'update_required'
        ? t('ui.error.update_required')
        : (reasons[code] ?? t('ui.shared.refused', code)),
    );
  };
  // In-game names (#505) from the latest snapshot; an account without a profile keeps the numbered label.
  const names = new Map<string, string>();
  const name = (account: string, you: string) =>
    account === you ? t('ui.shared.you') : names.get(account) || t('ui.shared.player', account);

  let snap: Street | null = null;
  let pos = { x: 0, y: 0 };
  let sent: { x: number; y: number } | null = null;
  let seq = 0;
  let inFlight = false;
  let entering = true;
  let shownSocial = '';
  let playing = false;
  let roster: string[] = [];
  let routes: string[] = [];
  let routing = false;
  const chosen = new Set<string>();
  const preferred = new Set<string>();
  // ranked_combat.gd _refresh_provisions and _setup_supplies: the personal supplies a Wayfarer pair packs (≤ 16 each).
  let pantry: Record<string, number> = {};
  const packed = new Map<string, number>();
  // A Quest Board paper prepared for this party (quest_preparation): it locks the route and rides on Embark.
  let prep: Preparation | null = null;
  let plan: Plan | undefined;
  let planParty = '',
    readyAccounts: readonly string[] = [],
    planning = false,
    syncing = false;
  let serial = 0;
  function applyLobby(view: Extract<Coop, { status: 'forming' }>) {
    if (snap?.party?.id !== view.party_id || playing) return;
    routes = [...view.routes];
    planParty = view.party_id;
    readyAccounts = view.ready_accounts;
    if (!readyAccounts.length) document.body.dataset['coopReady'] = '0';
    plan = view.plan;
    prep = plan?.paper
      ? { party_id: planParty, paper_id: plan.paper, party_revision: plan.crew, route: plan.scenario }
      : null;
    present(snap);
  }
  async function choosePlan(party: string, scenario: string, tier: string, paper?: Preparation) {
    if (planning || !scenario) return;
    planning = true;
    serial++;
    redrawSocial();
    const result = await coop.plan(
      api,
      party,
      scenario,
      tier,
      signal,
      paper ? { quest_paper_id: paper.paper_id, party_revision: paper.party_revision } : undefined,
    );
    planning = false;
    if (signal.aborted) return;
    if (result.ok && result.value.status === 'forming') applyLobby(result.value);
    else if (!result.ok) refused(result.failure);
    redrawSocial();
  }
  const redrawSocial = () => {
    shownSocial = '';
    if (snap) present(snap);
  };
  async function loadPantry(): Promise<void> {
    const result = await call(api, 'GET', '/sanctuary/provisions/v1', signal);
    if (signal.aborted) return;
    const stock = result.ok && record(result.value['stock']) ? result.value['stock'] : {};
    pantry = Object.fromEntries(
      Object.entries(stock).flatMap(([id, n]) => (typeof n === 'number' && n > 0 ? [[id, Math.min(16, n)]] : [])),
    );
    redrawSocial();
  }
  const running = () => playing; // read after an await: another callback may have started the run
  const peers = new Map<string, { x: number; y: number; seq: number }>();
  let service: Panel | null = null;
  const openService = (make: (closed: () => void) => Panel) => {
    service?.close();
    const opened = make(() => {
      if (service === opened) service = null;
    });
    service = opened;
    town.after(opened.element);
  };
  const duelRoster = () => (chosen.size === 2 ? [...chosen] : roster.slice(0, 2));
  services.append(
    h(
      'button',
      {
        id: 'open-friends',
        click: () =>
          openService((c) =>
            friendsPanel(
              api,
              signal,
              c,
              snap?.party ? null : (to) => void act('/sanctuary/invitations', { to }).then(() => service?.close()),
            ),
          ),
      },
      t('web.social.title'),
    ),
    h(
      'button',
      { id: 'open-trades', click: () => openService((c) => tradePanel(api, snap?.you ?? '', '', signal, c)) },
      t('ui.trade.pending'),
    ),
    h(
      'button',
      { id: 'open-recovery', click: () => openService((c) => recoveryPanel(api, signal, c)) },
      t('ui.recovery.title'),
    ),
    h(
      'button',
      {
        id: 'open-bounties',
        click: () => openService((c) => bountiesPanel(api, snap?.you ?? '', duelRoster(), signal, c)),
      },
      t('ui.bounty.title'),
    ),
    // The hosted Quest Board (R26): a prepared expedition paper locks the party's route and rides on Embark.
    h(
      'button',
      {
        id: 'open-board',
        click: () => {
          service?.close();
          openQuestBoard(
            root,
            hostedBoard(api, signal),
            signal,
            (chosenPaper) => {
              if (chosenPaper.party_id) {
                if (snap?.party?.leader !== snap?.you) {
                  say(currentLocale() === 'vi' ? 'Trưởng nhóm chọn nhiệm vụ.' : 'Only the leader chooses a mission.');
                  return;
                }
                void choosePlan(chosenPaper.party_id, chosenPaper.route, 'easy', chosenPaper);
                return;
              }
              if (chosenPaper.writ) {
                prepareSolo(
                  chosenPaper,
                  roster,
                  signal,
                  (tier, ids) => void playSolo('writ-' + crypto.randomUUID(), { plan: chosenPaper, tier, ids }),
                );
                return;
              }
              prep = chosenPaper;
              say(t(chosenPaper.party_id ? 'ui.quest_board.prep_party' : 'ui.quest_board.prep_solo'));
              redrawSocial();
            },
            (route) =>
              plan && snap?.party?.status === 'forming'
                ? cantoPaper({ ...plan, scenario: route }, (id) => name(id, snap?.you ?? ''))
                : '',
            () => snap?.party?.id,
            worldStatus(api, signal),
          );
        },
      },
      t('ui.quest_board.title'),
    ),
    h('button', { id: 'open-forge', click: () => openService((c) => forgePanel(api, signal, c)) }, t('ui.forge.title')),
    h(
      'button',
      { id: 'open-market', click: () => openService((c) => marketPanel(api, signal, c)) },
      t('ui.market.title'),
    ),
    h(
      'button',
      {
        id: 'open-provisions',
        click: () =>
          openService((c) =>
            provisionsPanel(api, signal, () => {
              c();
              void loadPantry(); // purchases change what can be packed
            }),
          ),
      },
      t('ui.sanctuary.supplies'),
    ),
    // shortcut: the guild hall opens the guild profile, not the hall interior scene (the art pass adds it).
    h('button', { id: 'open-hall', click: () => go('guild') }, t('ui.quest_board.hall')),
    // shared_sanctuary.gd: the region map, with the player in the Sanctuary street.
    h(
      'button',
      {
        id: 'open-region-map',
        click: () => openRegionMap(root, 'canto1:z4_poor_quarter', signal, worldStatus(api, signal)),
      },
      t('ui.region_map.open'),
    ),
  );

  signal.addEventListener('abort', () => void street.leave(api), { once: true });
  void loadPantry();
  claimWalking(
    signal,
    () => !playing && !service && !document.querySelector('#region-map,#quest-board,#legacy,#board-solo'),
  );
  // Walking keys move the avatar, not the page (arrows would scroll it).
  addEventListener(
    'keydown',
    (event) => {
      const walk = (['walk_up', 'walk_down', 'walk_left', 'walk_right'] as const).some((x) => matches(x, event));
      if (walk && !playing && !(event.target instanceof HTMLInputElement || event.target instanceof HTMLSelectElement))
        event.preventDefault();
    },
    { signal },
  );
  onAction('ui_cancel', () => (playing || streetNotes?.open() ? undefined : go('guild')), signal);

  /** Shows a street snapshot; null when the call failed (the failure is shown). */
  function accept(result: Result<Street>): Street | null {
    if (!result.ok) {
      if (result.failure.kind === 'unauthorized') go('sign-in', 'sanctuary');
      else if (result.failure.kind !== 'aborted') refused(result.failure);
      return null;
    }
    present(result.value);
    return result.value;
  }

  function present(view: Street): void {
    if (!streetNotes) showStories(view.you);
    snap = view;
    if (!playing) chat.update(view.you, view.party?.id ?? '', false);
    if (planParty && view.party?.id !== planParty) {
      planParty = '';
      plan = undefined;
      readyAccounts = [];
      routes = [];
      prep = null;
      serial++;
    }
    for (const p of view.players) if (p.name) names.set(p.account, p.name);
    for (const i of view.invitations) {
      if (i.from_name) names.set(i.from, i.from_name);
      if (i.to_name) names.set(i.to, i.to_name);
    }
    for (const row of view.players) {
      if (row.account === view.you) {
        if (entering || sent === null) {
          seq = row.seq;
          sent = { x: row.x, y: row.y };
          pos = { x: row.x, y: row.y };
        }
        continue;
      }
      const seen = peers.get(row.account);
      // Ordered: never step a peer back to an older position.
      if (!seen || row.seq >= seen.seq) peers.set(row.account, { x: row.x, y: row.y, seq: row.seq });
    }
    for (const account of [...peers.keys()])
      if (!view.players.some((p) => p.account === account)) peers.delete(account);
    const shown = JSON.stringify([
      view.players.map((p) => [p.account, p.name, p.friend]),
      view.invitations,
      view.party,
      plan?.revision,
      readyAccounts,
      planning,
      roster,
      routes,
    ]);
    if (shown !== shownSocial) {
      shownSocial = shown;
      drawSocial(view);
    }
    document.body.dataset['account'] = view.you; // read by tools/e2e-online.mjs
    document.body.dataset['party'] = view.party?.status ?? 'none';
    if (!entering && !playing && view.party?.status === 'embarked') void resume();
    // A party just formed: read the co-op routes once (the leader chooses one of them).
    if (view.party?.status === 'forming' && routes.length === 0 && !routing) {
      routing = true;
      void resume().finally(() => (routing = false));
    }
  }

  async function act(path: string, body?: unknown): Promise<void> {
    const result = await street.act(api, path, body, signal);
    if (signal.aborted) return;
    if (!result.ok) refused(result.failure);
    await refresh();
  }

  async function refresh(): Promise<void> {
    const result = await street.get(api, signal);
    if (!signal.aborted) accept(result);
  }

  const sprites = new Map<string, { x: number; y: number }>();
  let profileAccount = '';
  function inspect(id: string) {
    profileAccount = id;
    const player = snap?.players.find((p) => p.account === id);
    profile.hidden = !player;
    profile.replaceChildren();
    if (!player || !snap) return;
    const row = players.querySelector<HTMLElement>('[data-account="' + CSS.escape(id) + '"]');
    profile.append(
      h('strong', {}, (player.friend ? '★ ' : '') + name(id, snap.you)),
      ...Array.from(row?.querySelectorAll<HTMLButtonElement>('button[data-invite],button[data-trade-with]') ?? []).map(
        (b) => h('button', { click: () => b.click() }, b.textContent),
      ),
      h('button', { click: () => openLegacy(api, signal, [], '', id) }, legacyLabel(true)),
      h('button', { click: () => inspect('') }, t('ui.common.back')),
    );
  }
  canvas.addEventListener('click', (event) => {
    const x = (event.offsetX * canvas.width) / canvas.clientWidth,
      y = (event.offsetY * canvas.height) / canvas.clientHeight;
    const match = [...sprites].find(([, p]) => Math.abs(x - p.x) < 22 && y >= p.y - 64 && y <= p.y + 3);
    inspect(match?.[0] ?? '');
  });
  function drawSocial(view: Street): void {
    const you = view.you;
    const party = view.party;
    players.replaceChildren(
      ...view.players.map((p) =>
        h(
          'li',
          { 'data-account': p.account, ...(p.friend ? { 'data-friend': '' } : {}) },
          p.account === you
            ? name(you, you)
            : h(
                'button',
                { class: 'street-name', click: () => inspect(p.account) },
                p.friend ? `★ ${name(p.account, you)}` : name(p.account, you),
              ),
          p.account !== you &&
            (party === null ||
              (party.leader === you &&
                party.status === 'forming' &&
                party.members.length < 8 &&
                !party.members.includes(p.account) &&
                !view.invitations.some((i) => i.to === p.account)))
            ? h(
                'button',
                { 'data-invite': p.account, click: () => void act('/sanctuary/invitations', { to: p.account }) },
                t('ui.shared.invite'),
              )
            : '',
          p.account !== you
            ? h(
                'button',
                {
                  'data-trade-with': p.account,
                  click: () => openService((c) => tradePanel(api, you, p.account, signal, c)),
                },
                t('ui.trade.title'),
              )
            : '',
        ),
      ),
    );
    if (profileAccount) inspect(profileAccount);
    const rows: HTMLElement[] = [];
    for (const invitation of view.invitations) {
      const path = `/sanctuary/invitations/${invitation.id}/`;
      rows.push(
        invitation.to === you
          ? h(
              'p',
              { 'data-invitation': invitation.id },
              t('ui.shared.invited_by', name(invitation.from, you)),
              h('button', { id: 'accept-invite', click: () => void act(`${path}accept`) }, t('ui.shared.accept')),
              h('button', { click: () => void act(`${path}decline`) }, t('ui.shared.decline')),
            )
          : h(
              'p',
              { 'data-invitation': invitation.id },
              t('ui.shared.waiting', name(invitation.to, you)),
              h('button', { click: () => void act(`${path}cancel`) }, t('ui.shared.cancel')),
            ),
      );
    }
    if (party) {
      rows.push(
        h(
          'p',
          { id: 'party', 'data-size': String(party.members.length) },
          String(party.members.length) +
            '/8   ' +
            t('ui.shared.party', party.members.map((m) => name(m, you)).join(', ')),
        ),
      );
      if (party.status === 'forming') rows.push(readyForm(party.id, party.leader === you, party.members.length));
      rows.push(
        h('button', { id: 'leave-party', click: () => void act('/parties/current/leave') }, t('ui.shared.leave_party')),
      );
    }
    social.replaceChildren(...rows);
  }

  // _open_coop_roster and _ready_coop: four Wayfarers from the online company, then the leader embarks.
  const raidRoutes = new Set([
    'canto1:root_mother',
    'canto1:moonwatch_beast',
    'canto1:tide_eye_matriarch',
    'canto1:tidewarden',
  ]);
  function readyForm(party: string, leader: boolean, countPlayers: number): HTMLElement {
    // The choice lives outside the panel: a street snapshot may redraw it while the player is choosing.
    const vi = currentLocale() === 'vi';
    const prompt = vi ? 'Chọn 4 Lữ Khách và 2 người ưu tiên đánh chung' : 'Choose 4 Wayfarers and a preferred pair';
    const count = h('legend');
    const rows = roster.map((id) => {
      const box = h('input', { type: 'checkbox', value: id, 'data-roster': id });
      const pick = h('input', {
        type: 'checkbox',
        value: id,
        'data-preferred': id,
        'aria-label': (vi ? 'Ưu tiên ' : 'Prefer ') + display(id),
      });
      box.addEventListener('change', () => {
        if (box.checked) {
          chosen.add(id);
          if (preferred.size < 2) preferred.add(id);
        } else {
          chosen.delete(id);
          preferred.delete(id);
        }
        refresh();
      });
      pick.addEventListener('change', () => {
        if (pick.checked) preferred.add(id);
        else preferred.delete(id);
        refresh();
      });
      return { id, box, pick };
    });
    function refresh() {
      count.textContent =
        (vi ? 'Đội ' : 'Party ') +
        String(chosen.size) +
        '/4  |  ' +
        (vi ? 'Đánh chung ' : 'Joint ') +
        String(preferred.size) +
        '/2';
      for (const { id, box, pick } of rows) {
        box.checked = chosen.has(id);
        box.disabled = !box.checked && chosen.size >= 4;
        pick.checked = preferred.has(id);
        pick.disabled = !box.checked || (!pick.checked && preferred.size >= 2);
      }
    }
    refresh();
    const picks = rows.map(({ id, box, pick }) =>
      h(
        'div',
        { class: 'roster-pick' },
        h('label', {}, box, ' ' + display(id)),
        h('label', {}, pick, vi ? ' Ưu tiên' : ' Preferred'),
      ),
    );
    const ready = h(
      'button',
      {
        id: 'coop-ready',
        disabled: planning || !plan?.available,
        click: () => {
          if (chosen.size !== 4 || preferred.size !== 2) say(prompt);
          else void markReady(party, [...chosen]);
        },
      },
      vi ? 'Sẵn sàng' : 'Ready',
    );
    const supplies = Object.entries(pantry).map(([id, available]) => {
      const amount = h('input', {
        type: 'number',
        min: '0',
        max: String(available),
        value: String(packed.get(id) ?? 0),
        'data-supply': id,
        title: t('ui.sanctuary.in_stock', available),
      });
      amount.addEventListener('change', () => {
        packed.set(id, Math.min(available, Math.max(0, Math.floor(Number(amount.value) || 0))));
      });
      return h('label', {}, `${display(id)} `, amount);
    });
    const shared = plan?.canto?.status === 'ready' ? plan.canto.route : '';
    const boardRoute = prep && prep.party_id === party ? prep.route : '';
    const route = h(
      'select',
      { id: 'coop-route', disabled: planning || boardRoute !== '' },
      ...(boardRoute ? [boardRoute] : countPlayers > 2 ? routes.filter((id) => raidRoutes.has(id)) : routes).map((id) =>
        h('option', { value: id }, display(id)),
      ),
    );
    const tier = h(
      'select',
      { id: 'coop-tier', 'aria-label': t('ui.sanctuary.difficulty') },
      ...['easy', 'medium', 'hard', 'hell'].map((id) => h('option', { value: id }, t('ui.tier.' + id))),
    );
    if (plan && [...route.options].some((o) => o.value === plan?.scenario)) route.value = plan.scenario;
    tier.value = plan?.tier ?? 'easy';
    tier.disabled = planning;
    const updateTier = () => {
      tier.hidden = !raidRoutes.has(route.value);
      if (tier.hidden && !boardRoute) tier.value = 'easy';
    };
    const select = () => {
      updateTier();
      void choosePlan(party, route.value, tier.value, boardRoute ? (prep ?? undefined) : undefined);
    };
    route.addEventListener('change', select);
    tier.addEventListener('change', select);
    updateTier();
    const embark = h(
      'button',
      {
        id: 'coop-embark',
        disabled:
          planning ||
          !plan?.available ||
          readyAccounts.length !== countPlayers ||
          countPlayers < 2 ||
          (countPlayers > 2 && boardRoute !== '' && !raidRoutes.has(boardRoute)),
        click: () => void embarkTogether(party, route.value, tier.value),
      },
      t('ui.shared.embark_together'),
    );
    return h(
      'fieldset',
      { class: 'coop-ready' },
      count,
      plan ? conditions(plan, readyAccounts.length, countPlayers) : '',
      plan?.facts['objective'] !== 'rescue' && plan?.scenario === 'canto1:tide_eye_matriarch'
        ? h(
            'small',
            { class: 'cave-objective' },
            vi
              ? 'Theo một trong hai ngả triều tới hồ. Hạ Mẹ Mắt Triều, hoàn thành mục tiêu rồi rút trọn vẹn.'
              : 'Follow either tide channel to the pool. Defeat the Matriarch, finish the objective and fully extract.',
          )
        : null,
      plan?.facts['objective'] === 'rescue'
        ? h(
            'small',
            {},
            vi
              ? 'Thắng một trận để tìm thẻ đồng rồi rút an toàn. Chuyến cứu hộ không thay đổi Canto.'
              : 'Win a battle to find the tag and extract safely. Rescue does not advance the Canto.',
          )
        : plan
          ? cantoPaper(
              plan,
              (id) => name(id, snap?.you ?? ''),
              leader && shared ? () => void choosePlan(party, shared, plan?.tier ?? 'easy') : undefined,
            )
          : '',
      h('small', {}, prompt),
      ...picks,
      h('p', {}, t('ui.sanctuary.supplies')),
      ...(supplies.length ? supplies : [h('p', { class: 'muted' }, t('ui.sanctuary.no_supplies'))]),
      ready,
      ...(leader ? [route, tier, embark] : []),
      leader && countPlayers < 8 && plan?.available
        ? h(
            'button',
            { id: 'recruit-party', click: () => void recruit(party) },
            vi ? 'Đăng tuyển 30 phút' : 'Recruit for 30 min',
          )
        : '',
      ...(boardRoute && leader
        ? [
            h(
              'button',
              {
                id: 'cancel-preparation',
                click: () => {
                  void choosePlan(party, route.value, tier.value);
                },
              },
              t('ui.quest_board.cancel_preparation'),
            ),
          ]
        : []),
    );
  }

  async function recruit(party: string) {
    if (!plan || planning) return;
    const route = plan.scenario;
    const title = display(route);
    const result = await call(api, 'POST', '/sanctuary/quest-board/v1/posts', signal, {
      kind: 'recruitment',
      audience: 'public',
      party_id: party,
      subject_id: route,
      expires_at: new Date(Date.now() + 1800000).toISOString(),
      content: {
        en: {
          title,
          summary: 'Party #' + party + ' seeks Wayfarers',
          body: 'Apply for a seat. After leader approval you have two minutes to join. Review the current mission before readying.',
        },
        vi: {
          title,
          summary: 'Tổ đội #' + party + ' tìm Lữ Khách',
          body: 'Xin vào đội. Khi trưởng nhóm duyệt, bạn có hai phút để nhận chỗ. Kiểm tra nhiệm vụ trước khi xác nhận.',
        },
      },
    });
    if (result.ok)
      say(
        currentLocale() === 'vi'
          ? 'Đã đăng tin. Mở bảng nhiệm vụ để duyệt đơn.'
          : 'Posted. Open the Quest Board to review applicants.',
      );
    else refused(result.failure);
  }

  async function markReady(party: string, chosen: string[]): Promise<void> {
    const loadout = [...packed].filter(([, n]) => n > 0).map(([id, quantity]) => ({ id, quantity }));
    if (!plan || planning) return;
    serial++;
    const result = await coop.ready(api, party, chosen, [...preferred], loadout, plan.revision, signal);
    if (signal.aborted) return;
    if (!result.ok) {
      refused(result.failure);
      await resume();
    } else if (result.value.status === 'forming') {
      applyLobby(result.value);
      say(t('ui.coop.ready'));
    }
    document.body.dataset['coopReady'] =
      result.ok && result.value.status === 'forming' ? String(result.value.ready_accounts.length) : '';
  }

  async function embarkTogether(party: string, scenario: string, tier: string): Promise<void> {
    // ranked_combat.gd _embark: a paper prepared for another (or no longer forming) party must be reopened.
    if (prep && prep.party_id !== party) {
      prep = null;
      say(t('ui.quest_board.party_changed'));
      redrawSocial();
      return;
    }
    const paper = prep ? { quest_paper_id: prep.paper_id, party_revision: prep.party_revision } : undefined;
    const result = await coop.embark(api, party, scenario, signal, paper, tier);
    if (result.ok) prep = null;
    if (signal.aborted) return;
    if (result.ok) playCoop(result.value);
    else if (result.failure.kind === 'unknown_outcome')
      await resume(); // the embark may have applied: read, never resend
    else {
      refused(result.failure);
      await resume();
    }
  }

  // _resume_coop: an embarked party (or a reload during a run) continues the run the service holds.
  async function resume(): Promise<void> {
    if (playing || planning || syncing) return;
    syncing = true;
    const ticket = serial;
    const current = await coop.current(api, signal);
    syncing = false;
    if (ticket !== serial) return;
    if (signal.aborted || running()) return;
    if (current.ok && current.value.status === 'expedition') playCoop(current.value);
    else if (current.ok && current.value.status === 'forming') {
      applyLobby(current.value);
    }
  }

  async function playSolo(session: string, start?: { plan: Preparation; tier: string; ids: string[] }) {
    if (playing || signal.aborted) return;
    playing = true;
    const life = new AbortController();
    signal.addEventListener('abort', () => life.abort(), { once: true });
    const driver = soloTransport(api, life.signal, session);
    const initial = start
      ? await driver.send(
          { type: 'start_run', scenario_id: start.plan.route, party_ids: start.ids, tier: start.tier },
          start.plan.paper_id,
        )
      : await driver.resume();
    if (!initial.view || life.signal.aborted) {
      playing = false;
      life.abort();
      say(initial.error?.reason ?? initial.code ?? t('ui.quest_board.paper_unavailable'));
      return;
    }
    town.hidden = true;
    streetNotes?.close();
    const report = async () => {
      const label = await contractLine(api, life.signal, session);
      if (label && !life.signal.aborted) turn.textContent = label;
    };
    void report();
    watchRegion(api, region, life.signal);
    playExpedition(
      {
        body: runBox,
        signal: life.signal,
        notesOwner: snap?.you ?? 'online',
        cleared: journal.cleared,
        legacy: (id) => openLegacy(api, life.signal, roster, id),
        say,
        presentation: driver.presentation,
        async send(cmd) {
          const reply = await driver.send(cmd);
          if (reply.view?.['settlement']) void report();
          return reply;
        },
        done() {
          life.abort();
          playing = false;
          turn.textContent = '';
          runBox.replaceChildren();
          town.hidden = false;
          void refresh();
          void company(api, signal).then((r) => {
            if (r.ok)
              roster = list(r.value['roster'])
                .filter((m) => m['status'] === 'ready')
                .map((m) => text(m['id']));
          });
        },
      },
      initial,
      true,
    );
  }

  function playCoop(first: CoopRun): void {
    streetNotes?.close();
    playing = true;
    town.hidden = true;
    turn.before(chat.root);
    chat.root.open = false;
    chat.update(first.account, snap?.party?.id ?? planParty, true);
    say(t('ui.shared.party_embarked'));
    void contractLine(api, signal).then((label) => {
      if (label && playing && !signal.aborted) say(label);
    });
    let at = first;
    const leave = new AbortController();
    signal.addEventListener('abort', () => leave.abort(), { once: true });
    watchRegion(api, region, leave.signal);
    const host = {
      body: runBox,
      notesOwner: first.account,
      cleared: journal.cleared,
      legacy: (id: string) => openLegacy(api, leave.signal, roster, id.replace(/^\d+:/, '')),
      crewName: (account: string) => name(account, at.account),
      async walk(pose: import('../../render/dungeon').WalkingPose) {
        const result = await api.request({
          method: 'POST',
          path: '/coop/v1/expeditions/' + at.expedition_id + '/position',
          body: pose,
          signal: leave.signal,
          parse: (body) => body as Partial<import('../../render/dungeon').WalkingPose>,
        });
        return result.ok ? result.value : {};
      },
      async presentation(revision: number, skill = '', target = ''): Promise<Record<string, unknown>> {
        const params = new URLSearchParams({ revision: String(revision) });
        if (skill && target) {
          params.set('skill', skill);
          params.set('target', target);
        }
        const r = await api.request({
          method: 'GET',
          path: '/coop/v1/expeditions/' + at.expedition_id + '/presentation/v1?' + params.toString(),
          signal: leave.signal,
          parse: (body) => (body as { metadata?: Record<string, unknown> }).metadata ?? {},
        });
        return r.ok ? r.value : {};
      },
      signal: leave.signal,
      say,
      async send(command: Record<string, unknown>): Promise<Reply> {
        const start = at;
        let result = await coop.send(api, start, command, leave.signal);
        // Concurrent strikes may race for the same revision. Only an explicit rejection
        // proves that this press was not applied. Never repeat a lost response.
        if (
          !result.ok &&
          ['stale_revision', 'coop_stale_revision'].includes(failureCode(result.failure)) &&
          command['type'] === 'mine' &&
          command['x'] !== undefined
        ) {
          const latest = await coop.view(api, start.expedition_id, leave.signal);
          if (
            latest.ok &&
            latest.value.view['type'] === 'exploration' &&
            latest.value.view['room_id'] === start.view['room_id']
          ) {
            const data = latest.value.view['expedition'] as import('../../play/room').RoomView;
            const same = data.dust_veins?.find((v) => v.id === command['deposit_id']);
            if (same && same.strikes < 8) result = await coop.send(api, latest.value, command, leave.signal);
          }
        }
        if (result.ok) {
          at = result.value;
          const warning = at.bounty_warning;
          if (warning) warn(command, warning.confirmation);
          return coopReply(at);
        }
        // A lost reply or a stale window: read the run, never resend. A newer revision means the command (or the
        // partner's) applied; it is shown as the answer. Otherwise the refusal is shown over the fresh view.
        const fresh = await coop.view(api, at.expedition_id, leave.signal);
        if (fresh.ok && fresh.value.revision > at.revision) {
          at = fresh.value;
          return coopReply(at);
        }
        if (fresh.ok) at = fresh.value;
        return { type: 'error', code: failureCode(result.failure) };
      },
      done() {
        leave.abort();
        playing = false;
        runBox.replaceChildren();
        assist.replaceChildren();
        delete assist.dataset['kinds'];
        turn.textContent = '';
        town.hidden = false;
        showStories(first.account);
        void journal.refresh();
        streetBox.append(chat.root);
        chat.root.open = true;
        entering = true;
        sent = null;
        audio().place('sanctuary');
        // shared_sanctuary.gd open(): back from a party run, the party is left.
        void street.enter(api, signal).then(async (r) => {
          if (accept(r)?.party?.status === 'embarked') await act('/parties/current/leave');
          entering = false;
        });
      },
    };
    // ranked_combat.gd: leaving a partner in danger needs a second, explicit confirmation.
    function warn(command: Record<string, unknown>, confirmation: string): void {
      say(t('ui.bounty.warning'));
      assist.replaceChildren(
        h('strong', {}, t('ui.bounty.warning_title')),
        h(
          'button',
          {
            id: 'confirm-exit',
            click: () => {
              assist.replaceChildren();
              void coop.send(api, at, { ...command, bounty_confirmation: confirmation }, leave.signal).then((r) => {
                if (r.ok) {
                  at = r.value;
                  if (at.view['type'] === 'combat' || at.view['ending'])
                    document.querySelector<HTMLDialogElement>('#legacy')?.close();
                  play.offer(coopReply(at));
                } else say(t('ui.shared.refused', failureCode(r.failure)));
              });
            },
          },
          t('ui.bounty.confirm_exit'),
        ),
        h('button', { click: () => assist.replaceChildren() }, t('ui.common.back')),
      );
    }
    const showAssist = () => {
      if (assist.querySelector('#confirm-exit')) return;
      if (at.assistance_available !== true) {
        assist.replaceChildren();
        return;
      }
      const kinds = ['request', 'withdraw', ...(at.extraction_offer ? ['agree'] : [])];
      const key = kinds.join();
      if (assist.dataset['kinds'] === key) return;
      assist.dataset['kinds'] = key;
      assist.replaceChildren(
        ...kinds.map((kind) =>
          h(
            'button',
            {
              'data-assist': kind,
              click: () =>
                void assistance(api, at, kind, leave.signal).then((r) => {
                  if (!r.ok) say(t('ui.bounty.unavailable'));
                }),
            },
            t(`ui.bounty.assist_${kind}`),
          ),
        ),
      );
    };
    const play: ExpeditionPlay = playExpedition(host, coopReply(first), true);
    const showTurn = () => {
      if (at.decision_id === undefined) {
        turn.textContent = '';
        delete turn.dataset['owner'];
        return;
      }
      const mine = at.turn_owner === at.account;
      turn.dataset['owner'] = mine ? 'you' : 'peer';
      turn.textContent = t(
        'ui.coop.timer',
        t(mine ? 'ui.coop.your_turn' : 'ui.coop.peer_turn'),
        Math.ceil((at.remaining_ms ?? 0) / 1000),
      );
    };
    showTurn();
    showAssist();
    const poll = async () => {
      const result = await coop.view(api, at.expedition_id, leave.signal);
      if (leave.signal.aborted) return;
      play.connection?.(result.ok);
      if (result.ok && result.value.revision >= at.revision) {
        at = result.value;
        play.offer(coopReply(at));
      }
      showTurn();
      showAssist();
      setTimeout(() => void poll(), POLL_MS);
    };
    setTimeout(() => void poll(), POLL_MS);
  }

  // The street: walk locally, send the position every tick, reconcile with the accepted one (_sync).
  async function sync(): Promise<void> {
    if (inFlight || playing || signal.aborted || !sent) return;
    inFlight = true;
    const at = { x: Math.round(pos.x), y: Math.round(pos.y) };
    const moved = at.x !== sent.x || at.y !== sent.y;
    let result: Result<Street>;
    if (moved) {
      seq++;
      result = await street.move(api, seq, at.x, at.y, signal);
      if (!result.ok && result.failure.kind === 'rejected' && result.failure.code === 'not_in_sanctuary')
        result = await street.get(api, signal);
    } else result = await street.get(api, signal);
    const view = accept(result); // an aborted call comes back as a failure
    if (view) {
      const own = view.players.find((p) => p.account === view.you);
      if (!own) {
        entering = true;
        accept(await street.enter(api, signal));
        entering = false;
      } else if (moved && own.seq === seq) {
        sent = { x: own.x, y: own.y };
        // Reconcile only the part the service refused; walking went on while the move was in flight.
        pos = { x: pos.x + (own.x - at.x), y: pos.y + (own.y - at.y) };
      }
    }
    inFlight = false;
  }

  const context = canvas.getContext('2d');
  const district = maps.find((m) => m.id === 'z4');
  if (!district) throw new Error('Missing Sanctuary map');
  const townScene = landscape(canvas);
  townScene.load(district);
  const guest = new Image();
  guest.src = '/world/actors/awakened.png';
  let facing = 0,
    steps = 0;
  let last = performance.now();
  const frame = (now: number) => {
    if (signal.aborted) return;
    const dt = Math.min(0.05, (now - last) / 1000);
    last = now;
    if (snap && !playing && !service) {
      // The bound walk actions (Settings > Controls); focus in a form field is not walking.
      // Typing in a form field, or the region map over the street, is not walking.
      const typing =
        streetNotes?.open() ||
        document.activeElement instanceof HTMLInputElement ||
        document.activeElement instanceof HTMLSelectElement ||
        document.querySelector('#region-map, #quest-board, #legacy, #board-solo') !== null;
      const dx = typing ? 0 : (pressed('walk_right') ? 1 : 0) - (pressed('walk_left') ? 1 : 0);
      const dy = typing ? 0 : (pressed('walk_down') ? 1 : 0) - (pressed('walk_up') ? 1 : 0);
      const length = Math.hypot(dx, dy);
      if (length > 0) {
        const speed = (pressed('walk_run') ? RUN : WALK) * dt;
        facing = (Math.round((Math.atan2(dx, dy) * 4) / Math.PI) + 8) % 8;
        steps += speed;
        pos = {
          x: Math.min(snap.area.width, Math.max(0, pos.x + (dx / length) * speed)),
          y: Math.min(snap.area.height, Math.max(0, pos.y + (dy / length) * speed)),
        };
      }
      canvas.dataset['x'] = String(Math.round(pos.x));
      canvas.dataset['y'] = String(Math.round(pos.y));
      draw(dt, length > 0);
    }
    requestAnimationFrame(frame);
  };

  function draw(dt: number, moving: boolean): void {
    if (!context || !snap || document.hidden) return;
    // The shared service uses a rectangular street. Project its coordinates on
    // the open paving east of the well for both the player and remote avatars.
    const { width, height } = snap.area;
    const pavement = (p: { x: number; y: number }) => ({
      x: Math.round(706 + (p.x * 400) / width),
      y: Math.round(410 + (p.y * 74) / height),
    });
    const here = pavement(pos);
    townScene.draw(here, facing, steps, moving, dt, false, true, !getSetting('flicker_reduction'));
    context.save();
    context.font = 'bold 10px sans-serif';
    context.textAlign = 'center';
    context.lineWidth = 3;
    context.strokeStyle = '#090909';
    const caption = (x: number, y: number, label: string, colour: string) => {
      context.fillStyle = colour;
      context.strokeText(label, x, y);
      context.fillText(label, x, y);
    };
    sprites.clear();
    let level = 0;
    for (const [account, p] of peers) {
      const { x, y } = pavement(p);
      const point = context.getTransform().transformPoint({ x, y });
      sprites.set(account, { x: point.x, y: point.y });
      if (guest.naturalWidth && Math.hypot(x - here.x, y - here.y) > 12)
        context.drawImage(guest, 0, 0, 64, 64, x - 32, y - 59, 64, 64);
      caption(x, y - 76 - 12 * (level++ % 3), name(account, snap.you), '#e4e3d8');
    }
    caption(here.x, here.y - 62, t('ui.shared.you'), '#f7ca71');
    context.restore();
  }

  const entry = await street.enter(api, signal);
  const first = signal.aborted ? null : accept(entry);
  if (!first) return;
  void journal.refresh();
  const [hub, current] = await Promise.all([company(api, signal), coop.current(api, signal)]);
  if (signal.aborted) return;
  if (hub.ok) {
    const list = Array.isArray(hub.value['roster']) ? (hub.value['roster'] as { id: string; status: string }[]) : [];
    roster = list.filter((m) => m.status === 'ready').map((m) => m.id);
  }
  if (current.ok && current.value.status === 'forming') {
    applyLobby(current.value);
    for (const id of current.value.roster) if (roster.includes(id)) chosen.add(id);
    for (const id of current.value.preferred) if (chosen.has(id)) preferred.add(id);
  }
  entering = false;
  if (current.ok && current.value.status === 'expedition') playCoop(current.value);
  // shared_sanctuary.gd open(): an embarked party seen on entry is the one coming back, so it is left.
  else if (first.party?.status === 'embarked') await act('/parties/current/leave');
  else {
    present(first);
    if (!first.party) {
      const pending = await activeWrit(api, signal);
      const session = text(pending?.['session']);
      if (session.startsWith('writ-')) await playSolo(session);
    }
  }
  let reading = false;
  async function seatNotices() {
    if (reading || playing || snap?.party) {
      if (snap?.party) applications.replaceChildren();
      return;
    }
    reading = true;
    const response = await call(api, 'GET', '/sanctuary/quest-board/v1/applications', signal);
    reading = false;
    if (!response.ok || signal.aborted || running() || snap?.party) return;
    const vi = currentLocale() === 'vi';
    const rows = list(response.value['applications'])
      .filter((row) => ['pending', 'full', 'held', 'rejected'].includes(text(row['status'])))
      .slice(0, 4);
    const lines = rows.map((row) => {
      const state = text(row['status']),
        id = text(row['id']);
      const title = text(row[vi ? 'title_vi' : 'title']) || text(row['title']);
      const note = state === 'full' ? t('ui.quest_board.full') : t('ui.quest_board.state_' + state);
      const confirm = async () => {
        const result = await call(api, 'POST', '/sanctuary/quest-board/v1/applications/' + id + '/confirm', signal);
        if (result.ok) await refresh();
        else refused(result.failure);
        void seatNotices();
      };
      return h(
        'div',
        {},
        title + ' — ' + note,
        state === 'held' ? h('button', { click: () => void confirm() }, t('ui.quest_board.confirm_seat')) : '',
      );
    });
    const signature = JSON.stringify(lines.map((line) => line.textContent));
    if (applications.dataset['stamp'] !== signature || !applications.childElementCount) {
      applications.dataset['stamp'] = signature;
      applications.replaceChildren(...lines);
    }
  }
  void seatNotices();
  const alerts = setInterval(() => void seatNotices(), 2500);
  signal.addEventListener('abort', () => clearInterval(alerts), { once: true });
  const lobbyPoll = setInterval(() => {
    if (!playing && snap?.party?.status === 'forming') void resume();
  }, 1500);
  signal.addEventListener('abort', () => clearInterval(lobbyPoll), { once: true });
  const ticker = setInterval(() => void sync(), TICK_MS);
  signal.addEventListener('abort', () => clearInterval(ticker), { once: true });
  requestAnimationFrame(frame);
};

export default screen;
