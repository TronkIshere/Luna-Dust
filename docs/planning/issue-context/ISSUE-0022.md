<!-- issue-context
issue: 22
key: P1-RB-E07
schema: 1
generated: 2026-11-20
-->
# Issue #22 — P1-RB-E07: execution context

> Execution and handoff packet for [#22](https://github.com/TronkIshere/Luna-Dust/issues/22). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 22 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#22](https://github.com/TronkIshere/Luna-Dust/issues/22) |
| Title | [P1-RB-E07] Experiment E-07 — Comparative rules-boundary experiment (Java-authoritative vs. Godot logic with Java validation) |
| Key | `P1-RB-E07` |
| Phase | P1 — Research and Technical Spikes ([plan](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md)) |
| Workstream | Rules boundary |
| Type | experiment |
| Estimate | L (≤ 3 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** ADR-01 is open. Evidence must compare architectures on the same rules with criteria fixed in advance (RESEARCH_AND_REFERENCE_PLAN §5.2).
- **Expected result:** Measured comparison of option A (Java-authoritative rules, thin Godot client) and option B (Godot gameplay logic with Java authoritative validation via shared specification and conformance tests), plus any other option supported by research.
- **Contribution to the phase:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- **Feeds:** [#30](ISSUE-0030.md) `P1-ADR-01` (integration/acceptance checkpoint).

**Included**

- The same damage formula and the same status test cases (Bleed tick, Stun skip, a crit, a death check) in both options
- Measurements: packaging size, startup time, local round-trip latency p95, iteration speed (data/logic), conformance across ≥ 200 generated vectors, change effort for one new status, debuggability
- A security note: can a modified client force an outcome under each option?

**Excluded**

- Recommending an option before measurements exist
- Production code

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P1:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- Authoritative rules layer: pure and deterministic (no I/O, no clock), integer math only, in-house PRNG, per-action seeding `hash(expeditionSeed, seq)`; the exact PRNG and rounding rules come from ADR-07 part 1 ([TECHNICAL_ARCHITECTURE §3](../../TECHNICAL_ARCHITECTURE.md)).
- Illustrative interface: `create(setup, seed, content, activeModifiers)`, `apply(state, command) -> (newState, domainEvents)`, `settle(finalState)`.
- Where the rules execute is ADR-01. The Java backend is the final authority for persistent and economic outcomes (C-6, C-13). Under option B a shared specification and conformance vectors are mandatory.
- Rules never depend on presentation; animation, speed, skip and accessibility settings never change the state hash.
- Expeditions record `rules_version` and `content_version` and finish on the versions they started with.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/planning/RESEARCH_AND_REFERENCE_PLAN.md](../RESEARCH_AND_REFERENCE_PLAN.md) — §5.2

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
- [#17](ISSUE-0017.md) `P1-GD-E02` — The same definitions authored in both formats and evaluated against the agreed criteria. (state at generation: OPEN)
- [#13](ISSUE-0013.md) `P1-BE-R4` — A research note covering server architecture, auth, persistence, transactions, idempotency, deduplication, recovery, ledgers, security and Godot ↔ Java HTTP patterns. (state at generation: OPEN)

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** rules module (location per ADR-01: a Java module under `server/`, Godot scripts under `game/`, or both); `tools/sim/` (simulator, P3).
- **Paths named by the issue:**
  - `docs/research/experiments/E-07.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-01, ADR-03, ADR-07 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | OPEN | Downstream: this issue provides evidence for it |
| ADR-03 | Client/server contract: commands, events, state, previews (v0 in P1, then change notes) | [#32](ISSUE-0032.md) `P1-ADR-03` | OPEN | Downstream: this issue provides evidence for it |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#35](ISSUE-0035.md) `P1-ADR-07` | OPEN | Not upstream: do not assume its outcome; keep the work neutral to it |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#80](ISSUE-0080.md) `P5-ADR-06` | OPEN | Downstream: this issue provides evidence for it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Client/server contract (ADR-03): v0 from #32 `P1-ADR-03`, v1 from #48 `P2-RL-03`; changes only via a change note approved by client and rules owners (GITHUB_WORKFLOW §7).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 22 --json state,title` and `gh api repos/{owner}/{repo}/issues/22/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/22-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c research/22-p1-rb-e07 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the agreed criteria for this experiment (P1: #8 `P1-PLN-01`; otherwise the AC here). Do not start implementation before they are agreed.
7. Build the disposable prototype on the `research/...` branch. Record time spent.
8. Measure against the criteria and write the six-field report (question, scope, criteria, measured result, limitations, decision impact) via a docs PR. Prototype code is not merged into production paths.
9. Issue guidance: Give both options equal effort. Record time spent per option.
10. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 22 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
11. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P1-RB-E07] …" --body "Closes #22 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/planning/RESEARCH_AND_REFERENCE_PLAN.md`.
- **Create / deliver:** Two prototypes on research/ branches; Report docs/research/experiments/E-07.md with a measurement table against the agreed thresholds (paths: `docs/research/experiments/E-07.md`)
- **Modify (documentation):** docs/research/experiments/E-07.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0022.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; production paths (`game/`, `server/`, `content/`, `contracts/`): prototypes stay on the research branch; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Both options pass the same test cases (results attached) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | Every agreed metric is measured for each option and compared with its threshold | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 3 | Time spent per option is recorded to show comparable effort | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | The security note covers tampered-client scenarios for each option | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 5 | Prototype completed within the stated scope (branch/commit linked) | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 6 | All test cases defined by the agreed criteria (P1-PLN-01 or this issue) executed | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 7 | Measured results recorded in the report against the agreed criteria | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 8 | Limitations documented in the report | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 9 | Decision impact documented: which ADR/decision it informs and how | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- The test cases defined by the agreed criteria, plus the measurements; results recorded in the report.
- Golden replays (same seed + command log → identical state hash) on Windows and Linux.
- Determinism and property (invariant) tests; under ADR-01 option B, conformance vectors for every new rule.
- **Tests/measurements named by the AC:** Both options pass the same test cases (results attached) · Every agreed metric is measured for each option and compared with its threshold · All test cases defined by the agreed criteria (P1-PLN-01 or this issue) executed
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#8](ISSUE-0008.md) `P1-PLN-01` (OPEN)
- **Soft dependencies:** [#18](ISSUE-0018.md) `P1-GD-E03`, [#17](ISSUE-0017.md) `P1-GD-E02`, [#13](ISSUE-0013.md) `P1-BE-R4`
- **Can run in parallel with:** [#25](ISSUE-0025.md) `P1-BE-E10`, [#27](ISSUE-0027.md) `P1-SOL-E12`
- **Integration point:** [#30](ISSUE-0030.md) `P1-ADR-01`
- **Downstream consumers (wait for this issue):** [#30](ISSUE-0030.md) `P1-ADR-01`, [#34](ISSUE-0034.md) `P1-ADR-05`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #8.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/research/experiments/E-07.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Experiment report contains all six fields: question, scope, pre-agreed criteria, measured result, limitations, decision impact
- [ ] Prototype code stays on its research branch and is not merged into production paths unless deliberately promoted via a separate issue
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0022.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** BLOCKED
- **Status note:** report PR merged under the owner's batch authorization for #22, #19 and #15 ([#39 comment](https://github.com/TronkIshere/Luna-Dust/issues/39#issuecomment-7080589651)); the PR review is an `AI-assisted review (Claude)` comment, not a GitHub approving review. The debuggability criterion needs the 3 developers and is PENDING, so AC 2 and AC 6 are open; AC 3 (equal effort) and AC 9 (decision record) need the owner. #22 stays OPEN for the owner (authorization limit).
- **Started:** 2026-11-22 (#8 closed on GitHub; soft prerequisites #13, #17 and #18 closed)
- **Branch:** prototype `research/22-p1-rb-e07` (from `3599ab6`; never merged, kept until the phase gate). Report `docs/22-p1-rb-e07-report` (from `8ef5eb9`)
- **PR:** the report PR (`Refs #22`), linked from the #22 comments
- **Last verified commit:** `3599ab6` (`origin/master` when the research branch was created); prototype head [`5e4af6c`](https://github.com/TronkIshere/Luna-Dust/tree/5e4af6c11676b7615db7d2301293c3ab561810da/prototypes/e07) (options at `da240ad`, change effort `eb33ebd`, `e8cc971`, `4696e22`)
- **Merged commit:** the squash commit of the report PR, which contains this record; a commit cannot contain its own SHA, so it is recorded in a comment on #22 after the merge. Prototype: not merged, by design
- **Work completed:** prototype `prototypes/e07/` on the research branch: shared spec (`shared/SPEC.md`), 12 named cases, 500 generated vectors and a golden combat; option A (Java 25 rules behind a loopback `jdk.httpserver`, Godot thin client, `jlink` runtime, Windows + Linux packages); option B (GDScript rules in Godot, Java validator that re-executes settlement claims); a Godot-only baseline; the driver `run_e07.py` + `run_e07_b.py`; Weaken added to both options for change effort; a seeded-bug extra run for B. The six-field report [E-07](../../research/experiments/E-07.md).
- **Files changed:** this PR: `docs/research/experiments/E-07.md` (new), this §M. Research branch only: `prototypes/e07/**` (build outputs and the 1.16 MB `vectors.json` not committed).
- **Tests run and results:** `python prototypes/e07/run_e07.py build package cases vectors replay latency startup iterate linux security` at `da240ad` on AM-1: 12/12 named cases PASS in A (packaged Godot client → Java), B GDScript and B Java; conformance 500/500 vectors (24 495 commands); golden replay 10/10 identical (`6d22c951`) per implementation on Windows and WSL2 Linux; all threshold rows in [E-07 §4.1](../../research/experiments/E-07.md#41-results-table). Weaken: 2/2 + 12/12 cases per option, 200/200 Weaken vectors (B). On this branch: `python scripts/ci/validate_local.py` (strict, no `--defer-godot`) and `python scripts/planning/issue_context.py check --issue 22`, outputs in the PR.
- **AC status:** 5/9 with evidence; AC 2 and AC 6 PENDING (debuggability rubric, 3 developers); AC 3 recorded but the 20 % equal-effort limit is not met (LIMITATION, owner to judge); AC 9 documented, decision-record entry PENDING (owner, #30/#34).

| AC | Status | Evidence / what is needed |
|---|---|---|
| 1. Both options pass the same test cases | PASS | [E-07 §4.1](../../research/experiments/E-07.md#41-results-table): 12/12 in A, B GDScript, B Java (recorded local run; "CI" means GITHUB_WORKFLOW §5.2) |
| 2. Every agreed metric measured per option vs. threshold | **PENDING** | 7 of 8 rows measured ([§4.1](../../research/experiments/E-07.md#41-results-table)); debuggability needs the 3 developers ([§4.7](../../research/experiments/E-07.md#47-debuggability-pending-needs-the-3-developers)) |
| 3. Time per option recorded to show comparable effort | **NOT MET as worded** | Recorded ([§4.6](../../research/experiments/E-07.md#46-time-per-option-equal-effort-rule)): A 9.06, B 3.23 min, 64.3 % > 20 %: LIMITATION; extra time-boxed run for B done (P1 plan §8). Owner to judge |
| 4. Security note covers tampered-client scenarios per option | PASS | [E-07 §4.8](../../research/experiments/E-07.md#48-security-note-can-a-modified-client-force-an-outcome) |
| 5. Prototype within scope (branch/commit linked) | PASS | `research/22-p1-rb-e07` @ `5e4af6c`; [E-07 §2](../../research/experiments/E-07.md#2-scope-hard-limit-as-built) |
| 6. All agreed test cases executed | **PENDING** | cases, vectors, replays, measurements executed; the debuggability stepping session needs the 3 developers |
| 7. Measured results recorded against the criteria | PASS | [E-07 §4.1](../../research/experiments/E-07.md#41-results-table); debuggability recorded as PENDING, not as a pass |
| 8. Limitations documented | PASS | [E-07 §5](../../research/experiments/E-07.md#5-limitations) |
| 9. Decision impact documented | **Documented; decision record PENDING** | [E-07 §6](../../research/experiments/E-07.md#6-decision-impact) (ADR-01, ADR-02, ADR-05, ADR-07; no recommendation). The dated decision-record entry with the owner's approval belongs to #30 and #34 |

- **Final interfaces and contracts:** none (an experiment). Re-usable on the research branch only: `shared/SPEC.md` (prototype rules text, not ADR-07), the conformance driver (`id|events|hash` per vector) and the settlement-claim format `{setup, commands, claimed_hash}`. Inputs to ADR-01/ADR-03, not a contract.
- **Known limitations / remaining work:** see [E-07 §5](../../research/experiments/E-07.md#5-limitations). Remaining: the debuggability rubric by the 3 developers (AC 2, AC 6); the owner's judgement on the equal-effort LIMITATION (AC 3) and the decision record in #30/#34 (AC 9).
- **Blockers:** the debuggability criterion needs the 3 team developers (the team is not yet recorded, #1 OQ-32); AC 3 and AC 9 need the Project Owner.
- **Decisions made during execution:** none on ADRs. Prototype choices: xorshift32 + FNV-1a, JSON over loopback HTTP with `jdk.httpserver`, `jlink` with `java.base,jdk.httpserver`, B's validator re-executes the whole command log. Option C not built (no supporting research). Deviation: the PR uses `Refs #22`, not `Closes #22` (AC 2, 3, 6, 9 open).
- **Downstream implications:** #30 ADR-01 and #34 ADR-05: measured values in E-07 §4.1 (no recommendation); under any option the server must own setup and seed; under B the validator must use the server's stored setup, and the client can predict its own rolls. #32 ADR-03: the prototype command is `{skill, target}` and events are strings; no contract proposed. #35 ADR-07: Java and GDScript agreed bit for bit with explicit 32-bit masking. #31 ADR-02: typed GDScript was sufficient for the rules copy.
- **Next exact action:** the 3 developers each step through the seeded failing case (E-07 §4.7) in both options and post a 1–5 score per option on #22; record the means in E-07 §4.7 and this §M; the owner judges AC 3 and decides on closing #22.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this §M; docs/research/experiments/E-07.md; RESEARCH_AND_REFERENCE_PLAN §5.2 E-07

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-22 | Prototype built and measured on `research/22-p1-rb-e07` (a first session stopped mid-way; resumed from its untracked work, which was kept); report E-07 and this §M via the docs PR; debuggability PENDING, status BLOCKED |
