<!-- issue-context
issue: 59
key: P3-INT-01
schema: 1
generated: 2026-11-20
-->
# Issue #59 — P3-INT-01: execution context

> Execution and handoff packet for [#59](https://github.com/TronkIshere/Luna-Dust/issues/59). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 59 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#59](https://github.com/TronkIshere/Luna-Dust/issues/59) |
| Title | [P3-INT-01] Integration — combat: characters + classes/skills + enemy AI + combat rules + combat presentation |
| Key | `P3-INT-01` |
| Phase | P3 — Core Gameplay Systems ([plan](../phases/P3_CORE_GAMEPLAY_SYSTEMS.md)) |
| Workstream | Integration |
| Type | integration |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Combat is complete only when generated characters with real skills fight AI enemies in the client.
- **Expected result:** Playable fights with any combination of the 4 classes against the prototype enemies.
- **Contribution to the phase:** Core-loop systems (GDD §1–§9) at prototype quality inside the continuously integrated slice (merged at least weekly); IP-2 complete loop.
- **Feeds:** [#70](ISSUE-0070.md) `P3-INT-03` (integration/acceptance checkpoint).

**Included**

- Wiring and fixing integration defects across the combat subsystems

**Excluded**

- Exploration and consequences (other integrations)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P3:** Core-loop systems (GDD §1–§9) at prototype quality inside the continuously integrated slice (merged at least weekly); IP-2 complete loop.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.
- **ADR-01 conditional branches:** this phase has per-option work ([PHASE_BREAKDOWN §6](../PHASE_BREAKDOWN.md), phase plan §2). Implement only the branch recorded in the ADR-01 decision (#30 context §M / ARCHITECTURE_DECISIONS_TO_RESOLVE.md).

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #55 `P3-RL-01` Combat rules complete — statuses, Last Breath and deathblow, retreat, surprise/advantage, displacement | Integration dependency | Full prototype combat rules with deterministic tests. | [ISSUE-0055.md](ISSUE-0055.md) | OPEN |
| #56 `P3-RL-02` Enemy AI in the authoritative rules layer — archetypes, utility scoring, committed intents, cruelty budget | Integration dependency | Enemy AI per GDD §6.6 with deterministic behaviour. | [ISSUE-0056.md](ISSUE-0056.md) | OPEN |
| #57 `P3-RL-03` Characters, generation, traits, Temperament, progression, 4 prototype classes, skills and basic equipment | Integration dependency | Characters can be generated, progressed and equipped, and all 4 classes have playable skills. | [ISSUE-0057.md](ISSUE-0057.md) | OPEN |
| #58 `P3-GD-01` Combat presentation and UI complete — intents, previews, statuses, Last Breath cues, retreat, feedback | Integration dependency | Every combat event type in contract v1+ has a presenter and UI representation. | [ISSUE-0058.md](ISSUE-0058.md) | OPEN |

#### #55 `P3-RL-01`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Combat rules + tests + contract additions via change note
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #55 is CLOSED with accepted evidence; [ISSUE-0055.md](ISSUE-0055.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #56 `P3-RL-02`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** AI module + tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #56 is CLOSED with accepted evidence; [ISSUE-0056.md](ISSUE-0056.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #57 `P3-RL-03`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Rules + content data + tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #57 is CLOSED with accepted evidence; [ISSUE-0057.md](ISSUE-0057.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #58 `P3-GD-01`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Presenters + UI + tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #58 is CLOSED with accepted evidence; [ISSUE-0058.md](ISSUE-0058.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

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

**Integration contract:** this issue combines the outputs of [#55](ISSUE-0055.md) `P3-RL-01`, [#56](ISSUE-0056.md) `P3-RL-02`, [#57](ISSUE-0057.md) `P3-RL-03`, [#58](ISSUE-0058.md) `P3-GD-01`. Two completed issues are not assumed compatible: list each upstream interface from its §M, verify data/event flow across each boundary, and if contracts conflict, fix the owning side via a change note — never patch around it inside the integration.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 59 --json state,title` and `gh api repos/{owner}/{repo}/issues/59/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/59-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c integration/59-p3-int-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Read §M ("Final interfaces and contracts") of **every** upstream context document in §D and list the interfaces being joined (§F).
7. Create the short-lived `integration/...` branch from `master` (all upstream PRs must already be merged).
8. Write the combined end-to-end tests first; then wire the components. Fix defects in the owning area via small PRs that reference this issue. Merge only when the combined AC pass on the integrated build.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 59 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P3-INT-01] …" --body "Closes #59 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Integrated combat build
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0059.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | 10 scripted party compositions complete fights in the client without errors (recorded) | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |
| 2 | Replays of those fights reproduce identical hashes | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Contract and conformance suites pass on the integrated build | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 4 | Integration tests exercise the combined system end-to-end (not only the individual components) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Contract compatibility between all upstream components verified on the integrated build | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |

## J. Test and validation strategy

- End-to-end tests of the combined system (not only the components).
- Contract compatibility between all upstream components on the integrated build.
- **Tests/measurements named by the AC:** Contract and conformance suites pass on the integrated build · Integration tests exercise the combined system end-to-end (not only the individual components)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#55](ISSUE-0055.md) `P3-RL-01` (OPEN), [#56](ISSUE-0056.md) `P3-RL-02` (OPEN), [#57](ISSUE-0057.md) `P3-RL-03` (OPEN), [#58](ISSUE-0058.md) `P3-GD-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#70](ISSUE-0070.md) `P3-INT-03`
- **Downstream consumers (wait for this issue):** [#63](ISSUE-0063.md) `P3-INT-02`, [#70](ISSUE-0070.md) `P3-INT-03`
- **Readiness at generation:** NOT READY — 4 hard prerequisite(s) open: #55, #56, #57, #58.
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0059.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-24
- **Branch:** `codex/59-p3-int-01`
- **PR:** [#222](https://github.com/TronkIshere/Luna-Dust/pull/222)
- **Last verified commit:** `07cd48c` (PR head)
- **Merged commit:** `0ed2ab69001c3c0bd20867ff9b9c8c37be2f95f5`
- **Work completed:** Connected the ranked Java authority, generated classes, AI, v2 session, four-rank Godot arena, combat controls, and package replay harness in the local branch.
- **Files changed:** Ranked session and encounter content, private loopback endpoint, Godot arena and HUD, v2 change note/schema, and tests and packaging scripts.
- **Tests run and results:** Java ranked authority and the Godot ranked combat component tests passed. Windows packaged Godot ran ten compositions (8 wins, 1 defeat, 1 retreat), all matching the bundled Java replays. A reordered trace was rejected. [Integration evidence](../phases/evidence/P3_59_RANKED_COMBAT.md).
- **AC status:** Accepted at closure. [Review and evidence](https://github.com/TronkIshere/Luna-Dust/pull/222#issuecomment-7129251971).
- **Final interfaces and contracts:** The local prototype uses the v2 ranked endpoint with ordered public party roles and authority-owned generation, previews and decisions. Previous v1 runtime and validation remain available.
- **Known limitations / remaining work:** Windows runtime execution verified. Linux export verified. #63 and #70 connect exploration transitions and the expedition loop.
- **Blockers:** None. The approval review recovered and the package verification completed.
- **Decisions made during execution:** —
- **Downstream implications:** #63 and #70 can consume the ranked combat flow. The current retreat endpoint completes the combat sandbox. Exploration will resolve return to the previous room.
- **Next exact action:** No action on the closed issue. Follow its downstream or open follow-up links.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0055.md, ISSUE-0056.md, ISSUE-0057.md, ISSUE-0058.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
