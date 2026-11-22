<!-- issue-context
issue: 20
key: P1-GD-E05
schema: 1
generated: 2026-11-20
-->
# Issue #20 — P1-GD-E05: execution context

> Execution and handoff packet for [#20](https://github.com/TronkIshere/Luna-Dust/issues/20). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 20 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#20](https://github.com/TronkIshere/Luna-Dust/issues/20) |
| Title | [P1-GD-E05] Experiment E-05 — Intent, status and Unreliable Interface representation |
| Key | `P1-GD-E05` |
| Phase | P1 — Research and Technical Spikes ([plan](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md)) |
| Workstream | Godot client |
| Type | experiment |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The client must render distorted intents (GDD §8.4) without receiving the truth. This shapes the contract (ADR-03).
- **Expected result:** A schema draft and rendering prototype for intents, statuses and one distortion.
- **Contribution to the phase:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- **Feeds:** [#32](ISSUE-0032.md) `P1-ADR-03` (integration/acceptance checkpoint).

**Included**

- 3 statuses (DoT, stun, mark), 2 intent types, 1 distortion

**Excluded**

- The full status catalogue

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

- [docs/GAME_DESIGN_DOCUMENT.md](../../GAME_DESIGN_DOCUMENT.md) — §8.4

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
  - `docs/research/experiments/E-05.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-01, ADR-02, ADR-03 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | OPEN | Not upstream: do not assume its outcome; keep the work neutral to it |
| ADR-02 | Godot client language(s): GDScript / C# | [#31](ISSUE-0031.md) `P1-ADR-02` | OPEN | Not upstream: do not assume its outcome; keep the work neutral to it |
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
2. Verify readiness on GitHub: `gh issue view 20 --json state,title` and `gh api repos/{owner}/{repo}/issues/20/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/20-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c research/20-p1-gd-e05 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the agreed criteria for this experiment (P1: #8 `P1-PLN-01`; otherwise the AC here). Do not start implementation before they are agreed.
7. Build the disposable prototype on the `research/...` branch. Record time spent.
8. Measure against the criteria and write the six-field report (question, scope, criteria, measured result, limitations, decision impact) via a docs PR. Prototype code is not merged into production paths.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 20 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P1-GD-E05] …" --body "Closes #20 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/GAME_DESIGN_DOCUMENT.md`.
- **Create / deliver:** Schema draft and prototype; Report docs/research/experiments/E-05.md (paths: `docs/research/experiments/E-05.md`)
- **Modify (documentation):** docs/research/experiments/E-05.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0020.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; production paths (`game/`, `server/`, `content/`, `contracts/`): prototypes stay on the research branch; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The schema draft covers intents, statuses and the distortion flag | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | A test shows that client-visible data never contains the hidden true intent when distorted | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | The client renders the distortion without special-case logic (code reference linked) | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 4 | Prototype completed within the stated scope (branch/commit linked) | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 5 | All test cases defined by the agreed criteria (P1-PLN-01 or this issue) executed | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Measured results recorded in the report against the agreed criteria | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 7 | Limitations documented in the report | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 8 | Decision impact documented: which ADR/decision it informs and how | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- The test cases defined by the agreed criteria, plus the measurements; results recorded in the report.
- Presentation tests: event order, skip/speed/interruption; state hash unchanged with effects/accessibility toggles.
- **Tests/measurements named by the AC:** A test shows that client-visible data never contains the hidden true intent when distorted · All test cases defined by the agreed criteria (P1-PLN-01 or this issue) executed
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#8](ISSUE-0008.md) `P1-PLN-01` (OPEN)
- **Soft dependencies:** [#11](ISSUE-0011.md) `P1-GD-R2`
- **Can run in parallel with:** [#16](ISSUE-0016.md) `P1-GD-E01`, [#17](ISSUE-0017.md) `P1-GD-E02`, [#18](ISSUE-0018.md) `P1-GD-E03`
- **Integration point:** [#32](ISSUE-0032.md) `P1-ADR-03`
- **Downstream consumers (wait for this issue):** [#32](ISSUE-0032.md) `P1-ADR-03`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #8.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/research/experiments/E-05.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Experiment report contains all six fields: question, scope, pre-agreed criteria, measured result, limitations, decision impact
- [ ] Prototype code stays on its research branch and is not merged into production paths unless deliberately promoted via a separate issue
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0020.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Status detail:** reviewed in an `AI-assisted review (Claude)` PR comment on [#165](https://github.com/TronkIshere/Luna-Dust/pull/165) and squash-merged under the owner's P1 batch authorization ([#39 comment](https://github.com/TronkIshere/Luna-Dust/issues/39#issuecomment-7078644441)); it is not a GitHub approving review.
- **Started:** 2026-11-22 (#8 closed; batch authorization [#39 comment](https://github.com/TronkIshere/Luna-Dust/issues/39#issuecomment-7078644441))
- **Branch:** prototype `research/20-p1-gd-e05` (from `758466b`; never merged, kept until the phase gate). Report `docs/20-p1-gd-e05-report` (from `758466b`)
- **PR:** [#165](https://github.com/TronkIshere/Luna-Dust/pull/165) (report, `Closes #20`)
- **Last verified commit:** `758466b` (`origin/master` when both branches were created); prototype head [`e058ccd`](https://github.com/TronkIshere/Luna-Dust/tree/e058ccd964788370ddb681bef329cd2380a509ae/prototypes/e05)
- **Merged commit:** the squash commit of the report PR, which contains this record. A commit cannot contain its own SHA, so the SHA is in the #20 closing comment. Prototype: not merged, by design
- **Work completed:** prototype `prototypes/e05/` on the research branch: a JDK-only Java 25 producer that holds the truth and writes a client stream and a server-only stream per seed; a closed JSON Schema DRAFT for client payloads; a Python hidden-truth scan with two negative controls; a Godot 4.7.2 headless renderer with no conditionals; the driver `run_e05.py`. The six-field report [docs/research/experiments/E-05.md](../../research/experiments/E-05.md), with the schema DRAFT in its §2.1.
- **Files changed:** this PR: `docs/research/experiments/E-05.md` (new), this §M. Research branch only: `prototypes/e05/**`.
- **Tests run and results:** `python prototypes/e05/run_e05.py` on the research branch: 15/15 checks PASS, 200 seeds, 25 352 client payloads, 0 leaks, 4 300 turns with the distortion active ([log](https://github.com/TronkIshere/Luna-Dust/blob/e058ccd964788370ddb681bef329cd2380a509ae/prototypes/e05/results/e05_results.txt)); `python scripts/ci/validate_local.py` (strict, no `--defer-godot`) 5/5 PASS and `python scripts/planning/issue_context.py check --issue 20` 0 errors, outputs in the PR.
- **AC status:** 8/8 with evidence

| AC | Status | Evidence |
|---|---|---|
| 1. Schema draft covers intents, statuses and the distortion flag | PASS | [E-05 §2.1](../../research/experiments/E-05.md#21-schema-draft-input-to-adr-03-not-a-contract): `presented_intent`, `presented_status`, `round_view.frame`; file [`e05_client_payload.draft.schema.json`](https://github.com/TronkIshere/Luna-Dust/blob/e058ccd964788370ddb681bef329cd2380a509ae/prototypes/e05/schema/e05_client_payload.draft.schema.json) |
| 2. A test shows client-visible data never contains the hidden true intent when distorted | PASS | `e05_scan.py`, run by `run_e05.py` checks "scan: 0 leaks over all client payloads" and "seeded leak 'field' / 'per_viewer' detected": 25 352 payloads, 882 distorted intents, 0 leaks; the controls' 3 656 and 219 leaks are caught ([E-05 §4.2](../../research/experiments/E-05.md#42-hidden-truth-scan-criterion-b-ac-2)). "CI" means the recorded local run (GITHUB_WORKFLOW §5.2) |
| 3. Client renders the distortion without special-case logic (code reference) | PASS | [`e05_render.gd` at `e058ccd`](https://github.com/TronkIshere/Luna-Dust/blob/e058ccd964788370ddb681bef329cd2380a509ae/prototypes/e05/godot/e05_render.gd): 0 conditionals; pair test identical ([E-05 §4.3](../../research/experiments/E-05.md#43-one-render-path-criterion-c-ac-3)) |
| 4. Prototype within scope (branch/commit linked) | PASS | [`research/20-p1-gd-e05`](https://github.com/TronkIshere/Luna-Dust/tree/research/20-p1-gd-e05/prototypes/e05) at `e058ccd`; scope table [E-05 §2](../../research/experiments/E-05.md#2-scope-hard-limit-as-built) |
| 5. All test cases of the agreed criteria executed | PASS | (a), (b), (c) all executed by `run_e05.py`, 15/15 PASS ([log](https://github.com/TronkIshere/Luna-Dust/blob/e058ccd964788370ddb681bef329cd2380a509ae/prototypes/e05/results/e05_results.txt)) |
| 6. Measured results recorded against the agreed criteria | PASS | [E-05 §4](../../research/experiments/E-05.md#4-measured-result): (a) PASS, (b) 0 leaks over 4 300 turns (threshold ≥ 100 turns, 0 leaks), (c) 0 conditionals |
| 7. Limitations documented | PASS | [E-05 §5](../../research/experiments/E-05.md#5-limitations) |
| 8. Decision impact documented | PASS (documented) | [E-05 §6](../../research/experiments/E-05.md#6-decision-impact): informs ADR-03 (#32), note for ADR-01 (#30). Nothing is decided, so there is no decision-record entry (as for E-02) |

- **Final interfaces and contracts:** none (an experiment). The schema in [E-05 §2.1](../../research/experiments/E-05.md#21-schema-draft-input-to-adr-03-not-a-contract) is a DRAFT input to ADR-03, not a contract: closed objects; `presented_intent` {`enemy_id`, `intent_type`, `skill_id`, `target_id`} with no truth fields; view-level `round_view.frame` (`normal` | `fractured`) as the distortion flag; `presented_status` projected through `StatusDef.visibility`. Re-usable on the research branch: `e05_scan.py` (leak scan and minimal schema validator).
- **Known limitations / remaining work:** see [E-05 §5](../../research/experiments/E-05.md#5-limitations): one distortion, Fraying only; a structural scan with no side-channel or statistical-inference check; headless render only; accessibility toggle not built.
- **Blockers:** none
- **Decisions made during execution:** none on ADRs. Prototype choices: a Java producer (a process boundary; it does not prejudge ADR-01, E-05 §2); one presented intent per enemy per round; selected character = first party member in turn order; a separate RNG stream for the distortion; 50 % distortion rate; no Deathblow roll.
- **Downstream implications:** #32 ADR-03: candidate payload shapes in E-05 §2.1; per-round vs per-character presented intents must be settled first (F-1: per-viewer views leaked 219 times); the accessibility toggle is a producer-side view option (F-3). #30 ADR-01: hidden intents need the truth outside the client process; under option B it would be readable in the client (E-05 §6). GDD owner: F-1 and F-3 are design questions.
- **Next exact action:** none for #20. Consumer: #32 reads E-05 §2.1 and §6.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; docs/research/experiments/E-05.md; RESEARCH_AND_REFERENCE_PLAN §5.1 E-05

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-22 | Branch `research/20-p1-gd-e05` from `758466b`: prototype and measurement run (`e058ccd`, 15/15 PASS, 0 leaks). Report branch `docs/20-p1-gd-e05-report` from `758466b`: E-05.md and this §M. AI-assisted review, squash-merge, #20 closed and #32 notified. |
