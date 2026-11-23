<!-- issue-context
issue: 37
key: P1-INT-01
schema: 1
generated: 2026-11-20
-->
# Issue #37 — P1-INT-01: execution context

> Execution and handoff packet for [#37](https://github.com/TronkIshere/Luna-Dust/issues/37). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 37 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#37](https://github.com/TronkIshere/Luna-Dust/issues/37) |
| Title | [P1-INT-01] Integrate P1 decisions into the architecture baseline note (including tentative ADR-08) |
| Key | `P1-INT-01` |
| Phase | P1 — Research and Technical Spikes ([plan](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md)) |
| Workstream | Integration |
| Type | integration |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** P2 builds on one consistent baseline. Separate ADR decisions can conflict unless they are consolidated and checked together.
- **Expected result:** A single architecture baseline note consistent with all P1 decisions, plus the tentative ADR-08 framework recommendation.
- **Contribution to the phase:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- **Feeds:** [#39](ISSUE-0039.md) `P1-GATE-01` (integration/acceptance checkpoint).

**Included**

- Consistency check across ADR-01/02/03/04/05/07/09/10
- Tentative ADR-08 recommendation from R-4/E-10/E-11
- Updates to TECHNICAL_ARCHITECTURE.md where decisions now apply

**Excluded**

- New decisions not taken in P1

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P1:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/TECHNICAL_ARCHITECTURE.md](../../TECHNICAL_ARCHITECTURE.md)

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #15 `P1-NAR-R6` Research R-6 — Dialogue and quest authoring tooling (input to OQ-41) | Integration dependency | Evaluate dialogue/quest tooling and present a recommendation for OQ-41. | [ISSUE-0015.md](ISSUE-0015.md) | OPEN |
| #25 `P1-BE-E10` Experiment E-10 — Idempotent command handling, deduplication and crash recovery (Java + PostgreSQL) | Integration dependency | Show zero duplicate effects and zero partial writes under injected failures. | [ISSUE-0025.md](ISSUE-0025.md) | OPEN |
| #30 `P1-ADR-01` Decide ADR-01 — Rules execution boundary between Godot and the Java backend | Decision dependency | The team/owner records a decision on the rules execution boundary, with the evidence that justifies it. | [ISSUE-0030.md](ISSUE-0030.md) | OPEN |
| #31 `P1-ADR-02` Decide ADR-02 — Godot client language(s): GDScript / C# boundaries | Decision dependency | A recorded decision on GDScript/C# usage in the client. | [ISSUE-0031.md](ISSUE-0031.md) | OPEN |
| #32 `P1-ADR-03` Decide ADR-03 — Client/server contract v0 (commands, events, state, previews, versioning) | Decision dependency | Contract v0 agreed and published with its schema and versioning rules. | [ISSUE-0032.md](ISSUE-0032.md) | OPEN |
| #33 `P1-ADR-04` Decide ADR-04 part 1 — Content data format | Decision dependency | A recorded decision on the content data format v0. | [ISSUE-0033.md](ISSUE-0033.md) | OPEN |
| #34 `P1-ADR-05` Decide ADR-05 and ADR-09 (local) — Prototype runtime and local transport | Decision dependency | Recorded decisions for the prototype runtime and the local transport. | [ISSUE-0034.md](ISSUE-0034.md) | OPEN |
| #35 `P1-ADR-07` Decide ADR-07 part 1 — Determinism approach (PRNG, integer math, per-action seeding, golden replays) | Decision dependency | A recorded determinism approach used by P2. | [ISSUE-0035.md](ISSUE-0035.md) | OPEN |
| #36 `P1-ADR-10` Decide ADR-10 (initial) — Shape of the Solana simulation boundary | Decision dependency | An initial recorded shape of the BlockchainPort, adapters and Java client direction. | [ISSUE-0036.md](ISSUE-0036.md) | OPEN |

#### #15 `P1-NAR-R6`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** docs/research/R-6_CONTENT_TOOLING.md; A recommendation for OQ-41
- **Decisions/contracts it establishes:** Findings and recommendations in its research note.
- **Check before starting:** #15 is CLOSED with accepted evidence; [ISSUE-0015.md](ISSUE-0015.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #25 `P1-BE-E10`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Prototype on a research/ branch; Report docs/research/experiments/E-10.md
- **Decisions/contracts it establishes:** Measured results, limitations and decision impact in its report.
- **Check before starting:** #25 is CLOSED with accepted evidence; [ISSUE-0025.md](ISSUE-0025.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #30 `P1-ADR-01`

- **Why required:** A recorded decision fixes the direction this issue implements.
- **Outputs needed:** ADR-01 section updated with the decision, rationale, evidence links and consequences; OPEN_QUESTIONS_AND_DECISIONS.md updated
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #30 is CLOSED with accepted evidence; [ISSUE-0030.md](ISSUE-0030.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #31 `P1-ADR-02`

- **Why required:** A recorded decision fixes the direction this issue implements.
- **Outputs needed:** ADR-02 decision recorded
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #31 is CLOSED with accepted evidence; [ISSUE-0031.md](ISSUE-0031.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #32 `P1-ADR-03`

- **Why required:** A recorded decision fixes the direction this issue implements.
- **Outputs needed:** contracts/v0 schema files (or the agreed location) + a contract document; ADR-03 decision recorded
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #32 is CLOSED with accepted evidence; [ISSUE-0032.md](ISSUE-0032.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #33 `P1-ADR-04`

- **Why required:** A recorded decision fixes the direction this issue implements.
- **Outputs needed:** ADR-04 part 1 decision + content format v0 description
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #33 is CLOSED with accepted evidence; [ISSUE-0033.md](ISSUE-0033.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #34 `P1-ADR-05`

- **Why required:** A recorded decision fixes the direction this issue implements.
- **Outputs needed:** ADR-05 and ADR-09 (local) decisions recorded
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #34 is CLOSED with accepted evidence; [ISSUE-0034.md](ISSUE-0034.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #35 `P1-ADR-07`

- **Why required:** A recorded decision fixes the direction this issue implements.
- **Outputs needed:** ADR-07 part 1 decision recorded
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #35 is CLOSED with accepted evidence; [ISSUE-0035.md](ISSUE-0035.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #36 `P1-ADR-10`

- **Why required:** A recorded decision fixes the direction this issue implements.
- **Outputs needed:** ADR-10 initial decision recorded
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #36 is CLOSED with accepted evidence; [ISSUE-0036.md](ISSUE-0036.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `docs/TECHNICAL_ARCHITECTURE.md` — EXISTS
  - `docs/planning/ARCHITECTURE_BASELINE.md` — PLANNED (not yet created)
  - `docs/planning/phases/P2_FOUNDATIONS_AND_VERTICAL_SLICE.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-01, ADR-08 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | OPEN | Upstream: must be closed **before** this issue starts (direct) |
| ADR-08 | Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start) | [#37](ISSUE-0037.md) `P1-INT-01` | OPEN | Decided/recorded by **this issue** |
| ADR-08 | Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start) | [#79](ISSUE-0079.md) `P5-ADR-08` | OPEN | Downstream (decided later): do not anticipate it |

**Implementation is blocked until ADR-01 is decided.** Proposals in the docs are not approvals.

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

**Integration contract:** this issue combines the outputs of [#15](ISSUE-0015.md) `P1-NAR-R6`, [#25](ISSUE-0025.md) `P1-BE-E10`, [#30](ISSUE-0030.md) `P1-ADR-01`, [#31](ISSUE-0031.md) `P1-ADR-02`, [#32](ISSUE-0032.md) `P1-ADR-03`, [#33](ISSUE-0033.md) `P1-ADR-04`, [#34](ISSUE-0034.md) `P1-ADR-05`, [#35](ISSUE-0035.md) `P1-ADR-07`, [#36](ISSUE-0036.md) `P1-ADR-10`. Two completed issues are not assumed compatible: list each upstream interface from its §M, verify data/event flow across each boundary, and if contracts conflict, fix the owning side via a change note — never patch around it inside the integration.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 37 --json state,title` and `gh api repos/{owner}/{repo}/issues/37/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/37-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c integration/37-p1-int-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Read §M ("Final interfaces and contracts") of **every** upstream context document in §D and list the interfaces being joined (§F).
7. Create the short-lived `integration/...` branch from `master` (all upstream PRs must already be merged).
8. Write the combined end-to-end tests first; then wire the components. Fix defects in the owning area via small PRs that reference this issue. Merge only when the combined AC pass on the integrated build.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 37 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P1-INT-01] …" --body "Closes #37 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/TECHNICAL_ARCHITECTURE.md`.
- **Create / deliver:** docs/planning/ARCHITECTURE_BASELINE.md (paths: `docs/planning/ARCHITECTURE_BASELINE.md`)
- **Modify (documentation):** docs/planning/ARCHITECTURE_BASELINE.md, docs/TECHNICAL_ARCHITECTURE.md, docs/planning/phases/P2_FOUNDATIONS_AND_VERTICAL_SLICE.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0037.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | No contradiction between ADR decisions (a checklist of pairwise checks is attached) | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 2 | TECHNICAL_ARCHITECTURE.md reflects the decided ADRs and still marks undecided ones open | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 3 | The ADR-08 tentative recommendation is recorded as tentative | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | The P2 plan's conditional branches are pruned to the chosen ADR-01 option (PR linked) | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 5 | Integration tests exercise the combined system end-to-end (not only the individual components) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Contract compatibility between all upstream components verified on the integrated build | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |

## J. Test and validation strategy

- End-to-end tests of the combined system (not only the components).
- Contract compatibility between all upstream components on the integrated build.
- **Tests/measurements named by the AC:** Integration tests exercise the combined system end-to-end (not only the individual components)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#15](ISSUE-0015.md) `P1-NAR-R6` (OPEN), [#25](ISSUE-0025.md) `P1-BE-E10` (OPEN), [#30](ISSUE-0030.md) `P1-ADR-01` (OPEN), [#31](ISSUE-0031.md) `P1-ADR-02` (OPEN), [#32](ISSUE-0032.md) `P1-ADR-03` (OPEN), [#33](ISSUE-0033.md) `P1-ADR-04` (OPEN), [#34](ISSUE-0034.md) `P1-ADR-05` (OPEN), [#35](ISSUE-0035.md) `P1-ADR-07` (OPEN), [#36](ISSUE-0036.md) `P1-ADR-10` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#39](ISSUE-0039.md) `P1-GATE-01`
- **Downstream consumers (wait for this issue):** [#39](ISSUE-0039.md) `P1-GATE-01`
- **Readiness at generation:** NOT READY — 9 hard prerequisite(s) open: #15, #25, #30, #31, #32, #33, #34, #35, #36.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/ARCHITECTURE_BASELINE.md, docs/TECHNICAL_ARCHITECTURE.md, docs/planning/phases/P2_FOUNDATIONS_AND_VERTICAL_SLICE.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Merging the upstream PRs alone does NOT satisfy this issue. The combined AC above must pass on the integrated build.
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0037.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-23
- **Branch:** `integration/37-p1-int-01`
- **PR:** [#192](https://github.com/TronkIshere/Luna-Dust/pull/192)
- **Last verified commit:** `e6597b9` on master, 5/5 local checks.
- **Merged commit:** [`e6597b9`](https://github.com/TronkIshere/Luna-Dust/commit/e6597b9dae1eea66db5e8e5a2311d109c1e1eb9d)
- **Work completed:** [Architecture baseline](../ARCHITECTURE_BASELINE.md), pairwise consistency review, tentative ADR-08 recommendation and P2 plan pruning.
- **Files changed:** Baseline, technical architecture, ADR-08 tentative recommendation, P2 plan and this §M.
- **Tests run and results:** See PR for frozen schema verification and local validation on D.
- **AC status:** AC 1–4 supplied. AC 5–6 runtime verification remains mandatory in P2 #52 under [owner clarification](https://github.com/TronkIshere/Luna-Dust/issues/37#issuecomment-7107803883).
- **Final interfaces and contracts:** Frozen JSON Schema v0, framework-free Java rules, typed Godot client, loopback HTTP and split gameplay/presentation data.
- **Known limitations / remaining work:** P2 implements both consumers and verifies them on an integrated build. P5 selects the final online framework.
- **Blockers:** None for this issue. G0 remains a separate prerequisite for #39.
- **Decisions made during execution:** Spring Boot is tentative only. The owner confirmed the test boundary for #37 and #52.
- **Downstream implications:** #39 can review the baseline once accepted. #52 retains both runtime criteria.
- **Next exact action:** Use the accepted baseline as evidence for #39. Run P2 runtime and integrated contract checks in #52.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0015.md, ISSUE-0025.md, ISSUE-0030.md, ISSUE-0031.md, ISSUE-0032.md, ISSUE-0033.md, ISSUE-0034.md, ISSUE-0035.md, ISSUE-0036.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
