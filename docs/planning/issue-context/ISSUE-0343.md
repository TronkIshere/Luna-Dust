<!-- issue-context
issue: 343
key: BUG
schema: 1
generated: 2026-11-27
-->
# Issue #343 — BUG: execution context

> Draft execution context for [#343](https://github.com/TronkIshere/Luna-Dust/issues/343). GitHub is the source of truth. Refresh A–L with the repository generator before acceptance; preserve §M.

## A. Identity

| Field | Value |
|---|---|
| Issue | [#343](https://github.com/TronkIshere/Luna-Dust/issues/343) |
| Title | [BUG] Sanctuary tab titles are node names and are not localized |
| Key | BUG |
| Phase | P6 |
| Type | bug |
| GitHub state at generation | OPEN |

## B. Purpose and expected outcome

Translate the four existing Sanctuary tab titles using EN/VI string IDs and refresh on a locale change. No gameplay, scene-node names, navigation or online Town behavior changes.

## C. Minimum project context

[PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md), [Canto I production spec](../../CANTO_I_PRODUCTION_SPEC.md) D-42, [workflow](../execution/GITHUB_WORKFLOW.md).

## D. Prerequisites and upstream context

No native blocked-by issues on GitHub at the snapshot. Found during #307; it is not a native dependency.

## E. Current technical state

At master 3e1ebbc51be44502b7eba9a0d6fcf7969ffb8a84, the four tabs inherit English child node names; the shared Town tab already uses its own string ID.

## F. Architecture and contracts

Client presentation only. No changes to Java, wire schemas, saves, state hashes or content pack IDs.

## G. Execution instructions

Add four tab IDs and overflow boxes; refresh built-in titles at ready and on translation notifications. Add regression coverage for EN/VI/EN, initial VI and selection stability.

## H. Files and expected changes

- `game/src/ui/sanctuary_screen.gd`
- `game/i18n/ui.en.json`, `game/i18n/ui.vi.json`, `game/i18n/ui.boxes.json`
- `game/tests/i18n_test.gd`
- This context and the context index.

## I. Acceptance criteria and verification

| # | Criterion | Verification | Evidence |
|---|---|---|---|
| 1 | With VI selected, every Sanctuary tab title is Vietnamese (test) | Godot i18n test | Pending |
| 2 | `validate_strings.py` passes | Repository validator | Pending |

## J. Test and validation strategy

Run `python scripts/ci/validate_strings.py`, `godot --headless --path game --script res://tests/i18n_test.gd`, Sanctuary and shared Sanctuary regressions, then `python scripts/ci/validate_local.py` on the latest commit. Record actual output.

## K. Dependencies and parallel work

No native blocked-by issues. Coordinate with #110 and #300 before modifying shared UI in other work.

## L. Definition of Done

Both ACs verified, context check and local validation pass, scoped review, approved merge, and post-merge evidence. No automatic closure without evidence.

## M. Execution and handoff state

- **Status:** IN PROGRESS
- **Started:** 2026-11-27
- **Branch:** `fix/343-sanctuary-tab-localization`
- **PR:** draft to be created
- **Last verified commit:** 3e1ebbc51be44502b7eba9a0d6fcf7969ffb8a84 (master source read, not runtime validated)
- **Merged commit:** —
- **Work completed:** candidate implementation and regression test authored; context draft added because the issue had no context file on master.
- **Files changed:** §H
- **Tests run and results:** JSON syntax checks only in connector; Godot, repository validators and full local validation not run (runtime and complete checkout unavailable).
- **AC status:** 0/2 verified.
- **Final interfaces and contracts:** No new public contract; four UI string IDs.
- **Known limitations:** Runtime behavior and actual font fit not yet verified; draft context must be refreshed with official generator. Existing online Town title deliberately untouched.
- **Downstream implications:** none to contracts; coordinate UI edits.
- **Blockers:** missing local Godot 4.7.2, Java 25, Docker and authenticated gh checkout for full validation.
- **Decisions made:** Vietnamese wording follows existing "Thánh Địa" vocabulary; other tab labels chosen for concise UI.
- **Next exact action:** generate/refresh context, update its index, run local checks, correct any failures, review before merge.
