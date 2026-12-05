# P15-SYSTEMS-01 (#450) evidence

## PR 1: settings, controls, credits, onboarding, pause (R02, R03, R04, R13, R18)

### What was ported and how
| Route | Godot source | Browser | Online/offline |
| --- | --- | --- | --- |
| R03 Settings | `settings_screen.gd`, `game_settings.gd` | `src/shared/settings-panel.ts`. It has the same tabs (Display, Audio, Language, Gameplay, Accessibility, Controls), rows and string IDs, and every change applies at once and is saved in `localStorage` (`luna.settings`). | Offline |
| R03 Controls | `settings_screen.gd` `_controls`, `GameSettings.rebind` | `src/shared/input.ts` holds the same 8 actions and Godot defaults, with keyboard and controller columns. The next key or button becomes the binding; Escape cancels. A rebind replaces the bindings of the same kind, as Godot erases events of the same class. The bindings are saved in `luna.controls`. The street, the Canto map and the menus read the bindings. | Offline |
| R04 Credits | `credits_screen.gd` | `src/features/title/credits-screen.ts`, the same lines and links, reached from the title. | Offline |
| R13 Pause | `pause_menu.gd` | `src/play/expedition.ts`. The menu action opens the pause menu outside a presentation: Resume, Settings, Journal (the run's event journal) and Leave the expedition. Leave asks first, then sends a Desperate Retreat. It is disabled in combat, with the "cannot leave during combat" tip, and while a command is pending. Escape backs out of a sub-page, then resumes. | Offline (local run) and online (co-op run, through the same host) |
| R18 Onboarding | `onboarding_panel.gd` | `src/shared/onboarding.ts` shows the six pages with Skip, Back and Next/Begin. It opens over a Sanctuary with no settled expedition, once (`luna.onboarding.seen`), and never with tutorial hints off. | Offline |
| R02 Consent | `confirm_panel.gd`, `runtime_boot.gd` `_ask_consent` | Not ported (disposition below). | n/a |

### Settings that take effect in the browser
- `language`, `text_size`, `master`/`music`/`sfx`/`ambience`, `fast_combat` and `hints`: already applied by #442 and #445.
- `brightness`: a CSS filter on the screen.
- `window_mode`: the Fullscreen API. The browser only allows it from the click that changed the setting, so a reload starts windowed.
- `scale`: the game canvases grow to at most `scale` × 640 px inside the window.
- `reduced_combat_motion`: no attack lunge on the battle stage.
- `flicker_reduction`: no colour flash on hits.
- `closeups`, `cinematic_intensity`, `shake`, `distortion_off`, `colorblind_icons` and `plain_warning` are kept and saved. The browser battle stage has no close-ups, cinematics, shake, stress distortion or colour-blind status icons yet, so these switches have nothing to turn off. The Godot effects they control are recorded in `combat_feedback.gd` and `combat_hud.gd`.

### Dispositions (AC2)
- **Keyboard and mouse:** full support. Bindings use physical key codes (`KeyboardEvent.code`), as Godot uses `physical_keycode`.
- **Controller:** the Gamepad API.
  - A pressed button becomes the code `Pad<i>` (standard mapping), so it binds, rebinds and triggers menu actions like a key.
  - The defaults follow `project.godot`: A to confirm, B to go back, X to run, Y to strike, and the d-pad to walk.
  - Confirm clicks the focused control. The d-pad moves focus in menus when no walking scene is open.
- **Touch and portrait:** outside the product target. `P15_SOURCE_INVENTORY` §6 records a landscape desktop baseline with no touch handling in `game/src`. A portrait or touch-only screen shows the notice "made for a landscape screen with a keyboard and mouse or a controller" (`web.layout_unsupported`).
- **Playtest consent (R02):** not ported. Godot asks before writing a local playtest log (`user://`). The browser writes no playtest log, so there is nothing to consent to, and no Privacy tab is shown. `playtest_consent` and `consent_asked` stay in the settings store with their defaults.

### Verification
- `node tools/e2e-local.mjs --only systems` (PASS) covers:
  - 6 tabs; `walk_up` rebound to I;
  - brightness 1.25 and flicker reduction kept after a reload;
  - 4 credit links, closed with Escape;
  - onboarding on a new Sanctuary: six pages ending on "Begin", not shown again after a reload;
  - the pause menu: Journal and Settings open and close with Escape, and Leave then confirm ends the run as `desperate_retreat`.
- Screenshots: `local-settings.png`, `local-pause.png`.
- `src/shared/input.test.ts`: the Godot defaults, same-kind replacement, and key names.
