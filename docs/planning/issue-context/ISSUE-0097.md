<!-- issue-context
issue: 97
key: P5-INT-03
schema: 1
generated: 2026-11-25
-->
# Issue #97 — P5-INT-03: execution context

> Execution and handoff packet for [#97](https://github.com/TronkIshere/Luna-Dust/issues/97). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 97 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#97](https://github.com/TronkIshere/Luna-Dust/issues/97) |
| Title | [P5-INT-03] Integration IP-4a — Content-pack activation and save migration in the online backend |
| Key | `P5-INT-03` |
| Phase | P5 — Online Backend Foundation ([plan](../phases/P5_ONLINE_BACKEND_FOUNDATION.md)) |
| Workstream | Integration |
| Type | integration |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | CLOSED |
| Context document | schema 1 · generated 2026-11-25 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Pack conventions must work with real persisted saves and server activation before P6.
- **Expected result:** The server activates a test pack, and stored saves migrate across a version bump in the online environment.
- **Contribution to the phase:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.
- **Feeds:** [#98](ISSUE-0098.md) `P5-GATE-01` (integration/acceptance checkpoint).

**Included**

- Server-side active_cantos/content flags, client "update required" handling, a migration on stored data

**Excluded**

- Canto I pack (P6-INT-02)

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
| #93 `P5-INT-02` Integration IP-3 — Online loop: real Godot client ↔ Java backend ↔ database | Hard dependency | A full expedition played by the real client with an account, persisted and settled by the backend. | [ISSUE-0093.md](ISSUE-0093.md) | CLOSED |
| #96 `P5-ADR-04B` Decide ADR-04 part 2 — Canto pack conventions, versioning and activation (confirms or revises D-31) | Hard dependency | Recorded pack conventions used by P6. | [ISSUE-0096.md](ISSUE-0096.md) | CLOSED |

#### #93 `P5-INT-02`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Integrated online build + E2E test suite
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #93 is CLOSED with accepted evidence; [ISSUE-0093.md](ISSUE-0093.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #96 `P5-ADR-04B`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** ADR-04 part 2 decision. D-31 status updated.
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #96 is CLOSED with accepted evidence; [ISSUE-0096.md](ISSUE-0096.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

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

**Integration contract:** this issue combines the outputs of [#93](ISSUE-0093.md) `P5-INT-02`, [#96](ISSUE-0096.md) `P5-ADR-04B`. Two completed issues are not assumed compatible: list each upstream interface from its §M, verify data/event flow across each boundary, and if contracts conflict, fix the owning side via a change note — never patch around it inside the integration.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 97 --json state,title` and `gh api repos/{owner}/{repo}/issues/97/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/97-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c integration/97-p5-int-03 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Read §M ("Final interfaces and contracts") of **every** upstream context document in §D and list the interfaces being joined (§F).
7. Create the short-lived `integration/...` branch from `master` (all upstream PRs must already be merged).
8. Write the combined end-to-end tests first; then wire the components. Fix defects in the owning area via small PRs that reference this issue. Merge only when the combined AC pass on the integrated build.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 97 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P5-INT-03] …" --body "Closes #97 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Integration test + evidence
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0097.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Activating a test pack makes its content reachable only for clients with the matching pack version (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | Stored characters from the previous version load after migration in staging (evidence) | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |
| 3 | Integration tests exercise the combined system end-to-end (not only the individual components) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Contract compatibility between all upstream components verified on the integrated build | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |

## J. Test and validation strategy

- End-to-end tests of the combined system (not only the components).
- Contract compatibility between all upstream components on the integrated build.
- **Tests/measurements named by the AC:** Activating a test pack makes its content reachable only for clients with the matching pack version (test) · Integration tests exercise the combined system end-to-end (not only the individual components)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#93](ISSUE-0093.md) `P5-INT-02` (CLOSED), [#96](ISSUE-0096.md) `P5-ADR-04B` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#98](ISSUE-0098.md) `P5-GATE-01`
- **Downstream consumers (wait for this issue):** [#98](ISSUE-0098.md) `P5-GATE-01`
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0097.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-25
- **Branch:** `integration/97-p5-int-03`
- **PR:** [#274](https://github.com/TronkIshere/Luna-Dust/pull/274)
- **Last verified commit:** —
- **Merged commit:** [`266cecf`](https://github.com/TronkIshere/Luna-Dust/commit/266cecf)
- **Work completed:** Versioned content in the online backend: `content/manifest.json` (core v1); archived versions loaded from `luna.content-archive`; `pack_activations` (V5, append-only) with `POST /admin/packs/{pack}/activate` and `GET /packs/active`; clients declaring an older pack get 426 `update_required`; every logged command records `pack_version`; `HostedAuthority.use` switches content between expeditions only (runtime `ExpeditionSessions.use`/`hasActiveRun`), and replay switches at the same points. Client sends `X-Content-Packs` from its bundled manifest and shows an update message.
- **Files changed:** `content/manifest.json`, `server/runtime/.../{ExpeditionSessions,HostedAuthority}.java`, `persistence/SequencedCommands.java` (log after effect), `V5__pack_activation.sql`, `expeditions/{Expeditions,ExpeditionController}.java`, `PackVersionTest.java`, `audit/AuditTest.java`, `game/src/session/expedition_remote.gd`, `game/src/ranked_combat.gd`, `scripts/ci/validate_local.py`, `docs/DEVELOPMENT_ENVIRONMENT.md` §4.7, this §M.
- **Tests run and results:** `PackVersionTest`: with core v2 archived (knight_sword damage changed), activation → `GET /packs/active` = 2; client core=1 → 426 `update_required` (required core 2), core=2 → 200; a run embarked on v1 stays on v1 (log versions 1, 1, 2), a resting company moves to v2 with its roster unchanged, and after a restart both accounts replay across the version change; activation errors `version_not_newer`, `pack_version_not_found`. `AuditTest` covers the new admin endpoint. Full local validation incl. the online loop in the PR.
- **AC status:** All AC supplied in [PR #274](https://github.com/TronkIshere/Luna-Dust/pull/274), merged 2026-11-25. [Review](https://github.com/TronkIshere/Luna-Dust/pull/274#pullrequestreview-6059424148).
- **Final interfaces and contracts:** `content/manifest.json` (`pack`, `version`, `requires`, `deprecated`); header `X-Content-Packs: core=N`; `GET /packs/active`; `POST /admin/packs/{pack}/activate {version}`; `LUNA_CONTENT_ARCHIVE`; log entries `{pack_version, request}`.
- **Known limitations / remaining work:** One pack (`core`); `requires` and `deprecated` are not enforced yet (no second pack). `content_hash` is not in the manifest; the server can compute it when Canto packs need it. Clients that omit the header are not gated (compatibility check, not security).
- **Blockers:** None.
- **Decisions made during execution:** Versioned content for save migration, chosen by the owner's delegate in this session.
- **Downstream implications:** P6 Canto I ships as a pack version with its manifest; keep every released version in the archive so old logs replay. #98 can review P5 exit.
- **Next exact action:** None for this issue; P5 closes through #98.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; PackVersionTest.java; the ADR-04 part 2 record

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-25 | Readiness verified (#93, #96 closed). Added versioned content, activation, update-required gating and version-aware replay; opened the PR. |
| 2026-11-25 | PR #274 merged as `266cecf`. Marked DONE. |
