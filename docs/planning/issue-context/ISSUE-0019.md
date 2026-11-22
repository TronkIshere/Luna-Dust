<!-- issue-context
issue: 19
key: P1-GD-E04
schema: 1
generated: 2026-11-20
-->
# Issue #19 — P1-GD-E04: execution context

> Execution and handoff packet for [#19](https://github.com/TronkIshere/Luna-Dust/issues/19). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 19 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#19](https://github.com/TronkIshere/Luna-Dust/issues/19) |
| Title | [P1-GD-E04] Experiment E-04 — Combat feedback and outcome independence from visuals |
| Key | `P1-GD-E04` |
| Phase | P1 — Research and Technical Spikes ([plan](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md)) |
| Workstream | Godot client |
| Type | experiment |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Combat must feel satisfying, and visual effects must never change resolved outcomes.
- **Expected result:** One attack with full feedback, proven not to affect the resolved state.
- **Contribution to the phase:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- **Feeds:** [#38](ISSUE-0038.md) `P1-GATE-G0` (integration/acceptance checkpoint).

**Included**

- Animation, hit-stop, camera shake, floating damage numbers, particles, death animation, fast-forward and skip
- An event-replay presentation queue

**Excluded**

- Multiple attack types. Final art.

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P1:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- Godot 4.x (latest stable at project start, pinned; edition per ADR-02), desktop first ([TECHNICAL_ARCHITECTURE §2](../../TECHNICAL_ARCHITECTURE.md)).
- `SceneRouter` autoload; a session abstraction with a local session (prototype/tests/simulator) and a remote session (Java backend); presentation code is identical for both.
- Event-driven presentation: presenters animate domain events from a queue and never compute outcomes. UI uses Control scenes and one shared Theme.
- Client language GDScript and/or C# is ADR-02; do not assume it before #31 is closed.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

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

**Soft prerequisites** (work may start earlier; they must be accepted before this issue is completed):

- [#18](ISSUE-0018.md) `P1-GD-E03` — A combat-flow prototype that handles 2 vs. 2 with deaths and retreat. (state at generation: OPEN)
- [#12](ISSUE-0012.md) `P1-GD-R3` — A research note on turn order, intents, skill execution, resolution, animation sync, transitions and feedback techniques. (state at generation: OPEN)

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/` (Godot project: `assets/`, `scenes/`, `src/`).
- **Paths named by the issue:**
  - `docs/research/experiments/E-04.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-01, ADR-02, ADR-03 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | OPEN | Not upstream: do not assume its outcome; keep the work neutral to it |
| ADR-02 | Godot client language(s): GDScript / C# | [#31](ISSUE-0031.md) `P1-ADR-02` | OPEN | Downstream: this issue provides evidence for it |
| ADR-03 | Client/server contract: commands, events, state, previews (v0 in P1, then change notes) | [#32](ISSUE-0032.md) `P1-ADR-03` | OPEN | Downstream: this issue provides evidence for it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Client/server contract (ADR-03): v0 from #32 `P1-ADR-03`, v1 from #48 `P2-RL-03`; changes only via a change note approved by client and rules owners (GITHUB_WORKFLOW §7).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 19 --json state,title` and `gh api repos/{owner}/{repo}/issues/19/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/19-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c research/19-p1-gd-e04 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the agreed criteria for this experiment (P1: #8 `P1-PLN-01`; otherwise the AC here). Do not start implementation before they are agreed.
7. Build the disposable prototype on the `research/...` branch. Record time spent.
8. Measure against the criteria and write the six-field report (question, scope, criteria, measured result, limitations, decision impact) via a docs PR. Prototype code is not merged into production paths.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 19 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P1-GD-E04] …" --body "Closes #19 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Prototype on a research/ branch; Report docs/research/experiments/E-04.md (paths: `docs/research/experiments/E-04.md`)
- **Modify (documentation):** docs/research/experiments/E-04.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0019.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; production paths (`game/`, `server/`, `content/`, `contracts/`): prototypes stay on the research branch; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The resolved state hash is identical with effects on, off, 4× speed, and skipped across ≥ 100 seeded runs (test output attached) | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 2 | No event dropped or duplicated in those runs (event count check) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Feel rated by ≥ 5 people. Ratings and the average are recorded against the agreed threshold. | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 4 | Prototype completed within the stated scope (branch/commit linked) | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 5 | All test cases defined by the agreed criteria (P1-PLN-01 or this issue) executed | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Measured results recorded in the report against the agreed criteria | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 7 | Limitations documented in the report | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 8 | Decision impact documented: which ADR/decision it informs and how | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- The test cases defined by the agreed criteria, plus the measurements; results recorded in the report.
- Presentation tests: event order, skip/speed/interruption; state hash unchanged with effects/accessibility toggles.
- **Tests/measurements named by the AC:** The resolved state hash is identical with effects on, off, 4× speed, and skipped across ≥ 100 seeded runs (test output attached) · Feel rated by ≥ 5 people. Ratings and the average are recorded against the agreed threshold. · All test cases defined by the agreed criteria (P1-PLN-01 or this issue) executed
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#8](ISSUE-0008.md) `P1-PLN-01` (OPEN)
- **Soft dependencies:** [#18](ISSUE-0018.md) `P1-GD-E03`, [#12](ISSUE-0012.md) `P1-GD-R3`
- **Can run in parallel with:** [#20](ISSUE-0020.md) `P1-GD-E05`, [#21](ISSUE-0021.md) `P1-ART-E06`
- **Integration point:** [#38](ISSUE-0038.md) `P1-GATE-G0`
- **Downstream consumers (wait for this issue):** [#31](ISSUE-0031.md) `P1-ADR-02`, [#32](ISSUE-0032.md) `P1-ADR-03`, [#38](ISSUE-0038.md) `P1-GATE-G0`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #8.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/research/experiments/E-04.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Experiment report contains all six fields: question, scope, pre-agreed criteria, measured result, limitations, decision impact
- [ ] Prototype code stays on its research branch and is not merged into production paths unless deliberately promoted via a separate issue
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0019.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** BLOCKED
- **Status note:** report PR merged under the owner's batch authorization for #22, #19 and #15 ([#39 comment](https://github.com/TronkIshere/Luna-Dust/issues/39#issuecomment-7080589651)); the PR review is an `AI-assisted review (Claude)` comment, not a GitHub approving review. Criterion (c), the feel rating, needs human raters and is PENDING, so AC 3 and AC 5 are open and #19 stays OPEN for the owner (authorization limit).
- **Started:** 2026-11-22 (#8 closed on GitHub; soft prerequisites #12 and #18 closed)
- **Branch:** prototype `research/19-p1-gd-e04` (from `3599ab6`; never merged, kept until the phase gate). Report `docs/19-p1-gd-e04-report` (from `3599ab6`, rebased onto `1205f65` after #169 merged)
- **PR:** the report PR (`Refs #19`), linked from the #19 comments
- **Last verified commit:** `3599ab6` (`origin/master` when both branches were created); prototype head [`fbe875a`](https://github.com/TronkIshere/Luna-Dust/tree/fbe875a7808828d35f14256ea6bff0d93a379a83/prototypes/e04) (code `4351c9d`, control fix `a648bf4`)
- **Merged commit:** the squash commit of the report PR, which contains this record; a commit cannot contain its own SHA, so it is recorded in a comment on #19 after the merge. Prototype: not merged, by design
- **Work completed:** prototype `prototypes/e04/` on the research branch: engine-light rules (`e04_rules.gd`, own seeded RNG, ordered `seq` events handed out as copies, SHA-256 state hash), an EventPlayer (`e04_player.gd`), a feedback stage (`e04_stage.gd`: attack animation, hit-stop, camera shake, flash, floating numbers, particles, death animation, 4× via one presentation clock, skip and mid-replay skip, own VFX RNG), a headless suite (`e04_tests.gd`), 7 negative controls (`e04_mutate.py`), a driver (`run_e04.py`), a playable scene (`e04_main.tscn`) with a Windows export preset. The six-field report [E-04](../../research/experiments/E-04.md) with 3 captures in `docs/research/experiments/E-04/`.
- **Files changed:** this PR: `docs/research/experiments/E-04.md` (new), `docs/research/experiments/E-04/e04-{hit,death,victory}.png` (new, 10–15 KB each), this §M. Research branch only: `prototypes/e04/**`.
- **Tests run and results:** `python prototypes/e04/run_e04.py baseline` at `a648bf4`: 100 seeds × 4 agreed modes (+ skip_mid probe) = 500 runs, 0 hash mismatches, 0 dropped, 0 duplicated, 0 timeouts, 0 orphan nodes, 1302/1302 events per mode; negative controls 7/7 caught ([log](https://github.com/TronkIshere/Luna-Dust/blob/fbe875a7808828d35f14256ea6bff0d93a379a83/prototypes/e04/results/e04_results_baseline.txt)). Playable export `--export-release "Windows Desktop"` and its capture run: exit 0. On this branch: `python scripts/ci/validate_local.py` (strict, no `--defer-godot`) and `python scripts/planning/issue_context.py check --issue 19`, outputs in the PR.
- **AC status:** 6/8 with evidence; AC 3 and AC 5 PENDING (human feel rating).

| AC | Status | Evidence / what is needed |
|---|---|---|
| 1. Identical state hash with effects on, off, 4×, skipped, ≥ 100 seeded runs | PASS | [E-04 §4](../../research/experiments/E-04.md#4-measured-result): 400 runs, 0 mismatches against a presentation-free reference; results log linked there |
| 2. No event dropped or duplicated (event count check) | PASS | [E-04 §4](../../research/experiments/E-04.md#4-measured-result): 1302/1302 events per mode, 0 dropped, 0 duplicated; controls M4/M5 show the check fails when it should ([§4.2](../../research/experiments/E-04.md#42-do-the-checks-catch-bugs-negative-controls)) |
| 3. Feel rated, ratings and average recorded against the agreed threshold | **PENDING** | Needs ≥ 3 raters, ≥ 1 outside the team, each ≥ 5 attacks, score 1–5, pass mean ≥ 4.0 ([E-04 §4.4](../../research/experiments/E-04.md#44-criterion-c-how-the-raters-run-it-and-what-they-rate)). Claude does not rate |
| 4. Prototype within scope (branch/commit linked) | PASS | [`research/19-p1-gd-e04`](https://github.com/TronkIshere/Luna-Dust/tree/research/19-p1-gd-e04/prototypes/e04) @ `fbe875a`; scope in [E-04 §2](../../research/experiments/E-04.md#2-scope-hard-limit-as-built) |
| 5. All test cases of the agreed criteria executed | **PENDING** | (a) and (b) executed (recorded local run; "CI" means GITHUB_WORKFLOW §5.2). (c) needs the raters |
| 6. Measured results recorded against the criteria | PASS | [E-04 §4](../../research/experiments/E-04.md#4-measured-result): (a) PASS, (b) PASS, (c) recorded as PENDING, not as a pass |
| 7. Limitations documented | PASS | [E-04 §5](../../research/experiments/E-04.md#5-limitations) |
| 8. Decision impact documented | PASS (documented) | [E-04 §6](../../research/experiments/E-04.md#6-decision-impact): presentation pattern (R-3, #37), ADR-03 (#32), ADR-07 (#35), ADR-01 neutral, ADR-02 weak. Nothing is decided, so no decision-record entry |

- **Final interfaces and contracts:** none (an experiment). Re-usable on the research branch: the rules → `seq` event list → EventPlayer → stage pattern, the per-mode reference-hash and event-count suite, and the negative-control driver. Inputs to ADR-03, not a contract.
- **Known limitations / remaining work:** see [E-04 §5](../../research/experiments/E-04.md#5-limitations). Remaining: criterion (c) feel rating by human raters (closes AC 3 and AC 5).
- **Blockers:** criterion (c) needs ≥ 3 human raters including 1 outside the team (owner to arrange); instructions in E-04 §4.4 and the #19 comment.
- **Decisions made during execution:** none on ADRs. Prototype choices: "effects off" keeps the attack and death animations (only feedback effects off); fast-forward is a toggle applied from the next replay; tests run at `--fixed-fps 60`; the playable build's VFX RNG is unseeded. Deviation: the PR uses `Refs #19`, not `Closes #19` (AC 3 and AC 5 open).
- **Downstream implications:** #32 ADR-03: events need a gap-free `seq` and every value the presenter shows (`amount`, `miss`, `crit`, `hp_after`). #35 ADR-07: the rules own an explicitly seeded RNG instance that presentation cannot reach (Godot RNG instances start random); its position belongs in the state hash. #37 baseline: R-3 REC-1 to REC-5 held; hand events to presentation as copies; test against a presentation-free reference; headless Godot tests need a watchdog and a verdict line. #38 G0: the playable scene and captures are available for look-and-feel review.
- **Next exact action:** owner arranges the feel rating (E-04 §4.4): ≥ 3 raters incl. 1 outside the team post their scores on #19; then record them in E-04 §4 (c) and this §M, and the owner decides on closing #19.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this §M; docs/research/experiments/E-04.md; RESEARCH_AND_REFERENCE_PLAN §5.1 E-04

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-22 | Prototype built and measured on `research/19-p1-gd-e04` (500 runs, 0 failures, 7/7 controls); report E-04 and this §M via the docs PR; criterion (c) PENDING, status BLOCKED. A first session stopped after reading (usage limit); work restarted from `3599ab6` |
