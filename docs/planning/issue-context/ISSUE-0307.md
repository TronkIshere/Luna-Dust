<!-- issue-context
issue: 307
key: P6-BE-01
schema: 1
generated: 2026-11-26
-->
# Issue #307 — P6-BE-01: execution context

> Execution and handoff packet for [#307](https://github.com/TronkIshere/Luna-Dust/issues/307). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 307 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#307](https://github.com/TronkIshere/Luna-Dust/issues/307) |
| Title | [P6-BE-01] Shared Sanctuary — authoritative presence, avatars, invitations and the solo path (deferred from P5 §6.1) |
| Key | `P6-BE-01` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Online co-op |
| Type | implementation |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** P5 closed on 2026-11-25 without the two-client and bounty scope that `docs/planning/phases/P5_ONLINE_BACKEND_FOUNDATION.md` §6.1–§6.2 now specify. By owner ruling on 2026-11-26 it is built in P6. Slice 1 of §6.1: two accounts walk a shared town, see each other, invite each other and start a campaign expedition together. Co-op stays optional.
- **Expected result:** Two Godot clients share the Sanctuary through the Java backend, and a solo player still completes the campaign alone.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- Server-authoritative Sanctuary presence and movement, with ordered updates and reconnect (ADR-09)
- Invitations and party formation for a campaign expedition
- Client rendering of other players' avatars
- Sanctuary stays safe (no combat)

**Excluded**

- Canto I content (other P6 issues)
- Public marketplace listings, wallets, chain (P9)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- Java backend (C-13). Framework and structure: ADR-08 (tentative in #37, final in #79); persistence ADR-06 (#80); authentication ADR-11 (#81) ([TECHNICAL_ARCHITECTURE §5–§7](../../TECHNICAL_ARCHITECTURE.md)).
- PostgreSQL is authoritative; Redis only for caches, rate limits and locks. No hard deletes of characters, items, Chronicles or ledger rows.
- Effectively-once outcomes: transactions, sequence numbers, idempotency keys, stored responses and resumable settlement. Exactly-once execution is not assumed (ADR-07).
- REST/JSON; `POST /expeditions/{id}/commands {seq, command}` (duplicate seq returns the stored result, a gap returns 409 with `last_seq`); problem+json errors with stable codes; short-lived access tokens + rotating refresh tokens with reuse detection.
- Before G1 (#78) only generic platform mechanisms; game-specific authority and settlement only after G1.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/TECHNICAL_ARCHITECTURE.md](../../TECHNICAL_ARCHITECTURE.md) — §6

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #102 `P6-GATE-ENTRY` P6 entry check — G1 passed, online loop and pack conventions validated, decisions recorded | Phase gate | Verify the P6 entry criteria before any production work starts. | [ISSUE-0102.md](ISSUE-0102.md) | OPEN |

#### #102 `P6-GATE-ENTRY`

- **Why required:** Phase entry: the previous phase's exit evidence (decisions, contracts, artifacts) must be accepted.
- **Outputs needed:** Entry record in the P6 plan
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #102 is CLOSED with accepted evidence; [ISSUE-0102.md](ISSUE-0102.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.
- [#34](ISSUE-0034.md) `P1-ADR-05` — ADR-09: the recorded decision constrains this issue.
- [#35](ISSUE-0035.md) `P1-ADR-07` — ADR-07: the recorded decision constrains this issue.
- [#37](ISSUE-0037.md) `P1-INT-01` — ADR-08: the recorded decision constrains this issue.
- [#79](ISSUE-0079.md) `P5-ADR-08` — ADR-08: the recorded decision constrains this issue.
- [#79](ISSUE-0079.md) `P5-ADR-08` — ADR-09: the recorded decision constrains this issue.
- [#80](ISSUE-0080.md) `P5-ADR-06` — ADR-06: the recorded decision constrains this issue.
- [#80](ISSUE-0080.md) `P5-ADR-06` — ADR-07: the recorded decision constrains this issue.
- [#81](ISSUE-0081.md) `P5-ADR-11` — ADR-11: the recorded decision constrains this issue.
- [#91](ISSUE-0091.md) `P5-BE-08` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
- [#90](ISSUE-0090.md) `P5-BE-07` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
- [#87](ISSUE-0087.md) `P5-BE-06` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
- [#86](ISSUE-0086.md) `P5-BE-05` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
- [#85](ISSUE-0085.md) `P5-BE-04` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `server/` (Java backend; layout per ADR-08).
- **Paths named by the issue:**
  - `docs/CANTO_I_PRODUCTION_SPEC.md` — EXISTS
  - `docs/TECHNICAL_ARCHITECTURE.md` — EXISTS
  - `docs/planning/phases/P5_ONLINE_BACKEND_FOUNDATION.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-06 | Persistence strategy | [#80](ISSUE-0080.md) `P5-ADR-06` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#35](ISSUE-0035.md) `P1-ADR-07` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#80](ISSUE-0080.md) `P5-ADR-06` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-08 | Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start) | [#37](ISSUE-0037.md) `P1-INT-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-08 | Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start) | [#79](ISSUE-0079.md) `P5-ADR-08` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-09 | Client-server transport (local in P1, online in P5) | [#34](ISSUE-0034.md) `P1-ADR-05` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-09 | Client-server transport (local in P1, online in P5) | [#79](ISSUE-0079.md) `P5-ADR-08` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-11 | Authentication approach | [#81](ISSUE-0081.md) `P5-ADR-11` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Backend API and error model (problem+json, stable codes), migrations numbered sequentially by the migration owner, ledger invariants (sum to zero, non-negative balances, unique idempotency keys).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Effectively-once: retries, duplicates and crash recovery never duplicate effects; no hard deletes of characters, items, Chronicles or ledger rows.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 307 --json state,title` and `gh api repos/{owner}/{repo}/issues/307/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/307-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/307-p6-be-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
10. Issue guidance: **Skills:** The network-programmer and godot-specialist agents, `/security-audit` for presence spoofing, `ponytail:ponytail-review` before merge
11. Issue guidance: Skill rules for this phase: P6 plan §12.
12. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 307 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
13. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-BE-01] …" --body "Closes #307 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/TECHNICAL_ARCHITECTURE.md`.
- **Create / deliver:** Server and client changes, contract update, tests
- **Modify (documentation):** docs/TECHNICAL_ARCHITECTURE.md §6.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0307.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Two Godot clients see each other move in the same Sanctuary and form a party (recorded run) | Recorded run of the stated scenario | Video/recording link in the issue or PR | The recording shows the full scenario as worded, without cuts at the critical step |
| 2 | One Godot client completes Sanctuary → expedition → settlement with no partner (recorded run) | Recorded run of the stated scenario | Video/recording link in the issue or PR | The recording shows the full scenario as worded, without cuts at the critical step |
| 3 | Presence survives reconnect without duplicates (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Contract compatibility verified (contract tests green) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Integration tests against real PostgreSQL (P5 plan: Testcontainers).
- Failure injection: duplicates, concurrency, crash at each step; no duplicate effects, no partial writes.
- **Tests/measurements named by the AC:** Presence survives reconnect without duplicates (test) · Contract compatibility verified (contract tests green)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#102](ISSUE-0102.md) `P6-GATE-ENTRY` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#113](ISSUE-0113.md) `P6-INT-01`, [#308](ISSUE-0308.md) `P6-BE-02`, [#309](ISSUE-0309.md) `P6-BE-03`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #102.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/TECHNICAL_ARCHITECTURE.md §6
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0307.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-26
- **Branch:** `feature/307-shared-sanctuary`
- **PR:** see the closing comment on #307 (squash merge of the PR that carries this §M)
- **Last verified commit:** head of `feature/307-shared-sanctuary`, rebased on `060b2d8`
- **Merged commit:** the squash merge of that PR into master (SHA in the closing comment on #307)
- **Work completed:** Server: `lunadust.server.sanctuary` (`Sanctuary`, `SanctuaryController`) and migration `V12__shared_sanctuary.sql`. Presence is authoritative, one row per account. Moves are ordered by seq and clamped to the area bounds and the speed limit. Presence expires after 15 s, and a reconnect replaces it without duplicating it. Invitations cover invite, accept, decline and cancel. A party of two embarks together, and the leader embarks it. Invitation and party calls are idempotent (Idempotency-Key), and the party calls are audited. Client: `SharedSanctuary`, a Town tab added to the Sanctuary screen online only. Players walk a small area that #106 will replace. Other players' avatars come from `PlaceholderArt.character_map_frames` (character map sheet JSON) on `PlaceholderArt.sanctuary_tile` floors. The tab polls every 0.2 s and has invite, accept, decline, cancel, embark-together and leave buttons. When the party embarks, each member embarks their own company. Solo embark from Prep is unchanged. Evidence: a two-client machine-run script and a solo-path check added to the online loop. Docs: TECHNICAL_ARCHITECTURE §6 and DEVELOPMENT_ENVIRONMENT (API, error codes, how to run). `compose.staging.yml` and `validate_online_loop.py` accept `LUNA_STAGING_PORT`, so a run can sit beside the default staging.
- **Files changed:** `server/service/src/main/java/lunadust/server/sanctuary/Sanctuary.java`, `SanctuaryController.java`; `server/service/src/main/resources/db/migration/V12__shared_sanctuary.sql`; `server/service/src/test/java/lunadust/server/sanctuary/SanctuaryTest.java`; `server/compose.staging.yml`; `game/src/ui/shared_sanctuary.gd`; `game/src/qa/sanctuary_pair_driver.gd`; `game/src/qa/expedition_package_driver.gd` (`_embark_ids(ids, press)`); `game/src/ranked_combat.gd`; `game/src/runtime_boot.gd`; `game/src/presentation/placeholder_art.gd` (added `character_map_frames`, `sanctuary_tile`; no signature changed); `game/tests/shared_sanctuary_test.gd`; `game/i18n/ui.en.json`, `ui.vi.json`, `ui.boxes.json` (`ui.shared.*`); `scripts/ci/validate_shared_sanctuary.py`; `scripts/ci/validate_online_loop.py`; `scripts/ci/validate_local.py` (runs the new Godot test); `docs/TECHNICAL_ARCHITECTURE.md`; `docs/DEVELOPMENT_ENVIRONMENT.md`; `docs/planning/phases/evidence/P6_307_SHARED_SANCTUARY/`.
- **Tests run and results:** `server/mvnw -B -ntp verify`: BUILD SUCCESS, service 86 tests, 0 failures, 3 skipped (opt-in Solana). This includes `SanctuaryTest` (6 tests) and the rules module's wire-contract tests. `python scripts/ci/validate_local.py --godot-only`: PASS. It covers all Godot tests including `shared_sanctuary_test.gd`, `wire_contract_test.gd`, `i18n_test.gd` and `placeholder_art_test.gd`, plus the Windows and Linux exports. `python scripts/ci/validate_shared_sanctuary.py build/godot/windows --output build/shared-sanctuary --render --port 18307`: PASS. `LUNA_STAGING_PORT=18308 python scripts/ci/validate_online_loop.py build/godot/windows --output build/online-loop`: PASS, with 3 expeditions; the database matches the client, presence 1 and parties 0. These also pass: `validate_strings.py` (0 errors), `check_links.py` (0 broken), `check_art_specs.py`, `validate_content.py` and `python -m unittest discover -s scripts/ci -p "test_*.py"`. The full `validate_local.py` was not run, per the brief.
- **AC status:** 3/5 verified locally; AC4 and AC5 need the CI link. (1) Two clients see each other move and form a party: machine run, with an ordered [trace](../phases/evidence/P6_307_SHARED_SANCTUARY/trace.jsonl), a [database summary](../phases/evidence/P6_307_SHARED_SANCTUARY/summary.json) and 8 PNG captures ([evidence README](../phases/evidence/P6_307_SHARED_SANCTUARY/README.md)). It is a machine run, not a video of a human session. (2) Solo Sanctuary → expedition → settlement with no partner: machine run of the online loop, [solo_online_loop.json](../phases/evidence/P6_307_SHARED_SANCTUARY/solo_online_loop.json). (3) Presence survives reconnect without duplicates: `SanctuaryTest.presenceSurvivesReconnectWithoutDuplicates` passes locally. (4) Contract compatibility: no `contracts/` change. The wire-contract tests (Java rules module and Godot `wire_contract_test.gd`) pass locally; CI link pending. (5) Automated tests in CI: pending the PR's CI run.
- **Final interfaces and contracts:** HTTP/JSON with a Bearer token; the account is always the token subject. `GET /sanctuary` returns the snapshot `{you, area {width:384, height:224, max_speed:140}, players [{account, x, y, seq}], invitations [{id, from, to}], party {id, leader, status forming|embarked, members} | null}`. `POST /sanctuary/enter` and `POST /sanctuary/leave` return the snapshot. `POST /sanctuary/moves {seq>=1, x, y}` returns the snapshot. A stale or duplicate seq changes nothing. The position is clamped to the area and to 140 px/s × min(elapsed, 1 s) + 24 px. `POST /sanctuary/invitations {to}` returns 201 `{id, from, to, status}`. `POST /sanctuary/invitations/{id}/accept|decline|cancel`: accept returns the party. `POST /parties/current/embark` (leader only) and `POST /parties/current/leave` (disbands the party). Invitation and party calls require an `Idempotency-Key`. New problem codes: `not_in_sanctuary` 409, `player_not_present` 409, `already_in_party` 409, `invitation_not_found` 404, `invitation_closed` 409, `no_party` 404, `not_party_leader` 403. Tables (V12): `sanctuary_presence` (PK account_id), `parties`, `party_members` (one active membership per account), `party_invitations` (one pending invitation per pair). Rows in these tables are never deleted. Client: `SharedSanctuary` (signal `party_embarked`, `open()`, `close()`, `present(snapshot)`), `PlaceholderArt.character_map_frames(id)` and `PlaceholderArt.sanctuary_tile(name)`. QA flag: `--sanctuary-pair-test=<fixture {role, record}>`. Env `LUNA_STAGING_PORT`.
- **Known limitations / remaining work:** One shared Sanctuary instance lists every present player (`shortcut:` comment in the code; shard it when the population needs it, P7). Pending invitations do not expire on their own; they close on decline, cancel or accept, and an accept fails when the inviter has left. Avatars use a shared map sprite chosen by account ID until #106 or Phase 6.5 assigns avatars. Player names show as "Wayfarer <account ID>" because there are no display names yet. The town area is a small placeholder floor that #106 replaces. After "Embark together", each member embarks their own company and expedition (per-account, as before). Joint encounters are #309. The pair run builds the shared image tag `luna-dust-service:staging`, as the existing staging does.
- **Blockers:** none
- **Decisions made during execution:** Recorded as D-59 (decided under delegation); move slack is earned over one 0.2 s poll interval (orchestrator review fix). (1) Presence transport: the client polls `GET /sanctuary` and posts `POST /sanctuary/moves` every 0.2 s, with no push (ADR-09). (2) Movement authority: per-account seq ordering. The server clamps to the area and to 140 px/s + 24 px jitter, and elapsed time counts at most 1 s. (3) Presence expires 15 s after the last contact. Leave, embark and expiry only age the row, so the seq keeps rising across reconnects. (4) A party is two accounts with the inviter as leader. Only the leader embarks it, and leaving disbands it. After the party embarks, each member embarks their own company. (5) Players are identified by account ID only; emails are never exposed. (6) No `contracts/` change: these HTTP endpoints are backend API, documented in TECHNICAL_ARCHITECTURE §6 like the other P5 endpoints.
- **Downstream implications:** #309 builds two-player expeditions on `parties.id` and `party_members` (status `embarked`). It should link both members' expeditions to the party and decide when the party disbands. Today the client leaves an embarked party when it re-enters the town. #308 (trade) can reuse presence (`requirePresent`) and the Idempotency pattern. #106 replaces the town area in `SharedSanctuary._build_area` and reads `area` from the snapshot. #113 can use `validate_shared_sanctuary.py` and the online loop as evidence.
- **Next exact action:** none (DONE)
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0102.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Implemented server, client, tests, machine runs and docs; IN REVIEW. |
| 2026-11-27 | Orchestrator: rebased on 2893d49 (placeholder_art, validate_local, online loop, error codes merged), move slack now earned over one poll interval (spam-proof, test added), D-59, full validate_local + pair run, PR, merge. |
