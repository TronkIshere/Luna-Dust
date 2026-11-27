<!-- issue-context
issue: 121
key: P7-OPS-01
schema: 1
generated: 2026-11-26
-->
# Issue #121 — P7-OPS-01: execution context

> Execution and handoff packet for [#121](https://github.com/TronkIshere/Luna-Dust/issues/121). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 121 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#121](https://github.com/TronkIshere/Luna-Dust/issues/121) |
| Title | [P7-OPS-01] Release operations — deployment pipeline, monitoring and alerts, backups and restore drill, incident runbook |
| Key | `P7-OPS-01` |
| Phase | P7 — Canto I Hardening and Release ([plan](../phases/P7_HARDENING_AND_RELEASE.md)) |
| Workstream | Operations |
| Type | implementation |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Production must be observable and recoverable.
- **Expected result:** A production-ready operational setup.
- **Contribution to the phase:** Regression, security, load, ledger sanity, operations, closed beta, release candidate (IP-5) and the G2 launch decision. No new features or content.
- **Feeds:** [#124](ISSUE-0124.md) `P7-QA-05` (integration/acceptance checkpoint).

**Included**

- Production deployment pipeline, monitoring/alerting, backups with point-in-time recovery, a restore drill, an incident runbook

**Excluded**

- Live-ops tooling (P8)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P7:** Regression, security, load, ledger sanity, operations, closed beta, release candidate (IP-5) and the G2 launch decision. No new features or content.
- Environments: local (Docker Compose), staging, production; containers; managed PostgreSQL with point-in-time recovery ([TECHNICAL_ARCHITECTURE §8–§9](../../TECHNICAL_ARCHITECTURE.md)).
- Audited admin and World Director tooling (`audit_log`); no direct production database edits.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #98 `P5-GATE-01` P5 phase closure — online backend foundation accepted | Hard dependency | Verify P5 exit criteria and mark P5 DONE. | [ISSUE-0098.md](ISSUE-0098.md) | CLOSED |

#### #98 `P5-GATE-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Closure note in the P5 plan
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #98 is CLOSED with accepted evidence; [ISSUE-0098.md](ISSUE-0098.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Soft prerequisites** (work may start earlier; they must be accepted before this issue is completed):

- [#116](ISSUE-0116.md) `P6-GATE-01` — Content-complete sign-off and P6 closure. (state at generation: OPEN)

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** deployment and monitoring configuration (location set by #82 / #121).
- **Paths named by the issue:**
  - `docs/OPERATIONS_RUNBOOK.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Effectively-once: retries, duplicates and crash recovery never duplicate effects; no hard deletes of characters, items, Chronicles or ledger rows.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 121 --json state,title` and `gh api repos/{owner}/{repo}/issues/121/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/121-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/121-p7-ops-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 121 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P7-OPS-01] …" --body "Closes #121 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Ops configuration + runbook docs/OPERATIONS_RUNBOOK.md (paths: `docs/OPERATIONS_RUNBOOK.md`)
- **Modify (documentation):** docs/OPERATIONS_RUNBOOK.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0121.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | A restore drill restores a backup to a working environment (evidence) | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | Alerts fire for settlement backlog and error-rate thresholds (test alert) | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 3 | The runbook covers incident severity, rollback and communication | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Error cases produce documented errors rather than silent failure (tests list them) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Contract compatibility verified (contract tests green) wherever a shared contract is touched | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Restore drill, alert tests and runbook review.
- **Tests/measurements named by the AC:** Alerts fire for settlement backlog and error-rate thresholds (test alert)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#98](ISSUE-0098.md) `P5-GATE-01` (CLOSED)
- **Soft dependencies:** [#116](ISSUE-0116.md) `P6-GATE-01`
- **Can run in parallel with:** —
- **Integration point:** [#124](ISSUE-0124.md) `P7-QA-05`
- **Downstream consumers (wait for this issue):** [#124](ISSUE-0124.md) `P7-QA-05`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/OPERATIONS_RUNBOOK.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0121.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN PROGRESS
- **Started:** 2026-11-28
- **Branch:** `feature/121-p7-ops-01`
- **PR:** [#368](https://github.com/TronkIshere/Luna-Dust/pull/368) (draft)
- **Last verified commit:** `ee27208` (implementation)
- **Merged commit:** —
- **Work completed:** Added a release image build and digest-based promotion workflow, release Compose configuration, Prometheus metrics and rules, and an incident, rollback and recovery runbook.
- **Files changed:** `.github/workflows/release-ops.yml`, `server/compose.release.yml`, `server/ops/`, the service's settlement instrumentation, and `docs/OPERATIONS_RUNBOOK.md`.
- **Tests run and results:** `mvnw.cmd -B clean verify` passed, with 104 service tests reported (3 skipped). Targeted `SettlementTest` passed (5 tests), including Prometheus metric naming and cleanup on commit and rollback. Promtool alert fixtures, Compose config validation, workflow lint and offline issue-context validation passed. Local PITR and notification drill results are recorded below.
- **AC status:** Local PITR restored a working release service. Both alerts fired and resolved at a local Alertmanager API test receiver. Managed provider and on-call routing verification are pending. The owner waived waiting for hosted CI. Independent review is pending.
- **Final interfaces and contracts:** No gameplay wire or schema changes. Release metrics use the private management port; settlement backlog measures in-flight transaction duration through commit or rollback.
- **Known limitations / remaining work:** Configure the staging and production runner, TLS, managed PostgreSQL recovery policy and on-call receiver. The local PITR sample had zero dust awards. The local alert receiver simulated the Alertmanager API, so actual paging and provider retention remain unverified. A rolled-back transaction is retried by the client and does not form a durable backlog.
- **Blockers:** #98 is accepted. #116 remains open and must be accepted before #121 can be completed.
- **Decisions made during execution:** Proposed initial thresholds of 30 seconds for pending settlement and 5% for HTTP server errors, with alert persistence covered by the rule tests. Promotion takes the staging image by digest.
- **Downstream implications:** #124 still needs an accepted staging deployment and operational evidence.
- **Next exact action:** Review the PR and confirm the local evidence for issue acceptance. Verify the configured provider and on-call receiver when provisioning the deployment environment.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0098.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-28 | Started from updated master after verifying #98 is accepted. Implemented release operations configuration and ran targeted settlement and alert checks. |
| 2026-11-28 | Ran local PITR and Prometheus notification drills using only cached images. |

**Local drill evidence, 2026-11-28.** PostgreSQL `18.7` used a streamed base backup and archived WAL. The source had `drill1:desperate_retreat:0` and `drill2:desperate_retreat:0`. The isolated database replayed to the named restore point at LSN `0/405FFB8` and contained only `drill1:desperate_retreat:0`. The packaged service returned readiness `UP` against the restored database. Resending the first expedition command returned the original response and left the settlement rows unchanged.

Prometheus `3.5.0` scraped a local fixture (40 seconds in flight and 10% HTTP 5xx), then sent `firing` and `resolved` payloads for both `LunaSettlementBacklog` and `LunaApiErrorRate` to a loopback Alertmanager API stand-in. The transport drill shortened the alert hold times to 3 and 5 seconds. The repository's Promtool fixtures tested the actual 1- and 5-minute hold times.
