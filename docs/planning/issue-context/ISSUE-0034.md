<!-- issue-context
issue: 34
key: P1-ADR-05
schema: 1
generated: 2026-11-20
-->
# Issue #34 — P1-ADR-05: execution context

> Execution and handoff packet for [#34](https://github.com/TronkIshere/Luna-Dust/issues/34). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 34 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#34](https://github.com/TronkIshere/Luna-Dust/issues/34) |
| Title | [P1-ADR-05] Decide ADR-05 and ADR-09 (local) — Prototype runtime and local transport |
| Key | `P1-ADR-05` |
| Phase | P1 — Research and Technical Spikes ([plan](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md)) |
| Workstream | Architecture decisions |
| Type | architecture |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** How the prototype runs the rules (e.g., a local Java process or Godot-only rules) must not become a permanent constraint.
- **Expected result:** Recorded decisions for the prototype runtime and the local transport.
- **Contribution to the phase:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- **Feeds:** [#37](ISSUE-0037.md) `P1-INT-01` (integration/acceptance checkpoint).

**Included**

- Runtime option matching ADR-01. Packaging approach. Local transport (HTTP/JSON or other).

**Excluded**

- Online transport details (P5)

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
| #22 `P1-RB-E07` Experiment E-07 — Comparative rules-boundary experiment (Java-authoritative vs. Godot logic with Java validation) | Hard dependency | Measured comparison of option A (Java-authoritative rules, thin Godot client) and option B (Godot gameplay logic with Java authoritative validation via shared specification and conformance tests), plus any other option supported by research. | [ISSUE-0022.md](ISSUE-0022.md) | OPEN |
| #26 `P1-BE-E11` Experiment E-11 — Godot ↔ Java HTTP communication (tokens, errors, retries, reconnect) | Hard dependency | A Godot client talking to a Java service with login, token refresh, an error model, retries and resume. | [ISSUE-0026.md](ISSUE-0026.md) | OPEN |
| #30 `P1-ADR-01` Decide ADR-01 — Rules execution boundary between Godot and the Java backend | Decision dependency | The team/owner records a decision on the rules execution boundary, with the evidence that justifies it. | [ISSUE-0030.md](ISSUE-0030.md) | OPEN |

#### #22 `P1-RB-E07`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Two prototypes on research/ branches; Report docs/research/experiments/E-07.md with a measurement table against the agreed thresholds
- **Decisions/contracts it establishes:** Measured results, limitations and decision impact in its report.
- **Check before starting:** #22 is CLOSED with accepted evidence; [ISSUE-0022.md](ISSUE-0022.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #26 `P1-BE-E11`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Prototype on a research/ branch; Report docs/research/experiments/E-11.md
- **Decisions/contracts it establishes:** Measured results, limitations and decision impact in its report.
- **Check before starting:** #26 is CLOSED with accepted evidence; [ISSUE-0026.md](ISSUE-0026.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #30 `P1-ADR-01`

- **Why required:** A recorded decision fixes the direction this issue implements.
- **Outputs needed:** ADR-01 section updated with the decision, rationale, evidence links and consequences; OPEN_QUESTIONS_AND_DECISIONS.md updated
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #30 is CLOSED with accepted evidence; [ISSUE-0030.md](ISSUE-0030.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-01, ADR-05, ADR-09 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | OPEN | Upstream: must be closed **before** this issue starts (direct) |
| ADR-05 | Prototype runtime (with ADR-09 local transport) | [#34](ISSUE-0034.md) `P1-ADR-05` | OPEN | Decided/recorded by **this issue** |
| ADR-09 | Client-server transport (local in P1, online in P5) | [#34](ISSUE-0034.md) `P1-ADR-05` | OPEN | Decided/recorded by **this issue** |
| ADR-09 | Client-server transport (local in P1, online in P5) | [#79](ISSUE-0079.md) `P5-ADR-08` | OPEN | Downstream (decided later): do not anticipate it |

**Implementation is blocked until ADR-01 is decided.** Proposals in the docs are not approvals.

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 34 --json state,title` and `gh api repos/{owner}/{repo}/issues/34/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/34-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/34-p1-adr-05 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Collect the evidence from the context documents and reports of the issues in §D.
7. Draft the decision record (options, evidence, consequences, affected issues). Claude may draft it but **must not mark the ADR decided**: the decision owner role from #1 records the decision and approval.
8. Update ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md only with that recorded approval; then list affected downstream issues in §M so their context documents are refreshed.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 34 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P1-ADR-05] …" --body "Closes #34 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/OPEN_QUESTIONS_AND_DECISIONS.md`, `docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md`.
- **Create / deliver:** ADR-05 and ADR-09 (local) decisions recorded
- **Modify (documentation):** docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0034.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Packaging size, startup time and latency figures from E-07 are cited | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | How the prototype runtime transitions to the online backend is stated | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | The decision maker role and the date are recorded | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 4 | Options, evidence and consequences summarised in the decision record | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 5 | Status updated in ARCHITECTURE_DECISIONS_TO_RESOLVE.md and OPEN_QUESTIONS_AND_DECISIONS.md, marked decided only with the decision owner's recorded approval | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- No automated tests. Verification = consistency review against the cited evidence and the other ADRs.
- **Tests/measurements named by the AC:** Status updated in ARCHITECTURE_DECISIONS_TO_RESOLVE.md and OPEN_QUESTIONS_AND_DECISIONS.md, marked decided only with the decision owner's recorded approval
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#22](ISSUE-0022.md) `P1-RB-E07` (OPEN), [#26](ISSUE-0026.md) `P1-BE-E11` (OPEN), [#30](ISSUE-0030.md) `P1-ADR-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#37](ISSUE-0037.md) `P1-INT-01`
- **Downstream consumers (wait for this issue):** [#37](ISSUE-0037.md) `P1-INT-01`, [#51](ISSUE-0051.md) `P2-RT-01`
- **Readiness at generation:** NOT READY — 3 hard prerequisite(s) open: #22, #26, #30.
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0034.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-23
- **Branch:** `docs/34-p1-adr-05`
- **PR:** [#188](https://github.com/TronkIshere/Luna-Dust/pull/188)
- **Last verified commit:** `fee5d5c0c7f71d8a314c4718e40c86a37b341e29` (combined master, 5/5 local checks).
- **Merged commit:** [`e724e3d`](https://github.com/TronkIshere/Luna-Dust/commit/e724e3d0d46d109a41a8078a61d48cf7fcdd9883)
- **Work completed:** [Decision and evidence](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-05-decision-and-evidence).
- **Files changed:** Both decision registers and this handoff.
- **Tests run and results:** See the PR for the full local validation.
- **AC status:** Accepted under the recorded owner decision and AI-assisted review instruction.
- **Final interfaces and contracts:** Bundled Java process and loopback HTTP/JSON for the prototype. Online transport remains P5.
- **Known limitations / remaining work:** —
- **Blockers:** None for this issue.
- **Decisions made during execution:** Bundle a Java process for the prototype and use HTTP/JSON request-response over loopback. Keep online transport for P5. [Owner approval](https://github.com/TronkIshere/Luna-Dust/issues/34#issuecomment-7107509951)
- **Downstream implications:** —
- **Next exact action:** Use the accepted decision when integrating the Phase 1 baseline.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0022.md, ISSUE-0026.md, ISSUE-0030.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
