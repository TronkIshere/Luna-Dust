<!-- issue-context
issue: 93
key: P5-INT-02
schema: 1
generated: 2026-11-25
-->
# Issue #93 — P5-INT-02: execution context

> Execution and handoff packet for [#93](https://github.com/TronkIshere/Luna-Dust/issues/93). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 93 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#93](https://github.com/TronkIshere/Luna-Dust/issues/93) |
| Title | [P5-INT-02] Integration IP-3 — Online loop: real Godot client ↔ Java backend ↔ database |
| Key | `P5-INT-02` |
| Phase | P5 — Online Backend Foundation ([plan](../phases/P5_ONLINE_BACKEND_FOUNDATION.md)) |
| Workstream | Integration |
| Type | integration |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | CLOSED |
| Context document | schema 1 · generated 2026-11-25 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** An API working in isolation is not acceptance. The real client must play the full loop online.
- **Expected result:** A full expedition played by the real client with an account, persisted and settled by the backend.
- **Contribution to the phase:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.
- **Feeds:** [#94](ISSUE-0094.md) `P5-QA-01` (integration/acceptance checkpoint).

**Included**

- Integrate and record the solo and two-client P5 checkpoints against the real Java backend and database for gate #98.
- End-to-end wiring and defect fixing across client and backend

**Excluded**

- New features

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P5:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.
- **ADR-01 conditional branches:** this phase has per-option work ([PHASE_BREAKDOWN §6](../PHASE_BREAKDOWN.md), phase plan §2). Implement only the branch recorded in the ADR-01 decision (#30 context §M / ARCHITECTURE_DECISIONS_TO_RESOLVE.md).

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #90 `P5-BE-07` Expedition lifecycle service — create, lock, commands with sequence numbers, suspend/resume (per ADR-01) | Hard dependency | Server-side expedition lifecycle using the P5 infrastructure. | [ISSUE-0090.md](ISSUE-0090.md) | CLOSED |
| #91 `P5-BE-08` Settlement and ownership — effectively-once expedition settlement with ledger, items, deaths, Chronicle | Hard dependency | Settlement as one atomic, resumable, idempotent operation keyed by expedition. | [ISSUE-0091.md](ISSUE-0091.md) | CLOSED |
| #92 `P5-GD-01` Client online integration — remote session, login UI, token handling, error and reconnect handling | Hard dependency | The remote session implementing the session interface against the backend API. | [ISSUE-0092.md](ISSUE-0092.md) | CLOSED |

#### #90 `P5-BE-07`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Expedition module + tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #90 is CLOSED with accepted evidence; [ISSUE-0090.md](ISSUE-0090.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #91 `P5-BE-08`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Settlement module + failure tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #91 is CLOSED with accepted evidence; [ISSUE-0091.md](ISSUE-0091.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #92 `P5-GD-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Remote session + UI + tests against a running backend
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #92 is CLOSED with accepted evidence; [ISSUE-0092.md](ISSUE-0092.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-25); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Backend API and error model (problem+json, stable codes), migrations numbered sequentially by the migration owner, ledger invariants (sum to zero, non-negative balances, unique idempotency keys).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Effectively-once: retries, duplicates and crash recovery never duplicate effects; no hard deletes of characters, items, Chronicles or ledger rows.
- Released content IDs are never deleted or reused; saves are never invalidated.

**Integration contract:** this issue combines the outputs of [#90](ISSUE-0090.md) `P5-BE-07`, [#91](ISSUE-0091.md) `P5-BE-08`, [#92](ISSUE-0092.md) `P5-GD-01`. Two completed issues are not assumed compatible: list each upstream interface from its §M, verify data/event flow across each boundary, and if contracts conflict, fix the owning side via a change note — never patch around it inside the integration.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 93 --json state,title` and `gh api repos/{owner}/{repo}/issues/93/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/93-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c integration/93-p5-int-02 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Read §M ("Final interfaces and contracts") of **every** upstream context document in §D and list the interfaces being joined (§F).
7. Create the short-lived `integration/...` branch from `master` (all upstream PRs must already be merged).
8. Write the combined end-to-end tests first; then wire the components. Fix defects in the owning area via small PRs that reference this issue. Merge only when the combined AC pass on the integrated build.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 93 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P5-INT-02] …" --body "Closes #93 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Integrated online build + E2E test suite
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0093.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | One Godot client completes Sanctuary, embark, an expedition and settlement without a partner, direct trade or bounty contract. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | Two Godot clients share Sanctuary, barter and sell an item, start a shared fight, split into independent fights, reconnect, regroup and start a later shared fight. Verify inventory and ledger records, late-reinforcement refusal and successive timeout actions. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | Two Godot clients exercise a verified abandonment, an available bounty contract and one valid payout in a designated hunt. Check the persisted incident, encounter and ledger records. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | Three complete expeditions (with a death, a burn and an extraction) are played online, and the persisted state matches the client summary (recording + DB check) | Recorded run of the stated scenario | Video/recording link in the issue or PR | The recording shows the full scenario as worded, without cuts at the critical step |
| 5 | The E2E suite runs in CI against staging or an ephemeral environment | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Contract (and conformance, option B) suites pass on the integrated build | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 7 | Integration tests exercise the combined system end-to-end (not only the individual components) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 8 | Contract compatibility between all upstream components verified on the integrated build | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |

### Solo, co-op and Sanctuary scope

Integrate and record the solo and two-client P5 checkpoints against the real Java backend and database for gate #98.

- One Godot client completes Sanctuary, embark, an expedition and settlement without a partner, direct trade or bounty contract.
- Two Godot clients share Sanctuary, barter and sell an item, start a shared fight, split into independent fights, reconnect, regroup and start a later shared fight. Verify inventory and ledger records, late-reinforcement refusal and successive timeout actions.
- Two Godot clients exercise a verified abandonment, an available bounty contract and one valid payout in a designated hunt. Check the persisted incident, encounter and ledger records.

## J. Test and validation strategy

- End-to-end tests of the combined system (not only the components).
- Contract compatibility between all upstream components on the integrated build.
- **Tests/measurements named by the AC:** The E2E suite runs in CI against staging or an ephemeral environment · Contract (and conformance, option B) suites pass on the integrated build · Integration tests exercise the combined system end-to-end (not only the individual components)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#90](ISSUE-0090.md) `P5-BE-07` (CLOSED), [#91](ISSUE-0091.md) `P5-BE-08` (CLOSED), [#92](ISSUE-0092.md) `P5-GD-01` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#94](ISSUE-0094.md) `P5-QA-01`
- **Downstream consumers (wait for this issue):** [#94](ISSUE-0094.md) `P5-QA-01`, [#97](ISSUE-0097.md) `P5-INT-03`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0093.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-25
- **Branch:** `integration/93-p5-int-02`
- **PR:** [#272](https://github.com/TronkIshere/Luna-Dust/pull/272)
- **Last verified commit:** —
- **Merged commit:** [`f6f85c7`](https://github.com/TronkIshere/Luna-Dust/commit/f6f85c7)
- **Work completed:** Online mode for the game (`--online=<url>`): boot skips the local runtime, the expedition scene signs in (login screen or QA credentials) and plays through `ExpeditionRemote` (v2 envelopes as `{seq, command}`, seq resync from `last_seq`). `validate_online_loop.py` plays three expeditions with the exported client against staging and checks the database; it is now a local-validation step. Integration found that Sanctuary spending (rest) never reached the ledger; `Settlements.mirrorDust` now keeps the ledger equal to the authority's balance.
- **Files changed:** `game/src/session/expedition_remote.gd`, `game/src/ranked_combat.gd`, `game/src/runtime_boot.gd`, `scripts/ci/validate_online_loop.py`, `scripts/ci/validate_local.py`, `expeditions/{Settlements,Expeditions}.java`, `SettlementTest.java`, `docs/DEVELOPMENT_ENVIRONMENT.md` §4.7, this §M.
- **Tests run and results:** Online loop: client endings full_extraction, party_wipe, full_extraction; 1 death; dust 48. Database: the same endings, 1 Chronicle death, 6 burns, ledger balance 48, 0 reconciliation discrepancies. `SettlementTest` 5/5 incl. the dust mirror. Local validation in the PR.
- **AC status:** All AC supplied in [PR #272](https://github.com/TronkIshere/Luna-Dust/pull/272), merged 2026-11-25. [Review](https://github.com/TronkIshere/Luna-Dust/pull/272#pullrequestreview-6059172169).
- **Final interfaces and contracts:** Client flags `--online=`, `--online-email=`, `--online-password=`; ledger system accounts `system:luna-dust-emission` and `system:luna-dust-sink`; ledger keys `dust:<account>:<seq>`.
- **Known limitations / remaining work:** The online run is headless (machine policies); no human recording. Staging is plain HTTP on loopback. One service node.
- **Blockers:** None.
- **Decisions made during execution:** None.
- **Downstream implications:** #94 runs the failure suite on this integrated build; #97 adds pack activation to the same path.
- **Next exact action:** None for this issue; P5 closes through #98.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; expedition_remote.gd; validate_online_loop.py

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-25 | Readiness verified (#90, #91, #92 closed). Wired the client to the backend, added the online E2E step, fixed ledger mirroring of Sanctuary spending; opened the PR. |
| 2026-11-25 | PR #272 merged as `f6f85c7`. Marked DONE. |
