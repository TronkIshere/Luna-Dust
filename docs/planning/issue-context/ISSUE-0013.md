<!-- issue-context
issue: 13
key: P1-BE-R4
schema: 1
generated: 2026-11-20
-->
# Issue #13 — P1-BE-R4: execution context

> Execution and handoff packet for [#13](https://github.com/TronkIshere/Luna-Dust/issues/13). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 13 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#13](https://github.com/TronkIshere/Luna-Dust/issues/13) |
| Title | [P1-BE-R4] Research R-4 — Java game backend and Godot ↔ Java communication |
| Key | `P1-BE-R4` |
| Phase | P1 — Research and Technical Spikes ([plan](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md)) |
| Workstream | Java backend |
| Type | research |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The backend is Java (C-13). Architecture, guarantees and client communication need evidence before ADR-06/07/08/09/11.
- **Expected result:** A research note covering server architecture, auth, persistence, transactions, idempotency, deduplication, recovery, ledgers, security and Godot ↔ Java HTTP patterns.
- **Contribution to the phase:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- **Feeds:** [#37](ISSUE-0037.md) `P1-INT-01` (integration/acceptance checkpoint).

**Included**

- Framework comparison input for ADR-08 (Spring Boot vs. alternatives)
- Effectively-once outcomes: what database transactions guarantee vs. what idempotency/deduplication guarantee
- Ledger design references, anti-cheat boundaries, integration testing with real databases
- Godot HTTP client patterns: auth tokens, error models, timeouts, retries, reconnect

**Excluded**

- Choosing the framework (ADR-08 is tentative at P1 end, final at the P5 platform start)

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

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/planning/RESEARCH_AND_REFERENCE_PLAN.md](../RESEARCH_AND_REFERENCE_PLAN.md) — §3

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #9 `P1-REF-01` Verify reference repositories — licence, activity, Godot/Java version, actual module paths | Hard dependency | Verify or replace every reference so research notes study real, permitted, relevant source code. | [ISSUE-0009.md](ISSUE-0009.md) | OPEN |

#### #9 `P1-REF-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** RESEARCH_AND_REFERENCE_PLAN.md §4 updated: status VERIFIED/DROPPED per reference with verified facts
- **Decisions/contracts it establishes:** Findings and recommendations in its research note.
- **Check before starting:** #9 is CLOSED with accepted evidence; [ISSUE-0009.md](ISSUE-0009.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `server/` (Java backend; layout per ADR-08).
- **Paths named by the issue:**
  - `docs/research/R-4_JAVA_BACKEND.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-01, ADR-06, ADR-07, ADR-08, ADR-11 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | OPEN | Downstream: this issue provides evidence for it |
| ADR-06 | Persistence strategy | [#80](ISSUE-0080.md) `P5-ADR-06` | OPEN | Downstream: this issue provides evidence for it |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#35](ISSUE-0035.md) `P1-ADR-07` | OPEN | Not upstream: do not assume its outcome; keep the work neutral to it |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#80](ISSUE-0080.md) `P5-ADR-06` | OPEN | Downstream: this issue provides evidence for it |
| ADR-08 | Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start) | [#37](ISSUE-0037.md) `P1-INT-01` | OPEN | Downstream: this issue provides evidence for it |
| ADR-08 | Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start) | [#79](ISSUE-0079.md) `P5-ADR-08` | OPEN | Downstream: this issue provides evidence for it |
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
2. Verify readiness on GitHub: `gh issue view 13 --json state,title` and `gh api repos/{owner}/{repo}/issues/13/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/13-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c research/13-p1-be-r4 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Use only references marked VERIFIED by #9 `P1-REF-01` (or verify them yourself in that issue's format). Read-only: no forks, PRs or issues on external projects; copyleft code is study-only.
7. Cite file paths and the commit SHA studied; separate "learn" from "do not copy".
8. Write the note at the deliverable path following RESEARCH_AND_REFERENCE_PLAN §3.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 13 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P1-BE-R4] …" --body "Closes #13 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/planning/RESEARCH_AND_REFERENCE_PLAN.md`.
- **Create / deliver:** docs/research/R-4_JAVA_BACKEND.md (paths: `docs/research/R-4_JAVA_BACKEND.md`)
- **Modify (documentation):** docs/research/R-4_JAVA_BACKEND.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0013.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; production paths (`game/`, `server/`, `content/`, `contracts/`): prototypes stay on the research branch; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every R-4 question is answered with cited sources | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | A guarantee-boundary table exists (database vs. application vs. client responsibilities) | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | A framework comparison table feeds the ADR-08 tentative recommendation | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | Open doubts are linked to E-10/E-11 | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 5 | Research note follows the record template (RESEARCH_AND_REFERENCE_PLAN §3) and cites verified sources | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |

## J. Test and validation strategy

