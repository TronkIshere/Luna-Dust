// Simulated players for the load test (#521). Each player is an independent client that calls the service at the
// web client's own rate (web-game/src/features/online), plays whole expeditions and sometimes drops its connection.
// The mix, duration and network levels come from run.py. Progress goes to stdout as JSON lines, the result to /result.json.
// Usage: node players.mjs <base-url> '<config json>'
import { writeFileSync } from 'node:fs';
import { setTimeout as sleep } from 'node:timers/promises';

const [BASE, RAW] = process.argv.slice(2);
/** crews: party sizes, solo and street: player counts, phases: [{name, ms, loss, seconds}], seed, rampSeconds, quick. */
const CONFIG = JSON.parse(RAW);
const ROUTES = ['canto1:root_mother', 'canto1:moonwatch_beast', 'canto1:tide_eye_matriarch', 'canto1:tidewarden'];
const TIERS = ['easy', 'medium', 'hard', 'hell'];
const HEROES = ['knight_1', 'rogue_2', 'barber_surgeon_3', 'dustreader_4'];
const VERSIONS = { contract: 'v2', rules: 'p3', content: 'p3' };
const PASSWORD = 'correct horse battery';
// The web client's cadence: co-op view, region watch, partner position, street tick, chat, seat notices.
const QUICK = CONFIG.quick ?? 1; // below 1 the players think and poll faster: only to check the players themselves
const POLL = 600 * QUICK, REGION = 1500, WALK = 170, STREET = 200, CHAT = 2000, NOTICES = 2500;
const TIMEOUT = 5000, ATTEMPTS = 4, BACKOFF = 250; // web-game/src/shared/api.ts

let state = CONFIG.seed ?? 1;
const random = () => {
  state = (state + 0x6d2b79f5) | 0;
  let t = Math.imul(state ^ (state >>> 15), 1 | state);
  t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
  return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
};
const between = (low, high) => low + random() * (high - low);
const pick = (list) => list[Math.floor(random() * list.length)];

let phase = 'warmup', stopping = false;
const say = (type, data) => process.stdout.write(JSON.stringify({ type, at: Date.now(), ...data }) + '\n');

// ---- measurements: one histogram per phase and name, 5 ms buckets, last bucket = 20 s or more ---------------------
const histograms = new Map(), counters = new Map(), errors = new Map();
function measure(name, ms, during = phase) {
  const key = `${during}|${name}`;
  let row = histograms.get(key);
  if (!row) histograms.set(key, (row = new Uint32Array(4001)));
  row[Math.min(4000, Math.max(0, Math.floor(ms / 5)))]++;
}
const count = (name, during = phase) => {
  const key = `${during}|${name}`;
  counters.set(key, (counters.get(key) ?? 0) + 1);
};
function problem(what, detail) {
  count('error');
  const row = errors.get(what) ?? { count: 0, sample: String(detail).slice(0, 3000), phase };
  row.count++;
  errors.set(what, row);
}
const seen = {}; // `${route}|${revision}` -> when each player already watching that region first saw the revision

class Player {
  constructor(role) { this.role = role; this.offline = false; }

  async signUp() {
    this.email = crypto.randomUUID() + '@example.test';
    this.street = 0;
    await this.call('register', 'POST', '/auth/register', { email: this.email, password: PASSWORD });
    await this.signIn();
    await this.call('street', 'POST', '/sanctuary/enter');
  }

  async signIn() {
    const { body } = await this.call('login', 'POST', '/auth/login', { email: this.email, password: PASSWORD });
    this.id = body.accountId;
    this.token = body.accessToken;
    this.refresh = body.refreshToken;
  }

