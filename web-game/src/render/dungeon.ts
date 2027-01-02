import { FollowCamera } from '../play/footsteps';
import { type RoomView, type WellView, type Floor, layout, dist } from '../play/room';
import type { Point } from '../play/story';
import { fighterArt } from './fighter-art';
import { Walker } from './walking';
import { border, glow, image, masonry } from './masonry';
import grips from './grips.json';
import { getSetting } from '../shared/settings';
import { currentLocale, t } from '../shared/i18n';
import { claimWalking } from '../shared/input';

export const strikes = 8;
const width = 512,
  height = 288;
const hands: Record<string, number[][]> = grips;
const skin = (member: string) =>
  fighterArt(member.replace(/^\d+:/, ''))
    .slice(8)
    .replace(/^barber$/, 'barber_surgeon');
const sprites = new Set([
  'alice',
  'awakened',
  'barber_r1',
  'barber_r2',
  'barber_surgeon',
  'crystal_sentinel',
  'dust_drowned_miner',
  'dust_root',
  'dustreader_r1',
  'dustreader_r2',
  'dustreader',
  'julian',
  'knight_r1',
  'knight_r2',
  'knight',
  'lamp_keeper',
  'maddened_merfolk',
  'moonwatch_beast',
  'ossuary_hound',
  'priestess_r1',
  'priestess_r2',
  'priestess',
  'repeater',
  'rogue_r1',
  'rogue_r2',
  'rogue',
  'root_mother',
  'shellback',
  'tide_caller',
  'tide_eye_matriarch',
  'tide_eye',
  'tidewarden',
]);
const clean = (id: string) => id.replace(/^canto1:/, '');
interface Field {
  id: string;
  data: RoomView;
  exits: string[];
  light: number;
  member: string;
  buttons: HTMLElement[];
}
interface Site {
  at: Point;
  button: HTMLElement;
  distance: number;
}
export interface WalkingPose extends Point {
  room: string;
  member: string;
  face: number;
  step: number;
  swing: number;
}
export type WalkSync = (pose: WalkingPose) => Promise<Partial<WalkingPose>>;

export function companionLabel(w: WellView) {
  const vi = currentLocale() === 'vi';
  if (w.crew?.length) {
    const me = w.crew.find((p) => p.self);
    const danger = w.crew.filter((p) => p.danger && !p.left).length;
    return (
      (vi ? 'Nhóm ' : 'Group ') +
      String(me?.group) +
      '   /   ' +
      String(w.crew.filter((p) => !p.left).length) +
      '/8' +
      (danger ? '   ⚠ ' + String(danger) : '')
    );
  }
  const status = vi
    ? { here: 'Cùng phòng', apart: 'Tách nhóm', battle: 'Giao chiến', away: 'Đã rời' }
    : { here: 'Together', apart: 'Apart', battle: 'In combat', away: 'Left' };
  const label = w.together ? '☼ ' + String(w.peer_light ?? 0) : w.peer_room?.toUpperCase();
  return [status[w.peer_status], label].filter(Boolean).join('  /  ');
}

