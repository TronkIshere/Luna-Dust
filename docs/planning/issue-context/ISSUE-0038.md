<!-- issue-context
issue: 38
key: P1-GATE-G0
schema: 1
generated: 2026-11-20
-->
# Issue #38 — P1-GATE-G0: execution context

> Execution and handoff packet for [#38](https://github.com/TronkIshere/Luna-Dust/issues/38). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 38 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#38](https://github.com/TronkIshere/Luna-Dust/issues/38) |
| Title | [P1-GATE-G0] Gate G0 — Look and feel review |
| Key | `P1-GATE-G0` |
| Phase | P1 — Research and Technical Spikes ([plan](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md)) |
| Workstream | Phase gate |
| Type | gate |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** ROADMAP G0: the look and feel is distinct, the combat greybox reads clearly, and the replay is deterministic.
- **Expected result:** A recorded G0 decision based on the E-06 mood piece, E-04 combat feedback and E-08 determinism.
- **Contribution to the phase:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- **Feeds:** [#39](ISSUE-0039.md) `P1-GATE-01` (integration/acceptance checkpoint).

**Included**

- Review session with the creative leads
- A readability test of the combat greybox with ≥ 3 people unfamiliar with it

**Excluded**

- Final art decisions (team-owned, later)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P1:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/ROADMAP.md](../../ROADMAP.md)
- [docs/planning/PHASE_STATUS.md](../PHASE_STATUS.md)

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #19 `P1-GD-E04` Experiment E-04 — Combat feedback and outcome independence from visuals | Hard dependency | One attack with full feedback, proven not to affect the resolved state. | [ISSUE-0019.md](ISSUE-0019.md) | OPEN |
| #21 `P1-ART-E06` Experiment E-06 — Pixel-art look in Godot (G0 mood piece) | Hard dependency | One room mood piece with lighting states, fog, particles, camera and both sprite scales. | [ISSUE-0021.md](ISSUE-0021.md) | OPEN |
| #23 `P1-RB-E08` Experiment E-08 — Deterministic replay across runs, machines and JVM builds | Hard dependency | Show that a seeded combat replays to an identical state hash in each candidate architecture. | [ISSUE-0023.md](ISSUE-0023.md) | OPEN |

#### #19 `P1-GD-E04`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Prototype on a research/ branch; Report docs/research/experiments/E-04.md
- **Decisions/contracts it establishes:** Measured results, limitations and decision impact in its report.
- **Check before starting:** #19 is CLOSED with accepted evidence; [ISSUE-0019.md](ISSUE-0019.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #21 `P1-ART-E06`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Mood piece on a research/ branch; Capture video/screenshots; Report docs/research/experiments/E-06.md
- **Decisions/contracts it establishes:** Measured results, limitations and decision impact in its report.
- **Check before starting:** #21 is CLOSED with accepted evidence; [ISSUE-0021.md](ISSUE-0021.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #23 `P1-RB-E08`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Replay harness and golden files; Report docs/research/experiments/E-08.md
- **Decisions/contracts it establishes:** Measured results, limitations and decision impact in its report.
- **Check before starting:** #23 is CLOSED with accepted evidence; [ISSUE-0023.md](ISSUE-0023.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `docs/planning/phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| G0 | owner decision / gate | [#38](ISSUE-0038.md) `P1-GATE-G0` | OPEN | Decided/recorded by **this issue** |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 38 --json state,title` and `gh api repos/{owner}/{repo}/issues/38/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/38-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/38-p1-gate-g0 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. For each AC, collect an evidence link (merged PR, report, CI run, decision record). An issue being closed is **not** evidence by itself.
7. Record pass/fail per criterion in PHASE_STATUS.md (date + links). If any criterion fails, leave the gate open and comment what is missing.
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 38 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P1-GATE-G0] …" --body "Closes #38 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/ROADMAP.md`, `docs/planning/PHASE_STATUS.md`.
- **Create / deliver:** G0 record in docs/planning/phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md (paths: `docs/planning/phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md`)
- **Modify (documentation):** docs/planning/phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0038.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The creative leads record pass/fail on visual distinctness (not F&H/DD-derivative) | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | ≥ 3 unfamiliar viewers correctly describe what happens in the combat greybox without explanation (notes attached) | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 3 | E-08 determinism evidence is linked | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 4 | If failed, the required rework is listed and the gate is re-run | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 5 | Each G0 criterion (ROADMAP G0 and the P1 plan §6 G0 row) is verified with linked evidence | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 6 | The G0 result and date are recorded in the P1 plan (G0 record) and in the PHASE_STATUS.md P1 notes; P1 closure itself remains with #39 `P1-GATE-01` | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |

