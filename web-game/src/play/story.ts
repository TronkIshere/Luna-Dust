import world from '../render/world.json';
// The Canto I story campaign's rules of presentation (#445): the prologue triggers (prologue_triggers.gd), the map
// geometry of the authored zones (canto_map.gd) and the contract order (canto_campaign.gd). Story flags live in the
// page only, as on desktop; contract outcomes are the rules' settlements in the local save.

export const TILE = 32;
export const FIRST_ZONE = 'z0_cliff_outcrop';

/** Contract, then the dialogues before it (canto_campaign.gd CONTRACTS). */
export const CONTRACTS: readonly (readonly [string, readonly string[]])[] = [
  ['canto1:quest_ruins', ['canto1:dlg_first_morning', 'canto1:dlg_ruins_entry']],
  ['canto1:quest_ruins_well', ['canto1:dlg_lamp_keepers']],
  ['canto1:moonwatch_beast', []],
  ['canto1:tide_eye_matriarch', []],
  ['canto1:tidewarden', []],
];

/** Dialogue shown once when a contract's run enters a room (ROOM_DIALOGUE). */
export const ROOM_DIALOGUE: Readonly<Record<string, Readonly<Record<string, string>>>> = {
  'canto1:quest_ruins': { 'room-6': 'canto1:dlg_first_camp' },
};

/** What follows a fully extracted contract: flags, then dialogues (`_start_contract`, `_aftermath`). */
export const AFTER_CONTRACT: Readonly<Record<string, { flag?: string; dialogues: readonly string[] }>> = {
  'canto1:quest_ruins': { dialogues: ['canto1:dlg_merchant_settle'] },
  'canto1:moonwatch_beast': { flag: 'FLAG_MOONWATCH_DOWN', dialogues: ['canto1:dlg_moonwatch_after'] },
  'canto1:tidewarden': {
    flag: 'FLAG_TIDEWARDEN_DOWN',
    dialogues: ['canto1:dlg_ending', 'canto1:dlg_epilogue', 'canto1:dlg_hook'],
  },
};

export interface TriggerAction {
  readonly do: string;
  readonly scene?: string;
  readonly dialogue?: string;
  readonly items?: readonly string[];
  readonly ui?: string;
  readonly guest?: string;
}

export interface Trigger {
  readonly id: string;
  readonly zone: string;
  readonly on: string;
  readonly target: string;
  readonly after: readonly string[];
  readonly sets: readonly string[];
  readonly actions: readonly TriggerAction[];
}

export interface StoryEvent {
  readonly on: string;
  readonly zone: string;
  readonly target: string;
}

/** Fires each trigger once, only after every trigger in its `after` list, when an event matches it. */
export class Triggers {
  readonly flags = new Set<string>();
  readonly fired: string[] = [];

  constructor(private readonly triggers: readonly Trigger[]) {}

  handle(event: StoryEvent): Trigger | null {
    for (const trigger of this.triggers) {
      if (
        this.fired.includes(trigger.id) ||
        trigger.on !== event.on ||
        trigger.zone !== event.zone ||
        trigger.target !== event.target ||
        trigger.after.some((id) => !this.fired.includes(id))
      )
        continue;
      this.fired.push(trigger.id);
      for (const flag of trigger.sets) this.flags.add(flag);
      return trigger;
    }
    return null;
  }
}

export type Cell = readonly [number, number];
export interface Exit {
  readonly cell: Cell;
  readonly rect?: readonly [number, number, number, number];
  readonly to: string;
  readonly entry: string;
  readonly requires: readonly string[];
  readonly arrival_cell?: Cell;
}
export interface Prop {
  readonly prop: string;
  readonly cell: Cell;
  readonly art_v3?: string;
  readonly anchor?: string;
  readonly pickup?: string;
  readonly on_flag?: Readonly<Record<string, string>>;
}
export interface MapData {
  readonly id: string;
  readonly zone: string;
  readonly kit: string;
  readonly size: Cell;
  readonly spawn: Cell;
  readonly rows: readonly string[];
  readonly exits: Readonly<Record<string, Exit>>;
  readonly anchors: Readonly<Record<string, Cell>>;
  readonly areas?: Readonly<Record<string, readonly [number, number, number, number]>>;
  readonly props?: readonly Prop[];
  readonly npcs?: readonly { id: string; at?: Cell; anchor?: string; service?: string; skin?: string }[];
  readonly collision?: readonly (readonly [number, number, number, number])[];
  readonly plate?: { readonly image: string };
}
export interface Point {
  readonly x: number;
  readonly y: number;
}

const inside = (r: readonly [number, number, number, number], x: number, y: number) =>
  x >= r[0] && y >= r[1] && x < r[0] + r[2] && y < r[1] + r[3];

