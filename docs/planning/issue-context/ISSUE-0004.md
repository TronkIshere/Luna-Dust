<!-- issue-context
issue: 4
key: P0-ENV-02
schema: 1
generated: 2026-11-20
-->
# Issue #4 — P0-ENV-02: execution context

> Execution and handoff packet for [#4](https://github.com/TronkIshere/Luna-Dust/issues/4). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 4 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#4](https://github.com/TronkIshere/Luna-Dust/issues/4) |
| Title | [P0-ENV-02] Developer environment — Godot 4.x, Java LTS, PostgreSQL (Docker), Solana CLI and local validator |
| Key | `P0-ENV-02` |
| Phase | P0 — Alignment and Environment ([plan](../phases/P0_ALIGNMENT_AND_ENVIRONMENT.md)) |
| Workstream | Infrastructure and tooling |
| Type | implementation |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** P1 experiments need Godot, a Java toolchain, PostgreSQL and a local Solana validator on every researcher's machine. No environment documentation exists.
- **Expected result:** A reproducible setup guide, verified on each team member's machine.
- **Contribution to the phase:** Start P1 with known capacity (OQ-32), a published planning baseline, conventions, working environments and CI. Only blocker before P1: OQ-32 (#1).
- **Feeds:** [#7](ISSUE-0007.md) `P0-GATE-01` (integration/acceptance checkpoint).

**Included**

- Pinned Godot 4.x version (standard and/or .NET editions are both installed only if ADR-02 evaluation needs it)
- A current Java LTS JDK (the build tool is chosen later by ADR-08; the guide may provisionally document one, clearly marked provisional)
- PostgreSQL via Docker Compose
- Solana CLI with a local validator (for P1 spikes only; no mainnet, no real funds)
- Verification script/checklist per OS (Windows, Linux)

**Excluded**

- Choosing the Java framework or build tool permanently (ADR-08)
- Any devnet or mainnet configuration

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P0:** Start P1 with known capacity (OQ-32), a published planning baseline, conventions, working environments and CI. Only blocker before P1: OQ-32 (#1).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites:** none. The issue is subject only to its phase entry criteria.

**Soft prerequisites** (work may start earlier; they must be accepted before this issue is completed):

- [#1](ISSUE-0001.md) `P0-DEC-01` — The owner records the actual team composition so P1 can be sized and owners can be assigned. (state at generation: OPEN)

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `docs/DEVELOPMENT_ENVIRONMENT.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-02, ADR-08 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-02 | Godot client language(s): GDScript / C# | [#31](ISSUE-0031.md) `P1-ADR-02` | OPEN | Downstream (decided later): do not anticipate it |
| ADR-08 | Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start) | [#37](ISSUE-0037.md) `P1-INT-01` | OPEN | Downstream (decided later): do not anticipate it |
| ADR-08 | Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start) | [#79](ISSUE-0079.md) `P5-ADR-08` | OPEN | Downstream (decided later): do not anticipate it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 4 --json state,title` and `gh api repos/{owner}/{repo}/issues/4/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/4-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/4-p0-env-02 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Implement only the **Included** scope: conventions, environment or CI scaffolding with no gameplay, backend or Solana logic (P0 plan §2).
7. Verify every AC exactly as worded and attach the evidence named in §I.
8. Candidate verification commands (standard tool CLIs, **not yet verified in this repository**; record what actually worked): `godot --version` (or the downloaded Godot executable with `--version`), `java -version`, `docker compose version`, `docker compose up -d` + a PostgreSQL connection check, `solana --version`, `solana-test-validator`.
9. On Windows the Solana validator may need WSL; if so, document the WSL steps (P0 plan §8 risk). Never configure mainnet/devnet keys or funds.
10. Issue guidance: Record exact versions. Mark third-party version claims verified on the date checked.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 4 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P0-ENV-02] …" --body "Closes #4 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** docs/DEVELOPMENT_ENVIRONMENT.md; docker-compose file for PostgreSQL (dev only); An environment verification checklist with results per team member (role-based, no personal data) (paths: `docs/DEVELOPMENT_ENVIRONMENT.md`)
- **Modify (documentation):** docs/DEVELOPMENT_ENVIRONMENT.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0004.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | On every team member's machine (from P0-DEC-01), Godot opens an empty project, a Java hello-world builds and runs, PostgreSQL starts via Docker and accepts a connection, and `solana-test-validator` starts locally | Manual verification on each machine | Verification checklist entry per machine/OS with tool versions and command output | Every listed machine passes every step, or the failure has a documented workaround |
| 2 | Results are recorded per machine/OS in the verification checklist | Manual verification on each machine | Verification checklist entry per machine/OS with tool versions and command output | Every listed machine passes every step, or the failure has a documented workaround |
| 3 | No mainnet/devnet keys or real funds are configured anywhere | Inspection for absence (code/config search) | The search command used and its empty result, plus reviewer confirmation | Nothing prohibited is found anywhere in the change |
| 4 | Every command in DEVELOPMENT_ENVIRONMENT.md was run verbatim during verification (one checklist entry per command and machine) | Manual verification on each machine | Verification checklist entry per machine/OS with tool versions and command output | Every listed machine passes every step, or the failure has a documented workaround |
| 5 | Each tool's exact version and the date it was verified are recorded | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |

## J. Test and validation strategy

- No product tests in P0 (P0 plan §7): verification is the evidence named in §I (checklists, demonstrations, CI runs).
- **Tests/measurements named by the AC:** On every team member's machine (from P0-DEC-01), Godot opens an empty project, a Java hello-world builds and runs, PostgreSQL starts via Docker and accepts a connection, and `solana-test-validator` starts locally
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** none
- **Soft dependencies:** [#1](ISSUE-0001.md) `P0-DEC-01`
- **Can run in parallel with:** [#3](ISSUE-0003.md) `P0-ENV-01`, [#5](ISSUE-0005.md) `P0-ENV-03`
- **Integration point:** [#7](ISSUE-0007.md) `P0-GATE-01`
- **Downstream consumers (wait for this issue):** [#7](ISSUE-0007.md) `P0-GATE-01`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** can start now against the current contracts (no hard prerequisites).

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/DEVELOPMENT_ENVIRONMENT.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0004.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** BLOCKED
- **Status detail:** the machine register is now AM-1 only (Project Owner D4, 2026-11-21). AM-1 does not pass yet: Godot and Solana were never run, and Java is not the pinned version. AC 1, 2 and 4 are open until the Project Owner installs the pinned tools and runs §4 verbatim on AM-1.
- **Started:** 2026-11-21. The owner approved the Phase Breakdown and the P0 plan in a chat message on 2026-11-21. That approval is not yet recorded in PHASE_STATUS.md or on #7; this issue does not own those.
- **Branch:** `feature/issue-4-developer-environment` (the owner named it at the start).
  - **Deviation:** the repository convention is `feature/4-p0-env-02`.
  - **Not renamed:** a rename would close #147 and need a replacement PR. The Project Owner's instruction of 2026-11-21 is not to close and recreate PRs for cosmetic branch names, so the name stays as a recorded deviation.
- **PR:** [#147](https://github.com/TronkIshere/Luna-Dust/pull/147) (draft; `Refs #4`, not `Closes #4`, because AC 1, 2 and 4 are open)
- **Last verified commit:** `c5cd6ec` (implementation).
  - Later commits change only this §M.
  - The branch head matches `origin` and the PR head.
- **Merged commit:** —
- **Work completed:**
  - Setup guide with pinned versions, each checked 2026-11-21 against the official release API.
  - Verbatim verification commands per OS (Windows PowerShell + WSL2 for Solana, Linux bash).
  - Dev-only PostgreSQL Compose file.
  - Java hello-world and empty Godot project used by the checks.
  - Search command for keys and public endpoints (AC 3).
  - Per-machine checklist template and an empty machine register.
- **Files changed:**
  - `docs/DEVELOPMENT_ENVIRONMENT.md` (new)
  - `docker-compose.dev.yml` (new)
  - `scripts/env-check/HelloWorld.java` (new)
  - `scripts/env-check/godot-empty/project.godot` (new)
  - `.gitignore` (new: `/build/`, `.godot/`)
  - this §M
- **Tests run and results** (AM-1, Windows 11; registered 2026-11-21. These results are from before the registration, run on JDK 21):
  - `docker compose -f docker-compose.dev.yml config --quiet` → exit 0.
  - D1–D6 run verbatim in PowerShell → all PASS.
    - Docker 29.3.1, Compose v5.1.0.
    - Container healthy; `select version()` → `PostgreSQL 18.7 (Debian 18.7-1.pgdg13+5)`.
    - `down` → exit 0.
  - J3–J4 run verbatim → PASS, but on JDK 21.0.2. J1–J2 FAIL: the installed version is not the pinned Temurin 25.0.5.1+2.
  - G1–G3 NOT RUN: Godot is not installed, and running a downloaded portable binary was not permitted in the session.
  - S1–S7 NOT RUN: no WSL2 Ubuntu distribution on the machine.
  - §4.5 search → no output, exit 1 (PASS).
  - `python scripts/planning/issue_context.py check --issue 4 --offline` → 0 errors, 0 warnings.
- **AC status:**

| AC | Status | Evidence | Remaining action |
|---|---|---|---|
| 1. Every registered machine: Godot opens a project, Java builds and runs, PostgreSQL via Docker, `solana-test-validator` starts | FAIL | AM-1: D1–D6 PASS; J3–J4 PASS only on JDK 21; G1–G3 and S1–S7 NOT RUN | Install the pins on AM-1 and run §4 |
| 2. Results recorded per machine/OS | FAIL | §5.3 AM-1 entry is incomplete | Complete the entry |
| 3. No mainnet/devnet keys or real funds anywhere | PASS (pending review) | §4.5 `git grep` re-run 2026-11-21 at `41dc35b`: no output, exit 1. No tracked `.env`, `id.json`, keypair or wallet files. On AM-1, `%USERPROFILE%\.config\solana` and `%USERPROFILE%\.local\share\solana` do not exist (existence only, no contents read). | Repeat the S3 check inside WSL Ubuntu after the Solana install |
| 4. Every command run verbatim, one entry per command and machine | FAIL | G1–G3 and S1–S7 not run; J1–J2 on the wrong JDK | Run §4 verbatim on AM-1 |
| 5. Exact version and verification date per tool | PASS (pending review) | §2 pins re-checked 2026-11-21 against upstream: Godot `releases/latest` = 4.7.2-stable; Agave `releases/latest` = v4.4.1; Adoptium `most_recent_lts` = 25, latest 25 = `25.0.5.1+2-LTS`. Each is still the latest release. | Owner review |

- **Final interfaces and contracts:**
  - Local PostgreSQL on `127.0.0.1:5432`: database `luna_dev`, user `luna`, password `luna-dev-only`. Throwaway values, dev only.
  - Compose project `luna-dust-dev`, service `postgres`.
- **Known limitations / remaining work:**
  1. Each registered machine runs §4 verbatim and adds a §5.3 entry.
  2. AM-1 still needs Temurin 25, Godot 4.7.2 and WSL2 Ubuntu 24.04 + Solana 4.4.1, if it becomes a registered machine.
  3. The Godot G2 headless command is untested on any machine.
- **Blockers:**
  - **Machine installation** (Project Owner, on AM-1): Temurin 25.0.5.1+2; `JAVA_HOME` and `PATH` pointing to it; Godot 4.7.2; WSL2 Ubuntu 24.04 with Agave 4.4.1. Installers are run by the owner, not by a Claude session.
  - **Owner review** of PR #147 under GITHUB_WORKFLOW §5.1 (#151, PR #152), then a separate merge authorization.
- **Decisions made during execution** (within #4 scope; the reviewer may change them):
  - Pins: Godot 4.7.2 standard, Temurin 25.0.5.1+2, `postgres:18.7` (not 19.0), Agave 4.4.1.
  - No build tool is documented (ADR-08 stays open).
  - Windows runs Solana in WSL2 Ubuntu 24.04.
- **Downstream implications:**
  - #5 CI can reuse `docker-compose.dev.yml` and the version pins.
  - P1 spikes connect to the database values above.
  - The PostgreSQL major version may be revisited by ADR-06.
- **Next exact action:** the Project Owner runs the install sequence in the PR #147 body (it includes the checksums: Temurin MSI SHA-256 `26599896b3fba3e3017c2e823a3fbb286a8a7b8a76f7dd05069e1a731f514513`; Godot win64 zip SHA-512 from `SHA512-SUMS.txt`). Then they run §4 verbatim and paste the outputs. A session records them in §5.3 and, only if every step passes, switches the PR to `Closes #4`.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; `docs/DEVELOPMENT_ENVIRONMENT.md`; ISSUE-0001.md §M

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-21 | P0 approved by owner (chat). Guide, compose, checks written; Docker + Java commands validated on AM-1; Godot/Solana/machine verification outstanding (#1). Draft PR #147 opened. |
| 2026-11-21 | Handoff pass.
  - PR #147 verified: draft, base `master`.
  - Removed wording in the PR body that GitHub parsed as a closing keyword for #4. #147 now closes no issue.
  - Recorded the branch-name deviation for an owner decision.
  - No implementation changes. AC 1, 2, 4 still open (#1). |
| 2026-11-21 | Registered AM-1 only (Project Owner D4). Re-inventoried AM-1 read-only. Re-checked the pins upstream. Checked local Solana config existence. Branch-name deviation kept per the Project Owner's instruction. |
