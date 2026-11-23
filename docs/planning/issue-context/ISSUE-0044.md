<!-- issue-context
issue: 44
key: P2-ART-01
schema: 1
generated: 2026-11-20
-->
# Issue #44 — P2-ART-01: execution context

> Execution and handoff packet for [#44](https://github.com/TronkIshere/Luna-Dust/issues/44). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 44 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#44](https://github.com/TronkIshere/Luna-Dust/issues/44) |
| Title | [P2-ART-01] Art and VFX pipeline — palette, import pipeline, naming, sprite scales, first animation sets |
| Key | `P2-ART-01` |
| Phase | P2 — Core Foundations and First Vertical Slice ([plan](../phases/P2_FOUNDATIONS_AND_VERTICAL_SLICE.md)) |
| Workstream | Art and animation |
| Type | implementation |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** G0 approved the look. Production needs a repeatable pipeline before asset volume grows.
- **Expected result:** A documented pipeline and the first character and enemy animation sets imported into Godot.
- **Contribution to the phase:** Client and rules foundations on contract v0, content pipeline v1, contract v1, first modifier hooks, and vertical slice 1 (IP-1). Architecture-neutral until ADR-01: implement only the branch matching the recorded ADR-01 decision.
- **Feeds:** [#52](ISSUE-0052.md) `P2-INT-01` (integration/acceptance checkpoint).

**Included**

- Palette lock, Aseprite (or chosen tool) → Godot import settings, naming convention, both sprite scales
- One party character and one enemy: idle, attack, hit, death

**Excluded**

- Final art direction decisions (team-owned)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P2:** Client and rules foundations on contract v0, content pipeline v1, contract v1, first modifier hooks, and vertical slice 1 (IP-1). Architecture-neutral until ADR-01: implement only the branch matching the recorded ADR-01 decision.
- The team authors story, characters, dialogue, music, final art and detailed worldbuilding (C-12). These issues track and integrate team work; Claude must not write canonical content.
- Canon tiers and Canon Bible ownership: D-32 (#101). Canto I envelope: D-34 (#100). Framework: [WORLD_AND_CANTOS §5](../../WORLD_AND_CANTOS.md).
- Provisional technical art spec D-36: 640×360, 16 px tiles, staged combat view (validated at G0); final art direction is the team's ([GAME_DESIGN_DOCUMENT §10](../../GAME_DESIGN_DOCUMENT.md)).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #38 `P1-GATE-G0` Gate G0 — Look and feel review | Phase gate | A recorded G0 decision based on the E-06 mood piece, E-04 combat feedback and E-08 determinism. | [ISSUE-0038.md](ISSUE-0038.md) | OPEN |

#### #38 `P1-GATE-G0`

- **Why required:** Phase entry: the previous phase's exit evidence (decisions, contracts, artifacts) must be accepted.
- **Outputs needed:** G0 record in docs/planning/phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #38 is CLOSED with accepted evidence; [ISSUE-0038.md](ISSUE-0038.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#21](ISSUE-0021.md) `P1-ART-E06` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/assets/cantos/canto_NN/`, `content/cantos/canto_NN/`.
- **Paths named by the issue:**
  - `docs/ART_PIPELINE.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| G0 | owner decision / gate | [#38](ISSUE-0038.md) `P1-GATE-G0` | OPEN | Upstream: must be closed **before** this issue starts (direct) |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.
- Canonical content is authored and approved by the team (C-12, D-32).

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 44 --json state,title` and `gh api repos/{owner}/{repo}/issues/44/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/44-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/44-p2-art-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 44 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P2-ART-01] …" --body "Closes #44 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** docs/ART_PIPELINE.md; Imported assets for the slice (paths: `docs/ART_PIPELINE.md`)
- **Modify (documentation):** docs/ART_PIPELINE.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0044.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | A new sprite can be added following ART_PIPELINE.md alone (an artist dry run is recorded) | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | Both units animate in Godot at both scales | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |
| 3 | Import settings produce pixel-perfect results (capture) | Visual capture | Screenshots/captures attached to the PR | Captures cover every case named in the criterion |
| 4 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Error cases produce documented errors rather than silent failure (tests list them) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Contract compatibility verified (contract tests green) wherever a shared contract is touched | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Asset/content validation in CI where it exists; walkthrough or sign-off by the content owner.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#38](ISSUE-0038.md) `P1-GATE-G0` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** [#40](ISSUE-0040.md) `P2-GD-01`, [#45](ISSUE-0045.md) `P2-RL-01`
- **Integration point:** [#52](ISSUE-0052.md) `P2-INT-01`
- **Downstream consumers (wait for this issue):** [#52](ISSUE-0052.md) `P2-INT-01`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #38.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/ART_PIPELINE.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0044.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-24
- **Branch:** `codex/44-placeholder-art`
- **PR:** [#{pr}](https://github.com/TronkIshere/Luna-Dust/pull/198)
- **Last verified commit:** `b045238` (PR head)
- **Merged commit:** `4e6d732f3cc92401fa8b458618f02d1678000c6d`
- **Work completed:** Four original first sprite sheets, author dry run and the rendered comparison of both views and scales.
- **Files changed:** —
- **Tests run and results:** [PR-head validation](https://github.com/TronkIshere/Luna-Dust/pull/198#issuecomment-7113297052); [master receipt](https://github.com/TronkIshere/Luna-Dust/issues/44#issuecomment-7113324692), 5/5 local checks.
- **AC status:** Applicable criteria accepted. [Review and evidence](https://github.com/TronkIshere/Luna-Dust/pull/198#issuecomment-7113297052).
- **Final interfaces and contracts:** Scout and Foe have map and combat SpriteFrames; combat swaps sprites at a fixed origin.
- **Known limitations / remaining work:** The author performed the dry run. The placeholders do not lock final art.
- **Blockers:** —
- **Decisions made during execution:** [Stationary combat poses and separate map and combat sprite sets](https://github.com/TronkIshere/Luna-Dust/issues/54#issuecomment-7113038037).
- **Downstream implications:** —
- **Next exact action:** No action on the closed issue. Follow its downstream issue links.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0038.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
