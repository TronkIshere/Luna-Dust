<!-- issue-context
issue: 26
key: P1-BE-E11
schema: 1
generated: 2026-11-20
-->
# Issue #26 — P1-BE-E11: execution context

> Execution and handoff packet for [#26](https://github.com/TronkIshere/Luna-Dust/issues/26). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 26 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#26](https://github.com/TronkIshere/Luna-Dust/issues/26) |
| Title | [P1-BE-E11] Experiment E-11 — Godot ↔ Java HTTP communication (tokens, errors, retries, reconnect) |
| Key | `P1-BE-E11` |
| Phase | P1 — Research and Technical Spikes ([plan](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md)) |
| Workstream | Java backend |
| Type | experiment |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Robust client communication informs ADR-09 and ADR-11, whatever ADR-01 decides.
- **Expected result:** A Godot client talking to a Java service with login, token refresh, an error model, retries and resume.
- **Contribution to the phase:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- **Feeds:** [#34](ISSUE-0034.md) `P1-ADR-05` (integration/acceptance checkpoint).

**Included**

- Login and token refresh, standard error model, timeouts, retries with idempotency keys, forced disconnect and resume

**Excluded**

- Production auth decisions (ADR-11)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P1:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- Java backend (C-13). Framework and structure: ADR-08 (tentative in #37, final in #79); persistence ADR-06 (#80); authentication ADR-11 (#81) ([TECHNICAL_ARCHITECTURE §5–§7](../../TECHNICAL_ARCHITECTURE.md)).
- PostgreSQL is authoritative; Redis only for caches, rate limits and locks. No hard deletes of characters, items, Chronicles or ledger rows.
- Effectively-once outcomes: transactions, sequence numbers, idempotency keys, stored responses and resumable settlement. Exactly-once execution is not assumed (ADR-07).
- REST/JSON; `POST /expeditions/{id}/commands {seq, command}` (duplicate seq returns the stored result, a gap returns 409 with `last_seq`); problem+json errors with stable codes; short-lived access tokens + rotating refresh tokens with reuse detection.
- Before G1 (#78) only generic platform mechanisms; game-specific authority and settlement only after G1.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #8 `P1-PLN-01` Agree evaluation criteria and thresholds for all P1 experiments before implementation | Hard dependency | The team confirms or edits the evaluation criteria of E-01…E-14, including E-07 thresholds and the minimum target PC for E-06. | [ISSUE-0008.md](ISSUE-0008.md) | OPEN |

#### #8 `P1-PLN-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Updated RESEARCH_AND_REFERENCE_PLAN.md §5 with agreed criteria
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #8 is CLOSED with accepted evidence; [ISSUE-0008.md](ISSUE-0008.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Soft prerequisites** (work may start earlier; they must be accepted before this issue is completed):

- [#13](ISSUE-0013.md) `P1-BE-R4` — A research note covering server architecture, auth, persistence, transactions, idempotency, deduplication, recovery, ledgers, security and Godot ↔ Java HTTP patterns. (state at generation: OPEN)

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `server/` (Java backend; layout per ADR-08).
- **Paths named by the issue:**
  - `docs/research/experiments/E-11.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-01, ADR-06, ADR-07, ADR-08, ADR-09, ADR-11 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | OPEN | Not upstream: do not assume its outcome; keep the work neutral to it |
| ADR-06 | Persistence strategy | [#80](ISSUE-0080.md) `P5-ADR-06` | OPEN | Downstream: this issue provides evidence for it |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#35](ISSUE-0035.md) `P1-ADR-07` | OPEN | Not upstream: do not assume its outcome; keep the work neutral to it |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#80](ISSUE-0080.md) `P5-ADR-06` | OPEN | Downstream: this issue provides evidence for it |
| ADR-08 | Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start) | [#37](ISSUE-0037.md) `P1-INT-01` | OPEN | Downstream: this issue provides evidence for it |
| ADR-08 | Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start) | [#79](ISSUE-0079.md) `P5-ADR-08` | OPEN | Downstream: this issue provides evidence for it |
| ADR-09 | Client-server transport (local in P1, online in P5) | [#34](ISSUE-0034.md) `P1-ADR-05` | OPEN | Downstream: this issue provides evidence for it |
| ADR-09 | Client-server transport (local in P1, online in P5) | [#79](ISSUE-0079.md) `P5-ADR-08` | OPEN | Downstream: this issue provides evidence for it |
| ADR-11 | Authentication approach | [#81](ISSUE-0081.md) `P5-ADR-11` | OPEN | Downstream: this issue provides evidence for it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Backend API and error model (problem+json, stable codes), migrations numbered sequentially by the migration owner, ledger invariants (sum to zero, non-negative balances, unique idempotency keys).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Effectively-once: retries, duplicates and crash recovery never duplicate effects; no hard deletes of characters, items, Chronicles or ledger rows.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 26 --json state,title` and `gh api repos/{owner}/{repo}/issues/26/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/26-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c research/26-p1-be-e11 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the agreed criteria for this experiment (P1: #8 `P1-PLN-01`; otherwise the AC here). Do not start implementation before they are agreed.
7. Build the disposable prototype on the `research/...` branch. Record time spent.
8. Measure against the criteria and write the six-field report (question, scope, criteria, measured result, limitations, decision impact) via a docs PR. Prototype code is not merged into production paths.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 26 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P1-BE-E11] …" --body "Closes #26 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Prototype on a research/ branch; Report docs/research/experiments/E-11.md (paths: `docs/research/experiments/E-11.md`)
- **Modify (documentation):** docs/research/experiments/E-11.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0026.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; production paths (`game/`, `server/`, `content/`, `contracts/`): prototypes stay on the research branch; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | A retried request never double-applies (test with an injected timeout) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | An expired access token refreshes transparently during play (recorded run) | Recorded run of the stated scenario | Video/recording link in the issue or PR | The recording shows the full scenario as worded, without cuts at the critical step |
| 3 | After a forced disconnect, the session resumes at the last committed state | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |
| 4 | Prototype completed within the stated scope (branch/commit linked) | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 5 | All test cases defined by the agreed criteria (P1-PLN-01 or this issue) executed | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Measured results recorded in the report against the agreed criteria | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 7 | Limitations documented in the report | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 8 | Decision impact documented: which ADR/decision it informs and how | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- The test cases defined by the agreed criteria, plus the measurements; results recorded in the report.
- Integration tests against real PostgreSQL (P5 plan: Testcontainers).
- Failure injection: duplicates, concurrency, crash at each step; no duplicate effects, no partial writes.
- **Tests/measurements named by the AC:** A retried request never double-applies (test with an injected timeout) · All test cases defined by the agreed criteria (P1-PLN-01 or this issue) executed
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#8](ISSUE-0008.md) `P1-PLN-01` (OPEN)
- **Soft dependencies:** [#13](ISSUE-0013.md) `P1-BE-R4`
- **Can run in parallel with:** [#25](ISSUE-0025.md) `P1-BE-E10`, [#22](ISSUE-0022.md) `P1-RB-E07`
- **Integration point:** [#34](ISSUE-0034.md) `P1-ADR-05`
- **Downstream consumers (wait for this issue):** [#34](ISSUE-0034.md) `P1-ADR-05`, [#39](ISSUE-0039.md) `P1-GATE-01`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #8.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/research/experiments/E-11.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Experiment report contains all six fields: question, scope, pre-agreed criteria, measured result, limitations, decision impact
- [ ] Prototype code stays on its research branch and is not merged into production paths unless deliberately promoted via a separate issue
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0026.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-23
- **Branch:** `research/26-p1-be-e11` (prototype), `docs/26-p1-be-e11` (report)
- **PR:** [#179](https://github.com/TronkIshere/Luna-Dust/pull/179)
- **Last verified commit:** `f309b549e28f4aabaa09dac4dc75b2eef20264f5` (combined master, 5/5 local checks).
- **Merged commit:** [`49e991b`](https://github.com/TronkIshere/Luna-Dust/commit/49e991be448608c1fc5b04048a708e8a4216fda9)
- **Work completed:** Disposable prototype and [experiment report](../../research/experiments/E-11.md).
- **Files changed:** Report and this §M. Prototype is on `research/26-p1-be-e11`. Report is on `docs/26-p1-be-e11`.
- **Tests run and results:** 100/100 retries, 20/20 refreshes, 100/100 resume hash matches, 20/20 error envelopes. Command and output are in the report.
- **AC status:** Accepted for closure under the owner's AI-assisted review instruction. Evidence and limitations are recorded in [PR #179](https://github.com/TronkIshere/Luna-Dust/pull/179).
- **Final interfaces and contracts:** Research-only HTTP routes and errors. ADR-09/11 remain open.
- **Known limitations / remaining work:** No UI, TLS, persistent session state or production identity provider.
- **Blockers:** None for this issue.
- **Decisions made during execution:** Use a loopback fault-injection server and independent Godot state hashes.
- **Downstream implications:** ADR-09/11 can use retry, refresh and resume findings.
- **Next exact action:** Use the accepted results in the downstream issues listed above.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0008.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
