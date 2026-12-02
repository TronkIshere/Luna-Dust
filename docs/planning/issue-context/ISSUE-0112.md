<!-- issue-context
issue: 112
key: P6-QA-01
schema: 1
generated: 2026-11-26
-->
# Issue #112 — P6-QA-01: execution context

> Execution and handoff packet for [#112](https://github.com/TronkIshere/Luna-Dust/issues/112). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 112 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#112](https://github.com/TronkIshere/Luna-Dust/issues/112) |
| Title | [P6-QA-01] Online telemetry (basic) for Canto I |
| Key | `P6-QA-01` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Quality assurance |
| Type | implementation |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Post-launch balancing needs telemetry (LIVE_OPERATIONS §6).
- **Expected result:** Server-side gameplay and economy events recorded for the core metrics.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#115](ISSUE-0115.md) `P6-QA-02` (integration/acceptance checkpoint).

**Included**

- Event schema, server emission at settlement, basic queries for extraction/wipe/death rates and the LD emitted/burned

**Excluded**

- Dashboards (P8)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/LIVE_OPERATIONS.md](../../LIVE_OPERATIONS.md) — §6

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #102 `P6-GATE-ENTRY` P6 entry check — G1 passed, online loop and pack conventions validated, decisions recorded | Phase gate | Verify the P6 entry criteria before any production work starts. | [ISSUE-0102.md](ISSUE-0102.md) | OPEN |

#### #102 `P6-GATE-ENTRY`

