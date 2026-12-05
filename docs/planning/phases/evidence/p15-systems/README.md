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

## PR 2: Sanctuary hub (R11), expedition notebook (R17), region map (R31)

| Route | Godot source | Browser | Online/offline |
| --- | --- | --- | --- |
| R11 Hub | `sanctuary_screen.gd`, `ranked_combat.gd` `_present_sanctuary`, `_hub_action`, `_embark` | `src/features/local/hub.ts` (see below) | Offline (local save) |
| R17 Notebook | `expedition_notebook.gd`, `expedition_notebook_pages.gd`, `exploration_hud.gd` `_show_notebook` | `src/play/notebook.ts` (see below) | Offline. In a co-op run the host has no presentation call, so gear and stats show "–" |
| R31 Region map | `canto_region_map.gd` | `src/play/region-map.ts` (see below) | Offline (Canto map) and online (street) |

**R11 hub** has four tabs:
- **Sanctuary:**
  - the heading line (week, Luna Dust, gold, roster);
  - the company, where selecting a member shows status, level and XP, stress, mind and the tiers they will join;
  - Hire and Decline for offers, Rest for members with stress or a mind state, and the mineral stash.
- **Prep:** four rank selectors, front first; difficulty with tier XP and the risk lines; route; Embark. "Each character can occupy only one rank" and "Choose at least one character" are checked before anything is sent.
- **Results:** the latest settlement's deaths, burns and secured loot.
- **Memorial:** everyone who has fallen.

Hub commands go to the rules on the `sanctuary` session at the revision of the last `get_sanctuary`. A refusal redraws the hub and shows the rule's reason. The browser now reads `error.reason`/`error.code` like Godot does, instead of showing `error`.

**R17 notebook** has three tabs:
- **Party:**
  - one member at a time, with previous and next;
  - vitals; gear by slot, with damage and protection;
  - combat stats, attributes and effects;
  - a "Lead party" button that sets the travel actor.
- **Pack:** items by group (food, medicine, light, tools, loot).
- **Expedition:** lantern, light band, oil, rooms to the next meal, rations carried and needed.

Gear and stats come from the rules' presentation metadata. This is a new read-only Worker call, `presentation(session, revision)`, that mirrors the desktop runtime's presentation endpoint, `ExpeditionSessions.presentation`. It is not journaled or saved. Actions stay on the expedition surface. Escape closes the notebook before it pauses.

**R31 region map:**
- the nine authored sites and the eight roads, with the current site marked;
- M opens it on the Canto map; a button opens it on the Canto map and the online street;
- Escape or M closes it, and walking stops while it is open.
- `region-map.test.ts` checks that the roads equal the exits of the authored maps, which Godot reads at runtime.

**Differences from Godot**
- The hub has no shop or supply loadout. The local `get_sanctuary` view has neither: Godot's shop list is always empty, and supplies come from the online provisions, R30, which is in PR 3.
- The notebook opens from a button instead of Tab. In the browser, Tab moves keyboard focus.
- The pack page lists items without the item catalogue's use and lore text. Using and discarding items stay on the expedition surface.

**Verification**
- `node tools/e2e-local.mjs --only hub,notebook` (PASS):
  - **hub:**
    - 4 tabs; hire (roster 4 → 5); decline (4 offers → 3);
    - the duplicate rank refused with "Each character can occupy only one rank.";
    - empty Results and Memorial pages;
    - a Desperate Retreat settles the run, and Rest is then offered to 3 members;
    - Rest with 0 Dust is refused by the rules: "The Sanctuary refused (insufficient_dust)."
  - **notebook:**
    - knight_1 has Sword "Dmg 6–11" and Mail "Prot 20%", plus their stats;
    - Next shows rogue_2, who becomes leader;
    - the Pack and Expedition pages read the run;
    - Escape closes the notebook without pausing;
    - the revision is unchanged, so no command was sent.
- `e2e-campaign.json` `region_map`: M on the cliff outcrop marks `canto1:z0_cliff_outcrop` and draws 8 roads.
- Regression: e2e 11/11, e2e-local 15/15, e2e-play 10/10, e2e-campaign PASS, e2e-online 5/5, unit 46.