  /** One call with the web client's timeout, resend and token-refresh rules. The clock covers every attempt. */
  async call(name, method, path, body, resend = true) {
    const key = crypto.randomUUID(), payload = body === undefined ? undefined : JSON.stringify(body);
    const began = Date.now(), during = phase;
    let refreshed = false;
    for (let attempt = 0; attempt < ATTEMPTS; attempt++) {
      if (attempt) { count('resend'); await sleep(BACKOFF * 2 ** (attempt - 1)); }
      const token = this.token;
      let status, text;
      try {
        const reply = await fetch(BASE + path, {
          method, body: payload, signal: AbortSignal.timeout(TIMEOUT),
          headers: { 'Content-Type': 'application/json', 'X-Content-Packs': 'core=1,canto1=1', 'Idempotency-Key': key,
            ...(token && !path.startsWith('/auth/') ? { Authorization: 'Bearer ' + token } : {}) },
        });
        status = reply.status;
        text = await reply.text();
      } catch (failure) {
        count(failure.name === 'TimeoutError' ? 'timeout' : 'network');
        if (resend) continue;
        return { status: 0 };
      }
      if (status === 401 && !refreshed && !path.startsWith('/auth/')) {
        refreshed = true;
        await this.renew(token);
        attempt--;
        continue;
      }
      let answer = null;
      try { answer = text ? JSON.parse(text) : null; } catch { problem('not json ' + name, text); }
      if (status >= 500) {
        problem(`${status} ${name}`, text);
        if (resend) continue;
      }
      if (status < 400) measure(name, Date.now() - began, during);
      else count(`refused ${name} ${answer?.code ?? status}`);
      return { status, body: answer, began };
    }
    problem('gave up ' + name, path);
    return { status: 0 };
  }

  /** Concurrent 401s share one refresh: the service revokes a reused token. */
  async renew(stale) {
    if (stale !== this.token) return;
    this.renewing ??= (async () => {
      const { status, body } = await this.call('refresh', 'POST', '/auth/refresh', { refreshToken: this.refresh });
      if (status === 200) { this.token = body.accessToken; this.refresh = body.refreshToken; }
      else await this.signIn();
      count('token refresh');
    })().finally(() => { this.renewing = undefined; });
    await this.renewing;
  }

  async every(ms, active, action) {
    await sleep(random() * ms);
    while (active()) {
      if (!this.offline) {
        try { await action(); } catch (failure) { problem('client ' + failure.message, failure.stack); }
      }
      await sleep(ms);
    }
  }

  async watchRegion() {
    const { status, body } = await this.call('region', 'GET', '/sanctuary/world/v1/run');
    if (status !== 200) return;
    const region = body.regions[0], now = Date.now();
    if (region && this.region?.route === region.route)
      for (let r = this.region.revision + 1; r <= region.revision; r++) (seen[`${region.route}|${r}`] ??= []).push(now);
    this.region = region;
  }
}

// ---- finding the way: the chart gives links between rooms; which exit leads where is learned by walking ------------
class Trail {
  constructor() { this.doors = new Map(); this.visited = new Set(); this.boss = false; }
  learn(from, exit, to) { if (from !== to) this.doors.set(from + ' ' + exit, to); }

  exit(view, wanted) {
    const here = view.room_id, exits = view.exits ?? [];
    this.visited.add(here);
    if (!exits.length) return undefined;
    const known = exits.map((exit) => [exit, this.doors.get(here + ' ' + exit)]);
    const next = this.towards(here, view.expedition.chart_links ?? [], wanted, exits);
    const direct = known.find(([, room]) => room && room === next);
    if (direct) return direct[0];
    const fresh = known.filter(([, room]) => !room);
    if (fresh.length) return pick(fresh)[0];
    const unseen = known.filter(([, room]) => !this.visited.has(room));
    return pick(unseen.length ? unseen : known)[0];
  }

  /** The first room on the shortest charted way to a wanted room. */
  towards(here, links, wanted, exits) {
    const near = new Map();
    const join = (a, b) => { if (!near.has(a)) near.set(a, new Set()); near.get(a).add(b); };
    for (const [a, b] of links) { join(a, b); join(b, a); }
    for (const [door, room] of this.doors) join(door.split(' ')[0], room);
    // A charted link whose every exit here is already known to lead elsewhere is locked for now.
    const reach = new Set(exits.map((exit) => this.doors.get(here + ' ' + exit)));
    const open = exits.some((exit) => !this.doors.has(here + ' ' + exit));
    const queue = [[here, undefined]], done = new Set([here]);
    for (const [room, first] of queue) {
      if (room !== here && wanted(room)) return first;
      for (const other of near.get(room) ?? []) {
        if (done.has(other) || (room === here && !open && !reach.has(other))) continue;
        done.add(other);
        queue.push([other, first ?? other]);
      }
    }
    return undefined;
  }

