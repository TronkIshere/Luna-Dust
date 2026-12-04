// Menu actions with the Godot defaults (project.godot: ui_accept Enter/Space, ui_cancel Escape). Rebinding is a
// SYSTEMS feature; screens only name the action.
export type MenuAction = 'ui_accept' | 'ui_cancel';

const KEYS: Record<MenuAction, readonly string[]> = { ui_accept: ['Enter', ' '], ui_cancel: ['Escape'] };

/** Calls the handler for the action until the signal aborts. */
export function onAction(action: MenuAction, handler: () => void, signal: AbortSignal): void {
  window.addEventListener(
    'keydown',
    (event) => {
      if (KEYS[action].includes(event.key) && !event.repeat) {
        event.preventDefault();
        handler();
      }
    },
    { signal },
  );
}
