<!-- issue-context
issue: 21
key: P1-ART-E06
schema: 1
generated: 2026-11-20
-->
# Issue #21 — P1-ART-E06: execution context

> Execution and handoff packet for [#21](https://github.com/TronkIshere/Luna-Dust/issues/21). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 21 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#21](https://github.com/TronkIshere/Luna-Dust/issues/21) |
| Title | [P1-ART-E06] Experiment E-06 — Pixel-art look in Godot (G0 mood piece) |
| Key | `P1-ART-E06` |
| Phase | P1 — Research and Technical Spikes ([plan](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md)) |
| Workstream | Art and animation |
| Type | experiment |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** G0 requires evidence that the visual direction (GDD §10) holds up in Godot.
- **Expected result:** One room mood piece with lighting states, fog, particles, camera and both sprite scales.
- **Contribution to the phase:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- **Feeds:** [#38](ISSUE-0038.md) `P1-GATE-G0` (integration/acceptance checkpoint).

**Included**

- TileMapLayer room, 2D lights/occluders, 4 light states, fog shader, particles, camera
- One character and one enemy at 16×24 and 32×48

**Excluded**

- Final assets. More than one room.

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P1:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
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
| #8 `P1-PLN-01` Agree evaluation criteria and thresholds for all P1 experiments before implementation | Hard dependency | The team confirms or edits the evaluation criteria of E-01…E-14, including E-07 thresholds and the minimum target PC for E-06. | [ISSUE-0008.md](ISSUE-0008.md) | OPEN |

#### #8 `P1-PLN-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Updated RESEARCH_AND_REFERENCE_PLAN.md §5 with agreed criteria
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #8 is CLOSED with accepted evidence; [ISSUE-0008.md](ISSUE-0008.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/assets/cantos/canto_NN/`, `content/cantos/canto_NN/`.
- **Paths named by the issue:**
  - `docs/research/experiments/E-06.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| G0 | owner decision / gate | [#38](ISSUE-0038.md) `P1-GATE-G0` | OPEN | Downstream: this issue provides evidence for it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 21 --json state,title` and `gh api repos/{owner}/{repo}/issues/21/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/21-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c research/21-p1-art-e06 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the agreed criteria for this experiment (P1: #8 `P1-PLN-01`; otherwise the AC here). Do not start implementation before they are agreed.
7. Build the disposable prototype on the `research/...` branch. Record time spent.
8. Measure against the criteria and write the six-field report (question, scope, criteria, measured result, limitations, decision impact) via a docs PR. Prototype code is not merged into production paths.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 21 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P1-ART-E06] …" --body "Closes #21 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/GAME_DESIGN_DOCUMENT.md`.
- **Create / deliver:** Mood piece on a research/ branch; Capture video/screenshots; Report docs/research/experiments/E-06.md (paths: `docs/research/experiments/E-06.md`)
- **Modify (documentation):** docs/research/experiments/E-06.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0021.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; production paths (`game/`, `server/`, `content/`, `contracts/`): prototypes stay on the research branch; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | All 4 light states are shown in a capture | Visual capture | Screenshots/captures attached to the PR | Captures cover every case named in the criterion |
| 2 | Frame rate on the agreed minimum target PC meets the agreed threshold (measurement attached) | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 3 | Art direction is reviewed by the creative lead against GDD §10 (comment linked) | Review / sign-off by the named role | Linked review or comment from that role | An explicit approval from the named role (not the implementer) |
| 4 | Prototype completed within the stated scope (branch/commit linked) | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 5 | All test cases defined by the agreed criteria (P1-PLN-01 or this issue) executed | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Measured results recorded in the report against the agreed criteria | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 7 | Limitations documented in the report | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 8 | Decision impact documented: which ADR/decision it informs and how | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- The test cases defined by the agreed criteria, plus the measurements; results recorded in the report.
- Asset/content validation in CI where it exists; walkthrough or sign-off by the content owner.
- **Tests/measurements named by the AC:** Frame rate on the agreed minimum target PC meets the agreed threshold (measurement attached) · All test cases defined by the agreed criteria (P1-PLN-01 or this issue) executed
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#8](ISSUE-0008.md) `P1-PLN-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** [#16](ISSUE-0016.md) `P1-GD-E01`, [#19](ISSUE-0019.md) `P1-GD-E04`
- **Integration point:** [#38](ISSUE-0038.md) `P1-GATE-G0`
- **Downstream consumers (wait for this issue):** [#38](ISSUE-0038.md) `P1-GATE-G0`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #8.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/research/experiments/E-06.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Experiment report contains all six fields: question, scope, pre-agreed criteria, measured result, limitations, decision impact
- [ ] Prototype code stays on its research branch and is not merged into production paths unless deliberately promoted via a separate issue
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0021.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Status note:** closed by owner decision on 2026-11-22. AC 2, AC 3 and the rubric part of AC 5 were waived and moved to G0 #38.
- **Started:** 2026-11-22 (#8 closed; batch authorization [#39 comment](https://github.com/TronkIshere/Luna-Dust/issues/39#issuecomment-7077770287))
- **Branch:** prototype `research/21-p1-art-e06` (from `8718878`; never merged, kept until the phase gate). Report `docs/21-p1-art-e06-report` (from `e894189`)
- **PR:** [#159](https://github.com/TronkIshere/Luna-Dust/pull/159) (report, `Refs #21`)
- **Last verified commit:** `e894189` (`origin/master` when the report branch was created); prototype head [`d61e8f5`](https://github.com/TronkIshere/Luna-Dust/tree/d61e8f51a6bd347bd2244a03b86fdc2b9f88bca7/prototypes/e06) (code [`4b8e06a`](https://github.com/TronkIshere/Luna-Dust/commit/4b8e06ae19fa2ff836b806dcfb3e67ea7ca2b6a8))
- **Merged commit:** `9ac7bf4` (report). Prototype: not merged, by design
- **Work completed:**
  - The disposable mood piece in `prototypes/e06/` on the research branch: TileMapLayer room with occluders, lantern and brazier lights with hard shadows, 4 light states (keys `1`–`4` or `--state=`), a fog shader, GPU particles, a camera, a character and an enemy at 16×24 and 32×48, 640×360 integer-scaled, procedural placeholder art.
  - Captures of all 4 light states.
  - 15 × 70 s frame-time runs of the release export, by the §5.0 method: Forward+, Mobile and Compatibility on the iGPU, plus two dGPU references.
  - The six-field report [docs/research/experiments/E-06.md](../../research/experiments/E-06.md).
  - Environment: the Windows x86_64 Godot 4.7.2 export templates were added to AM-1 from the official `.tpz` (SHA-512 matches `scripts/ci/godot-4.7.2.sha512`), needed for the §5.0 release export.
- **Files changed:** this PR: `docs/research/experiments/E-06.md`, `docs/research/experiments/E-06/e06-{bright,dim,dark,pitch}.png`, this §M. Research branch only: `prototypes/e06/**`.
- **Tests run and results:** E-06 bench and captures ran (worst run on the AM-1 iGPU with Forward+: 398.1 fps average, 241.0 fps 1 % low); strict validate_local 5/5 PASS. Details:
  - E-06 (b) bench: `e06.exe --fullscreen [renderer flags] -- --bench=<csv>`, then `python prototypes/e06/analyze.py` (includes an assert self-check). Results are in [E-06 §4.2](../../research/experiments/E-06.md#42-frame-rate-on-am-1-proxy-50-method).
  - Captures: `e06.exe --gpu-index 1 -- --state=<s> --capture=<png>`, all 4 exit 0.
  - `python scripts/ci/validate_local.py` (strict) and `python scripts/planning/issue_context.py check --issue 21`: outputs in the PR.
- **AC status:** 5/8 with evidence (AC 1, 4, 6, 7, 8). AC 2, AC 3 and AC 5 were not met; the owner waived them on 2026-11-22 and moved them to G0 #38 ([record](https://github.com/TronkIshere/Luna-Dust/issues/21#issuecomment-7078369857)).

| AC | Status | Evidence / what is needed |
|---|---|---|
| 1. All 4 light states in a capture | PASS | [E-06 §4.1](../../research/experiments/E-06.md#41-captures-of-the-4-light-states-ac-1) |
| 2. Frame rate on the minimum target PC meets the threshold | **WAIVED → G0 #38** | AM-1 proxy only: worst of 3 runs, 398.1 fps average / 241.0 fps 1 % low (Forward+, iGPU) = **LIMITATION**, not a pass. Needs the §5.0 method run on a machine at the §5.0 minimum spec (owner) |
| 3. Creative-lead review against GDD §10 | **WAIVED → G0 #38** | Needs a review comment from the creative lead (owner role). Claude cannot claim it |
| 4. Prototype within scope (branch/commit linked) | PASS | [`research/21-p1-art-e06`](https://github.com/TronkIshere/Luna-Dust/tree/research/21-p1-art-e06/prototypes/e06) @ `4b8e06a`; scope table in [E-06 §2](../../research/experiments/E-06.md#2-scope-hard-limit-as-built) |
| 5. All test cases of the agreed criteria executed | **WAIVED → G0 #38** | (b) executed (AM-1 proxy) and (c) recorded. (a), the team rubric, needs the 3 team members' scores. "CI" means local validation (GITHUB_WORKFLOW §5.2) |
| 6. Measured results recorded against the criteria | PASS | [E-06 §4](../../research/experiments/E-06.md#4-measured-result) (raw data linked) |
| 7. Limitations documented | PASS | [E-06 §5](../../research/experiments/E-06.md#5-limitations) |
| 8. Decision impact documented | PASS (documented) | [E-06 §6](../../research/experiments/E-06.md#6-decision-impact). No decision is made, so no decision-record entry exists; G0 is the owner's (#38) |

- **Final interfaces and contracts:** none (an experiment). Re-usable outputs are the bench harness and the §5.0 analysis (`prototypes/e06/main.gd --bench`, `analyze.py`) on the research branch.
- **Known limitations / remaining work:** see [E-06 §5](../../research/experiments/E-06.md#5-limitations). Remaining: the team rubric (a), the minimum-spec measurement (b), the creative-lead review (AC 3).
- **Blockers:** none. The open items are owned by G0 #38.
- **Decisions made during execution:** none. Forward+ was used as the Godot default. Compatibility being faster on the iGPU is a finding, not a decision. Deviation: the PR uses `Refs #21` instead of `Closes #21` (owner limit in the authorization record).
- **Downstream implications:** #38 G0 gets captures, a runnable prototype, AM-1 proxy fps and the renderer finding. Art-pipeline notes for the team: lighting for staged units in Pitch, occluder conventions for wall tiles, a pixel font for the HUD.
- **Next exact action:** none for #21. G0 #38 checks the min-spec frame-rate run, the creative-lead review and the team rubric.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; docs/research/experiments/E-06.md; RESEARCH_AND_REFERENCE_PLAN §5.0 and §5.1 E-06

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-22 | Branch `research/21-p1-art-e06` from `8718878`: mood piece (`4b8e06a`), release export, 4 captures, 15 × 70 s frame-time runs (`d61e8f5`). Report branch `docs/21-p1-art-e06-report` from `e894189`: E-06.md, captures, this §M. Status BLOCKED on owner/team for AC 2, AC 3 and AC 5 (a); #21 stays open. |
| 2026-11-22 | Owner closed #21 with AC 2, AC 3 and AC 5 waived and moved to G0 #38 ([record](https://github.com/TronkIshere/Luna-Dust/issues/21#issuecomment-7078369857)). §M set to DONE. |
