<!-- issue-context
issue: 113
key: P6-INT-01
schema: 1
generated: 2026-11-26
-->
# Issue #113 — P6-INT-01: execution context

> Execution and handoff packet for [#113](https://github.com/TronkIshere/Luna-Dust/issues/113). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 113 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#113](https://github.com/TronkIshere/Luna-Dust/issues/113) |
| Title | [P6-INT-01] Integration — Canto I content: rules + level design + narrative + art + audio + onboarding, playable in sequence |
| Key | `P6-INT-01` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Integration |
| Type | integration |
| Estimate | L (≤ 3 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Content streams converge into one coherent experience.
- **Expected result:** Canto I playable from start to its ending hook with all content integrated.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#114](ISSUE-0114.md) `P6-INT-02` (integration/acceptance checkpoint).

**Included**

- Integrate production Canto I content with the P5 solo and optional online social flows.
- Integration defects across content streams

**Excluded**

- New content beyond the envelope

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #105 `P6-RL-01` Canto I classes and skills in the authoritative rules — five classes, 6–7 rank-restricted skills each, prologue and guest kits | Integration dependency | All Canto I classes, skills and prologue kits run in the Java rules with balance evidence. | [ISSUE-0105.md](ISSUE-0105.md) | OPEN |
| #106 `P6-LD-01` Prologue Z0–Z5 and Sanctuary layout — maps, triggers, guild hall, trade and bounty board placement | Integration dependency | Playable prologue maps and the shared Sanctuary town. | [ISSUE-0106.md](ISSUE-0106.md) | OPEN |
| #107 `P6-ART-01` Canto I environment art — tile kits, walls, floors, corridors, props, light masks and combat backdrops | Integration dependency | All Canto I environment art delivered through the ART-00 pipeline. | [ISSUE-0107.md](ISSUE-0107.md) | OPEN |
| #108 `P6-AUD-01` Canto I audio integration on the audio-state framework (assets from the P6-AUD-00 list) | Integration dependency | Audio-state integration plus every listed asset in the build. | [ISSUE-0108.md](ISSUE-0108.md) | OPEN |
| #109 `P6-NAR-02` Canto I dialogue, readables, barks and quest steps in EN and VI as ID-keyed data | Integration dependency | All Canto I text is present as data in both languages and referenced by ID. | [ISSUE-0109.md](ISSUE-0109.md) | OPEN |
| #110 `P6-GD-01` Prologue Z0–Z5 playable flow, tutorial hints G1–G18, guild naming and accessibility v1 | Integration dependency | A new player finishes the prologue without help and names a guild. | [ISSUE-0110.md](ISSUE-0110.md) | OPEN |
| #287 `P6-LOC-01` Bilingual text pipeline — EN default and VI string tables, language switch, Vietnamese-capable pixel font | Integration dependency | Every player-facing string comes from EN/VI tables, the language switches at runtime, and both languages render crisply. | [ISSUE-0287.md](ISSUE-0287.md) | OPEN |
| #288 `P6-RL-02` Canto I enemies and bosses in the authoritative rules — 8–10 types, four two-rank bosses, AI profiles, boss phases | Integration dependency | Every Canto I enemy and boss runs in the rules with telegraphed intents and boss phases. | [ISSUE-0288.md](ISSUE-0288.md) | OPEN |
| #289 `P6-RL-03` Canto I items and equipment with lore text — 20–25 items, schema lore field, pack validation | Integration dependency | The first item set is playable, tradeable where eligible, and shows its lore. | [ISSUE-0289.md](ISSUE-0289.md) | OPEN |
| #290 `P6-RL-04` Fallen-gear recovery — co-op corpse looting and the 60-minute solo recovery window (D-39) | Integration dependency | Fallen gear moves and burns exactly as D-39 says, decided by the server. | [ISSUE-0290.md](ISSUE-0290.md) | OPEN |
| #291 `P6-LD-02` Ancient Ruins and Tidecaves regions — room chunks, set pieces, encounters, boss rooms, solo and co-op routes | Integration dependency | Both regions playable through the seeded generator with authored set pieces and boss rooms. | [ISSUE-0291.md](ISSUE-0291.md) | OPEN |
| #293 `P6-ART-02` Canto I character art — exploration sets and combat rigs for the Awakened, five classes, Julian, Alice and town NPCs | Integration dependency | Every Canto I character is drawn in both views. | [ISSUE-0293.md](ISSUE-0293.md) | OPEN |
| #294 `P6-ART-03` Canto I skill art — 47 skill icons, caster key frames and the shared VFX library | Integration dependency | Every skill reads clearly on screen. | [ISSUE-0294.md](ISSUE-0294.md) | OPEN |
| #295 `P6-ART-04` Canto I enemy and boss art — 8–10 enemy types and four two-rank bosses | Integration dependency | Every Canto I enemy and boss is drawn and animated. | [ISSUE-0295.md](ISSUE-0295.md) | OPEN |
| #296 `P6-ART-05` Canto I expression and dialogue portraits — decision-bar portraits per class and story character | Integration dependency | Portraits that show each character's state at a glance. | [ISSUE-0296.md](ISSUE-0296.md) | OPEN |
| #297 `P6-ART-06` Canto I item icons — 20–25 icons for the first item stage | Integration dependency | Every first-stage item has a readable icon. | [ISSUE-0297.md](ISSUE-0297.md) | OPEN |
| #298 `P6-ART-07` Canto I front-end art — logo, title key art, loading illustrations and the UI kit | Integration dependency | A front end that sets the tone before the first step. | [ISSUE-0298.md](ISSUE-0298.md) | OPEN |
| #299 `P6-GD-02` Front-end screens — title and main menu, loading screen, Settings and credits | Integration dependency | A complete, polished front end in both languages. | [ISSUE-0299.md](ISSUE-0299.md) | OPEN |
| #300 `P6-GD-03` Combat and inventory presentation — side-view stage, decision bar with expression portrait, markers, item inspect with lore | Integration dependency | The combat and inventory screens match the presentation spec. | [ISSUE-0300.md](ISSUE-0300.md) | OPEN |
| #307 `P6-BE-01` Shared Sanctuary — authoritative presence, avatars, invitations and the solo path (deferred from P5 §6.1) | Integration dependency | Two Godot clients share the Sanctuary through the Java backend, and a solo player still completes the campaign alone. | [ISSUE-0307.md](ISSUE-0307.md) | OPEN |
| #308 `P6-BE-02` Direct trade in Sanctuary — barter and LD sales with atomic server commit (deferred from P5 §6.1) | Integration dependency | Trades commit exactly once, or not at all, under every failure. | [ISSUE-0308.md](ISSUE-0308.md) | OPEN |
| #309 `P6-BE-03` Two-player expedition — joint and separate encounters, four-slot rosters, 30-second co-op turns (deferred from P5 §6.1) | Integration dependency | Paired campaign expeditions run end to end on the server, with fair deadlines and correct settlement per account. | [ISSUE-0309.md](ISSUE-0309.md) | OPEN |
| #310 `P6-BE-04` Abandonment bounties and designated hunts — verified events, bounty board, capped one-time rewards (deferred from P5 §6.2) | Integration dependency | Bounties open only from verified abandonment and pay once. | [ISSUE-0310.md](ISSUE-0310.md) | OPEN |

#### #105 `P6-RL-01`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Class and skill content in the Canto I pack, rules and tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #105 is CLOSED with accepted evidence; [ISSUE-0105.md](ISSUE-0105.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #106 `P6-LD-01`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Prologue and Sanctuary map content in the Canto I pack
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #106 is CLOSED with accepted evidence; [ISSUE-0106.md](ISSUE-0106.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #107 `P6-ART-01`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Environment assets in the Canto I pack
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #107 is CLOSED with accepted evidence; [ISSUE-0107.md](ISSUE-0107.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #108 `P6-AUD-01`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Audio integration + assets
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #108 is CLOSED with accepted evidence; [ISSUE-0108.md](ISSUE-0108.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #109 `P6-NAR-02`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Narrative data in the Canto I pack, EN and VI
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #109 is CLOSED with accepted evidence; [ISSUE-0109.md](ISSUE-0109.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #110 `P6-GD-01`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Prologue flow, guild naming, options
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #110 is CLOSED with accepted evidence; [ISSUE-0110.md](ISSUE-0110.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #287 `P6-LOC-01`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** String tables and loader; Font resources with licence record
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #287 is CLOSED with accepted evidence; [ISSUE-0287.md](ISSUE-0287.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #288 `P6-RL-02`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Enemy and boss content, rules and tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #288 is CLOSED with accepted evidence; [ISSUE-0288.md](ISSUE-0288.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #289 `P6-RL-03`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Item content and schema change, with migration notes
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #289 is CLOSED with accepted evidence; [ISSUE-0289.md](ISSUE-0289.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #290 `P6-RL-04`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Server and rules changes with tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #290 is CLOSED with accepted evidence; [ISSUE-0290.md](ISSUE-0290.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #291 `P6-LD-02`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Region content in the Canto I pack
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #291 is CLOSED with accepted evidence; [ISSUE-0291.md](ISSUE-0291.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #293 `P6-ART-02`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Character assets in the Canto I pack
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #293 is CLOSED with accepted evidence; [ISSUE-0293.md](ISSUE-0293.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #294 `P6-ART-03`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Skill assets in the Canto I pack
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #294 is CLOSED with accepted evidence; [ISSUE-0294.md](ISSUE-0294.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #295 `P6-ART-04`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Enemy and boss assets in the Canto I pack
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #295 is CLOSED with accepted evidence; [ISSUE-0295.md](ISSUE-0295.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #296 `P6-ART-05`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Portrait assets in the Canto I pack
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #296 is CLOSED with accepted evidence; [ISSUE-0296.md](ISSUE-0296.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #297 `P6-ART-06`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Item icons in the Canto I pack
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #297 is CLOSED with accepted evidence; [ISSUE-0297.md](ISSUE-0297.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #298 `P6-ART-07`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Front-end assets in the Canto I pack
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #298 is CLOSED with accepted evidence; [ISSUE-0298.md](ISSUE-0298.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #299 `P6-GD-02`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Front-end scenes
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #299 is CLOSED with accepted evidence; [ISSUE-0299.md](ISSUE-0299.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #300 `P6-GD-03`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Combat and inventory scenes
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #300 is CLOSED with accepted evidence; [ISSUE-0300.md](ISSUE-0300.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #307 `P6-BE-01`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Server and client changes, contract update, tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #307 is CLOSED with accepted evidence; [ISSUE-0307.md](ISSUE-0307.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #308 `P6-BE-02`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Server and client changes, ledger entries, tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #308 is CLOSED with accepted evidence; [ISSUE-0308.md](ISSUE-0308.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #309 `P6-BE-03`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Server, rules and client changes, contract update, tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #309 is CLOSED with accepted evidence; [ISSUE-0309.md](ISSUE-0309.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #310 `P6-BE-04`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Server and client changes, tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #310 is CLOSED with accepted evidence; [ISSUE-0310.md](ISSUE-0310.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

**Integration contract:** this issue combines the outputs of [#105](ISSUE-0105.md) `P6-RL-01`, [#106](ISSUE-0106.md) `P6-LD-01`, [#107](ISSUE-0107.md) `P6-ART-01`, [#108](ISSUE-0108.md) `P6-AUD-01`, [#109](ISSUE-0109.md) `P6-NAR-02`, [#110](ISSUE-0110.md) `P6-GD-01`, [#287](ISSUE-0287.md) `P6-LOC-01`, [#288](ISSUE-0288.md) `P6-RL-02`, [#289](ISSUE-0289.md) `P6-RL-03`, [#290](ISSUE-0290.md) `P6-RL-04`, [#291](ISSUE-0291.md) `P6-LD-02`, [#293](ISSUE-0293.md) `P6-ART-02`, [#294](ISSUE-0294.md) `P6-ART-03`, [#295](ISSUE-0295.md) `P6-ART-04`, [#296](ISSUE-0296.md) `P6-ART-05`, [#297](ISSUE-0297.md) `P6-ART-06`, [#298](ISSUE-0298.md) `P6-ART-07`, [#299](ISSUE-0299.md) `P6-GD-02`, [#300](ISSUE-0300.md) `P6-GD-03`, [#307](ISSUE-0307.md) `P6-BE-01`, [#308](ISSUE-0308.md) `P6-BE-02`, [#309](ISSUE-0309.md) `P6-BE-03`, [#310](ISSUE-0310.md) `P6-BE-04`. Two completed issues are not assumed compatible: list each upstream interface from its §M, verify data/event flow across each boundary, and if contracts conflict, fix the owning side via a change note — never patch around it inside the integration.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 113 --json state,title` and `gh api repos/{owner}/{repo}/issues/113/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/113-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c integration/113-p6-int-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Read §M ("Final interfaces and contracts") of **every** upstream context document in §D and list the interfaces being joined (§F).
7. Create the short-lived `integration/...` branch from `master` (all upstream PRs must already be merged).
8. Write the combined end-to-end tests first; then wire the components. Fix defects in the owning area via small PRs that reference this issue. Merge only when the combined AC pass on the integrated build.
9. Issue guidance: **Skills:** `/smoke-check`, `/regression-suite`, `/content-audit` (content inventory), `/consistency-check`
10. Issue guidance: Skill rules for this phase: P6 plan §12.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 113 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-INT-01] …" --body "Closes #113 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Integrated Canto I build
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0113.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Complete a solo Canto I playthrough without co-op, player trade or bounty hunts. Record a two-client production-content run covering Sanctuary trade, shared and separate encounters, regrouping and the bounty warning and hunt flow. | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 2 | A full playthrough reaches the ending (recording) | Recorded run of the stated scenario | Video/recording link in the issue or PR | The recording shows the full scenario as worded, without cuts at the critical step |
| 3 | Every story beat in the team's plan occurs in sequence (checklist signed by the narrative lead) | Checklist run | Completed checklist attached (who, when, result per item) | Every checklist item passes or has an accepted, recorded exception |
| 4 | Pack validation, contract and determinism suites pass | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Integration tests exercise the combined system end-to-end (not only the individual components) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Contract compatibility between all upstream components verified on the integrated build | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |

## J. Test and validation strategy

- End-to-end tests of the combined system (not only the components).
- Contract compatibility between all upstream components on the integrated build.
- **Tests/measurements named by the AC:** Pack validation, contract and determinism suites pass · Integration tests exercise the combined system end-to-end (not only the individual components)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#105](ISSUE-0105.md) `P6-RL-01` (OPEN), [#106](ISSUE-0106.md) `P6-LD-01` (OPEN), [#107](ISSUE-0107.md) `P6-ART-01` (OPEN), [#108](ISSUE-0108.md) `P6-AUD-01` (OPEN), [#109](ISSUE-0109.md) `P6-NAR-02` (OPEN), [#110](ISSUE-0110.md) `P6-GD-01` (OPEN), [#287](ISSUE-0287.md) `P6-LOC-01` (OPEN), [#288](ISSUE-0288.md) `P6-RL-02` (OPEN), [#289](ISSUE-0289.md) `P6-RL-03` (OPEN), [#290](ISSUE-0290.md) `P6-RL-04` (OPEN), [#291](ISSUE-0291.md) `P6-LD-02` (OPEN), [#293](ISSUE-0293.md) `P6-ART-02` (OPEN), [#294](ISSUE-0294.md) `P6-ART-03` (OPEN), [#295](ISSUE-0295.md) `P6-ART-04` (OPEN), [#296](ISSUE-0296.md) `P6-ART-05` (OPEN), [#297](ISSUE-0297.md) `P6-ART-06` (OPEN), [#298](ISSUE-0298.md) `P6-ART-07` (OPEN), [#299](ISSUE-0299.md) `P6-GD-02` (OPEN), [#300](ISSUE-0300.md) `P6-GD-03` (OPEN), [#307](ISSUE-0307.md) `P6-BE-01` (OPEN), [#308](ISSUE-0308.md) `P6-BE-02` (OPEN), [#309](ISSUE-0309.md) `P6-BE-03` (OPEN), [#310](ISSUE-0310.md) `P6-BE-04` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#114](ISSUE-0114.md) `P6-INT-02`
- **Downstream consumers (wait for this issue):** [#114](ISSUE-0114.md) `P6-INT-02`
- **Readiness at generation:** NOT READY — 23 hard prerequisite(s) open: #105, #106, #107, #108, #109, #110, #287, #288, #289, #290, #291, #293, #294, #295, #296, #297, #298, #299, #300, #307, #308, #309, #310.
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0113.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-28
- **Branch:** integration/113-p6-int-01
- **PR:** [#376](https://github.com/TronkIshere/Luna-Dust/pull/376)
- **Last verified commit:** 3cd54d4, after #291 and #110 passed master validation.
- **Merged commit:** 8b12b263f1e7d136623cec5c5a85e6003e3ca58f
- **Work completed:** Integrated the canonical first Ruins survey and real settlement before Lamp-Keeper, Root-Mother and Moonwatch. Existing room cues now play in place, and the epilogue precedes the Canto II hook.
- **Files changed:** Canto campaign, V4 solo route selection, packaged solo and social validation, and the linked evidence.
- **Tests run and results:** Exported Windows solo recording completed New Game through the ending with five durable extraction receipts. Independent Java replay matched all five traces. Hosted Windows capture verified trade, separate clashes, regrouping, Root-Mother, visible bounty warning and a paid hunt from the same recorded incident. [Acceptance evidence](../phases/evidence/P6_INT01_INTEGRATION.md).
- **AC status:** AC1–AC2 are verified by the solo and hosted recordings. AC3 was accepted under delegated Owner authority, alongside the AI-assisted review. AC4–AC6 passed all 12 checks on the exact PR and master revisions. [Acceptance](https://github.com/TronkIshere/Luna-Dust/pull/376#issuecomment-7232438939) · [Validation](https://github.com/TronkIshere/Luna-Dust/pull/376#issuecomment-7232412835).
- **Final interfaces and contracts:** The two solo story entries reuse the existing quest IDs in the V2 scenario ID field, V4 generation, and the normal extraction/settlement flow. Hosted route IDs and V2 fields are unchanged.
- **Known limitations / remaining work:** The route evidence covers the recorded narrative path and the hosted social cases. Conditional narrative and optional recovery variants are not attested by the solo recording.
- **Blockers:** —
- **Decisions made during execution:** [Delegated canon order](https://github.com/TronkIshere/Luna-Dust/issues/113#issuecomment-7232312695) specifies B17 → B18 → B19 → B20 → B21 → B22. Existing content and settlement are reused.
- **Downstream implications:** #114 takes the verified integrated Canto I build as its pack activation and compatibility baseline.
- **Next exact action:** Start #114 using the verified Canto I build and the recorded pack, V4 and settlement interfaces.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0105.md, ISSUE-0106.md, ISSUE-0107.md, ISSUE-0108.md, ISSUE-0109.md, ISSUE-0110.md; the documents in §C

### Upstream change notices

- 2026-11-28 · #291 / [PR #375](https://github.com/TronkIshere/Luna-Dust/pull/375) supplies the optional signed V4 room_seed in the V2 expedition projection and the authenticated Sanctuary route list. Client and Java consumers use the scoped §8 approval. #113 consumes these after #291 is accepted and verified on master. [Delegated Owner approval](https://github.com/TronkIshere/Luna-Dust/pull/375#issuecomment-7231820999).

- 2026-11-27, [#308](ISSUE-0308.md) adds participant-only Sanctuary trades at `/sanctuary/trades/v1`. At integration, verify that both clients confirm the same revision, each receives the correct inventory and balance, and a sale reconciles to a single balanced ledger transaction. [Two-client evidence](../phases/evidence/P6_BE02_TRADE.md).
- 2026-11-27, [#309](ISSUE-0309.md) adds `/coop/v1` for a shared expedition with a pinned layout and participant-specific deadlines, actions and settlement. Reuse the [two-client joint/split/regroup evidence](../phases/evidence/P6_BE03_COOP.md) in the integrated walkthrough.

- 2026-11-28, [#290](ISSUE-0290.md) adds the [D-39 recovery interface](../../../contracts/recovery/v1.md). Exercise the co-op corpse loot from the correct room and recover a different item on the pinned seed from the Sanctuary board.

### Session log

| Date | Session summary |
|---|---|
| 2026-11-28 | Verified the canonical sequence, five authority settlements and replays, and the recorded V4 social flows. |