  goal() {
    if (!this.boss) return (room) => room === 'b1';
    const way = [...this.visited];
    return (room) => !way.includes(room) && /^[xb]/.test(room);
  }
}

function strike(view) {
  const foes = view.combatants.filter((c) => c.side === 'enemy' && !c.dead).map((c) => c.id);
  const options = view.actions.flatMap((skill) => skill.target_ids.filter((id) => foes.includes(id))
    .map((target_id) => ({ type: 'use_skill', skill_id: skill.skill_id, target_id })));
  return options.length ? pick(options) : { type: 'pass_turn' };
}

/** The next exploration command, or undefined to wait. `lead` decides the way; `crewHere` = everyone alive is here. */
function choose(view, trail, { lead, crewHere, leadRoom, spent }) {
  const room = view.expedition, actions = room.actions ?? [], well = room.well ?? {};
  trail.visited.add(view.room_id);
  if (view.room_id === 'b1' && room.feature !== 'encounter') trail.boss = true;
  if (well.loot?.open && !well.loot.choice) return { type: 'loot_vote', choice: pick(['greed', 'pass']) };
  const own = well.formation?.members.find((m) => m.self);
  if (own) {
    if (own.ready) return undefined;
    if (well.formation.can_confirm) return { type: 'formation_ready' };
    const spare = well.formation.members.find((m) => m.eligible.length > 1);
    if (well.formation.lead && spare && well.formation.members.length === 3) return { type: 'formation_extra', account: spare.account };
    return undefined;
  }
  if (spent && actions.includes('desperate_retreat')) return { type: 'desperate_retreat' };
  if (view.light < 40 && actions.includes('use_oil')) return { type: 'use_oil' };
  const member_id = (room.party.find((m) => m.hp > 0) ?? room.party[0])?.id;
  if (room.feature === 'encounter') {
    if (!lead && leadRoom !== view.room_id && actions.includes('approach')) return { type: 'approach', member_id, initiative: 'party' };
    if (!lead || !crewHere) return undefined;
    if (well.options?.includes('boss_ready')) return { type: 'boss_ready' };
    if (actions.includes('approach')) return { type: 'approach', member_id, initiative: 'party' };
  }
  if (trail.boss && actions.includes('extract') && !well.loot?.open) return { type: 'extract' };
  const vein = room.dust_veins?.find((v) => v.strikes < 8);
  if (vein && actions.includes('mine') && random() < 0.5) return { type: 'mine', deposit_id: vein.id };
  if (!actions.includes('move') || (lead && !crewHere)) return undefined;
  if (!lead && leadRoom === view.room_id) return undefined;
  const exit = trail.exit(view, lead || !leadRoom ? trail.goal() : (r) => r === leadRoom);
  if (!exit) return undefined;
  return { type: 'move', exit_id: exit, ...(room.ossuary_shift ? { ossuary_shift: room.ossuary_shift } : {}) };
}

/** A real player's pace: a fight turn takes 1-3 s, walking to the next door 2-5 s, a strike at a vein under 1 s. */
const pace = (command) => QUICK * (command.type === 'mine' ? between(400, 900)
  : command.type === 'use_skill' || command.type === 'pass_turn' ? between(1000, 3000)
    : command.type === 'move' ? between(2000, 5000) : between(800, 2500));