## J. Test and validation strategy

- No new tests. Verification = every exit criterion has an evidence link that a reviewer re-checks.
- **Tests/measurements named by the AC:** ≥ 3 unfamiliar viewers correctly describe what happens in the combat greybox without explanation (notes attached)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#19](ISSUE-0019.md) `P1-GD-E04` (OPEN), [#21](ISSUE-0021.md) `P1-ART-E06` (OPEN), [#23](ISSUE-0023.md) `P1-RB-E08` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#39](ISSUE-0039.md) `P1-GATE-01`
- **Downstream consumers (wait for this issue):** [#39](ISSUE-0039.md) `P1-GATE-01`, [#44](ISSUE-0044.md) `P2-ART-01`
- **Readiness at generation:** NOT READY — 3 hard prerequisite(s) open: #19, #21, #23.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] PHASE_STATUS.md updated with date and evidence links
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0038.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-23
- **Branch:** `docs/38-p1-gate-g0`
- **PR:** [#184](https://github.com/TronkIshere/Luna-Dust/pull/184)
- **Last verified commit:** `a0a85b5` on master, 5/5 local checks.
- **Merged commit:** [`a0a85b5`](https://github.com/TronkIshere/Luna-Dust/commit/a0a85b5176f538501e58fff143654846103c52fe)
- **Work completed:** Collated linked G0 evidence, prepared the collection checklist and recorded the Project Owner's individual visual review and E-04 feedback below.
- **Files changed:** This §M.
- **Tests run and results:** E-08 reports 5,000 matching replays. No new human observations or minimum-PC measurements have been collected.
- **AC status:** AC 1 and 3 evidenced. AC 2 and the outstanding E-04/E-06 measurements are deferred to P2 QA under [owner disposition](https://github.com/TronkIshere/Luna-Dust/issues/38#issuecomment-7112467891). The revised gate record is included in the P1 plan and phase status.
- **Final interfaces and contracts:** No interface changes. Individual visual review is accepted for G0. Three measurements carry forward to P2 QA #53.
- **Known limitations / remaining work:** E-06 ran on AM-1, a higher-spec proxy. E-04's outcome invariance passed, but its feel rating was carried into G0.
- **Blockers:** None for P1 under the owner disposition. The three pending measurements are required before P2 acceptance.
- **Decisions made during execution:** —
- **Downstream implications:** —
- **Next exact action:** Collect the deferred evidence in #53 before accepting P2.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0019.md, ISSUE-0021.md, ISSUE-0023.md; the documents in §C

### G0 evidence collection

**Final disposition:** Accepted for P1 with explicit deferrals on 2026-11-24. The Project Owner accepted individual visual evidence in place of the team rubric. Moving-camera and staged visibility observations remain useful for P2 art iteration. The original collection checklist below preserves the thresholds for the deferred measurements. [Owner decision](https://github.com/TronkIshere/Luna-Dust/issues/38#issuecomment-7112467891) · [P2 QA handoff](https://github.com/TronkIshere/Luna-Dust/issues/53#issuecomment-7112468538)

| Check | Existing evidence | Record before closing G0 |
|---|---|---|
| Deterministic replay | [E-08 replay results](../../research/experiments/E-08.md#41-results-raw-output-json) | Link the report in the final gate record. |
| Creative distinctness | **PASS**, Project Owner acting as creative lead, 2026-11-24. [Visual review](#project-owner-visual-review--2026-11-24) | Carry the recorded verdict into the final gate record. |
| Combat readability | [E-04 prototype and captures](../../research/experiments/E-04.md) | At least three unfamiliar viewers describe the outcome in their own words before anyone explains it. Log the anonymous viewer ID, scene/build and their description. Compare with the actual sequence afterward. |
| Combat feel | [E-04 scoring instructions](../../research/experiments/E-04.md#44-criterion-c-how-the-raters-run-it-and-what-they-rate) | At least three independent scores of 1–5, with at least one rater from outside the team. Record role, inside/outside, attacks played (at least five) and score. Pass at mean ≥4.0. |
| E-06 team visual rubric | [Agreed E-06 criteria](../RESEARCH_AND_REFERENCE_PLAN.md#51-godot-experiments-p1) | Capture team ratings for the existing rubric and preserve the individual scores and notes. |
| E-06 minimum target PC | [Target hardware and method](../RESEARCH_AND_REFERENCE_PLAN.md#50-minimum-target-pc) | Record machine specs, renderer, engine, build commit and raw 60-second capture. Pass at average ≥60 fps and 1% low ≥50 fps. |

Keep viewer instructions separate from expected outcomes. Record the gate date, decision owner, linked evidence, and any failed criterion with its required rework and rerun. [P1 plan](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md) · [Phase status](../PHASE_STATUS.md)

### Project Owner visual review — 2026-11-24

Individual review of the [E-06 captures](../../research/experiments/E-06.md) and direction for the next visual iteration.

- **Lighting effect: PASS.** Use Dim for ordinary dungeon areas and Dark for places intended to feel tense. Provide a brightness setting for comfortable viewing. The owner wants a mysterious, oppressive dungeon atmosphere.
- **Visual identity direction:** combine that atmosphere with freely controlled movement and running during exploration, so players can avoid unnecessary fights or approach for a sneak attack. On engagement, switch to staged turn-based combat with a layout inspired by Darkest Dungeon. Torch level or area lighting controls the combat lighting.
- **Environment readability:** floor, walls, pillars and passages are distinguishable in the reviewed presentation.
- **Sprite direction:** most controllable characters share roughly the same scale, with slight variation. Enemies can vary more widely in size. Readability of the resulting range still needs a moving build and staged combat.
- **Camera movement:** the owner described visible pixel shimmer or movement as a way to make the scene feel less rigid. Verify in a running build which variation comes from intentional visual effects and how it interacts with the existing integer-scaling criterion. The screenshots do not establish camera behavior.
- **Occlusion:** effects may obscure characters or enemies. Confirm the acceptable degree of obscuration in staged combat, especially with a low torch. E-06 already shows a column shadow partially covering an enemy and Pitch masking a large character outside the light.

**Creative distinctness: PASS.** On 2026-11-24, the Project Owner accepted the visual direction for G0. The team rubric and moving-build checks are tracked separately.

### Project Owner combat review — 2026-11-24

The Project Owner understood the E-04 combat presentation and found the rest of the prototype satisfactory apart from the requested impact feedback. This is an individual owner observation. The unfamiliar-viewer results and combat feel scores remain pending.

- **Attack feedback:** The attack-state sprite change and lunge read correctly. Add a slight screen tilt and a brief shake to emphasize the impact of a damaging hit.
- **Staged formation:** The game should display four party slots and four enemy slots at once. A large controllable character or large enemy can occupy two slots on its side.
- **Turn-based input:** Space is an E-04 test shortcut. In the game, the player clicks a skill and then selects its target. Skills can attack, apply buffs or apply debuffs.
- **Performance expectation:** The owner expects the finished game to run on ordinary PCs and sees low performance risk. No new minimum-target-PC result was supplied. The existing E-06 proxy measurement and its hardware limitation still apply.

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
