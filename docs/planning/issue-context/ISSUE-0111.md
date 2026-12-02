<!-- issue-context
issue: 111
key: P6-LO-01
schema: 1
generated: 2026-11-26
-->
# Issue #111 — P6-LO-01: execution context

> Execution and handoff packet for [#111](https://github.com/TronkIshere/Luna-Dust/issues/111). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 111 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#111](https://github.com/TronkIshere/Luna-Dust/issues/111) |
| Title | [P6-LO-01] World Director foundation — world-state variable(s), modifier activation, pinning, risk-preview display, audit |
| Key | `P6-LO-01` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Live operations / World Director |
| Type | implementation |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** LIVE_OPERATIONS §7 Canto I foundation. No scheduler, events or dashboard.
- **Expected result:** The team can activate a modifier for a region via config/admin API without a client update. It is shown in the risk preview and audited.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#114](ISSUE-0114.md) `P6-INT-02` (integration/acceptance checkpoint).

**Included**

- World-state storage, admin/config activation within approved ranges, pinning at Embark, risk-preview field, audit records

**Excluded**

- Event definitions, scheduler, community goals, dashboard (P8)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- World Director events are data built from a fixed, versioned modifier vocabulary (ADR-12 #50, D-33). A new combination needs no client update; a new modifier type needs a code release ([LIVE_OPERATIONS](../../LIVE_OPERATIONS.md)).
- Modifiers are pinned at Embark: activation never affects running expeditions. Every activation is audited. Values outside approved ranges are rejected.
- Event lifecycle DRAFT → SCHEDULED → ACTIVE → RESOLVING → CONCLUDED → CANONIZED. Canonical outcomes require human approval (OQ-39, #128).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/LIVE_OPERATIONS.md](../../LIVE_OPERATIONS.md) — §7

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #50 `P2-ADR-12` Decide ADR-12 — World Director modifier hook interface | Hard dependency | A recorded decision on the modifier hook interface and the initial vocabulary. | [ISSUE-0050.md](ISSUE-0050.md) | CLOSED |
| #102 `P6-GATE-ENTRY` P6 entry check — G1 passed, online loop and pack conventions validated, decisions recorded | Phase gate | Verify the P6 entry criteria before any production work starts. | [ISSUE-0102.md](ISSUE-0102.md) | OPEN |

#### #50 `P2-ADR-12`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** ADR-12 decision recorded. D-33 status updated.
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #50 is CLOSED with accepted evidence; [ISSUE-0050.md](ISSUE-0050.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #102 `P6-GATE-ENTRY`

- **Why required:** Phase entry: the previous phase's exit evidence (decisions, contracts, artifacts) must be accepted.
- **Outputs needed:** Entry record in the P6 plan
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #102 is CLOSED with accepted evidence; [ISSUE-0102.md](ISSUE-0102.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#33](ISSUE-0033.md) `P1-ADR-04` — ADR-04: the recorded decision constrains this issue.
- [#96](ISSUE-0096.md) `P5-ADR-04B` — ADR-04: the recorded decision constrains this issue.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** world-state / modifier modules in `server/` and `content/core/` (modifier vocabulary).
- **Paths named by the issue:**
  - `docs/LIVE_OPERATIONS.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-04 | Content data format (part 1, P1) and Canto pack conventions (part 2, E-16 before P6) | [#33](ISSUE-0033.md) `P1-ADR-04` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-04 | Content data format (part 1, P1) and Canto pack conventions (part 2, E-16 before P6) | [#96](ISSUE-0096.md) `P5-ADR-04B` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-12 | World Director modifier hook shape | [#50](ISSUE-0050.md) `P2-ADR-12` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (direct) |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- World-state and event schemas (owned by #129 `P8-LO-01` in P8; modifier vocabulary versioned per ADR-12).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 111 --json state,title` and `gh api repos/{owner}/{repo}/issues/111/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/111-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/111-p6-lo-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: **Skills:** `/team-live-ops`, `/security-audit` for the admin tooling
10. Issue guidance: Skill rules for this phase: P6 plan §12.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 111 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-LO-01] …" --body "Closes #111 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/LIVE_OPERATIONS.md`.
- **Create / deliver:** Backend module + client display + tests
- **Modify (documentation):** docs/LIVE_OPERATIONS.md §7.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0111.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Activating a modifier affects only expeditions embarked afterwards (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | Values outside the approved range are rejected (test) | Review / sign-off by the named role | Linked review or comment from that role | An explicit approval from the named role (not the implementer) |
| 3 | Every activation is audited | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Error cases produce documented errors rather than silent failure (tests list them) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Contract compatibility verified (contract tests green) wherever a shared contract is touched | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Pinning invariance (activation never affects running expeditions); audit completeness; range rejection.
- **Tests/measurements named by the AC:** Activating a modifier affects only expeditions embarked afterwards (test) · Values outside the approved range are rejected (test)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#50](ISSUE-0050.md) `P2-ADR-12` (CLOSED), [#102](ISSUE-0102.md) `P6-GATE-ENTRY` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** [#105](ISSUE-0105.md) `P6-RL-01`, [#112](ISSUE-0112.md) `P6-QA-01`
- **Integration point:** [#114](ISSUE-0114.md) `P6-INT-02`
- **Downstream consumers (wait for this issue):** [#114](ISSUE-0114.md) `P6-INT-02`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #102.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/LIVE_OPERATIONS.md §7
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0111.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN REVIEW
- **Started:** 2026-11-26
- **Branch:** `feature/111-world-director-foundation`
- **PR:** — (orchestrator opens it)
- **Last verified commit:** branch head (see the push)
- **Merged commit:** —
- **Work completed:** Regional world state (the World Director modifier in force per region), admin activation within the ADR-12 range, pinning at Embark through the command log, the risk-preview field in the Sanctuary view and its client display, and audit records for every activation. Only the ADR-12 vocabulary (`light_decay_per_move`) is used; the region set is `ruins`, the only playable region.
- **Files changed:** `server/service/src/main/resources/db/migration/V11__world_state.sql` (new table `world_modifier_activations`, append-only); `server/service/src/main/java/lunadust/server/worldstate/WorldState.java`, `WorldStateController.java` (new); `server/service/src/main/java/lunadust/server/expeditions/Expeditions.java` (reads the region's modifier per command, logs it, replays the logged one); `server/runtime/src/main/java/lunadust/runtime/HostedAuthority.java` (`reply(request, worldModifier)`, `worldModifier(definition)` validator); `server/runtime/src/main/java/lunadust/runtime/ExpeditionSessions.java` (Sanctuary view adds `modifier`); `contracts/wire/schema.json`, `contracts/wire/README.md` (additive change note), `scripts/ci/contract_fixtures.py` (3 cases); `game/src/ranked_combat.gd`, `game/src/ui/sanctuary_screen.gd` (risk line), `game/i18n/ui.en.json`, `ui.vi.json`, `ui.boxes.json` (`ui.sanctuary.world_modifier`); tests `server/service/src/test/java/lunadust/server/worldstate/WorldStateTest.java` (new), `AuditTest.java`, `MigrationTest.java`, `game/tests/sanctuary_screen_test.gd`; docs `docs/LIVE_OPERATIONS.md` §7, `docs/DEVELOPMENT_ENVIRONMENT.md` §4.
- **Tests run and results:**
  - `cd server && ./mvnw -B -ntp -q -Dtest='WorldStateTest,PackVersionTest,ExpeditionApiTest,MigrationTest,AuditTest' -Dsurefire.failIfNoSpecifiedTests=false test`: 15/15 pass (WorldStateTest 2/2).
  - `cd server && ./mvnw -B -ntp verify`: 82 run, 80 pass, 3 skipped, 2 fail: `IdentityTest.invalidAndExpiredRefreshTokensAreRejected` and `WalletTest.alteredWrongKeyMalformedAndExpiredRequestsAreRejected`. Both fail identically on unmodified `origin/master` (`5653e5b`) on this machine, so they are pre-existing and unrelated (expiry checks).
  - `validate_local.java_step()` (javac build, golden replays, `WireContractTest` with the new fixtures, runtime tests, simulator): pass.
  - Godot 4.7.2 `--headless --import`, then `sanctuary_screen_test.gd`, `ranked_combat_test.gd`, `i18n_test.gd`, `ui_kit_test.gd`, `wire_contract_test.gd` (738 fixture checks), `expedition_presentation_test.gd`: pass.
  - `python scripts/ci/validate_strings.py`: 618 IDs, 0 errors.
- **AC status:** 0/6 verified by a reviewer; local evidence per AC:
  1. Activation affects only expeditions embarked afterwards: `WorldStateTest.activationAffectsOnlyExpeditionsEmbarkedAfterwardsAndIsShownAndAudited` (running expedition still spends 4 light per move, one embarked afterwards spends 9, both unchanged after a cache rebuild and a clear). Pending CI link.
  2. Out-of-range values rejected: `WorldStateTest.invalidActivationsAreRejectedWithDocumentedErrorsAndChangeNothing` (0, 101, -3, revision 0, other format, unknown field, bad ID, non-object, all `invalid_modifier` 400, nothing stored). The issue asks for a named-role sign-off: pending review.
  3. Every activation audited: `world.modifier_activated` row with the value in the same transaction (asserted), plus `admin.request` for every admin call, accepted or rejected (asserted; `AuditTest` covers the new endpoints). Pending reviewer confirmation.
  4. CI: pending (orchestrator).
  5. Documented errors: `invalid_request` 400, `invalid_modifier` 400, `region_not_found` 404, `modifier_revision_conflict` 409, `forbidden` 403, `unauthenticated` 401, each asserted in the test and listed in DEVELOPMENT_ENVIRONMENT §4.
  6. Contract: additive v2 Sanctuary `modifier`; Java `WireContractTest` and Godot `wire_contract_test.gd` green with 3 new fixtures. Pending CI.
- **Final interfaces and contracts:**
  - Admin API (ROLE_ADMIN, audited): `POST /admin/world/regions/{region}/modifier` body `{"modifier": {"format":"world-modifier-v1","id":…,"revision":≥1,"light_decay_per_move":1–100} | null}` returns `{"regions": {"ruins": {"modifier": …|null}}}`; `GET /admin/world` returns the same shape. Null returns the region to the pack's `content/core/modifier.json`.
  - Java: `WorldState.activeModifier(region)`, `WorldState.activate(region, definition, actor)`, `WorldState.REGIONS`; `HostedAuthority.reply(request, worldModifier)`, `HostedAuthority.worldModifier(definition)`.
  - Data: `world_modifier_activations(id, region, definition jsonb null, activated_by, activated_at)`, append-only, latest row per region in force. A command log entry is `{"pack_version", "modifier"? , "request"}`; `modifier` is present when a World Director modifier was in force.
  - Audit: action `world.modifier_activated`, subject `region:<id>`, details `{"modifier": <snapshot>|null}`.
  - Wire v2: the `sanctuary` view may carry `modifier` (the world-modifier-v1 snapshot the next Embark pins). Client string `ui.sanctuary.world_modifier` (EN/VI).
- **Known limitations / remaining work:** Only `ruins` is a region, and Embark does not choose a region yet (`Expeditions.REGION`, marked as a shortcut): Canto I regions add their IDs to `WorldState.REGIONS` and pass the region at Embark (#114). The vocabulary is the single ADR-12 hook; the Canto I plan's other modifier types need a new format version and change note. The risk line shows the light decay always (pack default or World Director); it does not say which. The revision-conflict check is a read before the insert, so two simultaneous conflicting activations could both land (admin-only, low risk). `pack_activations` and these activations are global in the shared test database, so `WorldStateTest` clears its activation after each test.
- **Blockers:** —
- **Decisions made during execution:** Proposed for a D-row: (a) the Canto I world-state variable is the per-region modifier in force, with no separate threat variable until a modifier reads one; (b) clearing (`null`) returns a region to the pack's modifier file; (c) reusing an ID and revision with a different value is rejected (ADR-12 "changing the value needs a new revision"). OQ-38 and OQ-39 are untouched.
- **Downstream implications:** #114 activates a modifier on a Canto I region: add the region to `WorldState.REGIONS` and make Embark name its region. Clients older than this change ignore `modifier`. New modifier vocabulary needs `world-modifier-v2`, its range in `WorldModifier.parse`, and a contract change note.
- **Next exact action:** Orchestrator: full `validate_local.py`, review, PR.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0050.md, ISSUE-0102.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
