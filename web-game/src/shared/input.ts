// Player actions with the Godot defaults (project.godot input map) and keyboard rebinding (game_settings.gd
// ACTIONS, rebind, binding). Bindings are physical key codes (KeyboardEvent.code), so they follow the key's place
// on any layout, as Godot's physical_keycode does. A rebind replaces every keyboard key of that action, as Godot's
// rebind erases the old events of the same class. Stored in localStorage: preferences only.
// Controllers use the Gamepad API: a pressed button becomes the code `Pad<index>` (the browser's standard mapping:
// face buttons 0–3 as Godot's JoyButton; the d-pad is 12–15 where Godot counts 11–14), so it binds, rebinds and matches exactly like a key.

export const ACTIONS = [
  'walk_up',
  'walk_down',
  'walk_left',
  'walk_right',
  'walk_run',
  'strike',
  'ui_accept',
  'ui_cancel',
] as const;
export type Action = (typeof ACTIONS)[number];
export type MenuAction = 'ui_accept' | 'ui_cancel';

const DEFAULTS: Record<Action, readonly string[]> = {
  walk_up: ['ArrowUp', 'KeyW', 'Pad12'],
  walk_down: ['ArrowDown', 'KeyS', 'Pad13'],
  walk_left: ['ArrowLeft', 'KeyA', 'Pad14'],
  walk_right: ['ArrowRight', 'KeyD', 'Pad15'],
  walk_run: ['ShiftLeft', 'ShiftRight', 'Pad2'],
  strike: ['Space', 'KeyF', 'Pad3'],
  ui_accept: ['Enter', 'NumpadEnter', 'Space', 'Pad0'],
  ui_cancel: ['Escape', 'Pad1'],
};
const STORE = 'luna.controls';
const listeners = new Set<() => void>();

function stored(): Partial<Record<Action, string[]>> {
  try {
    const parsed: unknown = JSON.parse(localStorage.getItem(STORE) ?? '{}');
    if (typeof parsed !== 'object' || parsed === null) return {};
    const out: Partial<Record<Action, string[]>> = {};
    for (const action of ACTIONS) {
      const codes = (parsed as Record<string, unknown>)[action];
      if (Array.isArray(codes) && codes.length > 0 && codes.every((c) => typeof c === 'string')) out[action] = codes;
    }
    return out;
  } catch {
    return {};
  }
}

let cache: Partial<Record<Action, string[]>> | null = null; // read on every frame while walking

/** The key codes bound to an action. */
export function binding(action: Action): readonly string[] {
  cache ??= stored();
  return cache[action] ?? DEFAULTS[action];
}

export const isPad = (code: string): boolean => code.startsWith('Pad');

/** The bound key, for display ("W", "Shift", "Enter"); a controller button shows as its index. */
export function keyName(code: string): string {
  if (isPad(code)) return code.replace('Pad', '#');
  return (
    code
      .replace(/^Key/, '')
      .replace(/^Digit/, '')
      .replace(/(Left|Right)$/, '') || code
  );
}

/** Binds one key or button to the action, replacing its bindings of the same kind (Godot rebind). */
export function rebind(action: Action, code: string): void {
  const kept = binding(action).filter((c) => isPad(c) !== isPad(code));
  localStorage.setItem(STORE, JSON.stringify({ ...stored(), [action]: [code, ...kept] }));
  cache = null;
  for (const listener of listeners) listener();
}

export function resetBindings(): void {
  localStorage.removeItem(STORE);
  cache = null;
  for (const listener of listeners) listener();
}

export function onBindingsChange(listener: () => void, signal: AbortSignal): void {
  listeners.add(listener);
  signal.addEventListener('abort', () => listeners.delete(listener), { once: true });
}

export const matches = (action: Action, event: KeyboardEvent): boolean => binding(action).includes(event.code);

// Held keys, for continuous actions (walking). Cleared when the window loses focus so no key sticks.
const held = new Set<string>();
addEventListener('keydown', (event) => {
  if (
    event.repeat ||
    event.ctrlKey ||
    event.altKey ||
    event.metaKey ||
    event.target instanceof HTMLInputElement ||
    event.target instanceof HTMLTextAreaElement ||
    event.target instanceof HTMLSelectElement
  )
    return;
  held.add(event.code);
});
document.addEventListener('visibilitychange', () => {
  if (document.hidden) held.clear();
});
addEventListener('keyup', (event) => held.delete(event.code));
addEventListener('blur', () => held.clear());

// Controllers: each frame, a button that went down is sent as a keydown with code `Pad<i>` (so menus, rebinding
// and every onAction handler see it), and held buttons join `held`. Confirm on a focused control clicks it, and the
// d-pad moves focus between controls when nothing on screen is walking, as Godot's focus neighbours do.
const padDown = new Set<string>();
const walking = new Set<() => boolean>();
/** Screens with a walking avatar claim the d-pad while they are open. */
export function claimWalking(signal: AbortSignal, active: () => boolean): void {
  walking.add(active);
  signal.addEventListener('abort', () => walking.delete(active), { once: true });
  document.addEventListener(
    'keydown',
    (event) => {
      if (
        event.code.startsWith('Arrow') &&
        active() &&
        !(
          event.target instanceof HTMLInputElement ||
          event.target instanceof HTMLSelectElement ||
          event.target instanceof HTMLTextAreaElement
        )
      )
        event.preventDefault();
    },
    { signal },
  );
}
let polling = false;
function pollPads(): void {
  const now = new Set<string>();
  for (const pad of navigator.getGamepads()) pad?.buttons.forEach((b, i) => b.pressed && now.add(`Pad${String(i)}`));
  for (const code of now) {
    if (padDown.has(code)) continue;
    held.add(code);
    const target = document.activeElement ?? document.body;
    const event = new KeyboardEvent('keydown', { code, bubbles: true, cancelable: true });
    if (target.dispatchEvent(event)) padDefault(code, target);
  }
  for (const code of padDown) if (!now.has(code)) held.delete(code);
  padDown.clear();
  for (const code of now) padDown.add(code);
  polling = navigator.getGamepads().some(Boolean);
  if (polling) requestAnimationFrame(pollPads);
}
function padDefault(code: string, target: Element): void {
  if (binding('ui_accept').includes(code) && target instanceof HTMLElement && target !== document.body) target.click();
  const step =
    binding('walk_down').includes(code) || binding('walk_right').includes(code)
      ? 1
      : binding('walk_up').includes(code) || binding('walk_left').includes(code)
        ? -1
        : 0;
  if (step === 0 || [...walking].some((active) => active())) return;
  const controls = [...document.querySelectorAll<HTMLElement>('button:not([disabled]), select, input, a[href]')].filter(
    (e) => e.offsetParent !== null,
  );
  const at = controls.indexOf(target as HTMLElement);
  controls[(at + step + controls.length) % controls.length]?.focus();
}
addEventListener('gamepadconnected', () => {
  if (!polling) pollPads();
});

/** True while any key bound to the action is held. */
export const pressed = (action: Action): boolean => binding(action).some((code) => held.has(code));

/** Calls the handler for the action until the signal aborts. */
export function onAction(action: MenuAction, handler: () => void, signal: AbortSignal): void {
  window.addEventListener(
    'keydown',
    (event) => {
      if (event.repeat || !matches(action, event)) return;
      event.preventDefault();
      handler();
    },
    { signal },
  );
}
