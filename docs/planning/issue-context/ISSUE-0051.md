<!-- issue-context
issue: 51
key: P2-RT-01
schema: 1
generated: 2026-11-20
-->
# Issue #51 — P2-RT-01: execution context

> Execution and handoff packet for [#51](https://github.com/TronkIshere/Luna-Dust/issues/51). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 51 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#51](https://github.com/TronkIshere/Luna-Dust/issues/51) |
| Title | [P2-RT-01] Prototype runtime packaging per ADR-05 (Windows and Linux builds) |
| Key | `P2-RT-01` |
| Phase | P2 — Core Foundations and First Vertical Slice ([plan](../phases/P2_FOUNDATIONS_AND_VERTICAL_SLICE.md)) |
| Workstream | Infrastructure and tooling |
| Type | implementation |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Playtesters must start the prototype without developer tooling, whatever runtime ADR-05 chose.
- **Expected result:** Reproducible prototype builds for Windows and Linux.
- **Contribution to the phase:** Client and rules foundations on contract v0, content pipeline v1, contract v1, first modifier hooks, and vertical slice 1 (IP-1). Architecture-neutral until ADR-01: implement only the branch matching the recorded ADR-01 decision.
- **Feeds:** [#52](ISSUE-0052.md) `P2-INT-01` (integration/acceptance checkpoint).

**Included**

- Build scripts producing a runnable package. Startup orchestration if a local process is used.

**Excluded**

- Installers, storefront packaging (P7)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P2:** Client and rules foundations on contract v0, content pipeline v1, contract v1, first modifier hooks, and vertical slice 1 (IP-1). Architecture-neutral until ADR-01: implement only the branch matching the recorded ADR-01 decision.
- Godot 4.x (latest stable at project start, pinned; edition per ADR-02), desktop first ([TECHNICAL_ARCHITECTURE §2](../../TECHNICAL_ARCHITECTURE.md)).
- `SceneRouter` autoload; a session abstraction with a local session (prototype/tests/simulator) and a remote session (Java backend); presentation code is identical for both.
- Event-driven presentation: presenters animate domain events from a queue and never compute outcomes. UI uses Control scenes and one shared Theme.
- Client language GDScript and/or C# is ADR-02; do not assume it before #31 is closed.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.
- **ADR-01 conditional branches:** this phase has per-option work ([PHASE_BREAKDOWN §6](../PHASE_BREAKDOWN.md), phase plan §2). Implement only the branch recorded in the ADR-01 decision (#30 context §M / ARCHITECTURE_DECISIONS_TO_RESOLVE.md).

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #34 `P1-ADR-05` Decide ADR-05 and ADR-09 (local) — Prototype runtime and local transport | Decision dependency | Recorded decisions for the prototype runtime and the local transport. | [ISSUE-0034.md](ISSUE-0034.md) | OPEN |
| #40 `P2-GD-01` Godot project foundation — structure, SceneRouter, autoload boundaries, session abstraction | Hard dependency | A Godot project skeleton that later systems plug into without restructuring. | [ISSUE-0040.md](ISSUE-0040.md) | OPEN |
| #45 `P2-RL-01` Authoritative rules layer foundation (location per ADR-01) — deterministic core, commands, events, state hashing | Hard dependency | The rules foundation that applies commands, emits domain events, and hashes state deterministically. | [ISSUE-0045.md](ISSUE-0045.md) | OPEN |

#### #34 `P1-ADR-05`

- **Why required:** A recorded decision fixes the direction this issue implements.
- **Outputs needed:** ADR-05 and ADR-09 (local) decisions recorded
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #34 is CLOSED with accepted evidence; [ISSUE-0034.md](ISSUE-0034.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #40 `P2-GD-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** game/ project skeleton; CI job running Godot tests and an export
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #40 is CLOSED with accepted evidence; [ISSUE-0040.md](ISSUE-0040.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #45 `P2-RL-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Rules module(s) per ADR-01 + tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #45 is CLOSED with accepted evidence; [ISSUE-0045.md](ISSUE-0045.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/` (Godot project: `assets/`, `scenes/`, `src/`).
- **Paths named by the issue:**
  - `docs/DEVELOPMENT_ENVIRONMENT.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-05, ADR-09 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-05 | Prototype runtime (with ADR-09 local transport) | [#34](ISSUE-0034.md) `P1-ADR-05` | OPEN | Upstream: must be closed **before** this issue starts (direct) |
| ADR-09 | Client-server transport (local in P1, online in P5) | [#34](ISSUE-0034.md) `P1-ADR-05` | OPEN | Upstream: must be closed **before** this issue starts (direct) |
| ADR-09 | Client-server transport (local in P1, online in P5) | [#79](ISSUE-0079.md) `P5-ADR-08` | OPEN | Not upstream: do not assume its outcome; keep the work neutral to it |

**Implementation is blocked until ADR-05, ADR-09 are decided.** Proposals in the docs are not approvals.

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Client/server contract (ADR-03): v0 from #32 `P1-ADR-03`, v1 from #48 `P2-RL-03`; changes only via a change note approved by client and rules owners (GITHUB_WORKFLOW §7).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 51 --json state,title` and `gh api repos/{owner}/{repo}/issues/51/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/51-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/51-p2-rt-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 51 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P2-RT-01] …" --body "Closes #51 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Build scripts + CI artifacts
- **Modify (documentation):** docs/DEVELOPMENT_ENVIRONMENT.md (build section).
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0051.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | CI produces Windows and Linux packages that start on a clean machine without a JDK/Godot install (verified on one clean VM per OS) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | Startup time and package size are measured and compared with the ADR-05/E-07 figures | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 3 | A runtime failure shows an error to the player (e.g., the local process failed to start) instead of hanging (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Error cases produce documented errors rather than silent failure (tests list them) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Contract compatibility verified (contract tests green) wherever a shared contract is touched | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Presentation tests: event order, skip/speed/interruption; state hash unchanged with effects/accessibility toggles.
- **Tests/measurements named by the AC:** CI produces Windows and Linux packages that start on a clean machine without a JDK/Godot install (verified on one clean VM per OS) · Startup time and package size are measured and compared with the ADR-05/E-07 figures · A runtime failure shows an error to the player (e.g., the local process failed to start) instead of hanging (test)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#34](ISSUE-0034.md) `P1-ADR-05` (OPEN), [#40](ISSUE-0040.md) `P2-GD-01` (OPEN), [#45](ISSUE-0045.md) `P2-RL-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** [#47](ISSUE-0047.md) `P2-RL-02`, [#42](ISSUE-0042.md) `P2-GD-03`
- **Integration point:** [#52](ISSUE-0052.md) `P2-INT-01`
- **Downstream consumers (wait for this issue):** [#52](ISSUE-0052.md) `P2-INT-01`
- **Readiness at generation:** NOT READY — 3 hard prerequisite(s) open: #34, #40, #45.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/DEVELOPMENT_ENVIRONMENT.md (build section)
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0051.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-24
- **Branch:** `codex/51-local-runtime-package`
- **PR:** [#210](https://github.com/TronkIshere/Luna-Dust/pull/210)
- **Last verified commit:** `d91177e` (PR head)
- **Merged commit:** `0ae5dfd5b595a0c9624fe77c9bfd0b98e898540b`
- **Work completed:** Native packaged runtime and lifecycle smoke passed on both platforms. Independent machines remain in #209.
- **Files changed:** —
- **Tests run and results:** [PR-head validation](https://github.com/TronkIshere/Luna-Dust/pull/210#issuecomment-7114611333); [merge receipt](https://github.com/TronkIshere/Luna-Dust/issues/51#issuecomment-7114636689), 5/5 local checks.
- **AC status:** Applicable criteria accepted. [Disposition and evidence](https://github.com/TronkIshere/Luna-Dust/pull/210#issuecomment-7114611333).
- **Final interfaces and contracts:** LocalRuntime manages bundled Java and private loopback readiness, health and shutdown.
- **Known limitations / remaining work:** —
- **Blockers:** —
- **Decisions made during execution:** —
- **Downstream implications:** —
- **Next exact action:** No action on the closed issue. Follow its downstream or open follow-up links.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0034.md, ISSUE-0040.md, ISSUE-0045.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
