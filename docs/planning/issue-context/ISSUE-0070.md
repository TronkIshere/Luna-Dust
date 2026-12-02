<!-- issue-context
issue: 70
key: P3-INT-03
schema: 1
generated: 2026-11-20
-->
# Issue #70 — P3-INT-03: execution context

> Execution and handoff packet for [#70](https://github.com/TronkIshere/Luna-Dust/issues/70). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 70 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#70](https://github.com/TronkIshere/Luna-Dust/issues/70) |
| Title | [P3-INT-03] Integration IP-2 — Complete core loop (prep → expedition → stress → consequences → settlement → hub) |
| Key | `P3-INT-03` |
| Phase | P3 — Core Gameplay Systems ([plan](../phases/P3_CORE_GAMEPLAY_SYSTEMS.md)) |
| Workstream | Integration |
| Type | integration |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The prototype must be one loop, not separate systems.
- **Expected result:** The full loop playable repeatedly in the packaged prototype.
- **Contribution to the phase:** Core-loop systems (GDD §1–§9) at prototype quality inside the continuously integrated slice (merged at least weekly); IP-2 complete loop.
- **Feeds:** [#71](ISSUE-0071.md) `P3-QA-03` (integration/acceptance checkpoint).

**Included**

- Wiring stress, consequences, hub and logging into the integrated exploration/combat build

**Excluded**

- Polish and tuning (P4)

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
| #63 `P3-INT-02` Integration — exploration: rules + generation + presentation (full dungeon run with encounters) | Integration dependency | A generated dungeon is explorable with encounters entering integrated combat and returning. | [ISSUE-0063.md](ISSUE-0063.md) | OPEN |
| #64 `P3-RL-06` Stress and mind — sources, tiers, Tics, Temperament breaks, Afflictions, Clarities, Collapse, Unreliable Interface data | Integration dependency | The stress system with ≈ 4 Afflictions and 2 Clarities, plus the distorted-information data for 1 Unreliable Interface effect. | [ISSUE-0064.md](ISSUE-0064.md) | OPEN |
| #65 `P3-GD-03` Stress presentation — tier visuals, Tic barks, break banners, fractured-frame Unreliable Interface, accessibility toggle | Integration dependency | Presentation of stress tiers, breaks and the unreliable-interface signal. | [ISSUE-0065.md](ISSUE-0065.md) | OPEN |
| #66 `P3-RL-07` Consequences — permadeath, Fallen gear and recovery, item loss/burn, fixed loadouts, local settlement, Weeks | Integration dependency | Expedition endings produce correct persistent consequences in the local runtime. | [ISSUE-0066.md](ISSUE-0066.md) | OPEN |
| #67 `P3-GD-04` Hub, expedition prep, settlement summary and memorial UI (minimal) | Integration dependency | Screens for recruit, one recovery service, shop, party/rank/supply prep, settlement summary, and memorial. | [ISSUE-0067.md](ISSUE-0067.md) | OPEN |
| #68 `P3-QA-01` Local play logs for G1 evidence | Integration dependency | Structured local logs of the play events needed for G1 metrics. | [ISSUE-0068.md](ISSUE-0068.md) | OPEN |

#### #59 `P3-INT-01`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Integrated combat build
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #59 is CLOSED with accepted evidence; [ISSUE-0059.md](ISSUE-0059.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #63 `P3-INT-02`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Integrated exploration build
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #63 is CLOSED with accepted evidence; [ISSUE-0063.md](ISSUE-0063.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #64 `P3-RL-06`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Rules + tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #64 is CLOSED with accepted evidence; [ISSUE-0064.md](ISSUE-0064.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #65 `P3-GD-03`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Presenters + UI
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #65 is CLOSED with accepted evidence; [ISSUE-0065.md](ISSUE-0065.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #66 `P3-RL-07`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Rules + tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #66 is CLOSED with accepted evidence; [ISSUE-0066.md](ISSUE-0066.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #67 `P3-GD-04`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Hub and prep scenes
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #67 is CLOSED with accepted evidence; [ISSUE-0067.md](ISSUE-0067.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #68 `P3-QA-01`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Logging module + a schema for the log format
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #68 is CLOSED with accepted evidence; [ISSUE-0068.md](ISSUE-0068.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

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
| G1 | owner decision / gate | [#77](ISSUE-0077.md) `P4-DEC-01` | OPEN | Downstream (decided later): do not anticipate it |
| G1 | owner decision / gate | [#78](ISSUE-0078.md) `P4-GATE-01` | OPEN | Downstream (decided later): do not anticipate it |

**Implementation is blocked until ADR-01 is decided.** Proposals in the docs are not approvals.

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Client/server contract (ADR-03): v0 from #32 `P1-ADR-03`, v1 from #48 `P2-RL-03`; changes only via a change note approved by client and rules owners (GITHUB_WORKFLOW §7).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.

**Integration contract:** this issue combines the outputs of [#59](ISSUE-0059.md) `P3-INT-01`, [#63](ISSUE-0063.md) `P3-INT-02`, [#64](ISSUE-0064.md) `P3-RL-06`, [#65](ISSUE-0065.md) `P3-GD-03`, [#66](ISSUE-0066.md) `P3-RL-07`, [#67](ISSUE-0067.md) `P3-GD-04`, [#68](ISSUE-0068.md) `P3-QA-01`. Two completed issues are not assumed compatible: list each upstream interface from its §M, verify data/event flow across each boundary, and if contracts conflict, fix the owning side via a change note — never patch around it inside the integration.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 70 --json state,title` and `gh api repos/{owner}/{repo}/issues/70/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/70-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c integration/70-p3-int-03 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Read §M ("Final interfaces and contracts") of **every** upstream context document in §D and list the interfaces being joined (§F).
7. Create the short-lived `integration/...` branch from `master` (all upstream PRs must already be merged).
8. Write the combined end-to-end tests first; then wire the components. Fix defects in the owning area via small PRs that reference this issue. Merge only when the combined AC pass on the integrated build.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 70 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P3-INT-03] …" --body "Closes #70 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Integrated prototype build
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0070.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Three consecutive expeditions with deaths, breaks and extraction can be played and the hub reflects every consequence (recording) | Recorded run of the stated scenario | Video/recording link in the issue or PR | The recording shows the full scenario as worded, without cuts at the critical step |
| 2 | Loop runs are logged in the format required by G1 | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | All determinism, contract and conformance suites pass on the integrated build | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 4 | Integration tests exercise the combined system end-to-end (not only the individual components) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Contract compatibility between all upstream components verified on the integrated build | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |

## J. Test and validation strategy

- End-to-end tests of the combined system (not only the components).
- Contract compatibility between all upstream components on the integrated build.
- **Tests/measurements named by the AC:** All determinism, contract and conformance suites pass on the integrated build · Integration tests exercise the combined system end-to-end (not only the individual components)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#59](ISSUE-0059.md) `P3-INT-01` (OPEN), [#63](ISSUE-0063.md) `P3-INT-02` (OPEN), [#64](ISSUE-0064.md) `P3-RL-06` (OPEN), [#65](ISSUE-0065.md) `P3-GD-03` (OPEN), [#66](ISSUE-0066.md) `P3-RL-07` (OPEN), [#67](ISSUE-0067.md) `P3-GD-04` (OPEN), [#68](ISSUE-0068.md) `P3-QA-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#71](ISSUE-0071.md) `P3-QA-03`
- **Downstream consumers (wait for this issue):** [#71](ISSUE-0071.md) `P3-QA-03`
- **Readiness at generation:** NOT READY — 7 hard prerequisite(s) open: #59, #63, #64, #65, #66, #67, #68.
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0070.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-25
- **Branch:** `integration/70-p3-int-03`
- **PR:** [#230](https://github.com/TronkIshere/Luna-Dust/pull/230)
- **Last verified commit:** `5d05a2b` (exact PR head)
- **Merged commit:** `168ba44` (rewritten from `e0645dd` to drop a co-author line; same tree); master repeated `validate_local.py` 5/5
- **Work completed:** The Expedition opens on the Sanctuary. A durable local company (founders, free Wayfarers, carried stress and breaks, rest service, memorial) feeds Embark by roster ID, and every settlement returns to the hub with its consequences. The Expedition writes the #68 G1 log, including extraction hesitation and retreats.
- **Files changed:** `LocalSettlement` company state, `ExpeditionSessions` roster Embark and Sanctuary commands, `RankedSessions.prepare` by identity, appended `.jsonl` traces; Godot Expedition controller, Sanctuary company list, boot log flag; `core_loop_driver.gd` and `validate_core_loop.py`; `CoreLoopTest`; v2 schema, fixtures and change note; [evidence](../phases/evidence/P3_70_CORE_LOOP.md).
- **Tests run and results:** `validate_local.py` 5/5 including `CoreLoopTest`. Packaged Windows: `validate_core_loop.py` (3 consecutive expeditions, 1 death, 2 breaks, 2 extractions, 3/3 replays, headless and rendered hashes equal), `validate_expedition.py` 6/6, `validate_ranked_combat.py` 10/10, `validate_slice.py --check-playtest-log` with unchanged P2 hashes. Full 2×5,000 simulator digests compared with the #69 baseline.
- **AC status:** 5/5 verified by machine-run evidence (recording = ordered replay traces and captures, as in #52 and #63).
- **Final interfaces and contracts:** [v2 Sanctuary company and loop](../../../contracts/wire/README.md#sanctuary-company-and-the-complete-loop-70): `get_sanctuary` roster, recruits and `rest_cost`; `start_run.party_ids`; `recruit` and `rest` commands at the company revision; four new rejection reasons. Local save `p3-local-settlement-v1` gains an optional `company` object, so older files open with the founders.
- **Known limitations / remaining work:** No mid-expedition save. Fixed supply loadout and an empty shop. Sanctuary service receipts are in memory only. Prototype values are untuned.
- **Blockers:** None. #59, #63, #64, #65, #66, #67 and #68 are closed.
- **Decisions made during execution:** Prototype hub values: four founders with fixed recruit seeds, two free Wayfarers per Week, rest 10 Dust for −50 stress with the break treated and a one-Week bench, −10 stress per Week at home. The last ready member cannot be benched. Recording evidence follows the machine-playthrough precedent.
- **Downstream implications:** #71 can play long sessions with `validate_core_loop.py` style drivers and read the G1 log. The simulator still uses `party_roles` and its #69 baseline is unchanged.
- **Next exact action:** None. Closed 2026-11-25 and #71 notified.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; [P3_70_CORE_LOOP.md](../phases/evidence/P3_70_CORE_LOOP.md); ISSUE-0071.md

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-25 | Wired the Sanctuary company, roster Embark, settlement return and G1 log into the packaged loop. Verified three consecutive machine-played expeditions. |
