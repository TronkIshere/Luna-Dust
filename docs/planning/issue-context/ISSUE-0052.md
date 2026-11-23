<!-- issue-context
issue: 52
key: P2-INT-01
schema: 1
generated: 2026-11-20
-->
# Issue #52 — P2-INT-01: execution context

> Execution and handoff packet for [#52](https://github.com/TronkIshere/Luna-Dust/issues/52). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 52 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#52](https://github.com/TronkIshere/Luna-Dust/issues/52) |
| Title | [P2-INT-01] Integration IP-1 — Vertical slice 1 (client ↔ contract ↔ authoritative rules layer, one fight) |
| Key | `P2-INT-01` |
| Phase | P2 — Core Foundations and First Vertical Slice ([plan](../phases/P2_FOUNDATIONS_AND_VERTICAL_SLICE.md)) |
| Workstream | Integration |
| Type | integration |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Components that work alone are not a feature. IP-1 proves the chosen architecture end-to-end.
- **Expected result:** A playable slice: walk rooms, enter a fight, see intents, use a skill, watch resolved events animate, win or die.
- **Contribution to the phase:** Client and rules foundations on contract v0, content pipeline v1, contract v1, first modifier hooks, and vertical slice 1 (IP-1). Architecture-neutral until ADR-01: implement only the branch matching the recorded ADR-01 decision.
- **Feeds:** [#53](ISSUE-0053.md) `P2-QA-01` (integration/acceptance checkpoint).

**Included**

- Wiring exploration, combat presentation, UI and content to the rules layer via contract v1

**Excluded**

- New features. Fixes go to the owning issue's area via small PRs referenced here.

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P2:** Client and rules foundations on contract v0, content pipeline v1, contract v1, first modifier hooks, and vertical slice 1 (IP-1). Architecture-neutral until ADR-01: implement only the branch matching the recorded ADR-01 decision.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.
- **ADR-01 conditional branches:** this phase has per-option work ([PHASE_BREAKDOWN §6](../PHASE_BREAKDOWN.md), phase plan §2). Implement only the branch recorded in the ADR-01 decision (#30 context §M / ARCHITECTURE_DECISIONS_TO_RESOLVE.md).

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #41 `P2-GD-02` Rendering and top-down exploration foundation — pixel-perfect camera, rooms, lighting, movement, transitions | Integration dependency | A player can walk through a fixed sequence of rooms with correct pixel scaling and lighting. | [ISSUE-0041.md](ISSUE-0041.md) | OPEN |
| #42 `P2-GD-03` Presentation event queue and combat presentation foundation (replay resolved events) | Integration dependency | A reusable queue that plays domain events in order, awaits presenter completion, and supports fast-forward and skip. | [ISSUE-0042.md](ISSUE-0042.md) | OPEN |
| #43 `P2-GD-04` UI foundation — theme, screen stack, HUD and combat UI skeleton (intents, skill bar, previews) | Integration dependency | A UI layer showing HUD and combat UI from session state and previews. | [ISSUE-0043.md](ISSUE-0043.md) | OPEN |
| #44 `P2-ART-01` Art and VFX pipeline — palette, import pipeline, naming, sprite scales, first animation sets | Integration dependency | A documented pipeline and the first character and enemy animation sets imported into Godot. | [ISSUE-0044.md](ISSUE-0044.md) | OPEN |
| #46 `P2-DATA-01` Content pipeline v1 — format per ADR-04, schemas, validation, loading on both sides | Integration dependency | Schemas, a validator, and loaders for characters, enemies, skills, statuses and rooms. | [ISSUE-0046.md](ISSUE-0046.md) | OPEN |
| #47 `P2-RL-02` Combat skeleton in the authoritative rules layer — ranks, initiative, one skill, intents, damage, death | Integration dependency | A minimal combat in the rules layer producing contract events and previews. | [ISSUE-0047.md](ISSUE-0047.md) | OPEN |
| #48 `P2-RL-03` Contract v1 and contract tests on both sides (plus conformance tests if ADR-01 = B) | Integration dependency | Contract v1 with automated contract tests in both CI pipelines. | [ISSUE-0048.md](ISSUE-0048.md) | OPEN |
| #51 `P2-RT-01` Prototype runtime packaging per ADR-05 (Windows and Linux builds) | Integration dependency | Reproducible prototype builds for Windows and Linux. | [ISSUE-0051.md](ISSUE-0051.md) | OPEN |

#### #41 `P2-GD-02`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Room scene, camera, movement, transition flow
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #41 is CLOSED with accepted evidence; [ISSUE-0041.md](ISSUE-0041.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #42 `P2-GD-03`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Event queue module + feedback components + tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #42 is CLOSED with accepted evidence; [ISSUE-0042.md](ISSUE-0042.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #43 `P2-GD-04`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** UI scenes + binding to session state
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #43 is CLOSED with accepted evidence; [ISSUE-0043.md](ISSUE-0043.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #44 `P2-ART-01`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** docs/ART_PIPELINE.md; Imported assets for the slice
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #44 is CLOSED with accepted evidence; [ISSUE-0044.md](ISSUE-0044.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #46 `P2-DATA-01`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** content/ structure, schemas, validator tool, CI job
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #46 is CLOSED with accepted evidence; [ISSUE-0046.md](ISSUE-0046.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #47 `P2-RL-02`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Combat skeleton + unit tests per formula
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #47 is CLOSED with accepted evidence; [ISSUE-0047.md](ISSUE-0047.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #48 `P2-RL-03`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** contracts/v1 + tests + change note
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #48 is CLOSED with accepted evidence; [ISSUE-0048.md](ISSUE-0048.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #51 `P2-RT-01`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Build scripts + CI artifacts
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #51 is CLOSED with accepted evidence; [ISSUE-0051.md](ISSUE-0051.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-01 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |

**Implementation is blocked until ADR-01 is decided.** Proposals in the docs are not approvals.

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Client/server contract (ADR-03): v0 from #32 `P1-ADR-03`, v1 from #48 `P2-RL-03`; changes only via a change note approved by client and rules owners (GITHUB_WORKFLOW §7).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.

**Integration contract:** this issue combines the outputs of [#41](ISSUE-0041.md) `P2-GD-02`, [#42](ISSUE-0042.md) `P2-GD-03`, [#43](ISSUE-0043.md) `P2-GD-04`, [#44](ISSUE-0044.md) `P2-ART-01`, [#46](ISSUE-0046.md) `P2-DATA-01`, [#47](ISSUE-0047.md) `P2-RL-02`, [#48](ISSUE-0048.md) `P2-RL-03`, [#51](ISSUE-0051.md) `P2-RT-01`. Two completed issues are not assumed compatible: list each upstream interface from its §M, verify data/event flow across each boundary, and if contracts conflict, fix the owning side via a change note — never patch around it inside the integration.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 52 --json state,title` and `gh api repos/{owner}/{repo}/issues/52/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/52-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c integration/52-p2-int-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Read §M ("Final interfaces and contracts") of **every** upstream context document in §D and list the interfaces being joined (§F).
7. Create the short-lived `integration/...` branch from `master` (all upstream PRs must already be merged).
8. Write the combined end-to-end tests first; then wire the components. Fix defects in the owning area via small PRs that reference this issue. Merge only when the combined AC pass on the integrated build.
9. Issue guidance: Branch integration/<issue-number>-vertical-slice-1. Short-lived. Merge only when the combined AC pass.
10. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 52 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
11. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P2-INT-01] …" --body "Closes #52 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Integrated slice build
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0052.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | A full run (rooms → fight → win, and rooms → fight → loss) works in the packaged build on Windows and Linux (recordings attached) | Recorded run of the stated scenario | Video/recording link in the issue or PR | The recording shows the full scenario as worded, without cuts at the critical step |
| 2 | The command log of that run replays to the identical state hash | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Contract tests and (option B) conformance tests pass on the integrated build | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 4 | Integration tests exercise the combined system end-to-end (not only the individual components) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Contract compatibility between all upstream components verified on the integrated build | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |

## J. Test and validation strategy

- End-to-end tests of the combined system (not only the components).
- Contract compatibility between all upstream components on the integrated build.
- **Tests/measurements named by the AC:** The command log of that run replays to the identical state hash · Contract tests and (option B) conformance tests pass on the integrated build · Integration tests exercise the combined system end-to-end (not only the individual components)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#41](ISSUE-0041.md) `P2-GD-02` (OPEN), [#42](ISSUE-0042.md) `P2-GD-03` (OPEN), [#43](ISSUE-0043.md) `P2-GD-04` (OPEN), [#44](ISSUE-0044.md) `P2-ART-01` (OPEN), [#46](ISSUE-0046.md) `P2-DATA-01` (OPEN), [#47](ISSUE-0047.md) `P2-RL-02` (OPEN), [#48](ISSUE-0048.md) `P2-RL-03` (OPEN), [#51](ISSUE-0051.md) `P2-RT-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#53](ISSUE-0053.md) `P2-QA-01`
- **Downstream consumers (wait for this issue):** [#53](ISSUE-0053.md) `P2-QA-01`
- **Readiness at generation:** NOT READY — 8 hard prerequisite(s) open: #41, #42, #43, #44, #46, #47, #48, #51.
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
- [ ] Merging the upstream PRs alone does NOT satisfy this issue. The combined AC above must pass on the integrated build.
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0052.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-24
- **Branch:** `integration/52-vertical-slice-1`
- **PR:** [#211](https://github.com/TronkIshere/Luna-Dust/pull/211)
- **Last verified commit:** `a1b9503` (PR head)
- **Merged commit:** `80429a5edda6b4ef83f1fe2cecc9c884443877f5`
- **Work completed:** Packaged Windows and Linux win/loss runs and all four ordered replays passed.
- **Files changed:** —
- **Tests run and results:** [PR-head validation](https://github.com/TronkIshere/Luna-Dust/pull/211#issuecomment-7114891528); [merge receipt](https://github.com/TronkIshere/Luna-Dust/issues/52#issuecomment-7114915189), 5/5 local checks.
- **AC status:** Applicable criteria accepted. [Disposition and evidence](https://github.com/TronkIshere/Luna-Dust/pull/211#issuecomment-7114891528).
- **Final interfaces and contracts:** The Windows and Linux packages execute the full session through contract v1 and record authority replay traces.
- **Known limitations / remaining work:** —
- **Blockers:** —
- **Decisions made during execution:** —
- **Downstream implications:** —
- **Next exact action:** No action on the closed issue. Follow its downstream or open follow-up links.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0041.md, ISSUE-0042.md, ISSUE-0043.md, ISSUE-0044.md, ISSUE-0046.md, ISSUE-0047.md, ISSUE-0048.md, ISSUE-0051.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