const combos = new Map(); // every route x difficulty x mode is taken in turn: 32 combinations
function nextTrip(mode) {
  const n = combos.get(mode) ?? 0;
  combos.set(mode, n + 1);
  return { route: ROUTES[n % 4], tier: TIERS[Math.floor(n / 4) % 4] };
}
const willing = (tier) => [...new Set([tier, ...TIERS.slice(0, TIERS.indexOf(tier)).reverse(), ...TIERS])];
const trips = {};
function ended(mode, trip, receipt) {
  const key = [mode, trip.route, trip.tier, receipt?.ending ?? 'unknown'].join('|');
  trips[key] = (trips[key] ?? 0) + 1;
  count('trip ' + (receipt?.ending ?? 'unknown'));
}

async function healthy(player) {
  const { body } = await player.call('query', 'POST', '/expeditions/queries', { type: 'query_request', request_id: 'home',
    session_id: 'home', versions: VERSIONS, query: { type: 'get_sanctuary' } });
  const ready = (body?.view?.roster ?? []).filter((h) => h.status === 'ready').map((h) => h.id);
  return HEROES.every((id) => ready.includes(id));
}

/** Drops the line for a while, signs in again and must find the same run at the same revision or later. */
async function reconnect(player, resume) {
  player.nextDrop ??= Date.now() + between(1, 10) * 60000;
  if (player.offline || Date.now() < player.nextDrop) return;
  player.nextDrop = Date.now() + between(5, 10) * 60000;
  player.offline = true;
  await sleep(between(3000, 10000));
  await player.signIn();
  player.region = undefined; // what happened while away is not an update that arrived late
  player.offline = false;
  await resume();
  count('reconnect');
}

// ---- a party of two to eight ----------------------------------------------------------------------------------------
class Crew {
  constructor(size) { this.players = Array.from({ length: size }, () => new Player('crew')); }

  async live() {
    await Promise.all(this.players.map((p) => p.signUp()));
    while (!stopping) {
      await this.trip();
      if (!stopping) await sleep(QUICK * between(2000, 6000));
    }
  }

  async gather() {
    const [host, ...guests] = this.players;
    let party;
    for (const guest of guests) {
      const invite = await host.call('party', 'POST', '/sanctuary/invitations', { to: guest.id });
      const joined = await guest.call('party', 'POST', `/sanctuary/invitations/${invite.body?.id}/accept`);
      if (joined.status !== 200) throw new Error('party not formed ' + JSON.stringify([invite.body, joined.body]));
      party = joined.body.id;
    }
    const lobby = `/coop/v1/parties/${party}`;
    const { body } = await host.call('lobby', 'GET', '/coop/v1/current');
    const plan = await host.call('party', 'POST', lobby + '/plan', { scenario_id: this.trip_.route, tier: this.trip_.tier });
    const revision = plan.body?.plan?.revision ?? body?.plan?.revision;
    await Promise.all(this.players.map((p) => p.call('party', 'POST', lobby + '/ready',
      { roster: HEROES, preferred: HEROES.slice(0, 2), plan_revision: revision })));
    return host.call('embark', 'POST', lobby + '/embark', { scenario_id: this.trip_.route, tier: this.trip_.tier });
  }

  /** A young company is refused on Hard and Hell, and a proud one on Easy: take the nearest tier it accepts. */
  async embark() {
    let run;
    for (const tier of willing(this.trip_.tier)) {
      this.trip_.tier = tier;
      try { run = await this.gather(); } catch (failure) { problem('gather', failure.message); }
      if (run?.status === 200) return run;
      for (const p of this.players) await p.call('party', 'POST', '/parties/current/leave');
      if (!/afraid|proud/.test(run?.body?.code)) break;
    }
    return run;
  }

  async trip() {
    const mode = this.players.length > 2 ? 'crew' + this.players.length : 'coop';
    this.trip_ = nextTrip(mode);
    this.trail = new Trail();
    this.commits = new Map();
    this.latest = new Map();
    this.began = Date.now();
    this.apart = undefined;
    this.moved = undefined; // the last time any command of this party was accepted
    for (let i = 0; i < this.players.length; i++) {
      const player = this.players[i];
      await player.call('street', 'POST', '/sanctuary/enter');
      if (!await healthy(player)) { count('new company'); await player.signUp(); }
    }
    const run = await this.embark();
    if (run?.status !== 200) {
      problem('embark', JSON.stringify(run?.body));
      return sleep(3000);
    }
    this.path = `/coop/v1/expeditions/${run.body.expedition_id}`;
    say('run', { mode, id: run.body.expedition_id, accounts: this.players.map((p) => p.id), ...this.trip_ });
    await Promise.all(this.players.map((p) => this.play(p)));
    if (!stopping) await Promise.all(this.players.map((p) => p.call('party', 'POST', '/parties/current/leave')));
  }