export function createDungeon(
  signal: AbortSignal,
  active: () => boolean,
  book: (tab?: number, map?: boolean) => void,
  sync?: WalkSync,
  lantern?: (type: string) => void,
) {
  const frame = document.createElement('div');
  frame.className = 'dungeon';
  frame.tabIndex = -1;
  const canvas = document.createElement('canvas');
  canvas.width = width;
  canvas.height = height;
  const context = canvas.getContext('2d');
  if (!context) throw new Error('Canvas unavailable');
  const g = context;
  g.imageSmoothingEnabled = false;
  const action = document.createElement('button');
  action.className = 'near-action';
  action.hidden = true;
  const gauge = document.createElement('span');
  gauge.className = 'oil';
  const bag = document.createElement('button');
  bag.className = 'field-book';
  bag.textContent = 'Tab';
  bag.onclick = () => book();
  const help = document.createElement('span');
  help.className = 'walking-hint';
  const carried = document.createElement('span');
  carried.className = 'dust-haul';
  const wellBar = document.createElement('div');
  wellBar.className = 'well-bar';
  wellBar.hidden = true;
  const toggle = document.createElement('button'),
    give = document.createElement('button'),
    companion = document.createElement('span');
  toggle.id = 'toggle-lamp';
  give.id = 'give-oil';
  toggle.onclick = () => {
    if (enabled()) lantern?.('toggle_lamp');
  };
  give.onclick = () => {
    if (enabled()) lantern?.('give_oil');
  };
  wellBar.append(toggle, companion, give);
  frame.append(canvas, gauge, action, bag, help, carried, wellBar);
  const player = new Walker();
  const camera = new FollowCamera();
  let entry = '';
  const inbound: Record<string, string> = { north: 'south', south: 'north', east: 'west', west: 'east' };
  let mining = '',
    queued = 0;
  const cancelMining = () => {
    queued = 0;
    mining = '';
  };
  const clear = () => {
    entry = '';
    cancelMining();
  };
  window.addEventListener('blur', cancelMining, { signal });
  document.addEventListener(
    'visibilitychange',
    () => {
      if (document.hidden) cancelMining();
    },
    { signal },
  );

  let state: Field | undefined,
    room: Floor | undefined,
    plate: HTMLCanvasElement | null = null;
  let location = '',
    sites: Site[] = [],
    near: Site | undefined,
    light = 100,
    clock = 0,
    last = 0,
    running = false;
  let swing: { at: Point; start: number } | undefined;
  let remote: WalkingPose | undefined;
  let remoteAt: Point | undefined;
  let lastSync = 0,
    syncing = false,
    peerSeen = 0;
  function pose(): WalkingPose | undefined {
    if (!state?.data.well) return;
    return {
      room: state.id,
      member: state.member,
      x: Math.round(player.at.x),
      y: Math.round(player.at.y),
      face: player.facing,
      step: player.moving ? Math.floor(player.distance / 10) % 256 : 0,
      swing: swing ? Math.max(0, Math.round(100 - (performance.now() - swing.start) / 4)) : 0,
    };
  }
  function resetPeer() {
    remote = undefined;
    remoteAt = undefined;
    delete canvas.dataset['peer'];
  }
  async function syncPeer() {
    const local = pose();
    if (!local || !sync || syncing) return;
    syncing = true;
    try {
      const next = await sync(local);
      if (signal.aborted || state?.id !== local.room || !state.data.well?.together) return;
      if (next.x === undefined || next.y === undefined || !next.member || !room?.canStand({ x: next.x, y: next.y }))
        return;
      remote = {
        room: local.room,
        x: next.x,
        y: next.y,
        face: next.face ?? 0,
        member: next.member,
        step: next.step ?? 0,
        swing: next.swing ?? 0,
      };
      peerSeen = performance.now();
      canvas.dataset['peer'] = next.member;
    } catch {
      // A missed position sample must not block the authoritative expedition stream.
    } finally {
      syncing = false;
    }
  }
  const stop = () => {
    clear();
    swing = undefined;
    resetPeer();
    state = undefined;
    near = undefined;
    action.hidden = true;
    frame.querySelector('#notebook')?.remove();
    frame.remove();
  };
  const enabled = () =>
    frame.isConnected &&
    frame.offsetWidth > 0 &&
    active() &&
    !document.querySelector('#story:not([hidden]),#region-map,#quest-board');
  function trigger() {
    if (
      !near ||
      !state ||
      !frame.isConnected ||
      document.hidden ||
      frame.querySelector('#notebook') ||
      document.querySelector('#pause,#story:not([hidden])')
    )
      return;
    const vein = near.button.dataset['vein'];
    if (vein && mining === vein) {
      // A real press may arrive while the server is acknowledging the previous hit.
      // Drain one per animation, only while the same vein remains in reach.
      queued = Math.min(queued + 1, strikes - 1);
      return;
    }
    if (!enabled() || near.button.matches(':disabled')) return;
    if (vein) mining = vein;
    entry = inbound[near.button.dataset['exit'] ?? ''] ?? '';
    near.button.click();
  }
  action.onclick = trigger;
  claimWalking(signal, enabled);
  document.addEventListener(
    'keydown',
    (e) => {
      if (
        (!enabled() && !(e.code === 'KeyE' && mining)) ||
        e.defaultPrevented ||
        e.ctrlKey ||
        e.altKey ||
        e.metaKey ||
        e.target instanceof HTMLInputElement ||
        e.target instanceof HTMLSelectElement ||
        e.target instanceof HTMLTextAreaElement
      )
        return;
      if (state?.data.well && e.code === 'KeyL') {
        e.preventDefault();
        if (!e.repeat) toggle.click();
        return;
      }
      if (e.code === 'Pad0' && document.activeElement === frame) {
        e.preventDefault();
        trigger();
        return;
      }
      if (e.code === 'KeyE' || e.code === 'Tab' || e.code === 'KeyI' || e.code === 'KeyM' || e.code === 'KeyO') {
        e.preventDefault();
        if (e.repeat) return;
        if (e.code === 'KeyE') trigger();
        else if (e.code === 'KeyO') state?.buttons.find((b) => b.id === 'use-oil')?.click();
        else {
          cancelMining();
          book(e.code === 'KeyI' ? 1 : e.code === 'KeyM' ? 2 : 0, e.code === 'KeyM');
        }
      }
    },
    { signal },
  );
  function show(next: Field) {
    const data = next.data;
    // A timed door swap changes the available exits, not the occupied floor or the walker's position.
    const key = JSON.stringify([next.id, data.room_template, data.room_seed, data.room_plan?.rows]);
    const changed = key !== location;
    const newSites = [...(data.dust_veins ?? []), ...(data.mineral_deposits ?? [])].some((s) => !room?.sites.has(s.id));
    if (changed || !room || newSites || state?.exits.join() !== next.exits.join()) {
      location = key;
      room = layout(data, next.exits);
      plate = null;
      if (changed || !room.canStand(player.at)) {
        light = next.light;
        player.at = room.entry(entry);
        camera.reset();
        clear();
        player.distance = 0;
        player.moving = false;
        player.facing = 0;
        near = undefined;
        swing = undefined;
      }
      canvas.dataset['template'] = room.template;
      canvas.dataset['pools'] = String(room.pools.length);
    }
    entry = '';
    near = undefined;
    action.hidden = true;
    state = next;
    bag.disabled = false;
    action.disabled = false;
    const field = room;
    sites = [];
    for (const button of next.buttons) {
      const d = button.dataset;
      const at = d['exit']
        ? field.doors.get(d['exit'])
        : d['vein']
          ? field.sites.get(d['vein'])
          : d['ore']
            ? field.sites.get(d['ore'])
            : button.id === 'approach'
              ? field.foe
              : d['camp'] || ['interact', 'extract'].includes(button.id)
                ? field.relic
                : null;
      if (at) sites.push({ at, button, distance: button.id === 'approach' ? 56 : 44 });
    }
    const well = data.well,
      vi = currentLocale() === 'vi';
    if (changed || !well?.together) resetPeer();
    wellBar.hidden = !well;
    // The frame survives command redraws, unlike the action list.
    toggle.disabled = false;
    action.disabled = false;
    bag.disabled = false;
    if (well) {
      toggle.textContent = '[L] ' + (well.lit ? (vi ? 'Tắt đèn' : 'Extinguish') : vi ? 'Thắp đèn' : 'Light lamp');
      companion.textContent = companionLabel(well);
      give.textContent = (vi ? 'Trao dầu' : 'Give oil') + ' ×' + String(well.bottles);
      give.disabled = !well.can_give;
      wellBar.dataset['together'] = String(well.together);
      wellBar.dataset['lit'] = String(well.lit);
      wellBar.dataset['fuel'] = String(well.fuel);
      wellBar.dataset['oil'] = String(well.bottles);
    }
    gauge.textContent = (well && !well.lit ? '◌ ' : '☼ ') + String(well?.fuel ?? next.light) + ' / 100';
    help.textContent =
      t('web.campaign.walk') +
      (next.buttons.some((b) => b.id === 'use-oil') ? '   O  ' + t('ui.explore.action_use_oil') : '');
    const partyDust = well?.party_dust ?? (data.dust_carried ?? 0) + (well?.peer_dust ?? 0);
    carried.hidden = partyDust === 0;
    carried.textContent = t('ui.explore.dust_carried', data.dust_carried ?? 0);
    if (well)
      carried.textContent =
        (vi ? 'Đội ' : 'Party ') +
        String(partyDust) +
        ' LD   /   ' +
        (vi ? 'Bạn ' : 'You ') +
        String(data.dust_carried ?? 0) +
        ' LD';
    canvas.dataset['leader'] = skin(next.member);
    near = closest(field, player.at);
    if (mining && near?.button.dataset['vein'] !== mining) cancelMining();
    if (!running) {
      running = true;
      last = performance.now();
      requestAnimationFrame(update);
    }
  }
  function closest(field: Floor, p: Point) {
    return sites
      .filter((q) => {
        const length = dist(q.at, p);
        if (length >= q.distance) return false;
        // Do not mine through a wall or trigger a door across a corner.
        for (let i = 3; i < length; i += 3)
          if (!field.canStand({ x: p.x + ((q.at.x - p.x) * i) / length, y: p.y + ((q.at.y - p.y) * i) / length }))
            return false;
        return true;
      })
      .sort((a, b) => dist(a.at, p) - dist(b.at, p))[0];
  }
  function confirm(id: string) {
    const at = room?.sites.get(id);
    if (at) swing = { at, start: performance.now() };
  }
  function update(now: number) {
    if (signal.aborted || !state || !room || !frame.isConnected) {
      running = false;
      return;
    }
    requestAnimationFrame(update);
    const dt = Math.max(0, Math.min(0.065, (now - last) / 1000));
    last = now;
    if (!frame.offsetWidth || document.hidden) return;
    if (!getSetting('flicker_reduction')) clock += dt;
    const f = room,
      s = state;
    const age = swing ? (now - swing.start) / 400 : 2;
    if (age >= 1) swing = undefined;
    const moving = enabled() && age > 0.72 && player.walk(dt, f.canStand, 152);
    const p = player.at;
    if (moving) help.hidden = true;
    light += (s.light - light) * (1 - Math.exp(-dt * 7));
    const aimX =
      f.width < width ? (f.width - width) / 2 : Math.max(-32, Math.min(f.width - width + 32, p.x - width / 2));
    const aimY =
      f.height < height
        ? (f.height - height) / 2 - 22
        : Math.max(-88, Math.min(f.height - height + 48, p.y - height * 0.6));
    const { x: cx, y: cy } = camera.follow({ x: aimX, y: aimY }, dt);
    canvas.dataset['x'] = String(Math.round(p.x));
    canvas.dataset['y'] = String(Math.round(p.y));
    g.setTransform(1, 0, 0, 1, 0, 0);
    g.fillStyle = '#0b0c0d';
    g.fillRect(0, 0, width, height);
    g.translate(-cx, -cy);
    plate ??= masonry(f);
    if (plate) g.drawImage(plate, -border, -border);
    for (const q of f.pools) {
      const a = clock * 2 + q.x + q.y;
      g.fillStyle = '#baded84d';
      g.fillRect(q.x + Math.round(Math.sin(a) * 7), q.y + Math.round(Math.cos(a) * 5), 5, 1);
    }
    // Both sides of the broken charm bear the marks cut into the rock at the cave mouth.
    if (f.template === 'canto1:riptide.a1' || f.template === 'canto1:riptide.g1') {
      const deep = f.template.endsWith('.g1');
      const x = f.relic.x,
        y = f.relic.y;
      g.save();
      g.translate(x, y);
      g.rotate(-0.24);
      if (deep) {
        g.strokeStyle = '#8a7653';
        g.lineWidth = 2;
        g.beginPath();
        g.arc(0, -12, 12, Math.PI * 0.65, Math.PI * 2.35);
        g.stroke();
        for (const a of [-16, 1]) {
          g.fillStyle = '#453726';
          g.fillRect(a, -5, 15, 15);
          g.fillStyle = '#ab9165';
          g.fillRect(a + 1, -4, 13, 11);
        }
      }
      for (const a of [-13, -9, -5, 4, 8, 12]) {
        g.fillStyle = '#261e16';
        g.fillRect(a, -3, 2, 10);
        g.fillStyle = deep ? '#ede0ba' : '#cfbb96';
        g.fillRect(a, -3, 1, 8);
      }
      g.restore();
    }
    const lamps: Point[] = [];
    for (const [side, d] of f.doors) {
      const lamp = {
        x: d.x + (side === 'west' ? -15 : side === 'east' ? 15 : 29),
        y: d.y - (side === 'south' ? 8 : 31),
      };
      lamps.push(lamp);
      const art = image('hanging_lamp');
      if (art.naturalWidth) g.drawImage(art, 7, 32, 19, 28, lamp.x - 8, lamp.y - 16, 16, 24);
    }
    const drawActor = (name: string, q: Point, face: number, motion: number) => {
      const sheet = image('actors/' + name);
      const cols = sheet.naturalWidth / 64,
        rows = sheet.naturalHeight / 64;
      if (!cols) return;
      const r = rows === 1 ? 0 : rows === 4 ? ([0, 2, 2, 2, 3, 1, 1, 1][face] ?? 0) : face;
      const foot = name.match(/_r[12]$/) ? 61 : 59;
      const a = Math.round(q.x),
        b = Math.round(q.y);
      if (name !== 'awakened') {
        g.fillStyle = '#06050588';
        g.beginPath();
        g.ellipse(a + 3, b, 18, 6, 0, 0, Math.PI * 2);
        g.fill();
      }
      g.drawImage(sheet, (motion % cols) * 64, r * 64, 64, 64, a - 32, b - foot, 64, 64);
    };
    const enemy = clean(s.data.foe_type_id ?? '');
    if (enemy && sites.some((site) => site.button.id === 'approach')) {
      const foe = sprites.has(enemy) ? enemy : enemy.includes('drummer') ? 'repeater' : 'lamp_keeper';
      drawActor(foe, f.foe, p.x < f.foe.x ? 6 : 2, Math.floor(clock * 4));
    }
    if (sites.some((site) => site.at === f.relic)) {
      const relic = image('relics');
      if (relic.naturalWidth) g.drawImage(relic, 0, 0, 96, 96, f.relic.x - 24, f.relic.y - 44, 48, 48);
    }
    const crystals: Point[] = [];
    for (const vein of s.data.dust_veins ?? []) {
      const q = f.sites.get(vein.id);
      if (!q) continue;
      const mineral = image('moon_vein');
      if (mineral.naturalWidth)
        g.drawImage(
          mineral,
          vein.strikes >= strikes ? 112 : vein.strikes >= 4 ? 56 : 0,
          0,
          56,
          48,
          q.x - 20,
          q.y - 30,
          40,
          34,
        );
      if (vein.strikes < strikes) crystals.push({ x: q.x, y: q.y - 12 });
    }
    for (const ore of s.data.mineral_deposits ?? []) {
      const q = f.sites.get(ore.id);
      if (!q) continue;
      const mineral = image(clean(ore.mineral));
      if (mineral.naturalWidth) g.drawImage(mineral, q.x - 15, q.y - 25, 30, 30);
    }
    if (s.data.well?.together && now - lastSync >= 170) {
      lastSync = now;
      void syncPeer();
    }
    if (remote && now - peerSeen > 1800) resetPeer();
    let partnerLamp: Point | undefined;
    if (remote && s.data.well?.together) {
      const a = remoteAt ?? remote;
      const k = dist(a, remote) > 90 ? 1 : -Math.expm1(-dt * 18);
      const pos = { x: a.x + (remote.x - a.x) * k, y: a.y + (remote.y - a.y) * k };
      remoteAt = f.canStand(pos) ? pos : remote;
      const q = { x: Math.round(remoteAt.x), y: Math.round(remoteAt.y) };
      // Offset only the drawing when both actors arrive on exactly the same tile.
      if (dist(p, q) < 22) q.x += f.canStand({ x: q.x + 26, y: q.y }) ? 26 : -26;
      const other = skin(remote.member),
        role = other.replace(/_.*/, '');
      const grip = (other.includes('_r') ? hands[role + '_recruit'] : undefined) ?? hands[role] ?? grips.scout;
      const [gx = 41, gy = 36] = grip[remote.face] ?? [];
      partnerLamp = { x: q.x + gx - 32, y: q.y + gy - (other.includes('_r') ? 61 : 59) + 12 };
      drawActor(sprites.has(other) ? other : 'knight', q, remote.face, remote.step);
      const icon = image('hanging_lamp');
      if (icon.naturalWidth) g.drawImage(icon, 7, 32, 19, 28, partnerLamp.x - 7, partnerLamp.y - 12, 14, 21);
      g.fillStyle = '#e7c17d';
      g.fillRect(q.x - 3, q.y - 64, 7, 2);
      g.fillRect(q.x - 1, q.y - 62, 3, 2);
      if (remote.swing > 0) {
        const pick = image('moon_pick');
        g.save();
        g.translate(q.x + 12, q.y - 23);
        g.rotate(0.5 - remote.swing * 0.023);
        if (pick.naturalWidth) g.drawImage(pick, -8, -37, 40, 46);
        g.restore();
      }
    }
    const name = skin(s.member),
      actor = sprites.has(name) ? name : 'knight';
    const face = player.facing,
      step = moving ? Math.floor(player.distance / 10) : 0;
    const role = actor.replace(/_.*/, '');
    const grip = (actor.includes('_r') ? hands[role + '_recruit'] : undefined) ?? hands[role] ?? grips.scout;
    const [gx = 41, gy = 36] = grip[face] ?? [];
    const lamp = {
      x: Math.round(p.x) + gx - 32 + ([0, 1, 0, -1][step % 4] ?? 0),
      y: Math.round(p.y) + gy - (actor.includes('_r') ? 61 : 59) + 12 + (step % 2),
    };
    const lampImg = image('hanging_lamp');
    const hold = () => {
      if (lampImg.naturalWidth) g.drawImage(lampImg, 7, 32, 19, 28, lamp.x - 7, lamp.y - 12, 14, 21);
    };
    if (face === 4) hold();
    drawActor(actor, p, face, step);
    if (face !== 4) hold();
    if (swing) {
      const tool = image('moon_pick'),
        target = swing.at;
      const dir = target.x < p.x ? -1 : 1,
        hit = Math.min(age / 0.6, 1),
        fall = hit * hit;
      const tilt = -1.8 + 2.3 * fall;
      const a = p.x + dir * 12,
        b = p.y - 24;
      const dx = 22 * Math.cos(tilt) + 32 * Math.sin(tilt),
        dy = 22 * Math.sin(tilt) - 32 * Math.cos(tilt);
      const weight = 1 - Math.abs(age - 0.6) / 0.6;
      g.save();
      g.translate(a + (target.x - dir * dx - a) * fall, b + (target.y - 13 - dy - b) * fall);
      g.scale(dir, 1);
      g.rotate(tilt);
      g.globalAlpha = Math.min(1, weight * 3, (1 - age) * 6);
      if (tool.naturalWidth) g.drawImage(tool, -24, -50);
      g.restore();
      if (age > 0.56)
        for (let i = 0; i < 14; i++) {
          const t = (age - 0.56) * 2;
          g.fillStyle = i % 2 ? '#ead7a0' : '#aad5cc';
          g.fillRect(target.x + Math.sin(i * 8) * t * 29, target.y - 13 - t * ((i % 5) + 1) * 12 + t * t * 40, 2, 2);
        }
    }
    const strength = Math.pow(light / 100, 0.85);
    const shade = g.createRadialGradient(lamp.x, lamp.y, 6, lamp.x, lamp.y, 74 + strength * 135);
    shade.addColorStop(0, 'rgba(4,5,11,' + String(0.44 * (1 - strength)) + ')');
    shade.addColorStop(1, 'rgba(3,5,10,' + String(0.77 - 0.4 * strength) + ')');
    g.fillStyle = shade;
    g.fillRect(cx, cy, width, height);
    if (partnerLamp) {
      const amount = (s.data.well?.peer_light ?? 0) / 100;
      if (amount > 0) {
        g.save();
        g.globalAlpha = Math.sqrt(amount);
        glow(g, partnerLamp, 80 + amount * 100, '#ffc06a55');
        glow(g, partnerLamp, 26, '#ffbd64cc');
        g.fillStyle = '#fff2bb';
        g.fillRect(partnerLamp.x - 2, partnerLamp.y - 3, 4, 6);
        g.restore();
      } else {
        g.fillStyle = '#1b1612';
        g.fillRect(partnerLamp.x - 4, partnerLamp.y - 5, 8, 10);
      }
    }
    for (const q of lamps) glow(g, q, 83, '#e29a4247');
    for (const q of crystals) glow(g, q, 53, '#6bc4c55e');
    if (strength > 0) {
      g.save();
      g.globalAlpha = strength;
      glow(g, lamp, 104 + Math.sin(clock * 5) * 2, '#ffac3844');
      glow(g, lamp, 29, '#ffc25599');
      g.fillStyle = '#fff3b7';
      g.fillRect(lamp.x - 2, lamp.y - 3, 4, 6);
      g.restore();
    } else {
      g.fillStyle = '#19140f';
      g.fillRect(lamp.x - 4, lamp.y - 5, 8, 10);
    }
    const gradient = g.createRadialGradient(cx + width / 2, cy + height / 2, 100, cx + width / 2, cy + height / 2, 289);
    gradient.addColorStop(0, 'transparent');
    gradient.addColorStop(1, '#000000a8');
    g.fillStyle = gradient;
    g.fillRect(cx, cy, width, height);
    near = closest(f, p);
    if (mining) {
      if (near?.button.dataset['vein'] !== mining || moving) cancelMining();
      else if (enabled() && age >= 0.72) {
        if (queued > 0) {
          queued--;
          near.button.click();
        } else cancelMining();
      }
    }
    action.hidden = !near;
    if (near) help.hidden = true;
    if (near) {
      const text = 'E  ' + near.button.textContent;
      if (action.textContent !== text) action.textContent = text;
      g.fillStyle = '#eac075';
      const { x, y } = near.at;
      g.beginPath();
      g.moveTo(x - 4, y - 48);
      g.lineTo(x + 4, y - 48);
      g.lineTo(x, y - 44);
      g.fill();
    }
  }
  return { frame, show, stop, confirm, clear, pose };
}
