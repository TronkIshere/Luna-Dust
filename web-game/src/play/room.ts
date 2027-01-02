import ruins from '../../../game/assets/maps/ruins_rooms.json';
import well from '../../../game/assets/maps/ossuary_well.json';
import temple from '../../../game/assets/maps/moonwatch_temple.json';
import caverns from '../../../game/assets/maps/riptide_caverns.json';
import grotto from '../../../game/assets/maps/tidewarden_grotto.json';
import type { Point } from './story';
type Cell = readonly [number, number];
export interface Plan {
  rows: string[];
  doors: Record<string, Cell>;
  spawn: Cell;
  foe?: Cell;
  props?: [string, number, number, string][];
  stations?: Cell[];
  relays?: Cell[];
  resonators?: Cell[];
  current?: Cell[];
}
export interface CrewMember {
  account: string;
  group: number;
  self: boolean;
  left: boolean;
  danger: boolean;
  calling?: boolean;
  voted: boolean;
  alive?: number;
  room?: string;
}
export interface Formation {
  front?: 'A' | 'B';
  sides?: number;
  other_ready?: boolean;
  lead: boolean;
  extra: string;
  can_confirm: boolean;
  reinforcing: boolean;
  members: readonly {
    account: string;
    self: boolean;
    slots: number;
    ranks: readonly number[];
    picked: readonly string[];
    reserve: readonly string[];
    eligible: readonly string[];
    ready: boolean;
  }[];
}
export interface WellView {
  loot?: {
    name_vi: string;
    name_en: string;
    template: string;
    role: string;
    open: boolean;
    seconds: number;
    choice: string;
    can_need: boolean;
    voted: number;
    total: number;
    winner?: string;
    won?: boolean;
    roll?: number;
    winning_choice?: string;
  };
  calls?: readonly { account: string; room?: string }[];
  formation?: Formation;
  crew?: readonly CrewMember[];
  preferred?: readonly string[];
  available?: readonly string[];
  options?: readonly string[];
  boss?: 'prepare' | 'raid' | 'gather' | 'ready' | 'waiting' | 'confirm';
  lit: boolean;
  fuel: number;
  bottles: number;
  together: boolean;
  peer_light?: number;
  peer_room?: string;
  peer_status: 'battle' | 'here' | 'apart' | 'away';
  peer_dust: number;
  party_dust?: number;
  can_give: boolean;
}
export interface RoomView {
  well?: WellView;
  dust_carried?: number;
  room_plan?: Plan;
  room_template?: string;
  room_seed?: number;
  foe_type_id?: string;
  dust_veins?: readonly { id: string; strikes: number; x?: number; y?: number }[];
  mineral_deposits?: readonly { id: string; mineral: string }[];
}
export const rooms = { ...ruins, ...well, ...temple, ...caverns, ...grotto } as unknown as Record<string, Plan>;
export const center = ([x, y]: Cell): Point => ({ x: x * 32 + 16, y: y * 32 + 16 });
export const dist = (p: Point, q: Point) => Math.hypot(p.x - q.x, p.y - q.y);
export function hash(s: string) {
  let result = 5381;
  for (const c of s) result = (Math.imul(result, 33) + c.charCodeAt(0)) >>> 0;
  return result;
}
const key = (x: number, y: number) => y * 4096 + x;
const neighbours = [
  [1, 0],
  [0, 1],
  [-1, 0],
  [0, -1],
] as const;
export function layout(view: RoomView, exits: readonly string[]) {
  const template = view.room_template ?? 'hall';
  const plan = view.room_plan ?? rooms[template] ?? rooms['hall'];
  if (!plan) throw new Error('Missing room layout');
  const seed = hash(template + String(view.room_seed ?? '') + plan.rows.join(''));
  const floor = (x: number, y: number) => ['.', '+'].includes(plan.rows[y]?.[x] ?? '');
  // Only use the component connected to the arrival tile for interaction points.
  const queue: Cell[] = [plan.spawn],
    seen = new Set([key(...plan.spawn)]);
  const blocked = new Set((plan.props ?? []).filter((p) => p[3] === 'block').map((p) => key(p[1], p[2])));
  function visit() {
    for (const [x, y] of queue)
      for (const [dx, dy] of neighbours) {
        const a = x + dx,
          b = y + dy,
          i = key(a, b);
        if (!seen.has(i) && !blocked.has(i) && floor(a, b)) {
          seen.add(i);
          queue.push([a, b]);
        }
      }
  }
  visit();
  // Unblock only props on a route to an otherwise sealed door. A single
  // obstruction must not turn every solid prop in the room into a decal.
  for (const exit of exits) {
    const c = plan.doors[exit];
    if (!c || seen.has(key(...c))) continue;
    const path: Cell[] = [c],
      parent = new Map<number, Cell>();
    for (const cell of path) {
      const k = key(...cell);
      if (seen.has(k)) {
        let step: Cell | undefined = cell;
        while (step) {
          blocked.delete(key(...step));
          step = parent.get(key(...step));
        }
        visit();
        break;
      }
      for (const [dx, dy] of neighbours) {
        const next: Cell = [cell[0] + dx, cell[1] + dy],
          id = key(...next);
        if (id === key(...c) || parent.has(id) || !floor(...next)) continue;
        parent.set(id, cell);
        path.push(next);
      }
    }
  }
  const free = (x: number, y: number) => seen.has(key(Math.floor(x / 32), Math.floor(y / 32)));
  const canStand = (p: Point) =>
    free(p.x - 6, p.y - 4) && free(p.x + 6, p.y - 4) && free(p.x - 6, p.y + 4) && free(p.x + 6, p.y + 4);
  const spawn = center(plan.spawn),
    width = (plan.rows[0]?.length ?? 0) * 32,
    height = plan.rows.length * 32;
  const doors = new Map<string, Point>();
  for (const side of exits) {
    const cell = plan.doors[side];
    const edge =
      (
        {
          north: { x: width / 2, y: 0 },
          south: { x: width / 2, y: height },
          west: { x: 0, y: height / 2 },
          east: { x: width, y: height / 2 },
        } as Record<string, Point>
      )[side] ?? spawn;
    const p =
      cell && seen.has(key(...cell))
        ? center(cell)
        : queue.map(center).reduce((best, t) => (dist(t, edge) < dist(best, edge) ? t : best));
    doors.set(side, p);
  }
  const entry = (side: string) => {
    const door = doors.get(side);
    if (!door) return spawn;
    const candidates = queue
      .map(center)
      .filter((t) => dist(t, door) > 47 && [...doors.values()].every((d) => dist(t, d) > 44));
    const score = (t: Point) => dist(t, door) + 0.35 * dist(t, spawn);
    return candidates.reduce(
      (best, t) => (score(t) < score(best) ? t : best),
      dist(spawn, door) > 47 ? spawn : (candidates[0] ?? spawn),
    );
  };
  const solid = (x: number, y: number) => blocked.has(key(x, y));
  const dry = [
    spawn,
    ...doors.values(),
    ...(plan.props ?? []).filter((p) => p[3] !== 'decal').map((p) => center([p[1], p[2]])),
    ...[...(plan.stations ?? []), ...(plan.relays ?? []), ...(plan.resonators ?? []), ...(plan.current ?? [])].map(
      center,
    ),
  ];
  const pick = (id: string, minimum: number) => {
    const start = hash(id) % queue.length;
    for (const gap of [minimum, 40, 25, 0])
      for (let i = 0; i < queue.length; i++) {
        const p = center(queue[(start + i) % queue.length] ?? plan.spawn);
        if (dry.every((d) => dist(p, d) >= gap)) {
          dry.push(p);
          return p;
        }
      }
    return spawn;
  };
  const foe = plan.foe && seen.has(key(...plan.foe)) ? center(plan.foe) : pick('foe', 90);
  dry.push(foe);
  const sites = new Map<string, Point>();
  for (const site of view.dust_veins ?? []) {
    if (site.x !== undefined && site.y !== undefined) {
      const p = { x: site.x, y: site.y };
      dry.push(p);
      sites.set(site.id, p);
    } else sites.set(site.id, pick(site.id, 64));
  }
  for (const site of view.mineral_deposits ?? []) sites.set(site.id, pick(site.id, 64));
  const relic = pick('curio', 56);
  // Shallow water never changes navigation or covers doors, objects and mining sites.
  const pools: Point[] = [];
  if (template.includes('riptide')) {
    let n = seed;
    const random = () => (n = (Math.imul(n, 1664525) + 1013904223) >>> 0) / 4294967296;
    const open = new Map(queue.filter((c) => dry.every((d) => dist(center(c), d) > 39)).map((c) => [key(...c), c]));
    const count = Math.min(12, Math.max(3, Math.round(open.size / 21)));
    for (let i = 0; i < count && open.size; i++) {
      const origin = [...open.values()][Math.floor(random() * open.size)];
      if (!origin) break;
      const fringe: Cell[] = [origin];
      let left = 4 + Math.floor(random() * 5);
      while (fringe.length && left) {
        const [x, y] = fringe.splice(Math.floor(random() * fringe.length), 1)[0] ?? origin;
        if (!open.delete(key(x, y))) continue;
        pools.push(center([x, y]));
        left--;
        for (const [a, b] of neighbours) if (open.has(key(x + a, y + b))) fringe.push([x + a, y + b]);
      }
    }
  }
  return { plan, template, seed, spawn, width, height, canStand, entry, solid, doors, sites, foe, relic, pools };
}
export type Floor = ReturnType<typeof layout>;
