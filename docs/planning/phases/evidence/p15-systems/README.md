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

## PR 3: Quest Board (R26, R27), forge (R28), market and orders (R29), provisions (R30)

### What was ported and how
| Route | Godot | Web |
| --- | --- | --- |
| R26 Quest Board (hosted) | `quest_board.gd`, `quest_board_actions.gd`, `hosted_quest_board.gd`, `ranked_combat.gd` `_open_board_prep` | `src/shared/quest-board.ts` (UI), `src/features/online/town.ts` `hostedBoard` (source). Kinds filter, pages of six with cursors, a detail with facts, event sign-up and waitlist, recruitment applications (apply, approve, reject, confirm a held seat against the service's own clock pair, withdraw), My activity, Form party, and Prepare. The board re-reads the first page every 15 s and offers "new posts" when the revision changes. Each write is followed by a fresh read; nothing is guessed locally. |
| R27 Offline preview | `quest_board.gd` + `quest_board_fixture.gd` | `src/shared/quest-board-fixture.ts`, the same UI with `hosted: null`. It opens from any `quest_board*` anchor in the Z5 guild hall on the Canto map. It is labelled "Preview" and has no action buttons. |
| R28 Forge | `sanctuary_forge.gd` | `forgePanel`. Craft: group, recipe, batches, quote, materials (have/need), and unlock or availability gates. Maintenance: equipment, recipient, wear line, projected wear, overhaul cost and materials. Equip, unequip, patch, overhaul and salvage are enabled by the same rules as the Godot panel; the service decides. |
| R29 Market and orders | `sanctuary_market.gd` | `marketPanel`: Browse (category, search, a whole-lot purchase with a confirm step), Sell (stock, quantity, price in LD with whole cents, net/burn/treasury quote), Orders and history (receipts, cancel), Orders (accept, deliver, cancel), and lot provenance (trace). `priceMinor` and `amount` match `_price_minor` and `_amount`, with a comma decimal in vi (`town.test.ts`). |
| R30 Provisions | `ranked_combat.gd` `_refresh_provisions`, `_setup_supplies`, `canto_campaign.gd` `_buy_provisions` | `provisionsPanel` (prices, owned, Gold, buy one). The co-op Ready form now packs personal supplies from provisions stock (≤ 16 each) and sends `{roster, supplies}`. Embark sends `quest_paper_id` and `party_revision` when the party was prepared from a board paper; the route is then locked, and the preparation can be cancelled. |

### AC1: every inventoried route
| Routes | Status | Where |
| --- | --- | --- |
| R01, R05, R06 | Done (#442) | title, loading, Quit disposition |
| R02 | Disposition: not ported (no playtest log in the browser) | PR 1 |
| R03, R04, R13, R18 | Done | PR 1 |
| R07, R09, R10, R12, R14–R16 | Done (#445) | campaign, expedition, combat |
| R08, R19–R25 | Done (#449) | sign-in, street, co-op, trade, recovery, bounties, guild |
| R11, R17, R31 | Done | PR 2 |
| R26–R30 | Done | this PR |
| R32–R34 | WALLET-01 #453 (D-64 HOLD) | not part of #450 |

Availability follows the service. The market and orders show "The market is currently closed." because the service keeps them behind `luna.market.enabled` (default off, `MaterialMarket`, `CraftingOrders`). A new account sees the smith gate and the Gold the service reports.

### AC3: online versus offline
- Online routes are reached only through "Online (Sanctuary)", which asks for sign-in first.
- The Canto map's guild hall board is the offline preview and says so.
- The street lists Quest Board, Forge, Market and Supplies next to the #449 services. Each one calls the service; a closed or unavailable service shows its message, not an empty page.

### AC4: per feature group
| Group | Read | Write in the e2e (`e2e-online-town.json`) | Rejection or empty state shown | Offline |
| --- | --- | --- | --- | --- |
| Quest Board | first page, total, and My activity | `POST /parties` → "Forming party created." | "No papers for this type." (empty hosted board) | preview (R27) |
| Provisions | prices, owned, Gold | `POST /provisions/v1` → refused `insufficient_funds` (a new account has 0 Gold), shown as "The Sanctuary refused (insufficient_funds)." | the same | n/a (O) |
| Forge | 13 recipes, quote, 4 gear rows | Craft disabled client-side, as in Godot (0 Gold, no materials) | "Forge unavailable." if the read fails | n/a (O) |
| Market and orders | balance; the closed state | none: the service has the market off by default (above) | "The market is currently closed." | n/a (O) |
| Co-op supplies and preparation | stock for the Ready form | `ready {roster, supplies: []}` and `embark` in every co-op scenario (all PASS) | `party_changed` when a paper was prepared for another party | n/a (O) |

The successful forge, market and order writes need Gold, ore extraction and the market flag. A new e2e account has none of them, and seeding them is server-side test setup, so these paths are covered by the service's own tests, not by this browser e2e.

### Differences from Godot
- The board is a DOM dialog over the street or the Canto map, not the paper-pinned board art. The art pass replaces the look; the IDs stay the same.
- The guild hall interior is not instanced in the street (shortcut noted in `sanctuary-screen.ts`). The board, forge, market and supplies are toolbar buttons.

### Verification
- `e2e-online --only town-services` PASS.
- `e2e-campaign` `quest_board`: 18 papers, a first page of 6, 4 after the expedition filter, 8 facts on `well`, and 0 action buttons.
- Regression: e2e 11/11, e2e-local 15/15, e2e-play 10/10, e2e-campaign PASS, e2e-online 6/6, unit 48.