- No automated tests. Verification = every claim cites a verified source file and commit.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#9](ISSUE-0009.md) `P1-REF-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** [#10](ISSUE-0010.md) `P1-GD-R1`, [#11](ISSUE-0011.md) `P1-GD-R2`, [#12](ISSUE-0012.md) `P1-GD-R3`, [#14](ISSUE-0014.md) `P1-SOL-R5`, [#15](ISSUE-0015.md) `P1-NAR-R6`
- **Integration point:** [#37](ISSUE-0037.md) `P1-INT-01`
- **Downstream consumers (wait for this issue):** [#30](ISSUE-0030.md) `P1-ADR-01`, [#39](ISSUE-0039.md) `P1-GATE-01`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #9.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/research/R-4_JAVA_BACKEND.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0013.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Status detail:** research note written from the seven VERIFIED R-4 references in RESEARCH_AND_REFERENCE_PLAN §4, plus godot-docs (a VERIFIED R-1 reference) for the Godot HTTP client side. Reviewed in an AI-assisted review (Claude) on the PR and squash-merged; review, merge and close are covered by the owner's P1 instruction ([#39 comment](https://github.com/TronkIshere/Luna-Dust/issues/39#issuecomment-7078400172)). The review is never a GitHub approving review.
- **Started:** 2026-11-22
- **Branch:** `research/13-p1-be-r4` (kept after merge per GITHUB_WORKFLOW §6.4)
- **PR:** opened from `research/13-p1-be-r4` with `Closes #13`; the number and link are in the #13 closing comment
- **Last verified commit:** `e65c457` (`origin/master` at branch time; #9 closed)
- **Merged commit:** the squash commit of the PR. A commit cannot contain its own SHA, so the SHA is in the #13 closing comment.
- **Work completed:** read the source of all seven R-4 references at their §4 commits via read-only `gh api` (spring-boot `ebb5e11c70c5`, spring-security `e6c3aab332a7`, testcontainers-java `9f7ada889f53`, flyway `106acda188f7`, mage `7fecba4e6f6c`, lila `1f25f6ae9108` study-only and described in prose only, fineract `f8f1da6042cf`), plus godot-docs `0f8142bf7252` networking pages. The note answers all 9 R-4 questions with file citations. It adds a guarantee-boundary table (database / application / client, 12 concerns), a framework comparison table for ADR-08, one §3 record per reference with Learn / Do-not-copy rows, REC-1…REC-7, considerations for ADR-01/ADR-05 with no recommendation, and open doubts mapped to E-10/E-11. No code was reproduced.
- **Files changed:** `docs/research/R-4_JAVA_BACKEND.md` (new), this document (§M).
- **Tests run and results:** `python scripts/ci/validate_local.py` (strict, Godot 4.7.2 included, no `--defer-godot`) gave 5/5 PASS, exit 0. `python scripts/planning/issue_context.py check --issue 13` gave 0 errors. The full output is in the PR body.
- **AC status:** 5/5 verified by document inspection — AC1 [§1](../../research/R-4_JAVA_BACKEND.md#1-answers-to-the-r-4-questions) Q1–Q9 each cite verified `owner/repo@sha:path`; AC2 [§2](../../research/R-4_JAVA_BACKEND.md#2-guarantee-boundary-table-database-vs-application-vs-client) guarantee-boundary table; AC3 [§3](../../research/R-4_JAVA_BACKEND.md#3-framework-comparison-input-to-the-adr-08-tentative-recommendation) framework comparison feeding REC-1; AC4 [§7](../../research/R-4_JAVA_BACKEND.md#7-open-doubts--experiments) doubts → E-10 (a)/(b), E-11 (a)–(d), plus per-record lines; AC5 [§4](../../research/R-4_JAVA_BACKEND.md#4-research-records-research_and_reference_plan-3-template) records follow the §3 fields, all sources VERIFIED.
- **Final interfaces and contracts:** none (research note). The §2 guarantee table and REC-6 (problem+json on every path, retry and resume rules) are hypotheses for E-10/E-11 and input to ADR-03 (#32). They are not a contract.
- **Known limitations / remaining work:** Quarkus/Micronaut/Javalin have no VERIFIED reference, so the comparison is one-sided. No reference models inventory. The Fineract uniqueness constraint is inferred from its exception handling, not seen in DDL. Testcontainers' PostgreSQL runs with `fsync=off`, which affects how E-10 injects crashes. Nothing was run.
- **Blockers:** none
- **Decisions made during execution:** none (no ADR or owner decision touched). Using godot-docs (an R-1 VERIFIED reference) for the client side is a documented source choice; RESEARCH_AND_REFERENCE_PLAN.md is untouched.
- **Downstream implications:** #25 E-10: REC-3/REC-4/REC-7 and note §7 doubts (one-transaction key vs. pre-inserted key, `fsync=off`, isolation, sum-to-zero). #26 E-11: REC-5/REC-6 and §7 doubts (single-flight queue, timeouts, refresh rotation, 401/403 schema, number precision). #37 baseline: REC-1 (tentative ADR-08 input: Spring Boot, alternatives unstudied), REC-7. #30 ADR-01 / #34 ADR-05: note §6 considerations only, no recommendation. #79/#80/#81 (P5 ADR-08/06/11): REC-1/REC-2/REC-4/REC-5. #39 gate: evidence for R-4.
- **Next exact action:** none for #13. Consumers (#25, #26, #30, #34, #37) read note §2, §5–§7.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; docs/research/R-4_JAVA_BACKEND.md §2, §5–§7

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-22 | Branched `research/13-p1-be-r4` from `e65c457`; read the seven VERIFIED R-4 references (+ godot-docs networking) read-only; wrote the R-4 note; strict local validation; PR opened, AI-assisted review, squash-merge, #13 closed, #30/#39 notified. |
