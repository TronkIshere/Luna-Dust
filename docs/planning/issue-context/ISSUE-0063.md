<!-- issue-context
issue: 63
key: P3-INT-02
schema: 1
generated: 2026-11-20
-->
# Issue #63 — P3-INT-02: execution context

> Execution and handoff packet for [#63](https://github.com/TronkIshere/Luna-Dust/issues/63). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 63 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#63](https://github.com/TronkIshere/Luna-Dust/issues/63) |
| Title | [P3-INT-02] Integration — exploration: rules + generation + presentation (full dungeon run with encounters) |
| Key | `P3-INT-02` |
| Phase | P3 — Core Gameplay Systems ([plan](../phases/P3_CORE_GAMEPLAY_SYSTEMS.md)) |
| Workstream | Integration |
| Type | integration |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Exploration and its transition into integrated combat must work together.
- **Expected result:** A generated dungeon is explorable with encounters entering integrated combat and returning.
- **Contribution to the phase:** Core-loop systems (GDD §1–§9) at prototype quality inside the continuously integrated slice (merged at least weekly); IP-2 complete loop.
- **Feeds:** [#70](ISSUE-0070.md) `P3-INT-03` (integration/acceptance checkpoint).

**Included**

- Exploration ↔ combat transitions, light and hunger across the run, extraction and Desperate Retreat

**Excluded**

- Stress and consequences integration (P3-INT-03)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P3:** Core-loop systems (GDD §1–§9) at prototype quality inside the continuously integrated slice (merged at least weekly); IP-2 complete loop.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.
- **ADR-01 conditional branches:** this phase has per-option work ([PHASE_BREAKDOWN §6](../PHASE_BREAKDOWN.md), phase plan §2). Implement only the branch recorded in the ADR-01 decision (#30 context §M / ARCHITECTURE_DECISIONS_TO_RESOLVE.md).

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #59 `P3-INT-01` Integration — combat: characters + classes/skills + enemy AI + combat rules + combat presentation | Integration dependency | Playable fights with any combination of the 4 classes against the prototype enemies. | [ISSUE-0059.md](ISSUE-0059.md) | OPEN |
| #60 `P3-RL-04` Exploration rules — light, hunger, pack, curios, traps, checks, encounters, camping, extraction, Desperate Retreat | Integration dependency | Exploration rules producing deterministic events per room transition and interaction. | [ISSUE-0060.md](ISSUE-0060.md) | OPEN |
| #61 `P3-RL-05` Simple seeded dungeon generation with invariant tests | Integration dependency | A generator meeting the GDD §5 invariants, with the approach recorded. | [ISSUE-0061.md](ISSUE-0061.md) | OPEN |
| #62 `P3-GD-02` Exploration presentation — light states, fog, interactions, minimap, pack and hunger UI | Integration dependency | Presenters and UI for all exploration events. | [ISSUE-0062.md](ISSUE-0062.md) | OPEN |

#### #59 `P3-INT-01`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Integrated combat build
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #59 is CLOSED with accepted evidence; [ISSUE-0059.md](ISSUE-0059.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #60 `P3-RL-04`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Rules + tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #60 is CLOSED with accepted evidence; [ISSUE-0060.md](ISSUE-0060.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #61 `P3-RL-05`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Generator + invariant test suite + approach note
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #61 is CLOSED with accepted evidence; [ISSUE-0061.md](ISSUE-0061.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #62 `P3-GD-02`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Presenters + UI
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #62 is CLOSED with accepted evidence; [ISSUE-0062.md](ISSUE-0062.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-01 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |

**Implementation is blocked until ADR-01 is decided.** Proposals in the docs are not approvals.

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Client/server contract (ADR-03): v0 from #32 `P1-ADR-03`, v1 from #48 `P2-RL-03`; changes only via a change note approved by client and rules owners (GITHUB_WORKFLOW §7).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.

**Integration contract:** this issue combines the outputs of [#59](ISSUE-0059.md) `P3-INT-01`, [#60](ISSUE-0060.md) `P3-RL-04`, [#61](ISSUE-0061.md) `P3-RL-05`, [#62](ISSUE-0062.md) `P3-GD-02`. Two completed issues are not assumed compatible: list each upstream interface from its §M, verify data/event flow across each boundary, and if contracts conflict, fix the owning side via a change note — never patch around it inside the integration.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 63 --json state,title` and `gh api repos/{owner}/{repo}/issues/63/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/63-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c integration/63-p3-int-02 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Read §M ("Final interfaces and contracts") of **every** upstream context document in §D and list the interfaces being joined (§F).
7. Create the short-lived `integration/...` branch from `master` (all upstream PRs must already be merged).
8. Write the combined end-to-end tests first; then wire the components. Fix defects in the owning area via small PRs that reference this issue. Merge only when the combined AC pass on the integrated build.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 63 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P3-INT-02] …" --body "Closes #63 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Integrated exploration build
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0063.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | 5 generated dungeons are played from entry to extraction including ≥ 2 fights each (recordings) | Recorded run of the stated scenario | Video/recording link in the issue or PR | The recording shows the full scenario as worded, without cuts at the critical step |
| 2 | A Desperate Retreat ends the run with the expected outcome state (test) | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 3 | Replays reproduce identical hashes | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Integration tests exercise the combined system end-to-end (not only the individual components) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Contract compatibility between all upstream components verified on the integrated build | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |

## J. Test and validation strategy

- End-to-end tests of the combined system (not only the components).
- Contract compatibility between all upstream components on the integrated build.
- **Tests/measurements named by the AC:** 5 generated dungeons are played from entry to extraction including ≥ 2 fights each (recordings) · A Desperate Retreat ends the run with the expected outcome state (test) · Integration tests exercise the combined system end-to-end (not only the individual components)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#59](ISSUE-0059.md) `P3-INT-01` (OPEN), [#60](ISSUE-0060.md) `P3-RL-04` (OPEN), [#61](ISSUE-0061.md) `P3-RL-05` (OPEN), [#62](ISSUE-0062.md) `P3-GD-02` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#70](ISSUE-0070.md) `P3-INT-03`
- **Downstream consumers (wait for this issue):** [#70](ISSUE-0070.md) `P3-INT-03`
- **Readiness at generation:** NOT READY — 4 hard prerequisite(s) open: #59, #60, #61, #62.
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
- [ ] Merging the upstream PRs alone does NOT satisfy this issue. The combined AC above must pass on the integrated build.
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0063.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-24
- **Branch:** `codex/63-expedition-integration`
- **PR:** [#225](https://github.com/TronkIshere/Luna-Dust/pull/225)
- **Last verified commit:** `430c6a7` (PR head)
- **Merged commit:** `1ba1a9dbe632a5bb5eb08c83a039f80ffcb4af1e`
- **Work completed:** Connected the #61 generator, #60 exploration rules, #59 ranked combat and #62 presentation in the exported Expedition route. The Java authority carries character HP/stress, formation, light and supplies through battle and back to exploration.
- **Files changed:** Java expedition runtime and content, Godot boot and expedition controller, additive v2 commands/response shapes, Java and Godot integration fixtures and packaged proof.
- **Tests run and results:** [Six packaged runs and replays](../phases/evidence/P3_63_EXPEDITION.md), including five distinct extracts with two fights each, a Desperate Retreat, real 16-slot rejections with recovery and a reordered trace control. Full exact-head local validation is attached to the PR review.
- **AC status:** All five pass by packaged integration, ordered replay and shared Java/Godot contract cases. Runtime proof is Windows. Linux export is checked by the full local suite.
- **Final interfaces and contracts:** [Playable expedition v2](../../../contracts/wire/README.md#playable-expedition-63). New loopback expedition endpoint, while the Phase 2 route and ranked sandbox retain their own endpoints.
- **Known limitations / remaining work:** Stress breaks, permanent Fallen gear and settlement are assigned to subsequent Phase 3 issues. The five evidence routes use a fixed four-class roster and preset prototype feature placements on seeded maps.
- **Blockers:** None. #59, #60, #61 and #62 are closed and accepted.
- **Decisions made during execution:** A generated main route contains two prototype encounters and the opening pack starts full so the curio teaches the pack limit. Public room map excludes undiscovered hidden rooms. Combat and exploration revisions continue together for one run.
- **Downstream implications:** #70 can connect the completion projection and Java snapshot lineage to settlement. #69 can reuse the expedition runtime rather than reimplementing the loop.
- **Next exact action:** No action on the closed issue. Follow its downstream or open follow-up links.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0059.md, ISSUE-0060.md, ISSUE-0061.md, ISSUE-0062.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-24 | Verified all four prerequisites closed and launched six automated playthroughs from the packaged Windows app. |
