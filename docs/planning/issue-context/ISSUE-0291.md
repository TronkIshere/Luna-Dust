<!-- issue-context
issue: 291
key: P6-LD-02
schema: 1
generated: 2026-11-26
-->
# Issue #291 — P6-LD-02: execution context

> Execution and handoff packet for [#291](https://github.com/TronkIshere/Luna-Dust/issues/291). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 291 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#291](https://github.com/TronkIshere/Luna-Dust/issues/291) |
| Title | [P6-LD-02] Ancient Ruins and Tidecaves regions — room chunks, set pieces, encounters, boss rooms, solo and co-op routes |
| Key | `P6-LD-02` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Level design |
| Type | content |
| Estimate | L (≤ 3 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Two regions (D-37). Ruins are easy to walk, with stone corridors; Tidecaves branch, are easy to get lost in, and their tide changes paths (Lore q12, q106). Rooms follow Lore XIII-I and XIII-J §7.
- **Expected result:** Both regions playable through the seeded generator with authored set pieces and boss rooms.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- Room chunks per region (15–25 total), set pieces, curios, encounter placement
- Two boss rooms per region, always flagged before entry
- Routes for solo, paired, separated and regrouped play

**Excluded**

- Prologue and Sanctuary (P6-LD-01)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- The team authors story, characters, dialogue, music, final art and detailed worldbuilding (C-12). These issues track and integrate team work; Claude must not write canonical content.
- Canon tiers and Canon Bible ownership: D-32 (#101). Canto I envelope: D-34 (#100). Framework: [WORLD_AND_CANTOS §5](../../WORLD_AND_CANTOS.md).
- Provisional technical art spec D-36: 640×360, 16 px tiles, staged combat view (validated at G0); final art direction is the team's ([GAME_DESIGN_DOCUMENT §10](../../GAME_DESIGN_DOCUMENT.md)).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #103 `P6-NAR-01` Canto I planning page from the Canon Bible — prologue, Sanctuary, Ruins and Tidecaves arcs, four bosses, ending hook | Hard dependency | A complete Canto I planning page on the WORLD_AND_CANTOS §5.2 template within D-37. | [ISSUE-0103.md](ISSUE-0103.md) | OPEN |
| #104 `P6-DATA-01` Canto I content pack setup on the validated conventions (manifest, namespaces, activation) | Hard dependency | An empty but valid Canto I pack wired into validation and activation. | [ISSUE-0104.md](ISSUE-0104.md) | OPEN |
| #288 `P6-RL-02` Canto I enemies and bosses in the authoritative rules — 8–10 types, four two-rank bosses, AI profiles, boss phases | Hard dependency | Every Canto I enemy and boss runs in the rules with telegraphed intents and boss phases. | [ISSUE-0288.md](ISSUE-0288.md) | OPEN |

#### #103 `P6-NAR-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** docs/canon/CANTO_I_PLAN.md
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #103 is CLOSED with accepted evidence; [ISSUE-0103.md](ISSUE-0103.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #104 `P6-DATA-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** content/cantos/canto_01 skeleton
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #104 is CLOSED with accepted evidence; [ISSUE-0104.md](ISSUE-0104.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #288 `P6-RL-02`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Enemy and boss content, rules and tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #288 is CLOSED with accepted evidence; [ISSUE-0288.md](ISSUE-0288.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#33](ISSUE-0033.md) `P1-ADR-04` — ADR-04: the recorded decision constrains this issue.
- [#96](ISSUE-0096.md) `P5-ADR-04B` — ADR-04: the recorded decision constrains this issue.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/assets/cantos/canto_NN/`, `content/cantos/canto_NN/`.
- **Paths named by the issue:**
  - `docs/CANTO_I_PRODUCTION_SPEC.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-04 | Content data format (part 1, P1) and Canto pack conventions (part 2, E-16 before P6) | [#33](ISSUE-0033.md) `P1-ADR-04` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-04 | Content data format (part 1, P1) and Canto pack conventions (part 2, E-16 before P6) | [#96](ISSUE-0096.md) `P5-ADR-04B` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |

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
2. Verify readiness on GitHub: `gh issue view 291 --json state,title` and `gh api repos/{owner}/{repo}/issues/291/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/291-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/291-p6-ld-02 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. **Team-authored content.** Claude must not create canonical story, characters, dialogue, music or final art. Claude may help with integration, validation tooling or checklists only when the content owner asks.
7. Track delivery against the confirmed budget/plan; run the content validation named in §J.
8. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
9. Issue guidance: **Skills:** `/team-level`, `/design-review` of the walkthrough, `/balance-check` for encounter density
10. Issue guidance: Skill rules for this phase: P6 plan §12.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 291 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-LD-02] …" --body "Closes #291 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Region content in the Canto I pack
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0291.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every room chunk passes the generator invariants (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | Set pieces appear as the planning page specifies (checklist) | Checklist run | Completed checklist attached (who, when, result per item) | Every checklist item passes or has an accepted, recorded exception |
| 3 | Solo and co-op routes reach every objective (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | The design walkthrough is approved by the owner (comment linked) | Review / sign-off by the named role | Linked review or comment from that role | An explicit approval from the named role (not the implementer) |

## J. Test and validation strategy

- Content validation (pack/ID/asset validation) in CI where it exists; sign-off by the named creative role.
- Asset/content validation in CI where it exists; walkthrough or sign-off by the content owner.
- **Tests/measurements named by the AC:** Every room chunk passes the generator invariants (test) · Solo and co-op routes reach every objective (test)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#103](ISSUE-0103.md) `P6-NAR-01` (OPEN), [#104](ISSUE-0104.md) `P6-DATA-01` (OPEN), [#288](ISSUE-0288.md) `P6-RL-02` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#113](ISSUE-0113.md) `P6-INT-01`
- **Readiness at generation:** NOT READY — 3 hard prerequisite(s) open: #103, #104, #288.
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
- [ ] Self-check against the spec recorded with captures; owner creative review batched at #116 (D-45, P6 plan §11)
- [ ] New audio needs found during this work are appended to `P6-AUD-00`
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0291.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-27
- **Branch:** `feature/291-p6-ld-02` from master 8a50a87bf6ee88adb71aaf9cb7a7889ed20411cd, carrying the contributor's `codex/canto-i-world-design` work
- **PR:** [#375](https://github.com/TronkIshere/Luna-Dust/pull/375), draft. [Coordination and evidence](https://github.com/TronkIshere/Luna-Dust/issues/291#issuecomment-7231100901).
- **Last verified commit:** `8c046c7d7ec67540dbf53639a82fb9c2fd8bb6e5` for V4 generation. Hosted testing used its detached combination with #354 at `69451a682982cafad17b90288a4d5d974274a4f5`.
- **Merged commit:** eb8032ab15b8a36f7c4fcdec8e28e36180876fef
- **Work completed:** Reused the contributor's V4 generator for hosted routes. Both clients use the existing Sanctuary roster. Four solo and four hosted two-client boss objectives reached full extraction on the combined package.
- **Files changed:** The contributor owns the existing content package. The detached integration adapts hosted route selection, the Sanctuary roster and the packaged co-op validator to the existing generator.
- **Tests run and results:** The contributor head passed 4,096 V4 generated layouts and V1–V4 replay. The earlier V2/V3 route audits remain archived. On the combined checkout, four solo V4 runs replayed with identical state hashes. For each of four hosted V4 routes two exported clients joined the same boss fight, reached the objective, extracted and persisted two settlement effects. PostgreSQL passed 14 co-op, guild and Sanctuary tests. [Recorded evidence](https://github.com/TronkIshere/Luna-Dust/issues/291#issuecomment-7231100901).
- **AC status:** AC1 and AC3 have successful focused machine evidence. The exact publication revision and master passed all 12 mandatory steps. All four solo replay hashes and four hosted route pairs passed on the exact Windows package. [Validation receipt](https://github.com/TronkIshere/Luna-Dust/pull/375#issuecomment-7231962561). AC2 has the event and capture walkthrough below. The technical walkthrough is recorded as engineering evidence. AC4 was explicitly accepted under delegated Owner authority. [Delegated Owner approval](https://github.com/TronkIshere/Luna-Dust/pull/375#issuecomment-7231820999). P6 §11.3 batches general creative sign-off at #116.
- **Final interfaces and contracts:** Hosted Canto routes use the existing V4 versioned generator and settlement flow. The selected route is part of the authenticated forming-party projection and is consumed by the existing roster. The optional signed V4 room_seed and the route-list projection are approved under §8. [Delegated Owner approval](https://github.com/TronkIshere/Luna-Dust/pull/375#issuecomment-7231820999).
- **Known limitations / remaining work:** The checklist verifies the four authored landmark cues and boss routes. Its captures document the contributor package. General art and text creative review is handled at the applicable phase gate under P6 §11.3.
- **Blockers:** —
- **Decisions made during execution:** On 2026-11-28 ICT the delegated Owner directed completion of the contributor's existing package and assigned the technical walkthrough. Reuse authored layouts, solo traces, hosted receipts and PostgreSQL logs. Keep P6.5 assets and lighting outside this change.
- **Downstream implications:** #113 consumes the accepted V4 routes and does not start until #110 and #291 are accepted.
- **Next exact action:** Continue #113 using the accepted V4 integration.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0103.md, ISSUE-0104.md, ISSUE-0288.md; the documents in §C

### Set-piece self-check

On 2026-11-28, the engineering walkthrough checked the observed sequence in each saved run: landmark, matching boss victory, objective and full extraction. All four solo traces matched the independent replay state hashes. For each hosted route both accounts shared the expedition and encounter IDs, reached the objective and extracted. [Existing room captures](../../../old_files/art/ref/environment/canto-dungeon-v4/godot.png) and [room graph](../../../old_files/art/ref/environment/canto-dungeon-v4/so-do.png) accompany the checklist.

| Planning beat | Authored landmark observed in the solo trace | Matching boss and objective verified solo and hosted |
|---|---|---|
| B20, Ossuary | `canto1:clue_ossuary_roots` | Root-Mother |
| B21–B22, Moonwatch | `canto1:clue_moon_dial` | Moonwatch Beast |
| B24–B26, Tidecaves | `canto1:clue_tide_marks` | Tide-Eye Matriarch |
| B27–B28, Grotto | `canto1:clue_rising_dust` | Tidewarden |

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-28 | Verified the contributor's V4 routes, retained existing layout audits and coordinated the detached two-client integration and walkthrough evidence. |
| 2026-11-28 | Squashed #375 and verified master with all 12 required checks. [Pre-merge validation and review](https://github.com/TronkIshere/Luna-Dust/pull/375#issuecomment-7231962561). |
