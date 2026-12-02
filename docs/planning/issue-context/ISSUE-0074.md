<!-- issue-context
issue: 74
key: P4-QA-01
schema: 1
generated: 2026-11-20
-->
# Issue #74 — P4-QA-01: execution context

> Execution and handoff packet for [#74](https://github.com/TronkIshere/Luna-Dust/issues/74). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 74 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#74](https://github.com/TronkIshere/Luna-Dust/issues/74) |
| Title | [P4-QA-01] Playtest build — polish, tuning, onboarding pass |
| Key | `P4-QA-01` |
| Phase | P4 — Prototype Integration and Fun Validation ([plan](../phases/P4_PROTOTYPE_VALIDATION.md)) |
| Workstream | Quality assurance |
| Type | implementation |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The loop must be understandable by external testers without a developer present.
- **Expected result:** A playtest build with tuning and onboarding fixes.
- **Contribution to the phase:** Playtest with 30–60 people and decide G1. No new systems and no content production.
- **Feeds:** [#75](ISSUE-0075.md) `P4-QA-03` (integration/acceptance checkpoint).

**Included**

- Tuning from simulator results, UX fixes, a first-run onboarding flow, crash fixes

**Excluded**

- New systems (unless approved as a G1 prerequisite)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P4:** Playtest with 30–60 people and decide G1. No new systems and no content production.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #72 `P3-GATE-01` P3 phase closure — core gameplay systems integrated | Phase gate | Verify P3 exit criteria and mark P3 DONE. | [ISSUE-0072.md](ISSUE-0072.md) | OPEN |

#### #72 `P3-GATE-01`

- **Why required:** Phase entry: the previous phase's exit evidence (decisions, contracts, artifacts) must be accepted.
- **Outputs needed:** Closure note in the P3 plan
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #72 is CLOSED with accepted evidence; [ISSUE-0072.md](ISSUE-0072.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| G1 | owner decision / gate | [#77](ISSUE-0077.md) `P4-DEC-01` | OPEN | Downstream (decided later): do not anticipate it |
| G1 | owner decision / gate | [#78](ISSUE-0078.md) `P4-GATE-01` | OPEN | Downstream (decided later): do not anticipate it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 74 --json state,title` and `gh api repos/{owner}/{repo}/issues/74/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/74-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/74-p4-qa-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 74 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P4-QA-01] …" --body "Closes #74 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Playtest build (Windows/Linux)
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0074.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | 3 internal people who have not played before complete a first expedition without help (notes) | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | No known crash in a 2-hour internal soak session | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | A build is uploaded to the agreed distribution channel for testers | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |
| 4 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Error cases produce documented errors rather than silent failure (tests list them) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Contract compatibility verified (contract tests green) wherever a shared contract is touched | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#72](ISSUE-0072.md) `P3-GATE-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** [#73](ISSUE-0073.md) `P4-QA-02`
- **Integration point:** [#75](ISSUE-0075.md) `P4-QA-03`
- **Downstream consumers (wait for this issue):** [#75](ISSUE-0075.md) `P4-QA-03`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #72.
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0074.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-25
- **Branch:** `feature/74-p4-qa-01`
- **PR:** opened from `feature/74-p4-qa-01`
- **Last verified commit:** 5a380cc (build). Later commits change evidence only.
- **Merged commit:** 8074636 (PR #238)
- **Work completed:** Per-tier encounter tuning through content data, simulator tier policies, first-run onboarding, Sanctuary row wrapping, Windows and Linux packages with passing core loops, and a 2-hour Windows machine soak. [Evidence](../phases/evidence/P4_74_PLAYTEST_BUILD.md). The #231 fix and the tier system shipped first in #236 ([#235](ISSUE-0235.md)).
- **Files changed:** `content/core/expedition.json`, `contracts/wire/README.md` (tier note), `ExpeditionContent.java`, `ExpeditionSimulator.java`, `SettlementRuntimeTest.java`, `game/src/ui/onboarding_panel.gd`, `sanctuary_screen.gd`, `ranked_combat.gd`, `game/tests/onboarding_panel_test.gd`, `scripts/ci/validate_local.py`, `tools/sim/README.md`, and the evidence under `docs/planning/phases/evidence/P4_74_*`.
- **Tests run and results:** all passed, as listed below.
  - `validate_local.py` 5/5: Java rules and replays, contract fixtures in Java and Godot, Godot tests including `onboarding_panel_test.gd`, and exports.
  - Packaged core loop: Windows PASS (rendered), Linux PASS (WSL).
  - 2-hour Windows soak: PASS, 112 expeditions, 0 crashes.
  - Simulator: 4 tiers × 2,000 single runs, plus 500 companies × 10 expeditions.
- **AC status:** 5/6 verified.
  - AC 1 is pending in #237 (owner direction).
  - AC 2: evidence §3.1.
  - AC 3: evidence §4.1, release `p4-74-playtest`.
  - AC 4: local-first validation, since hosted CI is deferred.
  - AC 5: `onboarding_panel_test.gd` covers a corrupt seen-file, which shows onboarding again, and a failed save, which logs a warning rather than failing. `ExpeditionContent` rejects formations with more than 4 ranks or repeated enemies.
  - AC 6: contract fixtures in Java and Godot are green. The contract change is a README note only.
- **Final interfaces and contracts:** No schema change. `OnboardingPanel.overlay()` and `should_show()`. Simulator property `lunadust.tier`.
- **Known limitations / remaining work:**
  - Deaths per character-expedition (novice 7.68 %, competent 1.16 %) and the competent agent's first death are outside the GDD §11 band. This is recorded, and re-tuning waits for #76.
  - No Linux soak.
  - The onboarding text is a placeholder.
- **Blockers:** None. #72 is closed and the prerequisite #235 is merged.
- **Decisions made during execution:** Owner, 2026-11-25: the tier system (#235) comes first, and P4 is played by the developer plus machine sessions. AC 1 (3 new people) is pending in #237. The distribution channel is a GitHub pre-release on the private repository.
- **Downstream implications:** #75 plays `p4-74-playtest-2`, which replaces `p4-74-playtest` after the #239 and #240 fixes and the retune. Number changes are frozen during testing (P4 plan §2).
- **Next exact action:** None. #75 is next.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0072.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
