<!-- issue-context
issue: 32
key: P1-ADR-03
schema: 1
generated: 2026-11-20
-->
# Issue #32 — P1-ADR-03: execution context

> Execution and handoff packet for [#32](https://github.com/TronkIshere/Luna-Dust/issues/32). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 32 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#32](https://github.com/TronkIshere/Luna-Dust/issues/32) |
| Title | [P1-ADR-03] Decide ADR-03 — Client/server contract v0 (commands, events, state, previews, versioning) |
| Key | `P1-ADR-03` |
| Phase | P1 — Research and Technical Spikes ([plan](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md)) |
| Workstream | Architecture decisions |
| Type | architecture |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The contract is the integration surface for parallel P2 work and is frozen for P2.
- **Expected result:** Contract v0 agreed and published with its schema and versioning rules.
- **Contribution to the phase:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- **Feeds:** [#37](ISSUE-0037.md) `P1-INT-01` (integration/acceptance checkpoint).

**Included**

- Commands, domain events, client-visible state, action options/previews, versioning
- Under option B: what the client submits for validation and how disagreement is rejected

**Excluded**

- Contract v1 (P2-RL-03)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P1:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md)
- [docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md)

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #19 `P1-GD-E04` Experiment E-04 — Combat feedback and outcome independence from visuals | Hard dependency | One attack with full feedback, proven not to affect the resolved state. | [ISSUE-0019.md](ISSUE-0019.md) | OPEN |
| #20 `P1-GD-E05` Experiment E-05 — Intent, status and Unreliable Interface representation | Hard dependency | A schema draft and rendering prototype for intents, statuses and one distortion. | [ISSUE-0020.md](ISSUE-0020.md) | OPEN |
| #24 `P1-RB-E09` Experiment E-09 — Contract synchronisation (JSON Schema + contract tests on both sides) | Hard dependency | Contract tests that fail the outdated side when the schema changes. | [ISSUE-0024.md](ISSUE-0024.md) | OPEN |
| #30 `P1-ADR-01` Decide ADR-01 — Rules execution boundary between Godot and the Java backend | Decision dependency | The team/owner records a decision on the rules execution boundary, with the evidence that justifies it. | [ISSUE-0030.md](ISSUE-0030.md) | OPEN |

#### #19 `P1-GD-E04`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Prototype on a research/ branch; Report docs/research/experiments/E-04.md
- **Decisions/contracts it establishes:** Measured results, limitations and decision impact in its report.
- **Check before starting:** #19 is CLOSED with accepted evidence; [ISSUE-0019.md](ISSUE-0019.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #20 `P1-GD-E05`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Schema draft and prototype; Report docs/research/experiments/E-05.md
- **Decisions/contracts it establishes:** Measured results, limitations and decision impact in its report.
- **Check before starting:** #20 is CLOSED with accepted evidence; [ISSUE-0020.md](ISSUE-0020.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #24 `P1-RB-E09`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Schema + tests on a research/ branch; Report docs/research/experiments/E-09.md
- **Decisions/contracts it establishes:** Measured results, limitations and decision impact in its report.
- **Check before starting:** #24 is CLOSED with accepted evidence; [ISSUE-0024.md](ISSUE-0024.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #30 `P1-ADR-01`

- **Why required:** A recorded decision fixes the direction this issue implements.
- **Outputs needed:** ADR-01 section updated with the decision, rationale, evidence links and consequences; OPEN_QUESTIONS_AND_DECISIONS.md updated
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #30 is CLOSED with accepted evidence; [ISSUE-0030.md](ISSUE-0030.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `contracts/v0` — PLANNED (not yet created)
  - `docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-03 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-03 | Client/server contract: commands, events, state, previews (v0 in P1, then change notes) | [#32](ISSUE-0032.md) `P1-ADR-03` | OPEN | Decided/recorded by **this issue** |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 32 --json state,title` and `gh api repos/{owner}/{repo}/issues/32/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/32-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/32-p1-adr-03 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Collect the evidence from the context documents and reports of the issues in §D.
7. Draft the decision record (options, evidence, consequences, affected issues). Claude may draft it but **must not mark the ADR decided**: the decision owner role from #1 records the decision and approval.
8. Update ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md only with that recorded approval; then list affected downstream issues in §M so their context documents are refreshed.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 32 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P1-ADR-03] …" --body "Closes #32 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/OPEN_QUESTIONS_AND_DECISIONS.md`, `docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md`.
- **Create / deliver:** contracts/v0 schema files (or the agreed location) + a contract document; ADR-03 decision recorded (paths: `contracts/v0`)
- **Modify (documentation):** docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0032.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Schema covers every command and event needed by vertical slice 1 | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | Hidden information rules (from E-05) are part of the contract | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | A change-note process for later contract changes is documented | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | Both client and rules owners have approved v0 (review links) | Review / sign-off by the named role | Linked review or comment from that role | An explicit approval from the named role (not the implementer) |
| 5 | Options, evidence and consequences summarised in the decision record | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 6 | Status updated in ARCHITECTURE_DECISIONS_TO_RESOLVE.md and OPEN_QUESTIONS_AND_DECISIONS.md, marked decided only with the decision owner's recorded approval | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- No automated tests. Verification = consistency review against the cited evidence and the other ADRs.
- **Tests/measurements named by the AC:** Status updated in ARCHITECTURE_DECISIONS_TO_RESOLVE.md and OPEN_QUESTIONS_AND_DECISIONS.md, marked decided only with the decision owner's recorded approval
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#19](ISSUE-0019.md) `P1-GD-E04` (OPEN), [#20](ISSUE-0020.md) `P1-GD-E05` (OPEN), [#24](ISSUE-0024.md) `P1-RB-E09` (OPEN), [#30](ISSUE-0030.md) `P1-ADR-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#37](ISSUE-0037.md) `P1-INT-01`
- **Downstream consumers (wait for this issue):** [#37](ISSUE-0037.md) `P1-INT-01`, [#42](ISSUE-0042.md) `P2-GD-03`, [#43](ISSUE-0043.md) `P2-GD-04`, [#48](ISSUE-0048.md) `P2-RL-03`
- **Readiness at generation:** NOT READY — 4 hard prerequisite(s) open: #19, #20, #24, #30.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Decision taken by the decision owner(s) recorded in P0-DEC-01, not by the implementer alone
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0032.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-23
- **Branch:** `docs/32-p1-adr-03`
- **PR:** [#190](https://github.com/TronkIshere/Luna-Dust/pull/190)
- **Last verified commit:** `fee5d5c0c7f71d8a314c4718e40c86a37b341e29` (combined master, 5/5 local checks).
- **Merged commit:** [`1bd60fc`](https://github.com/TronkIshere/Luna-Dust/commit/1bd60fc9aced9b6e510f6b697c96b73bfd5f20eb)
- **Work completed:** Authored [contract v0](https://github.com/TronkIshere/Luna-Dust/blob/f3f0f9b9dda6f0f184dff069d1b86ac6277d5802/contracts/v0/README.md) and recorded E-05/E-09 evidence and the owner's decision.
- **Files changed:** Candidate v0 schema and contract document, decision registers and this §M.
- **Tests run and results:** Draft 2020-12 validated. 32 valid variants and 39 rejected field/version controls. See PR for repository validation.
- **AC status:** Accepted under the recorded owner decision and AI-assisted review instruction.
- **Final interfaces and contracts:** Frozen JSON Schema v0 with closed DTOs and viewer-specific projection.
- **Known limitations / remaining work:** P2 will run real Godot and Java endpoint contract checks as those consumers are implemented.
- **Blockers:** None for this issue.
- **Decisions made during execution:** Project Owner approved the format and projection on 2026-11-23. [Approval](https://github.com/TronkIshere/Luna-Dust/issues/32#issuecomment-7107564762)
- **Downstream implications:** When accepted, v0 is the shared interface for P2 client and rules foundations. v1 changes use the contract change-note process.
- **Next exact action:** Use the accepted decision when integrating the Phase 1 baseline.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0019.md, ISSUE-0020.md, ISSUE-0024.md, ISSUE-0030.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
