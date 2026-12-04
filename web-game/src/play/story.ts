// The Canto I story campaign's rules of presentation (#445): the prologue triggers (prologue_triggers.gd), the map
// geometry of the authored zones (canto_map.gd) and the contract order (canto_campaign.gd). Story flags live in the
// page only, as on desktop; contract outcomes are the rules' settlements in the local save.

export const TILE = 32;
export const FIRST_ZONE = 'z0_cliff_outcrop';

/** Contract, then the dialogues before it (canto_campaign.gd CONTRACTS). */
export const CONTRACTS: readonly (readonly [string, readonly string[]])[] = [
  ['canto1:quest_ruins', ['canto1:dlg_first_morning', 'canto1:dlg_ruins_entry']],
  ['canto1:quest_ruins_well', ['canto1:dlg_lamp_keepers']],
  ['canto1:moonwatch_beast', ['canto1:dlg_moonwatch_temple']],
  [
    'canto1:tide_eye_matriarch',
    [
      'canto1:dlg_julian_inn',
      'canto1:dlg_alice_chapel',
      'canto1:dlg_town_talk',
      'canto1:dlg_tidecaves_entry',
      'canto1:dlg_tidecaves_deep',
    ],
  ],
  ['canto1:tidewarden', ['canto1:dlg_grotto_approach']],
];

/** Dialogue shown once when a contract's run enters a room (ROOM_DIALOGUE). */
export const ROOM_DIALOGUE: Readonly<Record<string, Readonly<Record<string, string>>>> = {
  'canto1:quest_ruins': { 'room-6': 'canto1:dlg_first_camp' },
  'canto1:quest_ruins_well': { 'room-1': 'canto1:dlg_ossuary_well', b1: 'canto1:dlg_ossuary_well' },
  'canto1:tide_eye_matriarch': { 'room-1': 'canto1:dlg_tide_pool', b1: 'canto1:dlg_tide_pool' },
};

/** What follows a fully extracted contract: flags, then dialogues (`_start_contract`, `_aftermath`). */
export const AFTER_CONTRACT: Readonly<Record<string, { flag?: string; dialogues: readonly string[] }>> = {
  'canto1:quest_ruins': { dialogues: ['canto1:dlg_merchant_settle'] },
  'canto1:quest_ruins_well': { flag: 'FLAG_ROOT_MOTHER_DOWN', dialogues: [] },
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

const FEET: readonly Point[] = [
  { x: 0, y: 0 },
  { x: -6, y: 0 },
  { x: 6, y: 0 },
  { x: 0, y: -4 },
  { x: 0, y: 4 },
];
const inside = (r: readonly [number, number, number, number], x: number, y: number) =>
  x >= r[0] && y >= r[1] && x < r[0] + r[2] && y < r[1] + r[3];

/** One authored zone: walking, areas, exits and anchors on the 32 px grid, as CantoMap. */
export class Zone {
  constructor(
    readonly data: MapData,
    private readonly walkable: readonly string[],
  ) {}

  get width(): number {
    return this.data.size[0] * TILE;
  }
  get height(): number {
    return this.data.size[1] * TILE;
  }

  cellAt(at: Point): Cell {
    return [Math.floor(at.x / TILE), Math.floor(at.y / TILE)];
  }

  center(cell: Cell): Point {
    return { x: cell[0] * TILE + TILE / 2, y: cell[1] * TILE + TILE / 2 };
  }

  walkableCell([x, y]: Cell): boolean {
    const row = this.data.rows[y];
    return row !== undefined && x >= 0 && x < row.length && this.walkable.includes(row[x] ?? '');
  }

  canWalk(at: Point): boolean {
    if (!this.walkableCell(this.cellAt(at))) return false;
    return !(this.data.collision ?? []).some((r) => inside(r, at.x, at.y));
  }

  canStand(at: Point): boolean {
    return FEET.every((f) => this.canWalk({ x: at.x + f.x, y: at.y + f.y }));
  }

  areasAt(at: Point): string[] {
    const [x, y] = this.cellAt(at);
    return Object.entries(this.data.areas ?? {})
      .filter(([, r]) => inside(r, x, y))
      .map(([name]) => name);
  }

  exitAt(at: Point): string {
    const [x, y] = this.cellAt(at);
    for (const [name, door] of Object.entries(this.data.exits)) {
      if (door.rect ? inside(door.rect, x, y) : door.cell[0] === x && door.cell[1] === y) return name;
    }
    return '';
  }

  exitOpen(name: string, flags: ReadonlySet<string>): boolean {
    return this.data.exits[name]?.requires.every((flag) => flags.has(flag)) ?? false;
  }

  anchor(name: string): Point | null {
    const cell = this.data.anchors[name];
    return cell ? this.center(cell) : null;
  }

  /** Just inside a reciprocal door, so arriving never walks straight back out; the spawn without an entry. */
  arrival(entry = ''): Point | null {
    if (!entry) return this.walkableCell(this.data.spawn) ? this.center(this.data.spawn) : null;
    const door = this.data.exits[entry];
    if (!door) return null;
    if (door.arrival_cell) {
      const at = this.center(door.arrival_cell);
      return this.canStand(at) && !this.exitAt(at) ? at : null;
    }
    const [x, y] = door.cell;
    const [w, h] = this.data.size;
    const step: Cell = x === 0 ? [1, 0] : x === w - 1 ? [-1, 0] : y === 0 ? [0, 1] : y === h - 1 ? [0, -1] : [0, 0];
    const cell: Cell = [x + step[0], y + step[1]];
    return (step[0] !== 0 || step[1] !== 0) && this.walkableCell(cell) ? this.center(cell) : null;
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