  /** Someone else's accepted command reached this player: from the moment it was sent to the moment it is on screen. */
  arrived(player, revision) {
    for (let r = (player.shown ?? 0) + 1; r <= revision; r++) {
      const commit = this.commits.get(r);
      if (commit && commit.by !== player) measure('peer update', Date.now() - commit.at, commit.during);
    }
    player.shown = Math.max(player.shown ?? 0, revision);
  }

  async play(player) {
    let over = false, nextAct = Date.now() + between(1000, 3000), planned;
    const active = () => !over && !stopping;
    player.shown = 0;
    const accept = (reply, missed = false) => {
      if (reply.status !== 200 || !reply.body?.view) return false;
      const { revision, view } = reply.body;
      const old = this.latest.get(player);
      if (old && revision < old.revision) return false; // an older poll answered late
      if (missed) player.shown = Math.max(player.shown, revision);
      this.arrived(player, revision);
      this.latest.set(player, reply.body);
      if (view.type === 'complete' && !over) {
        over = true;
        ended(this.players.length > 2 ? 'crew' + this.players.length : 'coop', this.trip_, view.settlement ?? view);
      }
      return true;
    };
    const poll = async () => {
      const before = player.shown;
      if (accept(await player.call('poll', 'GET', this.path)) && player.shown > before && !over)
        await player.call('presentation', 'GET', `${this.path}/presentation/v1?revision=${player.shown}`);
      if (!over) await act();
      if (!over) await reconnect(player, async () => {
        const again = await player.call('resume', 'GET', '/coop/v1/current');
        if (again.body?.status === 'expedition' && again.body.revision < player.shown) problem('lost progress', this.path);
        accept(again, true);
      });
    };
    const act = async () => {
      this.moved ??= Date.now();
      if (Date.now() - this.moved > 90000) { // a turn times out after 60 s, so nothing legal waits this long
        this.moved = Date.now();
        problem('party stuck', JSON.stringify({ path: this.path, ...this.trip_, trail: [...this.trail.visited].join(' '),
          boss: this.trail.boss, views: [...this.latest.values()].map(({ view: v, revision }) => ({ revision, type: v.type,
            room: v.room_id, exits: v.exits, light: v.light, feature: v.expedition?.feature, actions: v.expedition?.actions,
            well: v.expedition?.well && { ...v.expedition.well, crew: undefined } })) }));
      }
      if (Date.now() < nextAct) return;
      const now = this.latest.get(player);
      if (!now) return;
      const command = this.decide(player, now);
      if (!command) { planned = undefined; return; }
      if (planned !== command.type) { // think once about each new kind of step, then act on the newest view
        planned = command.type;
        nextAct = Date.now() + pace(command);
        return;
      }
      nextAct = Date.now() + pace(command);
      const fight = now.view.type === 'combat';
      const sent = Date.now();
      const reply = await player.call(fight ? 'command fight' : 'command explore', 'POST', this.path + (fight ? '/decide' : '/explore'),
        fight ? { encounter_id: now.encounter_id, decision_id: now.decision_id, action: command }
          : { revision: now.revision, action: command });
      if (reply.status !== 200) return;
      this.moved = Date.now();
      if (command.type === 'move') this.trail.learn(now.view.room_id, command.exit_id, reply.body.view.room_id);
      if (reply.body.revision > now.revision)
        this.commits.set(reply.body.revision, { by: player, at: sent, during: phase });
      accept(reply);
    };
    await Promise.all([
      player.every(POLL, active, poll),
      player.every(REGION, active, () => player.watchRegion()),
      player.every(WALK, active, async () => {
        const now = this.latest.get(player);
        if (now?.view.type !== 'exploration' || !now.view.expedition.well?.together) return;
        await player.call('position', 'POST', this.path + '/position', { room: now.view.room_id, member: HEROES[0],
          x: Math.floor(between(64, 400)), y: Math.floor(between(64, 300)), face: 0, step: 0, swing: 0 }, false);
      }),
    ]);
  }

