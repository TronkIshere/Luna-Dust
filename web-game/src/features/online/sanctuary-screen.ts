// The shared Sanctuary street and co-op (#449), ported from shared_sanctuary.gd and the co-op half of
// ranked_combat.gd (_ready_coop, _start_cooperative, _resume_coop, _coop_command, _poll_coop). The service owns
// presence, invitations, parties and the co-op run; this page shows its snapshots and sends one write at a time.
// shortcut: the street is a plain plane with markers, not the sanctuary.tscn map art; the art pass replaces it.
import { audio } from '../../render/audio';
import { playExpedition, type ExpeditionPlay } from '../../play/expedition';
import type { Reply } from '../../local/session';
import type { Failure, Result } from '../../shared/api';
import { h } from '../../shared/dom';
import { display, t } from '../../shared/i18n';
import { claimWalking, matches, onAction, pressed } from '../../shared/input';
import type { Screen } from '../../shared/screen';
import { assistance, company, coop, street, type CoopRun, type Street } from './api';
import { bountiesPanel, call, recoveryPanel, record, tradePanel, type Panel } from './services';
import { forgePanel, hostedBoard, marketPanel, provisionsPanel } from './town';
import { friendsPanel } from './friends';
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

const screen: Screen = async ({ root, signal, api, go, announce }) => {
  if (!api.signedIn) {
    go('sign-in', 'sanctuary');
    return;
  }
  audio().place('sanctuary');
  const notice = h('p', { id: 'notice', class: 'notice', role: 'status' }, t('ui.shared.solo'));
  const canvas = h('canvas', { id: 'street', class: 'street', width: '384', height: '224', 'aria-hidden': 'true' });
  const players = h('ul', { id: 'players', class: 'players', 'aria-label': t('ui.shared.players') });
  const social = h('div', { id: 'social', class: 'social' });
  const services = h('div', { class: 'services' });
  const town = h('div', { class: 'town', id: 'town' }, canvas, h('aside', {}, players, social, services));
  const assist = h('div', { id: 'coop-assist', class: 'coop-assist' });
  const turn = h('p', { id: 'coop-turn', class: 'coop-turn', role: 'status' });
  const runBox = h('div', { id: 'coop-run' });
  const back = h('button', { click: () => go('guild') }, t('ui.common.back'));
  root.append(h('div', { class: 'online' }, h('h1', {}, t('ui.shared.tab')), notice, town, turn, assist, runBox, back));
  const say = (text: string) => {
    notice.textContent = text;
    announce(text);
  };
  const refused = (failure: Failure) =>
    say(
      failure.kind === 'update_required' ? t('ui.error.update_required') : t('ui.shared.refused', failureCode(failure)),
    );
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
  // ranked_combat.gd _refresh_provisions and _setup_supplies: the personal supplies a Wayfarer pair packs (≤ 16 each).
  let pantry: Record<string, number> = {};
  const packed = new Map<string, number>();
  // A Quest Board paper prepared for this party (quest_preparation): it locks the route and rides on Embark.
  let prep: Preparation | null = null;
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
          openQuestBoard(root, hostedBoard(api, signal), signal, (chosenPaper) => {
            prep = chosenPaper;
            say(t(chosenPaper.party_id ? 'ui.quest_board.prep_party' : 'ui.quest_board.prep_solo'));
            redrawSocial();
          });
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
      { id: 'open-region-map', click: () => openRegionMap(root, 'canto1:z4_poor_quarter', signal) },
      t('ui.region_map.open'),
    ),
  );

  signal.addEventListener('abort', () => void street.leave(api), { once: true });
  void loadPantry();
  claimWalking(signal);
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
  onAction('ui_cancel', () => (playing ? undefined : go('guild')), signal);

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
    snap = view;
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

  function drawSocial(view: Street): void {
    const you = view.you;
    const party = view.party;
    players.replaceChildren(
      ...view.players.map((p) =>
        h(
          'li',
          { 'data-account': p.account, ...(p.friend ? { 'data-friend': '' } : {}) },
          p.friend ? `★ ${name(p.account, you)}` : name(p.account, you),
          p.account !== you && party === null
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
      rows.push(h('p', { id: 'party' }, t('ui.shared.party', party.members.map((m) => name(m, you)).join(', '))));
      if (party.status === 'forming') rows.push(readyForm(party.id, party.leader === you));
      rows.push(
        h('button', { id: 'leave-party', click: () => void act('/parties/current/leave') }, t('ui.shared.leave_party')),
      );
    }
    social.replaceChildren(...rows);
  }

  // _open_coop_roster and _ready_coop: two Wayfarers from the online company, then the leader embarks.
  function readyForm(party: string, leader: boolean): HTMLElement {
    // The choice lives outside the panel: a street snapshot may redraw it while the player is choosing.
    const picks = roster.map((id) => {
      const box = h('input', { type: 'checkbox', value: id, 'data-roster': id });
      box.checked = chosen.has(id);
      box.addEventListener('change', () => {
        if (box.checked) chosen.add(id);
        else chosen.delete(id);
      });
      return h('label', {}, box, ` ${display(id)}`);
    });
    const ready = h(
      'button',
      {
        id: 'coop-ready',
        click: () => {
          if (chosen.size !== 2) say(t('ui.coop.two_members'));
          else void markReady(party, [...chosen]);
        },
      },
      t('ui.coop.choose'),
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
    const boardRoute = prep && prep.party_id === party ? prep.route : '';
    const route = h(
      'select',
      { id: 'coop-route', disabled: boardRoute !== '' },
      ...(boardRoute ? [boardRoute] : routes).map((id) => h('option', { value: id }, display(id))),
    );
    const embark = h(
      'button',
      { id: 'coop-embark', click: () => void embarkTogether(party, route.value) },
      t('ui.shared.embark_together'),
    );
    return h(
      'fieldset',
      { class: 'coop-ready' },
      h('legend', {}, t('ui.coop.choose')),
      ...picks,
      h('p', {}, t('ui.sanctuary.supplies')),
      ...(supplies.length ? supplies : [h('p', { class: 'muted' }, t('ui.sanctuary.no_supplies'))]),
      ready,
      ...(leader ? [route, embark] : []),
      ...(boardRoute
        ? [
            h(
              'button',
              {
                id: 'cancel-preparation',
                click: () => {
                  prep = null;
                  redrawSocial();
                },
              },
              t('ui.quest_board.cancel_preparation'),
            ),
          ]
        : []),
    );
  }

  async function markReady(party: string, chosen: string[]): Promise<void> {
    const loadout = [...packed].filter(([, n]) => n > 0).map(([id, quantity]) => ({ id, quantity }));
    const result = await coop.ready(api, party, chosen, loadout, signal);
    if (signal.aborted) return;
    if (!result.ok) refused(result.failure);
    else say(t('ui.coop.ready'));
    document.body.dataset['coopReady'] =
      result.ok && result.value.status === 'forming' ? String(result.value.ready_accounts.length) : '';
  }

  async function embarkTogether(party: string, scenario: string): Promise<void> {
    // ranked_combat.gd _embark: a paper prepared for another (or no longer forming) party must be reopened.
    if (prep && prep.party_id !== party) {
      prep = null;
      say(t('ui.quest_board.party_changed'));
      redrawSocial();
      return;
    }
    const paper = prep ? { quest_paper_id: prep.paper_id, party_revision: prep.party_revision } : undefined;
    const result = await coop.embark(api, party, scenario, signal, paper);
    if (result.ok) prep = null;
    if (signal.aborted) return;
    if (result.ok) playCoop(result.value);
    else if (result.failure.kind === 'unknown_outcome')
      await resume(); // the embark may have applied: read, never resend
    else refused(result.failure);
  }

  // _resume_coop: an embarked party (or a reload during a run) continues the run the service holds.
  async function resume(): Promise<void> {
    if (playing) return;
    const current = await coop.current(api, signal);
    if (signal.aborted || running()) return;
    if (current.ok && current.value.status === 'expedition') playCoop(current.value);
    else if (current.ok && current.value.status === 'forming') {
      routes = [...current.value.routes];
      if (snap) present(snap);
    }
  }

  function playCoop(first: CoopRun): void {
    playing = true;
    town.hidden = true;
    say(t('ui.shared.party_embarked'));
    let at = first;
    const leave = new AbortController();
    signal.addEventListener('abort', () => leave.abort(), { once: true });
    const host = {
      body: runBox,
      signal: leave.signal,
      say,
      async send(command: Record<string, unknown>): Promise<Reply> {
        const result = await coop.send(api, at, command, leave.signal);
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
  let last = performance.now();
  const frame = (now: number) => {
    if (signal.aborted) return;
    const dt = Math.min(0.05, (now - last) / 1000);
    last = now;
    if (snap && !playing && !service) {
      // The bound walk actions (Settings > Controls); focus in a form field is not walking.
      // Typing in a form field, or the region map over the street, is not walking.
      const typing =
        document.activeElement instanceof HTMLInputElement ||
        document.activeElement instanceof HTMLSelectElement ||
        document.querySelector('#region-map, #quest-board') !== null;
      const dx = typing ? 0 : (pressed('walk_right') ? 1 : 0) - (pressed('walk_left') ? 1 : 0);
      const dy = typing ? 0 : (pressed('walk_down') ? 1 : 0) - (pressed('walk_up') ? 1 : 0);
      const length = Math.hypot(dx, dy);
      if (length > 0) {
        const speed = (pressed('walk_run') ? RUN : WALK) * dt;
        pos = {
          x: Math.min(snap.area.width, Math.max(0, pos.x + (dx / length) * speed)),
          y: Math.min(snap.area.height, Math.max(0, pos.y + (dy / length) * speed)),
        };
      }
      canvas.dataset['x'] = String(Math.round(pos.x));
      canvas.dataset['y'] = String(Math.round(pos.y));
      draw();
    }
    requestAnimationFrame(frame);
  };

  function draw(): void {
    if (!context || !snap) return;
    context.fillStyle = '#2b2620';
    context.fillRect(0, 0, canvas.width, canvas.height);
    context.strokeStyle = '#3b342b';
    for (let x = 0; x <= canvas.width; x += 32) context.strokeRect(x, 0, 32, canvas.height);
    context.font = '8px sans-serif';
    context.textAlign = 'center';
    // Your label sits under your marker and the others' above theirs, so two players side by side stay readable.
    const marker = (x: number, y: number, colour: string, label: string, below = false) => {
      context.fillStyle = colour;
      context.beginPath();
      context.arc(x, y, 5, 0, Math.PI * 2);
      context.fill();
      context.fillStyle = '#e8dcc0';
      context.fillText(label, x, below ? y + 15 : y - 8);
    };
    for (const [account, p] of peers) marker(p.x, p.y, '#8fa3a8', name(account, snap.you));
    marker(pos.x, pos.y, '#d2a04a', t('ui.shared.you'), true);
  }

  const entry = await street.enter(api, signal);
  const first = signal.aborted ? null : accept(entry);
  if (!first) return;
  const [hub, current] = await Promise.all([company(api, signal), coop.current(api, signal)]);
  if (signal.aborted) return;
  if (hub.ok) {
    const list = Array.isArray(hub.value['roster']) ? (hub.value['roster'] as { id: string; status: string }[]) : [];
    roster = list.filter((m) => m.status === 'ready').map((m) => m.id);
  }
  if (current.ok && current.value.status === 'forming') routes = [...current.value.routes];
  entering = false;
  if (current.ok && current.value.status === 'expedition') playCoop(current.value);
  // shared_sanctuary.gd open(): an embarked party seen on entry is the one coming back, so it is left.
  else if (first.party?.status === 'embarked') await act('/parties/current/leave');
  else present(first);
  const ticker = setInterval(() => void sync(), TICK_MS);
  signal.addEventListener('abort', () => clearInterval(ticker), { once: true });
  requestAnimationFrame(frame);
};

export default screen;
