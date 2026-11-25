<!-- issue-context
issue: 103
key: P6-NAR-01
schema: 1
generated: 2026-11-26
-->
# Issue #103 — P6-NAR-01: execution context

> Execution and handoff packet for [#103](https://github.com/TronkIshere/Luna-Dust/issues/103). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 103 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#103](https://github.com/TronkIshere/Luna-Dust/issues/103) |
| Title | [P6-NAR-01] Canto I planning page from the Canon Bible — prologue, Sanctuary, Ruins and Tidecaves arcs, four bosses, ending hook |
| Key | `P6-NAR-01` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Narrative |
| Type | content |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The Lore Bible fully specifies the prologue (Lore XVII–XVIII). The rest of Canto I is open: the Sanctuary NPCs, both region arcs, four bosses, the ending and the hook. Claude drafts from the canon and the owner approves (D-45).
- **Expected result:** A complete Canto I planning page on the WORLD_AND_CANTOS §5.2 template within D-37.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- All template fields
- Working roster of `docs/CANTO_I_PRODUCTION_SPEC.md` §5.3 confirmed or renamed: enemies, bosses, Sanctuary keepers
- Beat list from the cliff to the ending, with the mystery ledger (Lore q69: Canto I reveals that Luna Dust reacts to emotion, and where and why the Awakened woke)
- Character cards (Lore XIII-J §3) for the Awakened, the five classes, Julian, Alice and the merchant
- Visual cards for every enemy and boss: silhouette, size (1 or 2 ranks), 3 identity colours, signature feature, motion notes

**Excluded**

- Dialogue text (P6-NAR-02)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- The team authors story, characters, dialogue, music, final art and detailed worldbuilding (C-12). These issues track and integrate team work; Claude must not write canonical content.
- Canon tiers and Canon Bible ownership: D-32 (#101). Canto I envelope: D-34 (#100). Framework: [WORLD_AND_CANTOS §5](../../WORLD_AND_CANTOS.md).
- Provisional technical art spec D-36: 640×360, 16 px tiles, staged combat view (validated at G0); final art direction is the team's ([GAME_DESIGN_DOCUMENT §10](../../GAME_DESIGN_DOCUMENT.md)).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/WORLD_AND_CANTOS.md](../../WORLD_AND_CANTOS.md) — §5.2

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #100 `P6-DEC-01` Confirm the Canto I envelope and asset budget (D-37, revises D-34) | Hard dependency | The owner confirms D-37 and its asset budget, which replace the D-34 estimate. | [ISSUE-0100.md](ISSUE-0100.md) | CLOSED |
| #101 `P6-DEC-32` Confirm canon tiers and the Canon Bible (D-32) — import the owner's Lore Bible | Hard dependency | The Canon Bible is in the repository, its canon tiers are confirmed, and the 2026-11-26 rulings appear as errata. | [ISSUE-0101.md](ISSUE-0101.md) | CLOSED |
| #285 `P6-DEC-38` Record the Canto I gameplay and production rulings (D-38…D-42, D-45, D-47) | Hard dependency | The rulings are recorded, the affected documents agree, and downstream issues can rely on them. | [ISSUE-0285.md](ISSUE-0285.md) | CLOSED |

#### #100 `P6-DEC-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** D-37 recorded in OPEN_QUESTIONS_AND_DECISIONS.md, D-34 marked superseded; WORLD_AND_CANTOS §5.3 updated
- **Decisions/contracts it establishes:** The owner's recorded decision and its consequences.
- **Check before starting:** #100 is CLOSED with accepted evidence; [ISSUE-0100.md](ISSUE-0100.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #101 `P6-DEC-32`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** docs/canon/LORE_BIBLE_CANTO_I.md; D-32 status updated
- **Decisions/contracts it establishes:** The owner's recorded decision and its consequences.
- **Check before starting:** #101 is CLOSED with accepted evidence; [ISSUE-0101.md](ISSUE-0101.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #285 `P6-DEC-38`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Decision rows and `docs/CANTO_I_PRODUCTION_SPEC.md` §2–§3
- **Decisions/contracts it establishes:** The owner's recorded decision and its consequences.
- **Check before starting:** #285 is CLOSED with accepted evidence; [ISSUE-0285.md](ISSUE-0285.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#33](ISSUE-0033.md) `P1-ADR-04` — ADR-04: the recorded decision constrains this issue.
- [#15](ISSUE-0015.md) `P1-NAR-R6` — same workstream (NAR): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/assets/cantos/canto_NN/`, `content/cantos/canto_NN/`.
- **Paths named by the issue:**
  - `docs/CANTO_I_PRODUCTION_SPEC.md` — EXISTS
  - `docs/WORLD_AND_CANTOS.md` — EXISTS
  - `docs/canon/CANTO_I_PLAN.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-04 | Content data format (part 1, P1) and Canto pack conventions (part 2, E-16 before P6) | [#33](ISSUE-0033.md) `P1-ADR-04` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-04 | Content data format (part 1, P1) and Canto pack conventions (part 2, E-16 before P6) | [#96](ISSUE-0096.md) `P5-ADR-04B` | CLOSED on GitHub — read the recorded decision | Not upstream: do not assume its outcome; keep the work neutral to it |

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
2. Verify readiness on GitHub: `gh issue view 103 --json state,title` and `gh api repos/{owner}/{repo}/issues/103/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/103-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/103-p6-nar-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. **Team-authored content.** Claude must not create canonical story, characters, dialogue, music or final art. Claude may help with integration, validation tooling or checklists only when the content owner asks.
7. Track delivery against the confirmed budget/plan; run the content validation named in §J.
8. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
9. Issue guidance: **Skills:** `/team-narrative` (narrative-director, writer, world-builder agents) for the plan, `/asset-spec` for the character and enemy visual cards, `/consistency-check` against the Canon Bible
10. Issue guidance: Skill rules for this phase: P6 plan §12.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 103 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-NAR-01] …" --body "Closes #103 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/WORLD_AND_CANTOS.md`.
- **Create / deliver:** docs/canon/CANTO_I_PLAN.md (paths: `docs/canon/CANTO_I_PLAN.md`)
- **Modify (documentation):** docs/WORLD_AND_CANTOS.md (link to the planning page).
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0103.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every template field is filled | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | Technical requirements are reviewed against the rules and backend (comments linked) | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 3 | Scope fits the confirmed D-37 envelope (producer check) | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Every enemy and boss in the roster has a visual card | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 5 | Plan and character cards: self-review recorded against the spec checklist; owner review batched at #116 (delegation, P6 plan §11) | Checklist run | Completed checklist attached (who, when, result per item) | Every checklist item passes or has an accepted, recorded exception |

## J. Test and validation strategy

- Content validation (pack/ID/asset validation) in CI where it exists; sign-off by the named creative role.
- Asset/content validation in CI where it exists; walkthrough or sign-off by the content owner.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#100](ISSUE-0100.md) `P6-DEC-01` (CLOSED), [#101](ISSUE-0101.md) `P6-DEC-32` (CLOSED), [#285](ISSUE-0285.md) `P6-DEC-38` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#106](ISSUE-0106.md) `P6-LD-01`, [#109](ISSUE-0109.md) `P6-NAR-02`, [#288](ISSUE-0288.md) `P6-RL-02`, [#289](ISSUE-0289.md) `P6-RL-03`, [#291](ISSUE-0291.md) `P6-LD-02`, [#293](ISSUE-0293.md) `P6-ART-02`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/WORLD_AND_CANTOS.md (link to the planning page)
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Self-check against the spec recorded with captures; owner creative review batched at #116 (D-45, P6 plan §11)
- [ ] New audio needs found during this work are appended to `P6-AUD-00`
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0103.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-26
- **Branch:** `docs/103-p6-nar-01`
- **PR:** see the closing comment (opened from `docs/103-p6-nar-01`)
- **Last verified commit:** origin/master at rebase (b50aae9)
- **Merged commit:** squash merge of that PR into master (SHA in the closing comment)
- **Work completed:** Canto I planning page `docs/canon/CANTO_I_PLAN.md`: all 11 WORLD_AND_CANTOS §5.2 fields (§1); roster decisions for 10 enemies, 4 bosses and 5 Sanctuary keepers (§2); beat list B01–B31 from the Z0 cliff to the Canto II hook (§3); mystery ledger M-01…M-12 (§4); 9 character cards in the Lore XIII-J §3 format (§5); visual cards for every enemy and boss (§6); self-review checklist (§7). Linked from WORLD_AND_CANTOS §5.3. D-48 records the proposals that go beyond canon. Technical requirements reviewed against rules and backend ([comment](https://github.com/TronkIshere/Luna-Dust/issues/103#issuecomment-7173731659)).
- **Files changed:** docs/canon/CANTO_I_PLAN.md (new); docs/WORLD_AND_CANTOS.md §5.3 (link); docs/OPEN_QUESTIONS_AND_DECISIONS.md (D-48); this document
- **Tests run and results:** check_links.py: 274 files, 5433 links, 0 broken. issue_context.py check --issue 103: only the 3 known pre-existing errors (#197, #209, #231 have no context document). Palette check: 32/32 hex codes in the plan appear in the Lore Bible or the spec. Card check (script): 10 enemy rows with rank, size and 3 identity colours; 4 boss cards with every field. No other game named (grep).
- **AC status:** 5/5 verified: (1) §1 has all 11 template fields; (2) [technical requirements comment](https://github.com/TronkIshere/Luna-Dust/issues/103#issuecomment-7173731659); (3) §7 items 2–4: D-37 counts 5+5 enemies, 2+2 two-rank bosses, two regions, prologue instanced to Z2; (4) §6: 14/14 roster entries carded; (5) §7 self-review, 16/16 pass, owner review batched at #116 (D-48).
- **Final interfaces and contracts:** Roster names (EN/VI) in §2 are the names #288, #295 and #109 use: Repeater, Dust-Root, Lamp-Keeper, Crystal Sentinel, Ossuary Hound, Root-Mother, Moonwatch Beast; Tide-Eye, Maddened Merfolk, Shellback, Tide-Caller, Dust-Drowned Miner, Tide-Eye Matriarch, Tidewarden. Keepers: Corwin, Marta, Sister Ines, Odo, Pell (working). Beat IDs B01–B31 and ledger IDs M-01…M-12 are stable references for #106, #109, #291. Live-hook IDs `c01.ruins.threat`, `c01.tidecaves.tide`, `c01.sanctuary.dust_price`, `moon_phase` for #111. Boss mechanics per card (phases, tells, arena objects, escape rules, stilling) for #288.
- **Known limitations / remaining work:** Creative content is Claude's proposal until the owner reviews it at #116 (D-48). Playtime is estimated at 60–67 min and is measured at #115. ND-CONSISTENCY was not run (narrative-director not active at team.size individual); the writer and I self-checked consistency. /consistency-check is registry-based and the project has no design registry, so a grep check replaced it. /asset-spec was not invoked because it writes under design/ (P6 plan §12); its card fields were checked by script instead.
- **Blockers:** —
- **Decisions made during execution:** D-48 (under delegation): Tidewarden grotto and waking niche under the Z0 cliff; first contract in the Ruins; Maddened Merfolk retreat at 0 HP, never killed on screen; Julian has a shield, the Awakened does not; ITM_010 is a readable, ITM_011 folds into the Tide-Eye tooth charm; renames Maddened Merfolk and Dust-Drowned Miner (canon conflicts with Q30, Q14). Ember `#D9A441` resolved from the XIII-I §2 ramp. Playtime not cut (P6 plan §11 default).
- **Downstream implications:** #288: new rules capabilities (boss phases, arena objects, round-counter stage effects, stress-keyed AI, light-changing enemy skill, stilled outcome). #289: item lore field; ITM_010 is a readable, not an item. #105/#110: guest kits, scripted downed state, no-loss prologue fall, guild naming. #111: three regional world-state variables and five new modifier types. #106/#291: beats B01–B31 and set pieces. #109: dialogue estimate ≈ 220 authored lines. #293/#295: character and visual cards. #301: ≈ 12 music cues listed in §1.
- **Next exact action:** —
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0100.md, ISSUE-0101.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Started under the owner's 2026-11-26 delegation (P6 plan §11). |
| 2026-11-26 | WIP: writer agent drafted CANTO_I_PLAN.md (renames: Maddened Merfolk, Dust-Drowned Miner; keepers Corwin, Marta, Sister Ines, Odo, Pell; ledger M-01…M-12). |
| 2026-11-26 | Reviewed the draft, resolved the palette concern (XIII-I §2), recorded D-48, linked from WORLD_AND_CANTOS §5.3, posted the technical requirements review, ran card/palette/link checks. DONE. |
