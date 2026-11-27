<!-- issue-context
issue: 108
key: P6-AUD-01
schema: 1
generated: 2026-11-27
-->
# Issue #108 — P6-AUD-01: execution context

> Execution and handoff packet for [#108](https://github.com/TronkIshere/Luna-Dust/issues/108). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 108 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#108](https://github.com/TronkIshere/Luna-Dust/issues/108) |
| Title | [P6-AUD-01] Canto I audio integration on the audio-state framework (assets from the P6-AUD-00 list) |
| Key | `P6-AUD-01` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Audio |
| Type | content |
| Estimate | L (≤ 3 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-27 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** GDD §10: music and ambience are state-driven. The assets come from P6-AUD-00.
- **Expected result:** Audio-state integration plus every listed asset in the build.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- Audio state machine (region, exploration/combat/boss, light, stress tier, Last Breath, Break, safe room)
- Mix buses matching the Settings sliders

**Excluded**

- Making the assets (P6-AUD-00)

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
| #301 `P6-AUD-00` Canto I audio list — every music, ambience and sound effect needed, kept current as production proceeds | Hard dependency | A complete, prioritised audio list with a producer and status for every entry. | [ISSUE-0301.md](ISSUE-0301.md) | CLOSED |

#### #301 `P6-AUD-00`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** This issue's list, mirrored to docs/AUDIO_LIST.md at closure
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #301 is CLOSED with accepted evidence; [ISSUE-0301.md](ISSUE-0301.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-27); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/assets/cantos/canto_NN/`, `content/cantos/canto_NN/`.
- **Paths named by the issue:**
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
2. Verify readiness on GitHub: `gh issue view 108 --json state,title` and `gh api repos/{owner}/{repo}/issues/108/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/108-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/108-p6-aud-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. **Team-authored content.** Claude must not create canonical story, characters, dialogue, music or final art. Claude may help with integration, validation tooling or checklists only when the content owner asks.
7. Track delivery against the confirmed budget/plan; run the content validation named in §J.
8. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
9. Issue guidance: **Skills:** `/team-audio` for the integration plan and mix review
10. Issue guidance: Skill rules for this phase: P6 plan §12.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 108 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-AUD-01] …" --body "Closes #108 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/GAME_DESIGN_DOCUMENT.md`.
- **Create / deliver:** Audio integration + assets
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0108.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every audio state transition is triggered in a test scene (checklist) | Checklist run | Completed checklist attached (who, when, result per item) | Every checklist item passes or has an accepted, recorded exception |
| 2 | Distinct intent audio cues exist for each intent type (accessibility) | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | Mix captured in the integrated build; self-review recorded against the spec checklist; owner review batched at #116 (delegation, P6 plan §11) | Visual capture | Screenshots/captures attached to the PR | Captures cover every case named in the criterion |

## J. Test and validation strategy

- Content validation (pack/ID/asset validation) in CI where it exists; sign-off by the named creative role.
- Asset/content validation in CI where it exists; walkthrough or sign-off by the content owner.
- **Tests/measurements named by the AC:** Every audio state transition is triggered in a test scene (checklist)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#301](ISSUE-0301.md) `P6-AUD-00` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#113](ISSUE-0113.md) `P6-INT-01`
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0108.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-27
- **Branch:** `feature/108-p6-aud-01`
- **PR:** [#358](https://github.com/TronkIshere/Luna-Dust/pull/358).
- **Last verified commit:** `b065030702b73af85510f25edf1e31083f458845` (master).
- **Merged commit:** `b065030702b73af85510f25edf1e31083f458845` (squash of #358 on 2026-11-27 at 21:55:28 ICT).
- **Work completed:** Placed the audio source package under Godot's resource root and connected the presentation-only audio mixer to title, loading, Sanctuary, memorial, expedition, combat and results. Implemented crossfades, state mix, heartbeat, Break/clarity and sequential public intent cues on the existing settings buses.
- **Files changed:** Godot audio resources, `AudioMix`, existing scene audio hooks, EN/VI credits, Windows/Linux export settings and the [audio evidence](../phases/evidence/P6_AUD01_MIX.md).
- **Tests run and results:** The [exported mix test and capture](../phases/evidence/P6_AUD01_MIX.md) passed 58 assertions, including access to all 151 mapped assets and the settings bus checks. All 249 original audio blobs were verified unchanged. The foundation, localization, ranked, stress and frontend fixtures passed with orderly audio shutdown, including four consecutive stress runs. Online `check --issue 108` passed with zero errors or warnings. Exact-head full validation is recorded on the PR.
- **AC status:** 3/3 covered by the exported scene assertions, intent resource checks, and recorded mix with the spec checklist. Owner creative review remains assigned to #116.
- **Final interfaces and contracts:** `AudioMix` consumes the public intent category and accepted view/event data. Public cues are sequential on the SFX bus. No wire, content schema or art assets changed.
- **Known limitations / remaining work:** Complete the actual Canto I scene sequence at #113. The high-tide input and authored scene transition fixtures are tested in the exported build. Full progression uses the producer work from #110 and #291. Owner review remains at #116.
- **Blockers:** None for #108. #113 owns the integration walkthrough.
- **Decisions made during execution:** Moved the audio source files into Godot's resource tree. Included two PCM playback copies for the original FLAC sources and preserved both originals.
- **Downstream implications:** #113 can integrate through `AudioMix.place`, `AudioMix.exploration` and the accepted-state routes. Record the real story, tide, boss and Sanctuary transitions in the full walkthrough.
- **Next exact action:** Close #108 and notify #113 of the verified audio integration and exported mix.
- **Recommended next-session reading list:** This document, ISSUE-0301.md and the exported mix checklist.

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-27 | Started after #301 closure, integrated the audio resources and captured a verified Windows pack mix. |
| 2026-11-27 | [Independent technical review and checklist](https://github.com/TronkIshere/Luna-Dust/pull/358#issuecomment-7221400083) confirmed 12/12 in 290.2 s on `67692307cde410ca8eb7103550e2a8db2b169550`. After squash, master passed 12/12 in 324.9 s, including both exports and three staged online expeditions. |
