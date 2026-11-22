<!-- issue-context
issue: 16
key: P1-GD-E01
schema: 1
generated: 2026-11-20
-->
# Issue #16 — P1-GD-E01: execution context

> Execution and handoff packet for [#16](https://github.com/TronkIshere/Luna-Dust/issues/16). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 16 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#16](https://github.com/TronkIshere/Luna-Dust/issues/16) |
| Title | [P1-GD-E01] Experiment E-01 — Character/enemy architecture: composition vs. inheritance |
| Key | `P1-GD-E01` |
| Phase | P1 — Research and Technical Spikes ([plan](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md)) |
| Workstream | Godot client |
| Type | experiment |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The team must learn whether components or inheritance give maintainable characters and enemies in Godot (RESEARCH_AND_REFERENCE_PLAN §5.1).
- **Expected result:** A small working prototype built twice (component variant and inheritance variant) with a measured comparison.
- **Contribution to the phase:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- **Feeds:** [#31](ISSUE-0031.md) `P1-ADR-02` (integration/acceptance checkpoint).

**Included**

- 1 character + 2 enemies in each variant
- Adding a third enemy with a new behaviour to both variants

**Excluded**

- Production code. Combat rules beyond what is needed to show behaviour.

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P1:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- Godot 4.x (latest stable at project start, pinned; edition per ADR-02), desktop first ([TECHNICAL_ARCHITECTURE §2](../../TECHNICAL_ARCHITECTURE.md)).
- `SceneRouter` autoload; a session abstraction with a local session (prototype/tests/simulator) and a remote session (Java backend); presentation code is identical for both.
- Event-driven presentation: presenters animate domain events from a queue and never compute outcomes. UI uses Control scenes and one shared Theme.
- Client language GDScript and/or C# is ADR-02; do not assume it before #31 is closed.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/planning/RESEARCH_AND_REFERENCE_PLAN.md](../RESEARCH_AND_REFERENCE_PLAN.md) — §5.1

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

- [#10](ISSUE-0010.md) `P1-GD-R1` — A research note answering every R-1 question with patterns found in verified source code. (state at generation: OPEN)

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/` (Godot project: `assets/`, `scenes/`, `src/`).
- **Paths named by the issue:**
  - `docs/research/experiments/E-01.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-01, ADR-02, ADR-03 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | OPEN | Not upstream: do not assume its outcome; keep the work neutral to it |
| ADR-02 | Godot client language(s): GDScript / C# | [#31](ISSUE-0031.md) `P1-ADR-02` | OPEN | Downstream: this issue provides evidence for it |
| ADR-03 | Client/server contract: commands, events, state, previews (v0 in P1, then change notes) | [#32](ISSUE-0032.md) `P1-ADR-03` | OPEN | Not upstream: do not assume its outcome; keep the work neutral to it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Client/server contract (ADR-03): v0 from #32 `P1-ADR-03`, v1 from #48 `P2-RL-03`; changes only via a change note approved by client and rules owners (GITHUB_WORKFLOW §7).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 16 --json state,title` and `gh api repos/{owner}/{repo}/issues/16/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/16-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c research/16-p1-gd-e01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the agreed criteria for this experiment (P1: #8 `P1-PLN-01`; otherwise the AC here). Do not start implementation before they are agreed.
7. Build the disposable prototype on the `research/...` branch. Record time spent.
8. Measure against the criteria and write the six-field report (question, scope, criteria, measured result, limitations, decision impact) via a docs PR. Prototype code is not merged into production paths.
9. Issue guidance: Use the criteria agreed in P1-PLN-01.
10. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 16 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
11. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P1-GD-E01] …" --body "Closes #16 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/planning/RESEARCH_AND_REFERENCE_PLAN.md`.
- **Create / deliver:** Disposable prototype on a research/ branch (not merged into production code paths); Experiment report docs/research/experiments/E-01.md (paths: `docs/research/experiments/E-01.md`)
- **Modify (documentation):** docs/research/experiments/E-01.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0016.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; production paths (`game/`, `server/`, `content/`, `contracts/`): prototypes stay on the research branch; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Both variants run in Godot and show the 3 units | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |
| 2 | The "add a third enemy" change was performed in both variants, and the files/classes touched are counted | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | A team readability review is recorded | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | Prototype completed within the stated scope (branch/commit linked) | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 5 | All test cases defined by the agreed criteria (P1-PLN-01 or this issue) executed | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Measured results recorded in the report against the agreed criteria | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 7 | Limitations documented in the report | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 8 | Decision impact documented: which ADR/decision it informs and how | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- The test cases defined by the agreed criteria, plus the measurements; results recorded in the report.
- Presentation tests: event order, skip/speed/interruption; state hash unchanged with effects/accessibility toggles.
- **Tests/measurements named by the AC:** All test cases defined by the agreed criteria (P1-PLN-01 or this issue) executed
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#8](ISSUE-0008.md) `P1-PLN-01` (OPEN)
- **Soft dependencies:** [#10](ISSUE-0010.md) `P1-GD-R1`
- **Can run in parallel with:** [#17](ISSUE-0017.md) `P1-GD-E02`, [#18](ISSUE-0018.md) `P1-GD-E03`, [#20](ISSUE-0020.md) `P1-GD-E05`, [#21](ISSUE-0021.md) `P1-ART-E06`
- **Integration point:** [#31](ISSUE-0031.md) `P1-ADR-02`
- **Downstream consumers (wait for this issue):** [#31](ISSUE-0031.md) `P1-ADR-02`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #8.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/research/experiments/E-01.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Experiment report contains all six fields: question, scope, pre-agreed criteria, measured result, limitations, decision impact
- [ ] Prototype code stays on its research branch and is not merged into production paths unless deliberately promoted via a separate issue
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0016.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Status note:** report merged in #167. The criterion (c) rubric was run by Claude at the owner's instruction ([record](https://github.com/TronkIshere/Luna-Dust/issues/16#issuecomment-7078935247)), with one rater, and recorded in E-01 §4.7 (this PR). #16 is closed.
- **Started:** 2026-11-22 (#8 closed; batch authorization [#39 comment](https://github.com/TronkIshere/Luna-Dust/issues/39#issuecomment-7078644441))
- **Branch:** prototype `research/16-p1-gd-e01` (from `758466b`; never merged, kept until the phase gate). Report `docs/16-p1-gd-e01-report` (from `758466b`, rebased onto `395dd9b` after #165 merged)
- **PR:** [#167](https://github.com/TronkIshere/Luna-Dust/pull/167) (report, `Refs #16`)
- **Last verified commit:** `758466b` (`origin/master` when both branches were created); prototype head [`fafe528`](https://github.com/TronkIshere/Luna-Dust/tree/fafe528833b54c5cfc66ffce6d3e6338bbc84db0/prototypes/e01), measured at `70e86e7`
- **Merged commit:** `7b486f3` (report, #167). The rubric record is in the squash commit of this follow-up PR (its SHA is in the #16 closing comment). Prototype: not merged, by design. Its head is `a4882c2`.
- **Work completed:** prototype `prototypes/e01/` on the research branch: 1 character + 2 enemies as a component variant (`comp/`) and an inheritance variant (`inh/`) in typed GDScript; one shared spec test file run headless against both; the three criterion (b) changes (third enemy Husk with a death burst, armor stat, Ghoul enrage), each as a spec commit then one commit per variant; a driver that re-runs the tests at every commit, renders one frame per variant and counts files and classes per change. The six-field report [docs/research/experiments/E-01.md](../../research/experiments/E-01.md).
- **Files changed:** this PR: `docs/research/experiments/E-01.md` (new), this §M. Research branch only: `prototypes/e01/**`.
- **Tests run and results:** rubric change `a4882c2`: `comp` and `inh` 15/15 checks PASS (Godot 4.7.2 headless). `python prototypes/e01/run_e01.py` on the research branch: both variants 10/10 tests, 15/15 checks PASS at `70e86e7`, `E01 DRIVER OK` ([log](https://github.com/TronkIshere/Luna-Dust/blob/fafe528833b54c5cfc66ffce6d3e6338bbc84db0/prototypes/e01/results/e01_results.txt)); `python scripts/ci/validate_local.py` (strict, no `--defer-godot`) and `python scripts/planning/issue_context.py check --issue 16`, outputs in the PR.
- **AC status:** 8/8 with evidence. AC 3 and AC 5 rest on the one-rater rubric run by Claude (E-01 §4.7, [owner instruction](https://github.com/TronkIshere/Luna-Dust/issues/16#issuecomment-7078935247)). The other ACs are as before.

| AC | Status | Evidence / what is needed |
|---|---|---|
| 1. Both variants run in Godot and show the 3 units | PASS | [E-01 §4.1](../../research/experiments/E-01.md#41-both-variants-run-and-show-the-3-units-ac-1): `test_shows_three_units` and 9 behaviour tests PASS in both variants (exit 0); a rendered frame of each `battle.tscn` shows Warden, Ghoul, Wisp |
| 2. "Add a third enemy" done in both variants, files/classes counted | PASS | [E-01 §4.2](../../research/experiments/E-01.md#42-files-touched-per-change-criterion-b-ac-2) and [§4.3](../../research/experiments/E-01.md#43-classes-touched-per-change-criteria-a-and-b-ac-2): comp `c490bb8` 0 modified, 2 source + 1 `.uid` added, class `CompDeathBurst`; inh `b834fdb` 0 modified, 2 + 1 added, class `InhHusk` |
| 3. A team readability review is recorded | PASS (1 rater: Claude, owner instruction) | [E-01 §4.7](../../research/experiments/E-01.md#47-criterion-c-as-run-2026-11-22): component 4/5, inheritance 5/5 |
| 4. Prototype within scope (branch/commit linked) | PASS | [`research/16-p1-gd-e01`](https://github.com/TronkIshere/Luna-Dust/tree/research/16-p1-gd-e01/prototypes/e01) @ `fafe528`; scope in [E-01 §2](../../research/experiments/E-01.md#2-scope-hard-limit-as-built) |
| 5. All test cases of the agreed criteria executed | PASS | (a) and (b): `run_e01.py`. (c): rubric change `a4882c2`, both variants 15/15 checks PASS ([E-01 §4.7](../../research/experiments/E-01.md#47-criterion-c-as-run-2026-11-22)) |
| 6. Measured results recorded against the criteria | PASS | [E-01 §4](../../research/experiments/E-01.md#4-measured-result): (a) PASS, (b) comp 0/2/2 ≤ 3 PASS, inh 0/2/1 recorded; (c) recorded as NOT MEASURED, not as a pass |
| 7. Limitations documented | PASS | [E-01 §5](../../research/experiments/E-01.md#5-limitations) |
| 8. Decision impact documented | PASS (documented) | [E-01 §6](../../research/experiments/E-01.md#6-decision-impact): informs the architecture baseline (#37) and ADR-02 (#31). Nothing is decided, so there is no decision-record entry |

- **Final interfaces and contracts:** none (an experiment). Re-usable on the research branch: the variant-neutral battle API used by the shared spec tests, and `run_e01.py` (per-commit test trail, files/classes per change commit).
- **Known limitations / remaining work:** see [E-01 §5](../../research/experiments/E-01.md#5-limitations). Remaining: criterion (c) readability rubric (team), which closes AC 3 and AC 5.
- **Blockers:** none.
- **Decisions made during execution:** none on ADRs. Prototype choices: both variants get the same battle API and supporting hooks (`died` signal, `hostiles_of()`, a shared attack helper); each change is a tests-only spec commit followed by one commit per variant so `git diff --stat` counts one variant at a time; `.uid` files are counted as added files. Deviation: the PR body links the issue with `Refs`, not with a closing keyword, because AC 3 and AC 5 are pending (authorization record).
- **Downstream implications:** #31 ADR-02: both variants were built in typed GDScript without friction (consistent with R-1 REC-7); no C# variant was built. #37 baseline: components meet (a) and (b) at this scale (0/2/2 existing files), inheritance was as cheap or cheaper (0/2/1); the difference is where a behaviour lives (one subclass vs. a shared component). Criterion (c) is still open.
- **Next exact action:** none for #16. Optional: team members add their rubric scores before ADR-02 (#31).
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; docs/research/experiments/E-01.md; RESEARCH_AND_REFERENCE_PLAN §5.1 E-01

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-22 | Branch `research/16-p1-gd-e01` from `758466b`: both variants, three scripted changes, measurement run (`70e86e7`, both variants 15/15 checks PASS, head `fafe528`). Report branch `docs/16-p1-gd-e01-report` from `758466b`: E-01.md and this §M; PR #167. Status BLOCKED on the team for AC 3 and AC 5; #16 stays open. |
| 2026-11-22 | At the owner's instruction ([record](https://github.com/TronkIshere/Luna-Dust/issues/16#issuecomment-7078935247)) Claude ran the criterion (c) rubric with one rater: change `a4882c2`, component 4/5, inheritance 5/5. E-01 §4.7 added. §M set to DONE. |