  decide(player, now) {
    if (now.view.type === 'combat') return now.turn_owner === player.id ? strike(now.view) : undefined;
    const alive = this.players.filter((p) => this.latest.get(p)?.view.type !== 'complete');
    const rooms = alive.map((p) => this.latest.get(p)?.view.room_id);
    const together = rooms.every((room) => room === now.view.room_id)
      && alive.every((p) => this.latest.get(p)?.view.type !== 'combat');
    // Nobody waits for ever for a companion who took another way: the party meets again further on.
    this.apart = together ? undefined : this.apart ?? Date.now();
    const crewHere = together || Date.now() - this.apart > QUICK * 15000;
    return choose(now.view, this.trail, { lead: alive[0] === player, crewHere, leadRoom: this.latest.get(alive[0])?.view.room_id,
      spent: Date.now() - this.began > QUICK * 12 * 60000 });
  }
}

// ---- alone ----------------------------------------------------------------------------------------------------------
class Solo {
  constructor() { this.player = new Player('solo'); }

  async live() {
    await this.player.signUp();
    while (!stopping) {
      if (!await healthy(this.player)) { count('new company'); await this.player.signUp(); }
      await this.trip();
      if (!stopping) await sleep(QUICK * between(2000, 6000));
    }
  }

  async send(command) {
    const player = this.player, seq = this.seq + 1, key = `${this.session}-${seq}`;
    const reply = await player.call(command.type === 'start_run' ? 'embark' : command.type === 'use_skill' || command.type === 'pass_turn'
      ? 'command fight' : 'command explore', 'POST', `/expeditions/${this.session}/commands`, { seq, command: {
      type: 'command_request', request_id: key, session_id: this.session, versions: VERSIONS,
      expected_revision: this.reply?.revision ?? 0, idempotency_key: key, command } });
    if (reply.status !== 200) return false;
    this.seq = seq;
    if (reply.body.type !== 'command_result') {
      this.refusal = JSON.stringify(reply.body.error);
      count('refused solo ' + (reply.body.error?.reason ?? reply.body.error?.code));
      return false;
    }
    this.reply = reply.body;
    await player.call('presentation', 'GET', `/expeditions/${this.session}/presentation/v1?revision=${this.reply.revision}`);
    return true;
  }

  async trip() {
    const player = this.player, trip = nextTrip('solo'), trail = new Trail(), began = Date.now();
    this.session = 'load-' + crypto.randomUUID();
    this.reply = undefined;
    this.seq = Number((await player.call('resume', 'GET', '/expeditions/active')).body.last_seq);
    let left = false;
    for (const tier of willing(trip.tier)) {
      trip.tier = tier;
      if (left = await this.send({ type: 'start_run', scenario_id: trip.route, tier, party_ids: HEROES, supplies: [] })) break;
    }
    if (!left) { problem('solo embark', this.refusal); return sleep(3000); }
    say('run', { mode: 'solo', id: this.session, accounts: [player.id], ...trip });
    let over = false, refusedInRow = 0;
    const active = () => !over && !stopping;
    const play = async () => {
      while (active()) {
        const view = this.reply.view;
        if (view.settlement || view.type === 'complete' || view.ending) {
          over = true;
          ended('solo', trip, view.settlement ?? view);
          return;
        }
        const command = view.type === 'combat' ? strike(view) : choose(view, trail,
          { lead: true, crewHere: true, spent: Date.now() - began > QUICK * 12 * 60000 || refusedInRow > 5 });
        if (!command) { problem('solo stuck', JSON.stringify({ room: view.room_id, feature: view.expedition?.feature,
          actions: view.expedition?.actions, type: view.type })); await this.send({ type: 'desperate_retreat' }); continue; }
        await sleep(pace(command));
        const from = view.room_id;
        const ok = await this.send(command);
        refusedInRow = ok ? 0 : refusedInRow + 1;
        if (refusedInRow > 12) { over = true; problem('solo blocked', JSON.stringify(command)); }
        if (ok && command.type === 'move') trail.learn(from, command.exit_id, this.reply.view.room_id);
        await reconnect(player, async () => {
          const seq = Number((await player.call('resume', 'GET', '/expeditions/active')).body.last_seq);
          if (seq < this.seq) problem('lost progress', this.session);
          this.seq = seq;
        });
      }
    };
    await Promise.all([play(), player.every(REGION, active, () => player.watchRegion())]);
  }
}

