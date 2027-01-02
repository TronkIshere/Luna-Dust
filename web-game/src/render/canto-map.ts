import type { Point, Zone } from '../play/story';
import { claimWalking } from '../shared/input';
import { getSetting } from '../shared/settings';
import { landscape } from './landscape.js';
import { Walker } from './walking';

interface MapHooks {
  canMove(): boolean;
  moved(at: Point): void;
}
type Peer = { readonly name: string; readonly x: number; readonly y: number };
export interface CantoMapView {
  show(zone: Zone, at: Point, flags: ReadonlySet<string>, hidden: ReadonlySet<string>): void;
  mark(at: Point | null, text: string): void;
  place(at: Point): void;
  refresh(): void;
  others(players: readonly Peer[]): void;
  readonly avatar: Point;
}

export function mountCantoMap(parent: HTMLElement, hooks: MapHooks, signal: AbortSignal): CantoMapView {
  const canvas = document.createElement('canvas');
  canvas.width = 640;
  canvas.height = 360;
  parent.append(canvas);
  const context = canvas.getContext('2d');
  if (!context) throw new Error('Canvas unavailable');
  const ctx = context;
  const scene = landscape(canvas);
  const player = new Walker();
  const guest = new Image();
  guest.src = '/world/actors/awakened.png';
  let peers: readonly Peer[] = [];
  let marker: Point | null = null,
    label = '',
    zone: Zone | undefined,
    flags: ReadonlySet<string> = new Set(),
    picked = false;
  let last = performance.now();
  function caption(at: Point, text: string, offset: number) {
    ctx.textAlign = 'center';
    ctx.font = 'bold 10px sans-serif';
    ctx.lineWidth = 3;
    ctx.strokeStyle = '#12100e';
    ctx.fillStyle = '#f3dba6';
    ctx.strokeText(text, Math.round(at.x), Math.round(at.y) - offset);
    ctx.fillText(text, Math.round(at.x), Math.round(at.y) - offset);
  }
  function frame(now: number) {
    if (signal.aborted) return;
    requestAnimationFrame(frame);
    const dt = Math.min(0.065, (now - last) / 1000);
    last = now;
    const room = zone;
    if (!room || parent.hidden || document.hidden) return;
    player.moving = false;
    if (hooks.canMove() && player.walk(dt, (p) => room.canStand(p))) hooks.moved(player.at);
    if (zone !== room) return; // a portal changed the terrain during this step
    canvas.dataset['x'] = String(Math.round(player.at.x));
    canvas.dataset['y'] = String(Math.round(player.at.y));
    scene.draw(
      player.at,
      player.facing,
      player.distance,
      player.moving,
      dt,
      !flags.has('FLAG_FIRE_LIT'),
      picked,
      !getSetting('flicker_reduction'),
    );
    ctx.save();
    let level = 0;
    for (const peer of peers) {
      if (guest.naturalWidth && Math.hypot(peer.x - player.at.x, peer.y - player.at.y) > 14) {
        ctx.globalAlpha = 0.72;
        ctx.drawImage(guest, 0, 0, 64, 64, Math.round(peer.x) - 32, Math.round(peer.y) - 59, 64, 64);
        ctx.globalAlpha = 1;
      }
      caption(peer, peer.name, 63 + (level++ % 3) * 11);
    }
    if (marker) caption(marker, label, 25);
    ctx.restore();
  }
  claimWalking(signal, () => hooks.canMove());
  requestAnimationFrame(frame);
  return {
    show(m, at, f, hidden) {
      if (zone !== m) {
        last = performance.now();
        player.moving = false;
        player.distance = 0;
      }
      zone = m;
      player.at = at;
      player.facing = m.data.zone === 'Z5' ? 4 : 0;
      peers = [];
      flags = f;
      picked = hidden.has('sword') || f.has('FLAG_GEAR');
      scene.load(m.art);
    },
    place(p) {
      player.at = p;
    },
    others(p) {
      peers = p;
    },
    mark(p, l) {
      marker = p;
      label = l;
    },
    refresh() {
      last = performance.now();
    },
    get avatar() {
      return player.at;
    },
  };
}