/** Landmarks/footprints are in world pixels. Area triggers stay on the story grid. */
export class Zone {
  readonly art: (typeof world)[number];
  // Index expanded foot colliders by tile. The final maps contain hundreds of
  // rectangles, and a diagonal step can test both axes many times per frame.
  private readonly obstacles = new Map<number, number[][]>();
  constructor(readonly data: MapData) {
    const art = world.find((m) => m.id === data.zone.toLowerCase());
    if (!art) throw new Error('Missing terrain ' + data.zone);
    this.art = art;
    for (const [x = 0, y = 0, w = 0, h = 0] of art.collision.rects) {
      const r = [x - 6, y - 4, x + w + 6, y + h + 4];
      for (let j = Math.floor((y - 4) / TILE); j <= Math.floor((y + h + 4) / TILE); j++)
        for (let i = Math.floor((x - 6) / TILE); i <= Math.floor((x + w + 6) / TILE); i++) {
          const k = j * 4096 + i;
          const group = this.obstacles.get(k) ?? [];
          group.push(r);
          this.obstacles.set(k, group);
        }
    }
  }
  get width() {
    return this.art.world.width;
  }
  get height() {
    return this.art.world.height;
  }
  cellAt(at: Point): Cell {
    return [Math.floor(at.x / TILE), Math.floor(at.y / TILE)];
  }
  center(cell: Cell): Point {
    return { x: cell[0] * TILE + 16, y: cell[1] * TILE + 16 };
  }
  canStand({ x, y }: Point): boolean {
    return (
      x >= 6 &&
      y >= 4 &&
      x < this.width - 6 &&
      y < this.height - 4 &&
      !this.obstacles
        .get(Math.floor(y / TILE) * 4096 + Math.floor(x / TILE))
        ?.some(([a = 0, b = 0, right = 0, bottom = 0]) => x > a && x < right && y > b && y < bottom)
    );
  }
  areasAt(at: Point): string[] {
    const [x, y] = this.cellAt(at);
    return Object.entries(this.data.areas ?? {})
      .filter(([name, r]) => {
        const edge = name === 'sea_edge' ? this.anchor(name) : null;
        return edge ? Math.hypot(edge.x - at.x, edge.y - at.y) < 54 : inside(r, x, y);
      })
      .map(([name]) => name);
  }
  door(name: string): Point | null {
    const gate = this.art.portals.find((p) => p.id === name);
    if (gate) return { x: gate.circle[0] ?? 0, y: gate.circle[1] ?? 0 };
    return this.data.exits[name]?.to === 'expedition' ? this.anchor('hunt_gate') : null;
  }
  exitAt(at: Point): string {
    for (const k of Object.keys(this.data.exits)) {
      const d = this.door(k);
      if (d && Math.hypot(at.x - d.x, at.y - d.y) < 20) return k;
    }
    return '';
  }
  exitOpen(name: string, flags: ReadonlySet<string>): boolean {
    return this.data.exits[name]?.requires.every((flag) => flags.has(flag)) ?? false;
  }
  anchor(name: string): Point | null {
    const a = this.art.interactions.find((p) => p.id === name);
    if (a) return { x: a.x, y: a.y };
    const cell = this.data.anchors[name];
    return cell ? this.center(cell) : null;
  }
  safeArrival(wanted: Point, entry = ''): Point {
    if (this.canStand(wanted) && !this.exitAt(wanted)) return wanted;
    // A save from the old map can point into a new wall or a portal.
    for (let r = 4; r <= 64; r += 4)
      for (let i = 0; i < 16; i++) {
        const p = {
          x: wanted.x + Math.round(Math.cos((i * Math.PI) / 8) * r),
          y: wanted.y + Math.round(Math.sin((i * Math.PI) / 8) * r),
        };
        if (this.canStand(p) && !this.exitAt(p)) return p;
      }
    const spawn = this.arrival(entry) ?? this.arrival();
    if (!spawn || !this.canStand(spawn)) throw new Error('Invalid map entrance ' + this.data.zone);
    return spawn;
  }
  arrival(entry = ''): Point | null {
    const portal = this.art.portals.find((p) => p.id === entry);
    const id = portal ? 'from-' + (portal.to.split(':')[0] ?? '') : 'start';
    const a = this.art.spawns.find((p) => p.id === id);
    return a ? { x: a.x, y: a.y } : null;
  }

  /** The anchor within reach of `at` (34 px, INTERACT_RANGE), nearest first. */
  nearAnchor(at: Point, range = 34): string | null {
    let best: string | null = null;
    let distance = range;
    for (const name of Object.keys(this.data.anchors)) {
      const point = this.anchor(name);
      if (!point) continue;
      const d = Math.hypot(point.x - at.x, point.y - at.y);
      if (d <= distance) {
        best = name;
        distance = d;
      }
    }
    return best;
  }
}

export interface DialogueLine {
  readonly speaker?: string;
  readonly expression?: string;
  readonly text?: string;
  readonly choices?: readonly { readonly text: string; readonly then?: readonly DialogueLine[] }[];
}
export interface Dialogue {
  readonly id: string;
  readonly lines: readonly DialogueLine[];
}

/** The next objective in Z0 (`_opening_target`). */
export function openingTarget(flags: ReadonlySet<string>): string {
  if (!flags.has('FLAG_GEAR')) return 'sword';
  if (!flags.has('FLAG_JOURNAL')) return 'puddle';
  return flags.has('FLAG_SEA_SEEN') ? 'east' : 'sea_edge';
}