// ---- standing in the Sanctuary --------------------------------------------------------------------------------------
class Townsfolk {
  constructor() { this.player = new Player('street'); }

  async live() {
    const player = this.player;
    await player.signUp();
    let seq = 0, x = 190, y = 110;
    const active = () => !stopping;
    await Promise.all([
      player.every(STREET, active, async () => {
        const walking = Math.floor(Date.now() / 4000 + Number(player.id)) % 2;
        if (!walking) return void await player.call('street', 'GET', '/sanctuary');
        x = Math.min(360, Math.max(20, x + Math.round(between(-20, 20))));
        y = Math.min(200, Math.max(20, y + Math.round(between(-20, 20))));
        await player.call('street', 'POST', '/sanctuary/moves', { seq: ++seq, x, y }, false);
      }),
      player.every(CHAT, active, () => player.call('chat', 'GET', '/social/v1/chat?channel=area')),
      player.every(NOTICES, active, () => player.call('notices', 'GET', '/sanctuary/quest-board/v1/applications')),
      player.every(1000, active, () => reconnect(player, async () => {
        await player.call('street', 'POST', '/sanctuary/enter');
        seq = 0;
      })),
    ]);
  }
}

// ---- the clock ------------------------------------------------------------------------------------------------------
const everyone = [...(CONFIG.crews ?? []).map((size) => new Crew(size)),
  ...Array.from({ length: CONFIG.solo ?? 0 }, () => new Solo()), ...Array.from({ length: CONFIG.street ?? 0 }, () => new Townsfolk())];
const lives = everyone.map(async (one, i) => {
  await sleep((CONFIG.rampSeconds ?? 20) * 1000 * i / everyone.length);
  while (!stopping) {
    try { await one.live(); } catch (failure) { problem('client ' + failure.message, failure.stack); await sleep(2000); }
  }
});
await sleep((CONFIG.rampSeconds ?? 20) * 1000);
for (const level of CONFIG.phases) {
  say('network', { ms: level.ms, loss: level.loss });
  phase = 'settling';
  await sleep(5000);
  phase = level.name;
  say('phase', { name: phase });
  for (let left = level.seconds; left > 0; left -= 60) {
    await sleep(Math.min(left, 60) * 1000);
    say('progress', { phase, errors: [...errors.values()].reduce((sum, e) => sum + e.count, 0), rss: process.memoryUsage().rss });
  }
}
phase = 'done';
stopping = true;
say('stopped', {});
await Promise.race([Promise.all(lives), sleep(20000)]);
// A file, not stdout: a long line was cut when the process ended.
writeFileSync('/result.json', JSON.stringify({ trips, open: everyone.filter((o) => o.trail || o.reply).map((o) => ({ ...o.trip_, rooms: o.trail ? [...o.trail.visited].join(' ') : o.reply.view.room_id,
  now: o.latest ? [...o.latest.values()].map((l) => l.view.room_id ?? l.view.type) : o.reply.view.type })), seen,
  histograms: Object.fromEntries([...histograms].map(([key, row]) => [key, Object.fromEntries([...row.entries()].filter(([, n]) => n))])),
  counters: Object.fromEntries(counters), errors: Object.fromEntries(errors) }));
process.exit(0);
