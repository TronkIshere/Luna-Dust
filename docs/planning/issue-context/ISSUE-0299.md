<!-- issue-context
issue: 299
key: P6-GD-02
schema: 1
generated: 2026-11-26
-->
# Issue #299 — P6-GD-02: execution context

> Execution and handoff packet for [#299](https://github.com/TronkIshere/Luna-Dust/issues/299). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 299 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#299](https://github.com/TronkIshere/Luna-Dust/issues/299) |
| Title | [P6-GD-02] Front-end screens — title and main menu, loading screen, Settings and credits |
| Key | `P6-GD-02` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Godot client |
| Type | implementation |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** `docs/CANTO_I_PRODUCTION_SPEC.md` §5.5: the title with parallax key art, a loading screen with real progress and lore tips, and a Settings screen that folds in the #257 options.
- **Expected result:** A complete, polished front end in both languages.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- Title and menu: Continue, New Game, Online, Settings, Credits, Quit
- Loading screen with real progress (pack download, region load) and EN/VI tips
- Settings tabs: Display, Audio, Language, Gameplay, Accessibility, Controls, Privacy (layout spec §4.5)
- Pause menu (spec §4.4 item 10)
- Credits, including audio and font licences
- Move every option into Settings (spec §4.4 item 1): delete the in-HUD Shake and Flicker switches (combat_hud.tscn, ranked_combat_hud.tscn) and the stress-panel Plain switch; the boot playtest opt-in becomes a one-time consent dialog plus Settings › Privacy
- A wireframe of each screen posted on the issue before building

**Excluded**

- Art (P6-ART-07)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- Godot 4.x (latest stable at project start, pinned; edition per ADR-02), desktop first ([TECHNICAL_ARCHITECTURE §2](../../TECHNICAL_ARCHITECTURE.md)).
- `SceneRouter` autoload; a session abstraction with a local session (prototype/tests/simulator) and a remote session (Java backend); presentation code is identical for both.
- Event-driven presentation: presenters animate domain events from a queue and never compute outcomes. UI uses Control scenes and one shared Theme.
- Client language GDScript and/or C# is ADR-02; do not assume it before #31 is closed.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #102 `P6-GATE-ENTRY` P6 entry check — G1 passed, online loop and pack conventions validated, decisions recorded | Phase gate | Verify the P6 entry criteria before any production work starts. | [ISSUE-0102.md](ISSUE-0102.md) | OPEN |
| #287 `P6-LOC-01` Bilingual text pipeline — EN default and VI string tables, language switch, Vietnamese-capable pixel font | Hard dependency | Every player-facing string comes from EN/VI tables, the language switches at runtime, and both languages render crisply. | [ISSUE-0287.md](ISSUE-0287.md) | OPEN |
| #298 `P6-ART-07` Canto I front-end art — logo, title key art, loading illustrations and the UI kit | Hard dependency | A front end that sets the tone before the first step. | [ISSUE-0298.md](ISSUE-0298.md) | OPEN |

#### #102 `P6-GATE-ENTRY`

- **Why required:** Phase entry: the previous phase's exit evidence (decisions, contracts, artifacts) must be accepted.
- **Outputs needed:** Entry record in the P6 plan
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #102 is CLOSED with accepted evidence; [ISSUE-0102.md](ISSUE-0102.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #287 `P6-LOC-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** String tables and loader; Font resources with licence record
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #287 is CLOSED with accepted evidence; [ISSUE-0287.md](ISSUE-0287.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #298 `P6-ART-07`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Front-end assets in the Canto I pack
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #298 is CLOSED with accepted evidence; [ISSUE-0298.md](ISSUE-0298.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.
- [#31](ISSUE-0031.md) `P1-ADR-02` — ADR-02: the recorded decision constrains this issue.
- [#32](ISSUE-0032.md) `P1-ADR-03` — ADR-03: the recorded decision constrains this issue.
- [#92](ISSUE-0092.md) `P5-GD-01` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#67](ISSUE-0067.md) `P3-GD-04` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#65](ISSUE-0065.md) `P3-GD-03` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#62](ISSUE-0062.md) `P3-GD-02` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#58](ISSUE-0058.md) `P3-GD-01` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/` (Godot project: `assets/`, `scenes/`, `src/`).
- **Paths named by the issue:**
  - `docs/CANTO_I_PRODUCTION_SPEC.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-02 | Godot client language(s): GDScript / C# | [#31](ISSUE-0031.md) `P1-ADR-02` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-03 | Client/server contract: commands, events, state, previews (v0 in P1, then change notes) | [#32](ISSUE-0032.md) `P1-ADR-03` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Client/server contract (ADR-03): v0 from #32 `P1-ADR-03`, v1 from #48 `P2-RL-03`; changes only via a change note approved by client and rules owners (GITHUB_WORKFLOW §7).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 299 --json state,title` and `gh api repos/{owner}/{repo}/issues/299/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/299-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/299-p6-gd-02 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
10. Issue guidance: **Skills:** `/ux-design` (wireframe and spec per screen), `/team-ui`, `/ux-review` before building, `/localize` for overflow, `run` for captures, `ponytail:ponytail-review` before merge
11. Issue guidance: Skill rules for this phase: P6 plan §12.
12. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 299 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
13. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-GD-02] …" --body "Closes #299 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Front-end scenes
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0299.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every menu path works with keyboard, mouse and controller (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | The loading screen reflects real progress and never adds a fake delay (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Every setting persists and applies without a restart (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | No switch, checkbox or toggle exists outside the Settings screen (scene scan test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Screens follow the spec §4.4 principles: focus frame, Esc/B back, VI text fits (test and captures) | Visual capture | Screenshots/captures attached to the PR | Captures cover every case named in the criterion |
| 6 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Presentation tests: event order, skip/speed/interruption; state hash unchanged with effects/accessibility toggles.
- **Tests/measurements named by the AC:** Every menu path works with keyboard, mouse and controller (test) · The loading screen reflects real progress and never adds a fake delay (test) · Every setting persists and applies without a restart (test) · No switch, checkbox or toggle exists outside the Settings screen (scene scan test) · Screens follow the spec §4.4 principles: focus frame, Esc/B back, VI text fits (test and captures)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#102](ISSUE-0102.md) `P6-GATE-ENTRY` (OPEN), [#287](ISSUE-0287.md) `P6-LOC-01` (OPEN), [#298](ISSUE-0298.md) `P6-ART-07` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#113](ISSUE-0113.md) `P6-INT-01`
- **Readiness at generation:** NOT READY — 3 hard prerequisite(s) open: #102, #287, #298.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: none
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] New audio needs found during this work are appended to `P6-AUD-00`
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0299.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN PROGRESS
- **Started:** 2026-11-26
- **Branch:** `feature/299-p6-gd-02`
- **PR:** —
- **Last verified commit:** origin/master 48a1372 at branch time
- **Merged commit:** —
- **Work completed:** —
- **Files changed:** —
- **Tests run and results:** —
- **AC status:** 0/4 verified
- **Final interfaces and contracts:** —
- **Known limitations / remaining work:** —
- **Blockers:** —
- **Decisions made during execution:** —
- **Downstream implications:** —
- **Next exact action:** Wait: hard prerequisites #102, #287, #298 are open. Do not create a branch.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0102.md, ISSUE-0287.md, ISSUE-0298.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Wireframes posted (issuecomment-7183997239); building screens. |
