<!-- issue-context
issue: 17
key: P1-GD-E02
schema: 1
generated: 2026-11-20
-->
# Issue #17 — P1-GD-E02: execution context

> Execution and handoff packet for [#17](https://github.com/TronkIshere/Luna-Dust/issues/17). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 17 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#17](https://github.com/TronkIshere/Luna-Dust/issues/17) |
| Title | [P1-GD-E02] Experiment E-02 — Data definitions: Godot Resources vs. JSON (classes, skills, statuses) |
| Key | `P1-GD-E02` |
| Phase | P1 — Research and Technical Spikes ([plan](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md)) |
| Workstream | Godot client |
| Type | experiment |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The content format affects designers, merge workflows, and whether a Java process can read definitions (required by some ADR-01 options).
- **Expected result:** The same definitions authored in both formats and evaluated against the agreed criteria.
- **Contribution to the phase:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- **Feeds:** [#33](ISSUE-0033.md) `P1-ADR-04` (integration/acceptance checkpoint).

**Included**

- 1 class, 2 skills, 3 statuses in Resources and in JSON
- A Java program that loads the JSON variant
- An ID-referencing approach and an orphan-ID validation check

**Excluded**

- Canto pack versioning (E-16, later)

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

- [#11](ISSUE-0011.md) `P1-GD-R2` — A research note describing data models and effect pipelines for classes, skills, items, equipment and status effects. (state at generation: OPEN)

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/` (Godot project: `assets/`, `scenes/`, `src/`).
- **Paths named by the issue:**
  - `docs/research/experiments/E-02.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-01, ADR-02, ADR-03 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | OPEN | Downstream: this issue provides evidence for it |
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
2. Verify readiness on GitHub: `gh issue view 17 --json state,title` and `gh api repos/{owner}/{repo}/issues/17/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/17-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c research/17-p1-gd-e02 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the agreed criteria for this experiment (P1: #8 `P1-PLN-01`; otherwise the AC here). Do not start implementation before they are agreed.
7. Build the disposable prototype on the `research/...` branch. Record time spent.
8. Measure against the criteria and write the six-field report (question, scope, criteria, measured result, limitations, decision impact) via a docs PR. Prototype code is not merged into production paths.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 17 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P1-GD-E02] …" --body "Closes #17 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Prototype on a research/ branch; Report docs/research/experiments/E-02.md (paths: `docs/research/experiments/E-02.md`)
- **Modify (documentation):** docs/research/experiments/E-02.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0017.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; production paths (`game/`, `server/`, `content/`, `contracts/`): prototypes stay on the research branch; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Both formats exist for the same definitions and load in Godot | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |
| 2 | A Java program loads the JSON definitions and prints a validated summary | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |
| 3 | Authoring time, validation errors and diff readability are measured per the agreed criteria | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 4 | An orphan or missing ID is detected by the validation check (demonstrated) | Deliberate failure demonstration | CI or local run link showing the failure, then the passing run after revert | The failure occurs for the stated reason and disappears after the revert |
| 5 | Prototype completed within the stated scope (branch/commit linked) | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 6 | All test cases defined by the agreed criteria (P1-PLN-01 or this issue) executed | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 7 | Measured results recorded in the report against the agreed criteria | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 8 | Limitations documented in the report | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 9 | Decision impact documented: which ADR/decision it informs and how | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- The test cases defined by the agreed criteria, plus the measurements; results recorded in the report.
- Presentation tests: event order, skip/speed/interruption; state hash unchanged with effects/accessibility toggles.
- **Tests/measurements named by the AC:** Authoring time, validation errors and diff readability are measured per the agreed criteria · All test cases defined by the agreed criteria (P1-PLN-01 or this issue) executed
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#8](ISSUE-0008.md) `P1-PLN-01` (OPEN)
- **Soft dependencies:** [#11](ISSUE-0011.md) `P1-GD-R2`
- **Can run in parallel with:** [#16](ISSUE-0016.md) `P1-GD-E01`, [#18](ISSUE-0018.md) `P1-GD-E03`, [#20](ISSUE-0020.md) `P1-GD-E05`
- **Integration point:** [#33](ISSUE-0033.md) `P1-ADR-04`
- **Downstream consumers (wait for this issue):** [#30](ISSUE-0030.md) `P1-ADR-01`, [#33](ISSUE-0033.md) `P1-ADR-04`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #8.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/research/experiments/E-02.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Experiment report contains all six fields: question, scope, pre-agreed criteria, measured result, limitations, decision impact
- [ ] Prototype code stays on its research branch and is not merged into production paths unless deliberately promoted via a separate issue
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0017.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** BLOCKED
- **Status note:** the report is complete for every machine-measurable criterion and goes in via [#163](https://github.com/TronkIshere/Luna-Dust/pull/163) (`Refs #17`). #17 stays open: AC 3 and AC 6 need the team (criterion (a) timed authoring and the (c) readability rubric), which Claude cannot claim ([authorization record](https://github.com/TronkIshere/Luna-Dust/issues/39#issuecomment-7078400172)).
- **Started:** 2026-11-22 (#8 closed; batch authorization [#39 comment](https://github.com/TronkIshere/Luna-Dust/issues/39#issuecomment-7078400172))
- **Branch:** prototype `research/17-p1-gd-e02` (from `e65c457`; never merged, kept until the phase gate). Report `docs/17-p1-gd-e02-report` (from `e65c457`, rebased onto `90dcbb2` after #161 and #162 merged)
- **PR:** [#163](https://github.com/TronkIshere/Luna-Dust/pull/163) (report, `Refs #17`)
- **Last verified commit:** `e65c457` (`origin/master` when both branches were created); prototype head [`07e33cf`](https://github.com/TronkIshere/Luna-Dust/tree/07e33cfc45b818fa2733139e630b36b0bf83da76/prototypes/e02)
- **Merged commit:** report: the squash commit of [#163](https://github.com/TronkIshere/Luna-Dust/pull/163), which contains this record; a commit cannot contain its own SHA, so the SHA is in the #17 merge-record comment. Prototype: not merged, by design
- **Work completed:** prototype `prototypes/e02/` on the research branch: the same 1 class, 2 skills and 3 statuses as `.tres` (5 typed GDScript Resource classes) and as JSON; a shared `rules.json`; a Godot headless loader/validator for both formats; a JDK-only Java 25 loader for both formats that asserts Godot's values; a measurement driver for criteria (b), (c), (d), (e). The six-field report [docs/research/experiments/E-02.md](../../research/experiments/E-02.md).
- **Files changed:** this PR: `docs/research/experiments/E-02.md` (new), this §M. Research branch only: `prototypes/e02/**`.
- **Tests run and results:** `python prototypes/e02/run_e02.py` on the research branch: 36/36 checks PASS ([log](https://github.com/TronkIshere/Luna-Dust/blob/07e33cfc45b818fa2733139e630b36b0bf83da76/prototypes/e02/results/e02_results.txt)); `python scripts/ci/validate_local.py` (strict, no `--defer-godot`) 5/5 PASS and `python scripts/planning/issue_context.py check --issue 17` 0 errors, outputs in the PR.
- **AC status:** 7/9 with evidence (AC 1, 2, 4, 5, 7, 8, 9); AC 3 and AC 6 PENDING (team).

| AC | Status | Evidence / what is needed |
|---|---|---|
| 1. Both formats exist for the same definitions and load in Godot | PASS | [E-02 §4.1](../../research/experiments/E-02.md#41-both-formats-load-in-godot-java-consumption-ac-1-ac-2-criterion-d): both load 6 definitions; byte-identical canonical dumps |
| 2. A Java program loads the JSON definitions and prints a validated summary | PASS | [E-02 §4.1](../../research/experiments/E-02.md#41-both-formats-load-in-godot-java-consumption-ac-1-ac-2-criterion-d): `E02 OK java=25.0.5.1+2-LTS format=json defs=6`, `ASSERT OK` 84/84 (the `.tres` form too) |
| 3. Authoring time, validation errors and diff readability measured | **PENDING** | Validation errors measured ([§4.2](../../research/experiments/E-02.md#42-seeded-errors-criterion-b-ac-4): 5/5 per format). Authoring time (a) needs timed runs by team members, diff readability (c) needs the 3-member rubric; method in [§4.5](../../research/experiments/E-02.md#45-how-the-team-can-run-criterion-a-and-the-rubric) |
| 4. An orphan or missing ID is detected (demonstrated) | PASS | [E-02 §4.2](../../research/experiments/E-02.md#42-seeded-errors-criterion-b-ac-4) seed 3: `effects[0].status_id: unknown referenced id core:status.bleeed`, exit 1 in Godot and Java for both formats; unmodified data exits 0 |
| 5. Prototype within scope (branch/commit linked) | PASS | [`research/17-p1-gd-e02`](https://github.com/TronkIshere/Luna-Dust/tree/research/17-p1-gd-e02/prototypes/e02) @ `07e33cf`; scope table in [E-02 §2](../../research/experiments/E-02.md#2-scope-hard-limit-as-built) |
| 6. All test cases of the agreed criteria executed | **PENDING** | (b), (c) counts and merge, (d), (e) executed by `run_e02.py` (36/36 PASS; "CI" means local runs, GITHUB_WORKFLOW §5.2). (a) and the (c) rubric need the team |
| 7. Measured results recorded against the criteria | PASS | [E-02 §4](../../research/experiments/E-02.md#4-measured-result); (a) and the rubric are recorded as NOT MEASURED, not as passes |
| 8. Limitations documented | PASS | [E-02 §5](../../research/experiments/E-02.md#5-limitations) |
| 9. Decision impact documented | PASS (documented) | [E-02 §6](../../research/experiments/E-02.md#6-decision-impact): informs ADR-04 part 1 (#33) and ADR-01 (#30). Nothing is decided, so there is no decision-record entry |

- **Final interfaces and contracts:** none (an experiment). Re-usable on the research branch: `rules.json` (a JSON-Schema-like rule table read by GDScript and Java), the canonical `id|field=value` dump used to compare Godot and Java, and `run_e02.py`.
- **Known limitations / remaining work:** see [E-02 §5](../../research/experiments/E-02.md#5-limitations). Remaining: criterion (a) for both formats and the (c) readability rubric (team).
- **Blockers:** team inputs for AC 3 and AC 6: criterion (a) authoring times (a team member per format, ≤ 10 min per definition) and the (c) diff-readability rubric (3 members).
- **Decisions made during execution:** none on ADRs. Prototype choices: one definition per file; kind from the ID (JSON) or script class (`.tres`); `-999999` / `""` as "unset" defaults so a missing `.tres` field is detectable; a custom rules file instead of JSON Schema (no validator without a new dependency); `.tres` written by `ResourceSaver`. Deviation: the PR body links the issue with `Refs`, not with a closing keyword (owner limit in the authorization record).
- **Downstream implications:** #33 ADR-04: both formats pass (b), (c) counts, (d), (e). JSON is read identically by Godot and Java with a small reader; Godot's JSON parser is lenient and Godot-written JSON turns ints into floats. Resources: one-line diffs even when Godot saves, but Godot coerces wrong types silently, drops unknown fields, and Java needs a custom `.tres` reader. #30 ADR-01: options needing Java to read definitions can use either format; shared validation needs one rule source.
- **Next exact action:** team: run criterion (a) per [E-02 §4.5](../../research/experiments/E-02.md#45-how-the-team-can-run-criterion-a-and-the-rubric) for both formats and score the (c) rubric; record the results in E-02 §4 and on #17; then the owner decides on the issue state (accept, or waive AC 3 / AC 6).
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; docs/research/experiments/E-02.md; RESEARCH_AND_REFERENCE_PLAN §5.1 E-02

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-22 | Branch `research/17-p1-gd-e02` from `e65c457`: prototype and measurement run (`07e33cf`, 36/36 PASS). Report branch `docs/17-p1-gd-e02-report` from `e65c457`: E-02.md and this §M. Status BLOCKED on the team for AC 3 and AC 6; #17 stays open. |
