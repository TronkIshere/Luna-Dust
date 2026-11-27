<!-- issue-context
issue: 301
key: P6-AUD-00
schema: 1
generated: 2026-11-27
-->
# Issue #301 — P6-AUD-00: execution context

> Execution and handoff packet for [#301](https://github.com/TronkIshere/Luna-Dust/issues/301). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 301 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#301](https://github.com/TronkIshere/Luna-Dust/issues/301) |
| Title | [P6-AUD-00] Canto I audio list — every music, ambience and sound effect needed, kept current as production proceeds |
| Key | `P6-AUD-00` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Audio |
| Type | content |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-27 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The owner asked for one issue that lists all Canto I audio. Every production issue appends what it finds. GDD §10 defines the audio states. Owner ruling 2026-11-26: Claude produces the SFX with procedural tools; music and ambience come from CC0 or CC-BY libraries with a licence record (no non-commercial licences), replaceable by a composer later.
- **Expected result:** A complete, prioritised audio list with a producer and status for every entry.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- The list below, kept current
- A producer and licence record for every entry

**Excluded**

- Integration (P6-AUD-01)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- The team authors story, characters, dialogue, music, final art and detailed worldbuilding (C-12). These issues track and integrate team work; Claude must not write canonical content.
- Canon tiers and Canon Bible ownership: D-32 (#101). Canto I envelope: D-34 (#100). Framework: [WORLD_AND_CANTOS §5](../../WORLD_AND_CANTOS.md).
- Provisional technical art spec D-36: 640×360, 16 px tiles, staged combat view (validated at G0); final art direction is the team's ([GAME_DESIGN_DOCUMENT §10](../../GAME_DESIGN_DOCUMENT.md)).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/GAME_DESIGN_DOCUMENT.md](../../GAME_DESIGN_DOCUMENT.md) — §10

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #100 `P6-DEC-01` Confirm the Canto I envelope and asset budget (D-37, revises D-34) | Hard dependency | The owner confirms D-37 and its asset budget, which replace the D-34 estimate. | [ISSUE-0100.md](ISSUE-0100.md) | CLOSED |

#### #100 `P6-DEC-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** D-37 recorded in OPEN_QUESTIONS_AND_DECISIONS.md, D-34 marked superseded; WORLD_AND_CANTOS §5.3 updated
- **Decisions/contracts it establishes:** The owner's recorded decision and its consequences.
- **Check before starting:** #100 is CLOSED with accepted evidence; [ISSUE-0100.md](ISSUE-0100.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-27); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/assets/cantos/canto_NN/`, `content/cantos/canto_NN/`.
- **Paths named by the issue:**
  - `docs/AUDIO_LIST.md` — PLANNED (not yet created)
  - `docs/CANTO_I_PRODUCTION_SPEC.md` — EXISTS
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
2. Verify readiness on GitHub: `gh issue view 301 --json state,title` and `gh api repos/{owner}/{repo}/issues/301/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/301-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/301-p6-aud-00 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. **Team-authored content.** Claude must not create canonical story, characters, dialogue, music or final art. Claude may help with integration, validation tooling or checklists only when the content owner asks.
7. Track delivery against the confirmed budget/plan; run the content validation named in §J.
8. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
9. Issue guidance: **Skills:** `/team-audio` (audio-director, sound-designer agents) to complete and prioritise the list
10. Issue guidance: Skill rules for this phase: P6 plan §12.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 301 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-AUD-00] …" --body "Closes #301 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/GAME_DESIGN_DOCUMENT.md`.
- **Create / deliver:** This issue's list, mirrored to docs/AUDIO_LIST.md at closure (paths: `docs/AUDIO_LIST.md`)
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0301.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every entry has a producer, a licence and a status | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | Every intent type has a distinct cue (accessibility) | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | All entries are delivered, or cut with the reason recorded for the owner's review at #116 | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |

## J. Test and validation strategy

- Content validation (pack/ID/asset validation) in CI where it exists; sign-off by the named creative role.
- Asset/content validation in CI where it exists; walkthrough or sign-off by the content owner.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#100](ISSUE-0100.md) `P6-DEC-01` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#108](ISSUE-0108.md) `P6-AUD-01`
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
- [ ] Self-check against the spec recorded with captures; owner creative review batched at #116 (D-45, P6 plan §11)
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0301.md`

## M. Execution and handoff state

- **Status:** DONE
- **Started:** 2026-11-27
- **Branch:** `feature/301-p6-aud-00`
- **PR:** [#353](https://github.com/TronkIshere/Luna-Dust/pull/353).
- **Last verified commit:** `e44bda9a76e1c84ed220cdc5eaddca391826dc34` (master).
- **Merged commit:** `e44bda9a76e1c84ed220cdc5eaddca391826dc34` (squash of #353 on 2026-11-27 at 19:29:27 ICT).
- **Work completed:** Synced 114 audio inventory IDs and statuses. Preserved the original 64 candidate WAVs and added 151 one-shots for 46 exploration, skill, enemy and special rows. The 82 procedural rows have exact mappings for 43 skills and 14 enemies/bosses. Staged 34 original recordings and credits covering all 29 ambience and music source rows.
- **Files changed:** [Audio inventory](../../AUDIO_LIST.md), source generator under `tools/audio/`, raw candidates and QA under `audio/canto1/`, this context and the index.
- **Tests run and results:** The [technical delivery review](../../../game/assets/audio/canto1/DELIVERY_QA.md) records all 249 exact asset hashes, 215 procedural PCM and format checks, full decode of 34 library files, 11 distinct intent captures, preserved bytes for the original 64 WAVs, and the preserved EN/VI caption key and Miner stress action.
- **AC status:** The [inventory](../../AUDIO_LIST.md) lists producer, license and disposition for 114/114 IDs. The public `attack`, `debuff` and `other` cues and all authored intent types have distinct assets. The [delivery disposition](../../AUDIO_LIST.md#delivery-disposition-for-p6) records 111 source deliveries and three spoken cuts with reasons for Owner review at #116. It also records dedicated arrangements to omit and the applicable substitutes.
- **Final interfaces and contracts:** Mono 24 kHz/16-bit procedural WAVs and credited library sources. The remaining SFX manifest maps authored subject IDs and events to sources. Skill-specific cues apply only when the skill is visible in the view.
- **Known limitations:** #108 owns runtime routing, loops, layer transitions, listening and integrated mix captures. The Owner owns creative review at #116. Technical source evidence records no human listening sign-off.
- **Blockers:** None for #301.
- **Downstream implications:** Notify #108 after the merge and verified closure. The delivery disposition preserves the observable intent categories and narrative caption keys.
- **Next exact action:** Close #301 and notify #108 that the verified audio sources and delivery disposition are available.

### Session log

| Date | Session summary |
|---|---|
| 2026-11-27 | Reconciled live inventory and generated a first candidate C01 package for review. |
| 2026-11-27 | Applied the saved UI bundle, verified published candidates against regenerated hashes and prepared listening montages. |
| 2026-11-27 | Rendered the combat outcomes, status application/tick pairs and Last Breath heartbeat, and verified reproducibility and compatibility with the existing 31 files. |
| 2026-11-27 | Rendered the remaining non-spoken procedural one-shots and checked the inventory against the authored Canto I roster. |
| 2026-11-27 | Rechecked all source assets, decoded the library and recorded the delivery and cut decisions for #116. |
| 2026-11-27 | [Independent P6 review and pre-merge checklist](https://github.com/TronkIshere/Luna-Dust/pull/353#issuecomment-7218302628) recorded online validation with zero errors/warnings and full local validation 12/12 in 258.9 s on `cfba6f059b8014d3fbdb629d73c805053af913e6`. After squash, master passed 12/12 in 264.2 s including both exports and three staged online expeditions. |
