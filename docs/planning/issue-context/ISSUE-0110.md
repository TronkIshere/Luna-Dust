<!-- issue-context
issue: 110
key: P6-GD-01
schema: 1
generated: 2026-11-28
-->
# Issue #110 — P6-GD-01: execution context

> Execution and handoff packet for [#110](https://github.com/TronkIshere/Luna-Dust/issues/110). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 110 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#110](https://github.com/TronkIshere/Luna-Dust/issues/110) |
| Title | [P6-GD-01] Prologue Z0–Z5 playable flow, tutorial hints G1–G18, guild naming and accessibility v1 |
| Key | `P6-GD-01` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Godot client |
| Type | implementation |
| Estimate | L (≤ 3 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-28 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Lore XVIII provides the prologue structure: events T01–T15, hints G1–G18, flags FLAG_WOKE…FLAG_GUILD_NAMED and guild naming at the fireplace. The Owner-approved story route uses safe surface exploration through Z5, with gameplay battles beginning in Expedition.
- **Expected result:** A new player finishes the prologue without help and names a guild.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- Prologue flow, hints (can be turned off), journal, no permanent death in the prologue
- Guild name (3–24 characters, Vietnamese allowed, unique on the server, profanity filter, one rename per 24 hours) and emblem from the faction palette
- Accessibility v1: distortion off, flicker reduction, colour-blind status icons, text size, remapping

**Excluded**

- Story text (P6-NAR-02)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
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
| #102 `P6-GATE-ENTRY` P6 entry check — G1 passed, online loop and pack conventions validated, decisions recorded | Hard dependency | Verify the P6 entry criteria before any production work starts. | [ISSUE-0102.md](ISSUE-0102.md) | CLOSED |
| #105 `P6-RL-01` Canto I classes and skills in the authoritative rules — five classes, 6–7 rank-restricted skills each, prologue and guest kits | Hard dependency | All Canto I classes, skills and prologue kits run in the Java rules with balance evidence. | [ISSUE-0105.md](ISSUE-0105.md) | CLOSED |
| #106 `P6-LD-01` Prologue Z0–Z5 and Sanctuary layout — maps, triggers, guild hall, trade and bounty board placement | Hard dependency | Playable prologue maps and the shared Sanctuary town. | [ISSUE-0106.md](ISSUE-0106.md) | CLOSED |

#### #102 `P6-GATE-ENTRY`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Entry record in the P6 plan
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #102 is CLOSED with accepted evidence; [ISSUE-0102.md](ISSUE-0102.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #105 `P6-RL-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Class and skill content in the Canto I pack, rules and tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #105 is CLOSED with accepted evidence; [ISSUE-0105.md](ISSUE-0105.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #106 `P6-LD-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Prologue and Sanctuary map content in the Canto I pack
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #106 is CLOSED with accepted evidence; [ISSUE-0106.md](ISSUE-0106.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.
- [#31](ISSUE-0031.md) `P1-ADR-02` — ADR-02: the recorded decision constrains this issue.
- [#32](ISSUE-0032.md) `P1-ADR-03` — ADR-03: the recorded decision constrains this issue.
- [#77](ISSUE-0077.md) `P4-DEC-01` — G1: the recorded decision constrains this issue.
- [#78](ISSUE-0078.md) `P4-GATE-01` — G1: the recorded decision constrains this issue.
- [#92](ISSUE-0092.md) `P5-GD-01` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#67](ISSUE-0067.md) `P3-GD-04` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#65](ISSUE-0065.md) `P3-GD-03` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#62](ISSUE-0062.md) `P3-GD-02` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#58](ISSUE-0058.md) `P3-GD-01` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-28); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/` (Godot project: `assets/`, `scenes/`, `src/`).
- **Paths named by the issue:**
  - `docs/CANTO_I_PRODUCTION_SPEC.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-02 | Godot client language(s): GDScript / C# | [#31](ISSUE-0031.md) `P1-ADR-02` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-03 | Client/server contract: commands, events, state, previews (v0 in P1, then change notes) | [#32](ISSUE-0032.md) `P1-ADR-03` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| G1 | owner decision / gate | [#77](ISSUE-0077.md) `P4-DEC-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| G1 | owner decision / gate | [#78](ISSUE-0078.md) `P4-GATE-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Client/server contract (ADR-03): v0 from #32 `P1-ADR-03`, v1 from #48 `P2-RL-03`; changes only via a change note approved by client and rules owners (GITHUB_WORKFLOW §7).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 110 --json state,title` and `gh api repos/{owner}/{repo}/issues/110/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/110-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/110-p6-gd-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
10. Issue guidance: **Skills:** `/ux-design` for the prologue onboarding flow, `/playtest-report` for the labelled machine runs, `run` to drive the build, `ponytail:ponytail-review` before merge
11. Issue guidance: Skill rules for this phase: P6 plan §12.
12. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 110 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
13. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-GD-01] …" --body "Closes #110 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Prologue flow, guild naming, options
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0110.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Five labelled machine runs complete the revised T01–T15 prologue without help and persist guild naming. Record the measured pacing accepted by the delegated Owner. | Packaged machine walkthrough | Five labelled logs, persistence checks, timings and linked Owner decision | All five complete T01–T15 without help and persist naming. The recorded timings match the evidence. |
| 2 | Every prologue dialogue choice leads to the same progression outcome, and the story-aligned T01–T15 route reaches guild naming without tutorial battles (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Guild names are filtered, unique and never empty (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Each accessibility option changes presentation only (state hash unchanged; test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Presentation tests: event order, skip/speed/interruption; state hash unchanged with effects/accessibility toggles.
- **Tests/measurements named by the AC:** Every prologue dialogue choice leads to the same progression outcome, and the story-aligned T01–T15 route reaches guild naming without tutorial battles (test) · Guild names are filtered, unique and never empty (test) · Each accessibility option changes presentation only (state hash unchanged; test)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#102](ISSUE-0102.md) `P6-GATE-ENTRY` (CLOSED), [#105](ISSUE-0105.md) `P6-RL-01` (CLOSED), [#106](ISSUE-0106.md) `P6-LD-01` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#113](ISSUE-0113.md) `P6-INT-01`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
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
- [ ] New audio needs found during this work are appended to `P6-AUD-00`
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0110.md`

## M. Execution and handoff state

- **Status:** DONE
- **Started:** 2026-11-27
- **Branch:** `feature/110-p6-gd-01`
- **PR:** [#354](https://github.com/TronkIshere/Luna-Dust/pull/354), The validation comment records the tested revisions.
- **Reduced-flicker commit:** `57da58cd94f41b3aced2f452c9997d5e617d8f9a`.
- **Merged commit:** 8a50a87bf6ee88adb71aaf9cb7a7889ed20411cd
- **Work completed:** Ranked combat respects reduced flicker, and the packaged replay harness varies the five accessibility options against a fixed battle. The V17 profile stores the authenticated account's guild name and existing faction emblem. The Godot form completes T15 naming after a successful persisted response and restores an existing profile on a subsequent visit.
- **Files changed:** Ranked combat presentation, focused Godot tests, the V17 migration and guild profile API, the Godot guild form and localizations, the validation harness and this context.
- **Tests run and results:** `GuildProfileApiTest` passed against PostgreSQL 18.7 and Flyway V17. The guild form, ranked combat, combat HUD and i18n Godot tests passed, with 1,363 verified string IDs. The packaged Windows accessibility baseline and five variants use `python scripts/ci/validate_ranked_combat.py <package> --accessibility --output <evidence>` and compare against the same authoritative state hash `5d7c694c369691878767aca6d0e73e63ebd0e1aee2f225947f48b6978234bc46`. The PR records the current package's result.
- **AC status:** The delegated Owner accepted the measured pacing on 2026-11-28 ICT. All five labelled runs completed in 380.257, 380.293, 380.201, 380.302 and 380.219 seconds with persisted guild naming. [Revised AC and decision](https://github.com/TronkIshere/Luna-Dust/issues/110). P6 §11.4 assigns the human sessions to #306 before G2. AC2 has a 36-case dialogue fixture and a packaged T01–T15 run through New Game without tutorial battles. AC3 has real PostgreSQL coverage for invalid or filtered names, concurrent equivalent names, cooldown and durable authenticated reads. AC4 has packaged ranked replay evidence for the five settings. AC5 passed with 12/12 checks on both the PR head and master. The exact Windows export also completed New Game through T01–T15 and persisted the expected guild name and emblem in PostgreSQL.
- **Final interfaces and contracts:** Authenticated `GET /sanctuary/guild` loads the account profile and idempotent `PUT /sanctuary/guild` accepts `{name, emblem}`. `named: true` with the stored name and emblem is the T15 completion marker. V17 follows the accepted V15 recovery and V16 bounty migrations. [Delegated technical approval](https://github.com/TronkIshere/Luna-Dust/issues/110#issuecomment-7228432440).
- **Known limitations:** The timed driver followed the safe route at the authored movement speed and a 180 words/min reading rate. Route completion and persistence passed on the detached combination of #354 at `69451a682982cafad17b90288a4d5d974274a4f5` and contributor `8c046c7d7ec67540dbf53639a82fb9c2fd8bb6e5`. The timing harness exited 2 against the superseded 720–900 second threshold. [Packaged results and timings](https://github.com/TronkIshere/Luna-Dust/pull/354#issuecomment-7231260474).
- **Blockers:** —
- **Downstream implications:** #113 consumes the accepted New Game, safe route and V17 naming. Its remaining native prerequisites are tracked on GitHub.
- **Next exact action:** Integration in #113 once its remaining prerequisites are accepted.

### Session log

| Date | Session summary |
|---|---|
| 2026-11-27 | Verified #102, #105 and #106 closed with DONE handoffs. Reproduced and fixed one accessible lighting path. |
| 2026-11-27 | Verified the baseline and five accessibility permutations against the same Java rules state in the Windows package. |
| 2026-11-27 | Reproduced the fixed font size on ranked action buttons and made large text update the existing skill and target controls without changing the active selection. |
| 2026-11-28 | Tested the paired story and guild changes in a detached worktree. All 15 triggers and authenticated guild persistence passed. Recorded the five measured machine timings and the unresolved pacing decision. |
| 2026-11-28 | Squashed #354 and verified master with all 12 mandatory checks. [Current head validation and delegated review](https://github.com/TronkIshere/Luna-Dust/pull/354#issuecomment-7231714370). |
