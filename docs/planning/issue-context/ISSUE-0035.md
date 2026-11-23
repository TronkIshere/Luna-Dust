<!-- issue-context
issue: 35
key: P1-ADR-07
schema: 1
generated: 2026-11-20
-->
# Issue #35 — P1-ADR-07: execution context

> Execution and handoff packet for [#35](https://github.com/TronkIshere/Luna-Dust/issues/35). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 35 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#35](https://github.com/TronkIshere/Luna-Dust/issues/35) |
| Title | [P1-ADR-07] Decide ADR-07 part 1 — Determinism approach (PRNG, integer math, per-action seeding, golden replays) |
| Key | `P1-ADR-07` |
| Phase | P1 — Research and Technical Spikes ([plan](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md)) |
| Workstream | Architecture decisions |
| Type | architecture |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Determinism is required under every ADR-01 option. The settlement half of ADR-07 is decided at the P5 platform start.
- **Expected result:** A recorded determinism approach used by P2.
- **Contribution to the phase:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- **Feeds:** [#37](ISSUE-0037.md) `P1-INT-01` (integration/acceptance checkpoint).

**Included**

- PRNG specification, arithmetic rules, rounding, seeding, golden-replay CI requirement

**Excluded**

- Settlement model (P5-ADR-06 / P5 platform start)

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
| #23 `P1-RB-E08` Experiment E-08 — Deterministic replay across runs, machines and JVM builds | Hard dependency | Show that a seeded combat replays to an identical state hash in each candidate architecture. | [ISSUE-0023.md](ISSUE-0023.md) | OPEN |

#### #23 `P1-RB-E08`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Replay harness and golden files; Report docs/research/experiments/E-08.md
- **Decisions/contracts it establishes:** Measured results, limitations and decision impact in its report.
- **Check before starting:** #23 is CLOSED with accepted evidence; [ISSUE-0023.md](ISSUE-0023.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-01, ADR-06, ADR-07 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | OPEN | Not upstream: do not assume its outcome; keep the work neutral to it |
| ADR-06 | Persistence strategy | [#80](ISSUE-0080.md) `P5-ADR-06` | OPEN | Downstream (decided later): do not anticipate it |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#35](ISSUE-0035.md) `P1-ADR-07` | OPEN | Decided/recorded by **this issue** |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#80](ISSUE-0080.md) `P5-ADR-06` | OPEN | Downstream (decided later): do not anticipate it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 35 --json state,title` and `gh api repos/{owner}/{repo}/issues/35/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/35-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/35-p1-adr-07 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Collect the evidence from the context documents and reports of the issues in §D.
7. Draft the decision record (options, evidence, consequences, affected issues). Claude may draft it but **must not mark the ADR decided**: the decision owner role from #1 records the decision and approval.
8. Update ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md only with that recorded approval; then list affected downstream issues in §M so their context documents are refreshed.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 35 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P1-ADR-07] …" --body "Closes #35 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/OPEN_QUESTIONS_AND_DECISIONS.md`, `docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md`.
- **Create / deliver:** ADR-07 part 1 decision recorded
- **Modify (documentation):** docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0035.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The decision cites E-08 results | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 2 | The PRNG algorithm and rounding rules are specified precisely enough to implement in any chosen language | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | The decision maker role and the date are recorded | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 4 | Options, evidence and consequences summarised in the decision record | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 5 | Status updated in ARCHITECTURE_DECISIONS_TO_RESOLVE.md and OPEN_QUESTIONS_AND_DECISIONS.md, marked decided only with the decision owner's recorded approval | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- No automated tests. Verification = consistency review against the cited evidence and the other ADRs.
- **Tests/measurements named by the AC:** Status updated in ARCHITECTURE_DECISIONS_TO_RESOLVE.md and OPEN_QUESTIONS_AND_DECISIONS.md, marked decided only with the decision owner's recorded approval
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#23](ISSUE-0023.md) `P1-RB-E08` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#37](ISSUE-0037.md) `P1-INT-01`
- **Downstream consumers (wait for this issue):** [#37](ISSUE-0037.md) `P1-INT-01`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #23.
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0035.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-23
- **Branch:** `docs/35-p1-adr-07`
- **PR:** [#183](https://github.com/TronkIshere/Luna-Dust/pull/183)
- **Last verified commit:** `f309b549e28f4aabaa09dac4dc75b2eef20264f5` (combined master, 5/5 local checks).
- **Merged commit:** [`f309b54`](https://github.com/TronkIshere/Luna-Dust/commit/f309b549e28f4aabaa09dac4dc75b2eef20264f5)
- **Work completed:** [ADR-07 decision](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-07-part-1-decision-and-evidence) records the PRNG, rounding rules and ordered replay checks.
- **Files changed:** Architecture decision register, decisions register and this §M.
- **Tests run and results:** Repository validation evidence in the PR.
- **AC status:** Accepted for closure under the owner's AI-assisted review instruction. Evidence and limitations are recorded in [PR #183](https://github.com/TronkIshere/Luna-Dust/pull/183).
- **Final interfaces and contracts:** Per-accepted-command xorshift32. Integer division truncates toward zero. Golden replays compare ordered commands and events as well as state.
- **Known limitations / remaining work:** E-08 measured state hashing. P2 will add the ordered checks and their negative controls.
- **Blockers:** None for this issue.
- **Decisions made during execution:** The Project Owner approved ADR-07 part 1 on 2026-11-23. [Approval record](https://github.com/TronkIshere/Luna-Dust/issues/35#issuecomment-7107161704)
- **Downstream implications:** P2 can build reproducible fixtures. The P5 settlement decision remains open.
- **Next exact action:** Use the accepted results in the downstream issues listed above.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0023.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
