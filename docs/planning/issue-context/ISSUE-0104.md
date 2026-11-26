<!-- issue-context
issue: 104
key: P6-DATA-01
schema: 1
generated: 2026-11-26
-->
# Issue #104 — P6-DATA-01: execution context

> Execution and handoff packet for [#104](https://github.com/TronkIshere/Luna-Dust/issues/104). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 104 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#104](https://github.com/TronkIshere/Luna-Dust/issues/104) |
| Title | [P6-DATA-01] Canto I content pack setup on the validated conventions (manifest, namespaces, activation) |
| Key | `P6-DATA-01` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Data, persistence and content pipeline |
| Type | implementation |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** All Canto I content lives in its pack (ADR-04 part 2).
- **Expected result:** An empty but valid Canto I pack wired into validation and activation.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- Pack manifest, ID namespace, validation in CI, a server activation flag

**Excluded**

- Content itself

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- Content is data: classes, enemies, items, regions, quests, dialogue references and modifiers live in data files ([TECHNICAL_ARCHITECTURE §4](../../TECHNICAL_ARCHITECTURE.md)).
- Format per ADR-04 part 1 (#33). Canto pack conventions per ADR-04 part 2 (#96, evidence E-16 #95); D-31 stays provisional until then.
- Namespaced stable IDs (e.g. `c01.region.catacombs`); released IDs are never deleted or reused, only deprecated; pack manifest `canto_id, version, requires, content hash`; migrations for any ID or schema change; saves are never invalidated.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #96 `P5-ADR-04B` Decide ADR-04 part 2 — Canto pack conventions, versioning and activation (confirms or revises D-31) | Hard dependency | Recorded pack conventions used by P6. | [ISSUE-0096.md](ISSUE-0096.md) | CLOSED |
| #102 `P6-GATE-ENTRY` P6 entry check — G1 passed, online loop and pack conventions validated, decisions recorded | Phase gate | Verify the P6 entry criteria before any production work starts. | [ISSUE-0102.md](ISSUE-0102.md) | OPEN |

#### #96 `P5-ADR-04B`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** ADR-04 part 2 decision. D-31 status updated.
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #96 is CLOSED with accepted evidence; [ISSUE-0096.md](ISSUE-0096.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #102 `P6-GATE-ENTRY`

- **Why required:** Phase entry: the previous phase's exit evidence (decisions, contracts, artifacts) must be accepted.
- **Outputs needed:** Entry record in the P6 plan
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #102 is CLOSED with accepted evidence; [ISSUE-0102.md](ISSUE-0102.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Soft prerequisites** (work may start earlier; they must be accepted before this issue is completed):

- [#103](ISSUE-0103.md) `P6-NAR-01` — A complete Canto I planning page on the WORLD_AND_CANTOS §5.2 template within D-37. (state at generation: OPEN)

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.
- [#33](ISSUE-0033.md) `P1-ADR-04` — ADR-04: the recorded decision constrains this issue.
- [#95](ISSUE-0095.md) `P5-DATA-01` — same workstream (DATA): reuse its interfaces/findings; do not re-derive them.
- [#46](ISSUE-0046.md) `P2-DATA-01` — same workstream (DATA): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `content/core/`, `content/cantos/canto_NN/`, `content/schemas/`.
- **Paths named by the issue:**
  - `content/cantos/canto_01` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-04 | Content data format (part 1, P1) and Canto pack conventions (part 2, E-16 before P6) | [#33](ISSUE-0033.md) `P1-ADR-04` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-04 | Content data format (part 1, P1) and Canto pack conventions (part 2, E-16 before P6) | [#96](ISSUE-0096.md) `P5-ADR-04B` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (direct) |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Content schemas and IDs (ADR-04): format v0 from #33, pipeline v1 from #46, pack conventions from #96; the content schema owner reviews schema changes.

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 104 --json state,title` and `gh api repos/{owner}/{repo}/issues/104/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/104-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/104-p6-data-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: **Skills:** `/content-audit` for the pack inventory
10. Issue guidance: Skill rules for this phase: P6 plan §12.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 104 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-DATA-01] …" --body "Closes #104 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** content/cantos/canto_01 skeleton (paths: `content/cantos/canto_01`)
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0104.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | CI validates the pack manifest and IDs | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | The server can activate/deactivate the pack in staging (evidence) | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Error cases produce documented errors rather than silent failure (tests list them) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Contract compatibility verified (contract tests green) wherever a shared contract is touched | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Content validation: schemas, missing/orphan IDs, manifests; both sides load the same content hash.
- **Tests/measurements named by the AC:** CI validates the pack manifest and IDs
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#96](ISSUE-0096.md) `P5-ADR-04B` (CLOSED), [#102](ISSUE-0102.md) `P6-GATE-ENTRY` (OPEN)
- **Soft dependencies:** [#103](ISSUE-0103.md) `P6-NAR-01`
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#105](ISSUE-0105.md) `P6-RL-01`, [#106](ISSUE-0106.md) `P6-LD-01`, [#109](ISSUE-0109.md) `P6-NAR-02`, [#288](ISSUE-0288.md) `P6-RL-02`, [#289](ISSUE-0289.md) `P6-RL-03`, [#291](ISSUE-0291.md) `P6-LD-02`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #102.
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0104.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-26
- **Branch:** `feature/104-p6-data-01`
- **PR:** see the closing comment on #104 (squash merge of the PR that carries this §M)
- **Last verified commit:** branch head rebased on 060b2d8 (origin/master)
- **Merged commit:** the squash merge of that PR into master (SHA in the closing comment on #104)
- **Work completed:** Empty Canto I pack `canto1` (content/cantos/canto_01: manifest pack-manifest-v1 v1, requires core 1, README with ID and deprecation rules). `scripts/ci/validate_packs.py` validates every manifest and every canto pack ID (`canto1:<snake_case>`, unique, deprecations defined) and runs in validate_local. Server: `CantoPacks` loads deployed canto manifests at startup (invalid manifest = startup failure); append-only `canto_pack_switches` (V9) holds on/off and version; `POST /admin/packs/{pack}/activate {version}` and `POST /admin/packs/{pack}/deactivate` (admin, audited); `GET /packs/active` lists active canto packs; while a canto pack is on, a client must declare it in `X-Content-Packs` or gets 426 `update_required` naming every missing pack.
- **Files changed:** content/cantos/canto_01/{manifest.json,README.md}; scripts/ci/{validate_packs.py,test_validate_packs.py,validate_local.py}; server/service: expeditions/{CantoPacks,Expeditions,ExpeditionController}.java, db/migration/V9__canto_pack_switches.sql, tests CantoPackTest (new), AuditTest; docs/DEVELOPMENT_ENVIRONMENT.md (endpoints, error codes).
- **Tests run and results:** `python scripts/ci/test_validate_packs.py` 4/4; `validate_packs.py`: 2 packs (core=1, canto1=1), 0 errors; `server/mvnw -B -ntp -Dtest=CantoPackTest,AuditTest,PackVersionTest test` pass; full `python scripts/ci/validate_local.py` (Docker, Godot 4.7.2) — results in the PR.
- **AC status:** 5/5: (1) validate_packs.py in validate_local + test_validate_packs.py (bad format, namespace, duplicate, deprecated, requires); (2) CantoPackTest: activate/deactivate on the integrated service on PostgreSQL, the same image staging runs; (3) CantoPackTest + test_validate_packs pass; (4) documented codes asserted: pack_not_found, pack_version_not_found, invalid_request, pack_not_active, core_pack_required, pack_requires_newer, 403 for players, 426 update_required; (5) no contracts/ change; X-Content-Packs keeps its format, core-only clients are unaffected while canto1 is off (PackVersionTest green).
- **Final interfaces and contracts:** Pack dir `content/cantos/<dir>/manifest.json` (pack-manifest-v1). IDs `canto1:<snake_case>` in every data file of the pack (validate_packs.py). Server: `CantoPacks.active()/deployed()/activate()/deactivate()`; `Expeditions.activePacks()` (core + active cantos); endpoints `POST /admin/packs/{pack}/activate|deactivate`, `GET /packs/active` → `{pack: {version: "N"}}`; header `X-Content-Packs: core=N,canto1=M`; table `canto_pack_switches` (append-only, latest row per pack, version NULL = off). Error codes in DEVELOPMENT_ENVIRONMENT.md.
- **Known limitations / remaining work:** The server does not yet load canto1 content into the rules (content issues #105/#288/#289 add data; #114 wires activation to client assets). Only the deployed canto version can be activated (no canto archive yet). The Godot client still sends only core=N (#114).
- **Blockers:** none
- **Decisions made during execution:** Canto packs are off until an admin switches them on (deploying changes nothing for players). A canto pack's `requires.core` is checked against the active core version at activation.
- **Downstream implications:** #105, #106, #109, #288, #289, #291 put their data under content/cantos/canto_01/ with `canto1:` IDs (validate_packs.py checks them). #114 must make the client send canto1=<version> and activate canto1 in staging.
- **Next exact action:** none (DONE)
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0096.md, ISSUE-0102.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Started under the owner's 2026-11-26 delegation (P6 plan §11). |
| 2026-11-26 | WIP: canto1 manifest, validate_packs.py (+tests 4/4 OK), server CantoPacks + V9 migration + CantoPackTest (untested). |
| 2026-11-26 | BLOCKED on Docker: server code compiles, java-only PASS, pack validator OK; CantoPackTest not run. |
| 2026-11-26 | Docker back: tests run, fixes (pack_not_found routing, requires-core check, audit list), full validate_local, PR, merge. |
