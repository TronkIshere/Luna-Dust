<!-- issue-context
issue: 394
key: P10-QB-01
schema: 1
generated: 2026-11-30
-->
# Issue #394 — P10-QB-01

## A. Identity

| Field | Value |
| --- | --- |
| Issue | [#394](https://github.com/TronkIshere/Luna-Dust/issues/394) |
| Title | [P10-QB-01] 10.1 — Build the Guild Hall Quest Board |
| Phase | [P10 milestone](https://github.com/TronkIshere/Luna-Dust/milestone/12) |
| Type | implementation |
| GitHub state at generation | OPEN |

## B. Purpose and expected outcome

Players walk up to any of the five physical boards in the Guild Hall and browse five types of papers in Godot.

## C. Minimum project context

The Canto I campaign walks the authored Z5 map. The online Town entry opens the same Hall map in a local viewport and keeps the existing Town presence session running.

## D. Prerequisites and upstream context

[Shared Sanctuary #307](https://github.com/TronkIshere/Luna-Dust/issues/307) supplies the online Town entry. #394 has no open hard prerequisite.

## E. Current technical state

The fixture presents 18 example posts over three slides in English and Vietnamese.

## F. Architecture and contracts

- The revised Hall uses the supplied 2968 × 584 pixel artwork at 1:1 scale. The south entrance and hearth share the center aisle, with walkable routes around the furniture.
- The five wall boards all open the same feed within 34 world pixels using the prompt, E or a click. The first board east of the hearth is the closest board from the south entrance.
- The visible Awakened sprite occupies 28 × 47 world pixels in the Hall, measured from its opaque bounds and aligned at the feet.
- The filter defaults to All and a slide contains six papers. The hosted order is pinned, then urgent, then newest, with ID as the stable tiebreaker.
- Returning from a detail restores focus and the current slide. A new revision shows a manual refresh action. Choosing it opens a fresh snapshot on the first slide.
- The expedition view shows known hazards and reports insufficient data for survival odds. A roster-specific estimate needs validated data from the authority.
- [Read contract v1](../../../contracts/quest-board/v1.md) is the interface between the fixture and publishing work. The same contract is recorded in [the #395 handoff](https://github.com/TronkIshere/Luna-Dust/issues/395#issuecomment-7260084983).

## G. Execution instructions

Open the board from the Z5 campaign map or enter the Hall from online Town. A provider with `page(kind, locale, cursor)` and `post(id, locale)` supplies authorized response shapes.

## H. Files and expected changes

- Hall entry and placement in `canto_campaign.gd`, `shared_sanctuary.gd` and the Z5 map. The map defines the supplied hall art, furniture collision, entrance and board positions.
- Quest Board UI, localized labels, fixture provider and targeted Godot interaction test.

## I. Acceptance criteria and verification

| # | Acceptance criterion | Evidence |
| --- | --- | --- |
| 1 | From the normal Guild Hall entry, a player can approach the board and open it through its interaction prompt. An interaction from outside range does not open it. | Godot interaction test |
| 2 | A fixture spanning at least three pages supports next and previous slide navigation, type filtering and the first and last page boundaries. | Godot interaction test |
| 3 | Opening a paper and returning restores the filter, page and focus to that paper while it remains visible. New posts signal a manual refresh without moving the current reader to another page. | Godot interaction test |
| 4 | All five paper types render appropriate details. Expedition cards distinguish player count from ready character count, and missing survival data is presented as unavailable or as qualitative risk. | Godot interaction test |
| 5 | Keyboard and pointer actions cover open, page, select, back and close. Empty and unavailable states are readable, and closing restores player control. | Godot interaction test |
| 6 | Attach verification evidence with a recorded Guild Hall path or equivalent Godot interaction test. | `game/tests/quest_board_test.gd` |

## J. Test and validation strategy

Run `quest_board_test.gd` in Godot 4.7.2 and include it in `scripts/ci/validate_local.py`. Run the map tests for reachability from the central entrance, continuity with Z4, and the hearth story flag. The interaction test checks the player sprite size and opens each of the five board locations.

## K. Dependencies and parallel work

[#395](https://github.com/TronkIshere/Luna-Dust/issues/395) can implement the hosted read and publishing authority in parallel. [#397](https://github.com/TronkIshere/Luna-Dust/issues/397) takes the board-to-expedition handoff.

## L. Definition of Done

Record acceptance evidence and complete review under the [repository workflow](../execution/GITHUB_WORKFLOW.md).

## M. Execution and handoff state

- **Status:** DONE
- **Tests run and results:** Quest Board interaction, pagination, detail and focus restoration passed in the Godot suite. See the local validation on [PR #398](https://github.com/TronkIshere/Luna-Dust/pull/398).
- **Merged commit:** `d4cb52a14038b91af22d7c2e2f65e5b3a889743c`
- **PR:** [#398](https://github.com/TronkIshere/Luna-Dust/pull/398)
- **Pull request:** [#398](https://github.com/TronkIshere/Luna-Dust/pull/398)
- **Branch:** `codex/394-p10-qb-01`
- **Last verified commit:** `e3be384` (12 local steps passed)
- **Final interfaces and contracts:** [Quest Board read contract v1](../../../contracts/quest-board/v1.md)
- **Known limitations:** Movement in the Hall is local while the player's shared presence remains in Town. Hosted papers are read from #395 through the client shipped in #396.