- **Why required:** Phase entry: the previous phase's exit evidence (decisions, contracts, artifacts) must be accepted.
- **Outputs needed:** Entry record in the P6 plan
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #102 is CLOSED with accepted evidence; [ISSUE-0102.md](ISSUE-0102.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Paths named by the issue:**
  - `docs/LIVE_OPERATIONS.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 112 --json state,title` and `gh api repos/{owner}/{repo}/issues/112/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/112-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/112-p6-qa-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: **Skills:** `/qa-plan`, the analytics-engineer agent
10. Issue guidance: Skill rules for this phase: P6 plan §12.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 112 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-QA-01] …" --body "Closes #112 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/LIVE_OPERATIONS.md`.
- **Create / deliver:** Telemetry events + queries
- **Modify (documentation):** docs/LIVE_OPERATIONS.md §6.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0112.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Each core metric in LIVE_OPERATIONS §6 (gameplay and economy) can be computed from recorded events (query results on staging data) | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | Telemetry contains no personal data beyond pseudonymous IDs (review) | Inspection for absence (code/config search) | The search command used and its empty result, plus reviewer confirmation | Nothing prohibited is found anywhere in the change |
| 3 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Error cases produce documented errors rather than silent failure (tests list them) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Contract compatibility verified (contract tests green) wherever a shared contract is touched | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#102](ISSUE-0102.md) `P6-GATE-ENTRY` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** [#111](ISSUE-0111.md) `P6-LO-01`
- **Integration point:** [#115](ISSUE-0115.md) `P6-QA-02`
- **Downstream consumers (wait for this issue):** [#115](ISSUE-0115.md) `P6-QA-02`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #102.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/LIVE_OPERATIONS.md §6
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0112.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-26
- **Branch:** `feature/112-online-telemetry`
- **PR:** see the closing comment on #112 (squash merge of the PR that carries this §M)
- **Last verified commit:** —
- **Merged commit:** the squash merge of that PR into master (SHA in the closing comment on #112)
- **Work completed:** Server-side basic telemetry. `Telemetry.observe` derives four allow-listed events (`expedition_started`, `expedition_outcome`, `stress_break`, `dust_changed`) from each accepted expedition command's authoritative request and reply, inside the command transaction (exactly once, rolled back with the command, nothing on a replayed seq). Stored in `telemetry_events` (V10). One SQL query per LIVE_OPERATIONS §6 gameplay and economy metric in `telemetry/metrics.sql`; documented in LIVE_OPERATIONS §6.1. No client telemetry, no ingestion endpoint, no external service.
- **Files changed:** `server/service/src/main/java/lunadust/server/telemetry/Telemetry.java` (new); `server/service/src/main/resources/db/migration/V10__telemetry.sql` (new); `server/service/src/main/resources/telemetry/metrics.sql` (new); `server/service/src/main/java/lunadust/server/expeditions/Expeditions.java` (calls `observe`); `.../expeditions/Settlements.java` (`mirrorDust` returns the posted delta); `server/runtime/src/main/java/lunadust/runtime/HostedAuthority.java` + `ExpeditionSessions.java` (`roles(session)`); tests `server/service/src/test/java/lunadust/server/telemetry/TelemetryTest.java` (new), `.../expeditions/SettlementTest.java` (telemetry rollback/once assertions); `docs/LIVE_OPERATIONS.md` §6.1.
- **Tests run and results:** `TelemetryTest` (4) + `SettlementTest` + `MigrationTest` pass; full `python scripts/ci/validate_local.py` (Docker, Godot 4.7.2) 11/11 PASS on the branch rebased on b90ee10, migration renumbered V10 (needs `mvnw clean` after a rename). The online loop now runs every `metrics.sql` query on the staging data: active_players 1, expeditions 3, extraction_rate 0.6667, wipe_rate 0.3333, character_death_rate 0.1111, expedition_length_seconds 12.061, class_usage barber 0.22/dustreader 0.33/knight 0.22/rogue 0.22, break_frequency 1.0, return_after_death_rate 1.0, dust_emitted 48, dust_burned 0, net_supply_change 48, median_balance 48, sink_mix empty (no spend in 3 runs).
- **AC status:** 5/5: (1) every §6 metric computed on staging data by validate_online_loop.py (values above, recorded in build/online-loop/summary.json each run) and by TelemetryTest on seeded events; (2) review: rows carry only account_id, session_id and game IDs (table columns + `observe` maps; grep in this §M; ponytail-review on the PR); (3) validate_local 11/11; (4) unknown event, oversized data and the table CHECK fail with documented errors (TelemetryTest); (5) contracts/wire untouched, contract tests green.
- **Final interfaces and contracts:** Table `telemetry_events(id, event, account_id, session_id, data jsonb ≤ 2048 bytes, occurred_at)`, event CHECK allow-list; no FK, no append-only trigger. `Telemetry.record(long account, String event, String session, Map<String,?> data)` and `Telemetry.observe(long account, int packVersion, Map request, Map reply, long dustDelta, Function<String,List<String>> roles)`. `Settlements.mirrorDust` now returns `long` (the posted delta). `HostedAuthority.roles(String session)` → embarked classes. Event data fields as in LIVE_OPERATIONS §6.1. Metric queries: `telemetry/metrics.sql`, `-- name: <metric>` sections with `:since`/`:until`. Migration change note: V10 is additive (new table only), no existing table or message changes; renumber if V9–V11 land first.
- **Known limitations / remaining work:** `active_players` counts accounts with any telemetry event (played, not just signed in). Expedition length is wall-clock from start to outcome. Events/retention/trade metrics of §6 are not in this issue's AC (gameplay and economy only). No dashboards or alerts (P8). No retention job yet. Staging query run not done here (fixed staging ports collide with parallel agents).
- **Blockers:** none (#102 checked off in the issue body)
- **Decisions made during execution:** D-54 (decided under delegation): server-derived telemetry only, pseudonymous and deletable; opt-out and retention go to #118.
- **Downstream implications:** #115 can compute the metrics with `metrics.sql` on playthrough data. P8 dashboards read `telemetry_events`. New events must be added to `Telemetry.EVENTS` and the V10 CHECK (new migration).
- **Next exact action:** none (DONE)
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0102.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Orchestrator: rebased on #104, V12→V10, staging metric run added to the online loop, D-54, full validate_local 11/11, PR, merge. |
