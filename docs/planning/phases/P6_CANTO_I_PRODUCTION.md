# P6 — Canto I Production (Detailed Phase Plan)

> Source: [PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md) §4 P6 · Canto framework: [WORLD_AND_CANTOS.md](../../WORLD_AND_CANTOS.md) §5 · Issues: [PHASE_ISSUE_INDEX.md](../execution/PHASE_ISSUE_INDEX.md#p6--canto-i-production) · Estimate 16–24 weeks (provisional)
> **Owner rulings of 2026-11-26** (D-37…D-47): [CANTO_I_PRODUCTION_SPEC.md](../../CANTO_I_PRODUCTION_SPEC.md). The owner holds canon and creative sign-off. Claude produces the art and drafts the text from the owner's Canon Bible (D-45). The envelope is D-37, confirmed in [#100](https://github.com/TronkIshere/Luna-Dust/issues/100) `P6-DEC-01`.

## 1. Overview

| Item | Content |
|------|---------|
| Purpose | Produce Canto I (prologue, Sanctuary, Ancient Ruins, Tidecaves) on the production architecture, with the World Director foundation |
| Objectives | Entry decisions. Canto I plan. Pack setup. Classes, enemies, items and fallen-gear rules. Level design. Art (environment, characters, skills, enemies, portraits, items, front end). Audio. Bilingual narrative. Prologue and front end. World Director foundation. Telemetry. Integration. Playthrough validation. |
| Why it exists | C-10: Canto I is the first public release |
| Expected outcomes | A content-complete Canto I on the online backend: 5 classes with their skills, 8–10 enemies, 4 bosses, 20–25 items, named NPCs and all dialogue in EN and VI. It includes the production Sanctuary and a campaign path playable solo or by a pair. |
| Entry criteria | **Pre-production** (planning page [#103](https://github.com/TronkIshere/Luna-Dust/issues/103) `P6-NAR-01`, art pipeline [#292](https://github.com/TronkIshere/Luna-Dust/issues/292) `P6-ART-00`, audio list [#301](https://github.com/TronkIshere/Luna-Dust/issues/301) `P6-AUD-00`): G1 passed, D-37 confirmed ([#100](https://github.com/TronkIshere/Luna-Dust/issues/100) `P6-DEC-01`), rulings recorded ([#285](https://github.com/TronkIshere/Luna-Dust/issues/285) `P6-DEC-38`), presentation decided ([#286](https://github.com/TronkIshere/Luna-Dust/issues/286) `P6-DEC-43`), canon imported ([#101](https://github.com/TronkIshere/Luna-Dust/issues/101) `P6-DEC-32`). **Pack-dependent production and integration:** [#102](https://github.com/TronkIshere/Luna-Dust/issues/102) `P6-GATE-ENTRY`: G1 passed, P5 DONE and the decisions above recorded (OQ-21 moved to P7, §11). |
| Exit criteria | Five labelled machines complete the revised prologue and the #115 cohort demonstrates start-to-finish Canto I completion under §11. #306 measures normal human first play against C-10's approximately 90-minute target before G2. Migration on real Canto I content. A modifier can be activated without a client update. The owner's creative sign-off. Two clients validate Sanctuary onboarding, direct trade with Canto I gear, a campaign expedition with separate and shared encounters, and fallen-gear looting. |
| Phase-level acceptance | [#115](https://github.com/TronkIshere/Luna-Dust/issues/115) `P6-QA-02` then [#116](https://github.com/TronkIshere/Luna-Dust/issues/116) `P6-GATE-01` |
| Definition of Done | IP-4b ([#114](https://github.com/TronkIshere/Luna-Dust/issues/114) `P6-INT-02`) and the content integration ([#113](https://github.com/TronkIshere/Luna-Dust/issues/113) `P6-INT-01`) accepted |

### 1.1 Entry record — 2026-11-26

**Result: PASS. P6 is IN PROGRESS.** Recorded by [#102](https://github.com/TronkIshere/Luna-Dust/issues/102) `P6-GATE-ENTRY` under the owner's delegation (§11). `/gate-check` was not run (§12 rule 2). Each criterion was checked against GitHub on 2026-11-26.

| Criterion | Evidence | Result |
|-----------|----------|--------|
| G1 passed | [#78](https://github.com/TronkIshere/Luna-Dust/issues/78) `P4-GATE-01` closed; [owner decision](https://github.com/TronkIshere/Luna-Dust/issues/78#issuecomment-7159112440) and [gate proceeding](https://github.com/TronkIshere/Luna-Dust/issues/78#issuecomment-7160294380): pass, with human data owed in #265 | PASS |
| P5 DONE (IP-3, IP-4a) | [#98](https://github.com/TronkIshere/Luna-Dust/issues/98) `P5-GATE-01` closed 2026-11-25 ([closure record](P5_ONLINE_BACKEND_FOUNDATION.md#101-closure-record--2026-11-25)); IP-3 [#93](https://github.com/TronkIshere/Luna-Dust/issues/93) and IP-4a [#97](https://github.com/TronkIshere/Luna-Dust/issues/97) closed and accepted | PASS |
| D-34 confirmed | D-34 is **superseded by D-37**, which the owner decided on 2026-11-26 ([#100](https://github.com/TronkIshere/Luna-Dust/issues/100), PR #313, [record](../../OPEN_QUESTIONS_AND_DECISIONS.md#d-37-decision-record)). The envelope criterion is met through D-37. | PASS (via D-37) |
| OQ-21 decided | The owner ruled on 2026-11-26 that OQ-21 moves to P7 and no longer gates P6 ([ruling on #102](https://github.com/TronkIshere/Luna-Dust/issues/102#issuecomment-7170870077), §11 item 6). #99 is now `P7-DEC-21`. The business model itself is still open, and P6 does not depend on it. | PASS (moved to P7 by owner) |
| D-32 confirmed | [#101](https://github.com/TronkIshere/Luna-Dust/issues/101) closed (PR #314); the Canon Bible is in [docs/canon/](../../canon/LORE_BIBLE_CANTO_I.md) | PASS |
| Rulings D-38…D-42, D-45, D-47 recorded | [#285](https://github.com/TronkIshere/Luna-Dust/issues/285) closed (PR #311) | PASS |
| Presentation D-43, D-44, D-46 decided | [#286](https://github.com/TronkIshere/Luna-Dust/issues/286) closed (PR #312) | PASS |
| Pack conventions validated (ADR-04 part 2) | [#96](https://github.com/TronkIshere/Luna-Dust/issues/96) `P5-ADR-04B` closed; IP-4a [#97](https://github.com/TronkIshere/Luna-Dust/issues/97) accepted | PASS |
| No blocked issue started early | No branch or PR exists for #104, #110, #111 or #112 (`git branch -r`, `gh pr list --state all`, 2026-11-26) | PASS |

**Content baseline** (`/content-audit`): NOT ASSESSED — NO DATA, because there is no systems index. A direct count of `content/` shows the `canto1` pack does not exist yet, and the prototype packs hold 4 classes, 12 gear, 4 ranked enemies, 0 bosses and 6 skills. Every Canto I count (5 classes, 47 skills, 8–10 enemies, 4 bosses, 20–25 items, 2 regions) starts from zero in the `canto1:` namespace. #104 creates the pack.

## 2. Scope

Integrate the [P5 online play checkpoint](P5_ONLINE_BACKEND_FOUNDATION.md#61-two-client-online-play) into the real Sanctuary and Canto I pack. Supply the town layout and trade interaction, define eligible gear in content, and validate campaign paths that support two-character encounters and four-slot shared encounters. Include co-op onboarding, turn countdown feedback and retreat/reunion in the integrated playthrough. Place the [bounty board and designated hunt area](P5_ONLINE_BACKEND_FOUNDATION.md#62-abandonment-bounties) and validate the extraction warning with production content.

- **In scope:** the D-37 envelope. The World Director **foundation** only.
- **Out of scope:** more regions or Cantos. Factions with standing. Crafting. Moonmark (D-40 keeps dust infection as Blight) and Bonds. Event scheduler. Community goals. Dashboard. Marketplace and chain.
- **Deferred:** live events (P8). Next Canto (P8).
- **Assumptions:** the asset budget of spec §5. Claude's throughput is proven by the [#292](https://github.com/TronkIshere/Luna-Dust/issues/292) `P6-ART-00` style slice before mass production.
- **Constraints:** the owner controls canon (D-32, D-45). Content within the pack conventions (ADR-04 part 2). Visual distinctiveness (D-44).
- **Open:** OQ-41 (dialogue tool), OQ-39 (only before the first canonical event, in P8), OQ-05.
- **Replanning triggers:** asset budget overrun > 15% → apply the cut order (ROADMAP §8). Human pacing far from the C-10 target in #306 → Owner review of D-37.

## 3. Workstreams

| Workstream | Issues | Owner type |
|-----------|--------|-----------|
| Entry decisions | [#100](https://github.com/TronkIshere/Luna-Dust/issues/100) `P6-DEC-01`, [#101](https://github.com/TronkIshere/Luna-Dust/issues/101) `P6-DEC-32`, [#285](https://github.com/TronkIshere/Luna-Dust/issues/285) `P6-DEC-38`, [#286](https://github.com/TronkIshere/Luna-Dust/issues/286) `P6-DEC-43`, [#102](https://github.com/TronkIshere/Luna-Dust/issues/102) `P6-GATE-ENTRY` | Owner |
| Narrative and localisation | [#103](https://github.com/TronkIshere/Luna-Dust/issues/103) `P6-NAR-01`, [#109](https://github.com/TronkIshere/Luna-Dust/issues/109) `P6-NAR-02`, [#287](https://github.com/TronkIshere/Luna-Dust/issues/287) `P6-LOC-01` | Claude drafts, owner approves |
| Data and content | [#104](https://github.com/TronkIshere/Luna-Dust/issues/104) `P6-DATA-01` | Content pipeline owner |
| Authoritative rules | [#105](https://github.com/TronkIshere/Luna-Dust/issues/105) `P6-RL-01`, [#288](https://github.com/TronkIshere/Luna-Dust/issues/288) `P6-RL-02`, [#289](https://github.com/TronkIshere/Luna-Dust/issues/289) `P6-RL-03`, [#290](https://github.com/TronkIshere/Luna-Dust/issues/290) `P6-RL-04` | Rules owner |
| Level design | [#106](https://github.com/TronkIshere/Luna-Dust/issues/106) `P6-LD-01`, [#291](https://github.com/TronkIshere/Luna-Dust/issues/291) `P6-LD-02` | Design |
| Art and animation | [#292](https://github.com/TronkIshere/Luna-Dust/issues/292) `P6-ART-00`, [#107](https://github.com/TronkIshere/Luna-Dust/issues/107) `P6-ART-01`, [#293](https://github.com/TronkIshere/Luna-Dust/issues/293) `P6-ART-02`, [#294](https://github.com/TronkIshere/Luna-Dust/issues/294) `P6-ART-03`, [#295](https://github.com/TronkIshere/Luna-Dust/issues/295) `P6-ART-04`, [#296](https://github.com/TronkIshere/Luna-Dust/issues/296) `P6-ART-05`, [#297](https://github.com/TronkIshere/Luna-Dust/issues/297) `P6-ART-06`, [#298](https://github.com/TronkIshere/Luna-Dust/issues/298) `P6-ART-07`. **Placeholder art (D-50), replaced in [P6.5](P6_5_REFACTOR_ASSETS.md).** | Claude (pxl, no skills), functional check only |
| Audio | [#301](https://github.com/TronkIshere/Luna-Dust/issues/301) `P6-AUD-00`, [#108](https://github.com/TronkIshere/Luna-Dust/issues/108) `P6-AUD-01` | Producer chosen in AUD-00 |
| Godot client | [#110](https://github.com/TronkIshere/Luna-Dust/issues/110) `P6-GD-01`, [#299](https://github.com/TronkIshere/Luna-Dust/issues/299) `P6-GD-02`, [#300](https://github.com/TronkIshere/Luna-Dust/issues/300) `P6-GD-03` | Client |
| Online co-op (deferred from P5 §6.1–§6.2) | [#307](https://github.com/TronkIshere/Luna-Dust/issues/307) `P6-BE-01`, [#308](https://github.com/TronkIshere/Luna-Dust/issues/308) `P6-BE-02`, [#309](https://github.com/TronkIshere/Luna-Dust/issues/309) `P6-BE-03`, [#310](https://github.com/TronkIshere/Luna-Dust/issues/310) `P6-BE-04` | Backend + client |
| Live operations | [#111](https://github.com/TronkIshere/Luna-Dust/issues/111) `P6-LO-01` | Backend + client |
| QA and integration | [#112](https://github.com/TronkIshere/Luna-Dust/issues/112) `P6-QA-01`, [#113](https://github.com/TronkIshere/Luna-Dust/issues/113) `P6-INT-01`, [#114](https://github.com/TronkIshere/Luna-Dust/issues/114) `P6-INT-02`, [#115](https://github.com/TronkIshere/Luna-Dust/issues/115) `P6-QA-02`, [#116](https://github.com/TronkIshere/Luna-Dust/issues/116) `P6-GATE-01` | Integration owner role |

## 4. Task dependencies

Native GitHub "blocked by" links are the source of truth. This table summarises them.

| Task | Hard | Feeds |
|------|------|-------|
| DEC-38, DEC-43 | — (owner) | GATE-ENTRY, NAR-01, RL-01, RL-03, RL-04, LOC-01, ART-00, GD-03 |
| [#103](https://github.com/TronkIshere/Luna-Dust/issues/103) `P6-NAR-01` | DEC-01, DEC-32, DEC-38 (pre-production) | LD-01, LD-02, RL-02, RL-03, NAR-02, ART-02 |
| [#292](https://github.com/TronkIshere/Luna-Dust/issues/292) `P6-ART-00` | DEC-01, DEC-38, DEC-43 (pre-production) | ART-01, ART-02, ART-04, ART-06, ART-07 |
| ART-01, ART-07 | ART-00 | INT-01 (ART-07 also feeds GD-02) |
| ART-02 | ART-00, NAR-01 | ART-03, ART-05 |
| ART-03 | ART-02, RL-01 | INT-01 |
| ART-04, ART-06 | ART-00, plus RL-02 or RL-03 | INT-01 |
| [#301](https://github.com/TronkIshere/Luna-Dust/issues/301) `P6-AUD-00` | DEC-01 | AUD-01 |
| [#104](https://github.com/TronkIshere/Luna-Dust/issues/104) `P6-DATA-01` | GATE-ENTRY, [#96](https://github.com/TronkIshere/Luna-Dust/issues/96) `P5-ADR-04B` | RL-01…03, LD-01, LD-02, NAR-02 |
| RL-01 | DATA-01, DEC-38 | GD-01, ART-03 |
| RL-02 | DATA-01, NAR-01 | LD-02, ART-04 |
| RL-03 | DATA-01, NAR-01, DEC-38 | ART-06, GD-03 |
| RL-04 | GATE-ENTRY, DEC-38, BE-03 | INT-01 |
| LD-01, LD-02 | DATA-01, NAR-01 (LD-02 also RL-02) | GD-01, INT-01 |
| LOC-01 | GATE-ENTRY, DEC-38, DEC-43 | NAR-02, GD-02 |
| GD-01 | GATE-ENTRY, LD-01, RL-01 | INT-01 |
| GD-02 | GATE-ENTRY, ART-07, LOC-01 | INT-01 |
| GD-03 | GATE-ENTRY, DEC-43, RL-03 | INT-01 |
| BE-01 | GATE-ENTRY | BE-02, BE-03 |
| BE-02 | BE-01, RL-03 | INT-01 |
| BE-03 | BE-01 | BE-04, RL-04 |
| BE-04 | BE-03 | INT-01 |
| LO-01 | GATE-ENTRY, [#50](https://github.com/TronkIshere/Luna-Dust/issues/50) `P2-ADR-12` | INT-02 |
| [#113](https://github.com/TronkIshere/Luna-Dust/issues/113) `P6-INT-01` | all rules, level, narrative, localisation, art, audio and client issues | INT-02 |
| [#114](https://github.com/TronkIshere/Luna-Dust/issues/114) `P6-INT-02` | INT-01, LO-01 | QA-02 |

## 5. Parallel development

| Group | Tasks | Shared | Coordinate |
|-------|-------|--------|-----------|
| Decisions | DEC-32, DEC-38, DEC-43 now (approved 2026-11-26, §11). DEC-01 after G1 (passed). | — | — |
| Pre-production | NAR-01, ART-00, AUD-00, then ART-01, ART-02, ART-07 | Canon Bible, art bible | The owner signs off each asset group |
| Production | BE-01…04, RL-01…04, LD-01…02, NAR-02, LOC-01, ART-03…06, GD-01…03, AUD-01, LO-01, QA-01 | Canto I pack, IDs, string tables | The pack ID registry has one owner. New sounds go to AUD-00. |
| Integration | INT-01 → INT-02 → QA-02 → GATE | — | Integration owner role |

## 6. Integration checkpoints

| Checkpoint | Upstream | Result | Tests | Failure/recovery |
|-----------|----------|--------|-------|------------------|
| [#113](https://github.com/TronkIshere/Luna-Dust/issues/113) `P6-INT-01` Content | 23 production issues | Canto I playable from the cliff to the ending, beats in order, in EN and VI | Playthrough + beat checklist + content inventory + suites | Cut order if content can't converge |
| [#114](https://github.com/TronkIshere/Luna-Dust/issues/114) `P6-INT-02` IP-4b | INT-01, LO-01 | Server-activated pack, real-save migration, WD modifier on a Canto I region | Activation/version, migration, risk preview | Block release until it passes |

## 7. Testing strategy

- Pack validation in CI, including EN/VI string coverage.
- Asset validator in CI (palette, cell size, baseline, outline, frame jumps).
- Boss simulations (common-gear win rate) for all four bosses.
- Generator invariants on Ruins and Tidecaves rooms.
- Fallen-gear transfer, window and burn tests on the server.
- Accessibility and presentation invariance (state hash unchanged).
- Telemetry queries.
- New-player playthroughs (≥ 8; machine runs labelled as such).
- Migration on real content.

## 8. Risks

| Risk | P/I | Warning signs | Mitigation | Fallback | Gate |
|------|-----|---------------|-----------|----------|------|
| Scope beyond the playtime target | H/H | Two regions and four bosses exceed it | D-37 envelope, producer check | Cut order | [#100](https://github.com/TronkIshere/Luna-Dust/issues/100) `P6-DEC-01` |
| Art throughput and quality of large combat rigs | H/H | Slice pass rate below one half, much hand fixing | Style slice first, key frames plus code in-betweens, paper-doll layers | Fewer frames, fewer variants | [#292](https://github.com/TronkIshere/Luna-Dust/issues/292) `P6-ART-00` |
| Vietnamese text fit | M/M | Glyph or overflow test fails | 12 px font, overflow tests | Raise the UI layer only (D-43) | [#287](https://github.com/TronkIshere/Luna-Dust/issues/287) `P6-LOC-01` |
| 1080p detail tier looks uneven | M/L | Visible uneven pixels | Check in the slice | 3× density | [#292](https://github.com/TronkIshere/Luna-Dust/issues/292) `P6-ART-00` |
| Look too close to genre peers | M/H | Review finds borrowed signifiers | D-44 rules | Redesign the signifier | [#286](https://github.com/TronkIshere/Luna-Dust/issues/286) `P6-DEC-43` |
| Canon inconsistency | M/M | Contradicting beats | Canon Bible (D-32) with errata | Owner arbitration | [#103](https://github.com/TronkIshere/Luna-Dust/issues/103) `P6-NAR-01` |
| Content IDs breaking saves | L/H | Validation failures | E-16 conventions | Migration fix before release | [#114](https://github.com/TronkIshere/Luna-Dust/issues/114) `P6-INT-02` |

## 9. Deliverables

Canon Bible in the repository · Canto I planning page · Canto I content pack (classes, enemies, items, levels, art, audio, EN/VI narrative) · art bible and validator · front end (title, loading, Settings) · prologue and accessibility v1 · fallen-gear recovery · World Director foundation · telemetry · integrated build · playthrough report.

## 10. Phase closure

### 10.1 Closure record — 2026-11-28 ICT

[#116](https://github.com/TronkIshere/Luna-Dust/issues/116) accepts P6 content completeness under the [recorded delegated Owner disposition](https://github.com/TronkIshere/Luna-Dust/pull/379#issuecomment-7233479413). The [gate evidence](evidence/P6_GATE_CONTENT_REVIEW.md) records the inventory, batched audio and EN/VI narrative sign-off, IP-4b pack and live modifier behavior, D-39 recovery and eight completed machine chapter runs.

The five revised T01–T15 prologue measurements accepted in #110 and the chapter cohort median of 807.207 seconds are machine evidence. The [delegated Owner revision](https://github.com/TronkIshere/Luna-Dust/issues/116#issuecomment-7233653777) sets approximately 90 minutes as the target for a normal human first playthrough. Actual pacing is due at [#306](https://github.com/TronkIshere/Luna-Dust/issues/306) before G2. D-50 assigns the creative asset review to the P6.5 owner.

## 11. Owner delegation for the unattended run (2026-11-26)

The owner asked Claude to run all of P6 end to end without supervision, and ruled in chat on 2026-11-26:

1. **Decisions approved now.**
   - [#100](https://github.com/TronkIshere/Luna-Dust/issues/100) `P6-DEC-01` (D-37), [#285](https://github.com/TronkIshere/Luna-Dust/issues/285) `P6-DEC-38` (D-38…D-42, D-45, D-47), [#286](https://github.com/TronkIshere/Luna-Dust/issues/286) `P6-DEC-43` (D-43, D-44, D-46, including Claude's proposals in spec §4) and [#101](https://github.com/TronkIshere/Luna-Dust/issues/101) `P6-DEC-32` (Lore Bible as the Canon Bible) are approved as written in [CANTO_I_PRODUCTION_SPEC.md](../../CANTO_I_PRODUCTION_SPEC.md).
   - The run records them through docs PRs and closes the issues.
2. **Review and merge.** As in the P2–P4 delegation, documented AI-assisted review replaces the owner PR review. A scoped PR is squash-merged once its acceptance criteria, dependencies, review and local validation pass. Close and verify each issue before starting its successor, and keep the review, validation output and merge SHA. No Claude co-author lines.
3. **Creative sign-off is batched.**
   - Each asset group and text set records a self-check against the spec checklist, with captures.
   - The owner reviews all of it once at [#116](https://github.com/TronkIshere/Luna-Dust/issues/116) `P6-GATE-01`. Changes the owner asks for then become follow-up issues.
   - **Art is excluded (D-50, 2026-11-26).** Phase 6 art is placeholder and only gets a functional check. The art review moves to the group reviews of [P6.5](P6_5_REFACTOR_ASSETS.md).
4. **New-player criteria** ([#110](https://github.com/TronkIshere/Luna-Dust/issues/110) `P6-GD-01`, [#115](https://github.com/TronkIshere/Luna-Dust/issues/115) `P6-QA-02`) are met with machine runs, labelled as machine runs and never reported as human sessions. The human data is owed in [#306](https://github.com/TronkIshere/Luna-Dust/issues/306) `P7-QA-06` before G2.
5. **Audio.** Claude produces the SFX with procedural tools. Music and ambience come from CC0 or CC-BY libraries, never non-commercial licences, with every licence recorded in the credits. A composer may replace them later.
6. **OQ-21** (business model, [#99](https://github.com/TronkIshere/Luna-Dust/issues/99) `P7-DEC-21`) moves to P7 and no longer gates P6.

**Defaults for questions the owner did not answer.** Record each use in the issue's §M.

- **OQ-41 dialogue tool:** Dialogue Manager for the dialogue text, with quests and outcomes as server-readable ID-keyed data (R-6 recommendation).
- **Playtime:** the run measures and reports Canto I's length at QA-02 and does not cut content on its own. The owner decides at the gate.
- **Fonts and libraries:** OFL, CC0 or CC-BY only, with a licence record.
- **Guild-name filter:** EN and VI word lists authored by Claude.
- **Working names:** working names from spec §5.3 stand unless NAR-01 finds a canon conflict.
- **Stop and ask the owner only when:**
  - a change would break C-1…C-14 or a decided D-row;
  - real money, a public release or an external publication is involved;
  - two upstream decisions contradict each other.

### 11.1 Owner update on 2026-11-27 (18:33–18:45 ICT)

The campaign operator relayed the decisions of Project Owner Nguyễn Hữu Trọng for this time window. Hunny-17 is authorized to exercise delegated technical judgment and determine the scope of routine implementation, testing and audio decisions. The Owner explicitly authorized PRs #357 and #352 to use the existing P6 AI-assisted review and squash-merge procedure once their own checks pass. This record carries forward the actual review, validation, acceptance and closure requirements. [Authorization and review record](https://github.com/TronkIshere/Luna-Dust/pull/357#issuecomment-7217659942)

- #110 adopts the contributor's story-aligned prologue without the old three tutorial fights. The approved T01–T15 route and its progression outcome replace that part of the previous acceptance check. Guild naming, accessibility and new-player evidence retain their criteria. [Revised issue and decision](https://github.com/TronkIshere/Luna-Dust/issues/110)
- The Owner approved the submitted #308 and #309 proposals. Hunny-17 owns their implementation and testing. Follow §8 for sequencing, interface consumers, compatibility and downstream notices. [Trade approval](https://github.com/TronkIshere/Luna-Dust/issues/308#issuecomment-7217697375) · [Co-op approval](https://github.com/TronkIshere/Luna-Dust/issues/309#issuecomment-7217697789)
- #301 uses the existing audio candidates and records the legitimate cut decisions for batched creative review at #116. A technical result records exactly what was tested. Human creative review, playtesting and G2 release remain accountable to their recorded gates.
- Trần Tuấn Minh owns Phase 6.5. The Hunny-17 campaign excludes its assets and issues #326–#332. Defer work whose entry or acceptance depends on incomplete Phase 6.5 and continue other eligible Phase 7 work. The release gate still requires the Owner's decision.


## 12. Tools and skills

Each P6 issue lists its skills under **Implementation guidance → Skills**. These rules apply to all of them.

| Tool | Where | Use |
|------|-------|-----|
| `pxl-pixel-art` ([pxl](https://github.com/crsolver/claude-pxl), MIT) | `~/.claude/skills/pxl-pixel-art`, Node ≥ 22.18 | All pixel art. Sources live in `art/src/**/*.px.js`, are built to PNG and sheet JSON, and the `out/_preview` images are read back before every commit. `pxl serve` gives a live view. **D-50:** the Phase 6 asset issues use the pxl tool without loading this skill, and the art is placeholder. P6.5 uses Pixel Lab through MCP. |
| Claude Code Game Studios ([CCGS](https://github.com/Donchitos/Claude-Code-Game-Studios) 1.3.0, MIT) | skills in `~/.claude/skills`; agents, docs, engines and scripts in `.claude/`; `project.yaml` | Design, art-spec, UX, narrative, level, audio, balance, audit and QA skills, as listed per issue. `project.yaml` sets `automation: autonomous` and `rigor: minimal` (solo review, no director-agent gates). The CCGS `settings.json`, hook registration and rules are **not** enabled. |
| `ponytail:ponytail-review` or `/code-review` | plugin | Review of every code PR before the squash merge. Its output is the AI-assisted review of §11 item 2. |
| `run` | built-in | Launch the Godot build for captures (Godot 4.7.2 at `D:\Games\Godot`). |
| context7 MCP | MCP | Current Godot and Spring Boot API documentation before using an API. |

1. **The repository wins.** A studio skill writes to the path the issue names, never to its default `design/` or `production/` tree. The studio's story pipeline (`/create-epics`, `/create-stories`, `/sprint-plan`, `/dev-story`, `/story-readiness`) is not used: GitHub issues and §M replace it.
2. **Never unattended:** `/gate-check`, `/setup-engine` (Godot 4.7.2 is already pinned), `/hotfix`, `/day-one-patch`, `/start`, `/brainstorm` and `/prototype`. These always ask the user or change project-wide settings.
3. **Decision logs.** Copy each logged decision of an autonomous skill into the issue's §M under "Decisions made".
4. **Team skills** (`/team-*`) spawn CCGS agents. Use them only where an issue lists them, to keep the run's cost in check.
5. **Audio.** Procedural SFX tools are committed under `tools/audio/`. Library music and ambience are CC0 or CC-BY only, with each licence in the credits.
6. **Validation.** `python scripts/ci/validate_local.py`. If its Docker step hangs, mark it BLOCKED and run `--godot-only`. One 2-hour soak after a fix is enough.
