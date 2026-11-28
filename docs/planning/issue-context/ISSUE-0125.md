<!-- issue-context
issue: 125
key: P7-INT-01
schema: 1
generated: 2026-11-28
-->
# Issue #125 — P7-INT-01: execution context

> Execution and handoff packet for [#125](https://github.com/TronkIshere/Luna-Dust/issues/125). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 125 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#125](https://github.com/TronkIshere/Luna-Dust/issues/125) |
| Title | [P7-INT-01] Integration IP-5 — Release candidate end-to-end in a production-like environment |
| Key | `P7-INT-01` |
| Phase | P7 — Canto I Hardening and Release ([plan](../phases/P7_HARDENING_AND_RELEASE.md)) |
| Workstream | Integration |
| Type | integration |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-28 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** > **P7 disposition, 2026-11-28 ICT.** Private integration waits for accepted #118, #119, #120 and #332. Use the final P6.5 art on production-like development/staging infrastructure. Apply the existing release-relevant validation and test a labelled pre-RC development/staging save. The #117 consolidation is cancelled, #123 distribution is deferred and #124 is closed by scope decision. Keep public release and G2 on hold. [Recorded A01–A08 authorization](https://github.com/TronkIshere/Luna-Dust/issues/118#issuecomment-7235501323).

The release candidate must be proven as a whole.
- **Expected result:** The final release candidate passes the full regression suite and an end-to-end playthrough in production-like infrastructure.
- **Contribution to the phase:** Regression, security, load, ledger sanity, operations, closed beta, release candidate (IP-5) and the G2 launch decision. No new features or content.
- **Feeds:** [#126](ISSUE-0126.md) `P7-GATE-G2` (integration/acceptance checkpoint).

**Included**

- Private RC build, full regression using existing validation, migration from a labelled pre-RC development/staging save, monitoring check

**Excluded**

- Changes other than release blockers

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P7:** Regression, security, load, ledger sanity, operations, closed beta, release candidate (IP-5) and the G2 launch decision. No new features or content.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #118 `P7-QA-02` Security review — backend, authentication, admin and World Director tooling | Integration dependency | A security review with findings fixed or accepted. | [ISSUE-0118.md](ISSUE-0118.md) | OPEN |
| #119 `P7-QA-03` Performance and load tests (2× target concurrency) | Integration dependency | Load-test results against agreed targets. | [ISSUE-0119.md](ISSUE-0119.md) | OPEN |
| #120 `P7-QA-04` Ledger and economy sanity — reconciliation across Canto I flows | Integration dependency | Evidence that emission, sinks and balances reconcile. | [ISSUE-0120.md](ISSUE-0120.md) | OPEN |
| #332 `P65-GATE-01` 6.5.7 Integration and acceptance — Phase 6.5 closure: no placeholder left, one light, palette and view | Phase gate | The game ships no placeholder art and every asset belongs to one visual system. | [ISSUE-0332.md](ISSUE-0332.md) | OPEN |

#### #118 `P7-QA-02`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** docs/planning/phases/evidence/P7_SECURITY_REVIEW.md
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #118 is CLOSED with accepted evidence; [ISSUE-0118.md](ISSUE-0118.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #119 `P7-QA-03`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** docs/planning/phases/evidence/P7_LOAD_TESTS.md
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #119 is CLOSED with accepted evidence; [ISSUE-0119.md](ISSUE-0119.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #120 `P7-QA-04`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** docs/planning/phases/evidence/P7_LEDGER_SANITY.md
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #120 is CLOSED with accepted evidence; [ISSUE-0120.md](ISSUE-0120.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #332 `P65-GATE-01`

- **Why required:** Phase entry: the previous phase's exit evidence (decisions, contracts, artifacts) must be accepted.
- **Outputs needed:** Closure record in the phase plan with captures and the placeholder report
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #332 is CLOSED with accepted evidence; [ISSUE-0332.md](ISSUE-0332.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-28); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| G2 | owner decision / gate | [#126](ISSUE-0126.md) `P7-GATE-G2` | OPEN | Downstream (decided later): do not anticipate it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Backend API and error model (problem+json, stable codes), migrations numbered sequentially by the migration owner, ledger invariants (sum to zero, non-negative balances, unique idempotency keys).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Effectively-once: retries, duplicates and crash recovery never duplicate effects; no hard deletes of characters, items, Chronicles or ledger rows.

**Integration contract:** this issue combines the outputs of [#118](ISSUE-0118.md) `P7-QA-02`, [#119](ISSUE-0119.md) `P7-QA-03`, [#120](ISSUE-0120.md) `P7-QA-04`, [#332](ISSUE-0332.md) `P65-GATE-01`. Two completed issues are not assumed compatible: list each upstream interface from its §M, verify data/event flow across each boundary, and if contracts conflict, fix the owning side via a change note — never patch around it inside the integration.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 125 --json state,title` and `gh api repos/{owner}/{repo}/issues/125/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/125-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c integration/125-p7-int-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Read §M ("Final interfaces and contracts") of **every** upstream context document in §D and list the interfaces being joined (§F).
7. Create the short-lived `integration/...` branch from `master` (all upstream PRs must already be merged).
8. Write the combined end-to-end tests first; then wire the components. Fix defects in the owning area via small PRs that reference this issue. Merge only when the combined AC pass on the integrated build.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 125 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P7-INT-01] …" --body "Closes #125 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** RC evidence report
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0125.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The existing release-relevant local validation and release-pipeline checks pass on the private RC | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | A labelled pre-RC development/staging save migrates to the RC without loss (test) | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 3 | A full playthrough on production-like infrastructure completes (recording) | Recorded run of the stated scenario | Video/recording link in the issue or PR | The recording shows the full scenario as worded, without cuts at the critical step |
| 4 | Integration tests exercise the combined system end-to-end (not only the individual components) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Contract compatibility between all upstream components verified on the integrated build | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |

## J. Test and validation strategy

- End-to-end tests of the combined system (not only the components).
- Contract compatibility between all upstream components on the integrated build.
- **Tests/measurements named by the AC:** A labelled pre-RC development/staging save migrates to the RC without loss (test) · Integration tests exercise the combined system end-to-end (not only the individual components)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#118](ISSUE-0118.md) `P7-QA-02` (OPEN), [#119](ISSUE-0119.md) `P7-QA-03` (OPEN), [#120](ISSUE-0120.md) `P7-QA-04` (OPEN), [#332](ISSUE-0332.md) `P65-GATE-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#126](ISSUE-0126.md) `P7-GATE-G2`
- **Downstream consumers (wait for this issue):** [#126](ISSUE-0126.md) `P7-GATE-G2`
- **Readiness at generation:** NOT READY — 4 hard prerequisite(s) open: #118, #119, #120, #332.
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0125.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-28 ICT
- **Branch:** `integration/125-p7-int-01`
- **PR:** [#388](https://github.com/TronkIshere/Luna-Dust/pull/388)
- **Last verified commit:** PR head adb4693dd28c5edbc74c743ffc83d557616e380e on accepted baseline b703063. Matched by the verified squash on master.
- **Merged commit:** [24c2cd1](https://github.com/TronkIshere/Luna-Dust/commit/24c2cd10adc0d03885191f842731e39a6998a2ce)
- **Work completed:** Built the private RC with the accepted final P6.5 assets, migrated the labelled #120 staging save, recorded the full machine playthrough and exercised the combined system.
- **Files changed:** [RC evidence report](../phases/evidence/P7_PRIVATE_RC.md) and the focused local validator import retry and test.
- **Tests run and results:** 49 tables, 6,628 restored rows, four accounts and seven matched existing fallen-gear expiries. Full Canto I recorded with five full extractions. Packaged two-client trade, co-op, settlement and bounty passed. Mandatory validation 12/12 on the [final PR head](https://github.com/TronkIshere/Luna-Dust/pull/388#issuecomment-7241649237) and [master](https://github.com/TronkIshere/Luna-Dust/pull/388#issuecomment-7241818153).
- **AC status:** 5/5 accepted. [Private RC report](../phases/evidence/P7_PRIVATE_RC.md).
- **Final interfaces and contracts:** The accepted API, database, economy, content and wire contracts apply. Staging uses the packaged client, release service image and PostgreSQL.
- **Known limitations / remaining work:** The recording is synthetic developer evidence. The private RC and video are retained locally. #123 and #306 are deferred.
- **Blockers:** None within #125.
- **Decisions made during execution:** [A01–A08 approval](https://github.com/TronkIshere/Luna-Dust/issues/118#issuecomment-7235501323)
- **Downstream implications:** The private RC evidence is available to #126 when the Owner lifts the G2 hold. #123 and #306 remain deferred.
- **Next exact action:** Keep #126, G2 and public release on hold pending the Project Owner decision.
- **Recommended next-session reading list:** This context and §M of #118, #119, #120 and #332.

### Upstream change notices

- 2026-11-28 ICT — [#120](ISSUE-0120.md#m-execution-and-handoff-state) accepted via [PR #385](https://github.com/TronkIshere/Luna-Dust/pull/385) at fe304f5. The ledger evidence and existing economy contracts are available for private integration. [#332](ISSUE-0332.md) is the remaining acceptance gate.

### Session log

| Date | Session summary |
|---|---|
| 2026-11-28 | Private integration dependencies and the pre-RC development/staging save requirement synchronized with the scoped decision. |
| 2026-11-28 | Completed private RC integration and verified the PR #388 squash on master. |
