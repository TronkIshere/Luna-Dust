# P16 — Hackathon Submission Readiness

> Planned against `550fbdf` and the 29 November submission review. P16 assembles and verifies the next submission. It does not confer G2 launch readiness, G3/G4 approval, a competition score or a placement.

## 1. Overview

| Entry | Exit | Gate |
|---|---|---|
| P14 and P15 candidate baselines; preparatory copy and pilot recruitment can start earlier. | A public and identity-verified web build, one source of submission links and evidence, video and Product clarity review, player impact results, and one final release evidence package with Owner decision. | `P16-GATE-01` |

Primary source material: [current game vision](../../GAME_VISION.md), [Canto I QA and devnet proof](../../RC2_SOLANA_QA_REPORT.md), [deployment runbook](../../OPERATIONS_RUNBOOK.md) and the team's internal postmortem. Focus on clarity, demonstrability and independent evidence of player value. Keep private feedback, playtest identifiers and raw audit files outside the public bundle.

## 2. Workstreams and dependencies

| Key | Depends on |
|---|---|
| [P16-REQ-01](#p16-req-01--freeze-the-event-and-submission-checklist) | event rules can be researched early |
| [P16-COPY-01](#p16-copy-01--make-the-product-understandable) | REQ-01 |
| [P16-DEMO-01](#p16-demo-01--package-the-playable-and-recorded-demo) | COPY-01, P14-GATE-01, P15-GATE-01 |
| [P16-PILOT-01](#p16-pilot-01--measure-clarity-and-player-behavior) | COPY-01, P15 candidate for recruiting, DEMO-01 for final copy/build comparison |
| [P16-QA-01](#p16-qa-01--run-one-consolidated-acceptance-campaign) | P14-GATE-01, P15-GATE-01, DEMO-01 |
| [P16-PACK-01](#p16-pack-01--assemble-and-rehearse-the-submission) | PILOT-01, QA-01, DEMO-01 |
| [P16-GATE-01](#p16-gate-01--accept-or-hold-submission) | PACK-01 |

Copy and recruitment can start while technical work proceeds. Run understanding checks as product research, not as per-issue software suites. Formal acceptance uses one frozen candidate with a combined case inventory.

## 3. Issue specifications

### P16-REQ-01 — Freeze the event and submission checklist

Read the actual event's current organizer rules and portals, not assumptions from the previous round.

**AC**

- [ ] Checklist names the intended event/track, eligibility, deadline and timezone, video limit, judging fields, live access requirements, team and repo visibility, cluster and pre-existing-work disclosure. Link the organizer's current source and record when it was checked.
- [ ] Define demo mode for each claim: playable without wallet, devnet self-service, restricted QA, recorded fallback, or planned. Set checkpoints for deadline, cutover and rollback with owners.
- [ ] Priorities agree with the audit: no inaccessible Solana claim, no unproven impact claim, and one primary player path.

### P16-COPY-01 — Make the product understandable

Use one player, one decision, one consequence. Start with tactical RPG players choosing between retreat and another room. Explain retention and the optional item ownership use case separately.

**AC**

- [ ] One-liner, profile, web landing, README and video brief agree on the primary audience, why the expedition matters, when Solana helps and what works without a wallet.
- [ ] Page puts the live game first, a clearly labelled Solana walkthrough second, and source/proof next. Each developed-vs-planned feature is labelled. The local audience claim has evidence or is framed as a research question.
- [ ] There is a map from every top-level claim to a playable action, receipt, source path or pilot result. The World Director and later Cantos have appropriate scope labels.

### P16-DEMO-01 — Package the playable and recorded demo

Prepared journey: read enemy intent and light/stress, choose to retreat, view reward/history, then show the same weapon A → wallet A → B → usable item. Include character NFT only as a second concise example when its actual scope can be verified.

**AC**

- [ ] A clean client reaches the game via the public link without installation or wallet. The demo route has one meaningful decision, a readable settlement screen and a clear option to try again.
- [ ] Solana sequence has a stable game ID, actual asset address(es), three matched signatures and final inventory state. Record the supported character example and its transfer/retirement rules in evidence.
- [ ] Video has captions/labels and stays within the selected event limit. Proposed cut is 90–120 seconds where rules allow it. It shows the outcome without audio; label replay, seeded assets, test currency and restricted paths honestly.
- [ ] A fallback clip and Explorer links are independently reachable. If devnet is closed to anonymous users, the visible web demo says so and the Owner evaluates eligibility before accepting submission.

### P16-PILOT-01 — Measure clarity and player behavior

Observe people outside the team. Separate usability, clarity, demand and QA data. Base the presentation on the repo's player psychology and community strategy.

**AC**

- [ ] Do a short unprompted understanding check with five new viewers. Record how many identify the audience, retreat decision, optional role of Solana and correct link. Proposed threshold is at least 4/5 on all four points. If copy changes, recheck the changed hypothesis with new viewers.
- [ ] Pilot with 12–20 external players where feasible, including primary tactical RPG and co-op users. Report n/N for first expedition completion unassisted, voluntary D7 return, voluntary bridge start and success among starters. Use 8/12 completion and 5/12 D7 only as planning targets when N is 12; scale explicitly if the denominator differs.
- [ ] Attach anonymized failure reasons and feedback. Separate assisted sessions, required QA tasks, actual voluntary usage, local-market observations and community plans. Record the true result and remaining gaps if sample or time is insufficient.
- [ ] Map observed failures to changes in entry, gameplay, custody UI or messaging. Do not translate pilot results into invented competition points.
- [ ] Deliver the player psychology, market and financial research brief in §4, with source, method, sample or assumption, finding, decision and owner for each conclusion.
- [ ] Run two comparable rounds where feasible. Use fresh viewers for clarity and distinguish playtest recruitment from verified demand. Apply the proposed stretch checks in §4 and report the actual denominators.
- [ ] Budget the demo and Canto operations separately under a zero-crypto-revenue base case and a downside case. Treat any monetization interest as stated intent unless backed by actual evidence. Keep mainnet and real-value trading outside this phase.
- [ ] Ship a public-safe evidence summary for the README and submission, separating observed player behavior, QA proofs, market hypotheses and financial projections.

### P16-QA-01 — Run one consolidated acceptance campaign

Author the shared formal case catalog here and run it on one frozen candidate. Preserve existing CI, builds, contracts/schema checks and pre-deployment safety controls. Do not add a second bespoke suite to each P14/P15 implementation issue. Reuse archived evidence only when artifact, program, schema, cluster and behavior match. Rerun touched cases plus smoke after fixes; rerun the full campaign only when the baseline changes broadly.

**AC**

- [ ] A single matrix ties cases to Product requirements and P14/P15 ACs, with fixture, browser, role, expected results, recorded outcome and evidence link. Separate local validator, devnet, web and human observations.
- [ ] Single hosted candidate covers clean startup, guest/wallet-free game, Canto endings, two-client reconnect/settlement, offline cache/save behavior, browser scaling/accessibility/locale, and public link/cache/rollback. Use Playwright `@playwright/test` across Chromium, Firefox and WebKit for declared browser automation; check real Wallet Standard signing manually where the extension is not automatable.
- [ ] Contract/devnet suite covers equipment and character identity/custody, listed purchase and escrow expiry, blocked wrong holder, idempotency, restart, stale RPC, recovery and reconciliation; reuse existing Maven/Anchor coverage with versioned inputs where applicable. The matrix distinguishes private funded QA from production eligibility.
- [ ] Store build and program hashes, IDL/pack/schema versions, case results, screenshots and explorer signatures. Zero unresolved blockers affecting wallet-free access, loss/duplication, authority, clarity of the official demo route, or release rules.

### P16-PACK-01 — Assemble and rehearse the submission

Make one small index of what the judge can open and in what order. No private credentials, data or internal review material.

**AC**

- [ ] Bundle contains final copy, web URL, repo/tag, required program addresses, video URL, three Explorer receipts, screenshots, scope/change-attribution statement and applicable verified impact data. Each link is public or accurately marked.
- [ ] Someone new rehearses in a clean session without author guidance, finds the right demo, observes wallet-free play and the explained Solana outcome, and can locate guardrails/known limitations.
- [ ] Runbook names time-of-submission version freeze, rollback and fallback clip owner. Archive a complete local manifest and draft of exact portal fields.

### P16-GATE-01 — Accept or hold submission

Owner checks the evidence and records the final decision separate from any public release or hackathon placement.

**AC**

- [ ] Organizer checklist is fulfilled and latest rehearsal uses the exact production-like build and portal links. Record approve, hold or narrowly scoped waiver with a named Owner and rationale.
- [ ] Confirm evidence completeness, pilot limitations, fallback usability and the devnet activation status. Do not count a recorded/private flow as public self-service.
- [ ] An authorized submitter can take the final package directly to the portal. When submitted, store confirmation and timestamp. Closure of the preparation work can be recorded separately if no event window is open.

## 4. Product research and score improvement

### 4.1 Player psychology

- **Hypothesis:** tactical tension comes from keeping people or gear at risk. The first expedition should make the player notice an enemy intent, understand diminishing light/stress and articulate a reason to retreat or continue. The Chronicle should make the result legible enough to discuss with a friend.
- **Method:** observe fresh solo players and co-op pairs on the same build. Record the first decision, what they thought could be lost, comprehension of death/retreat, memorable character or item, whether they start again, and whether they invite a friend. Ask open questions before explaining the intended answer.
- **Decision:** fix onboarding if players cannot find the decision. Fix feedback if they understand the choice but misunderstand its consequences. If players enjoy the run but do not choose wallet actions, keep the wallet path optional and present its use case only for players with that need.

### 4.2 Market and community

- **Primary segment:** PC tactical/roguelite RPG players, including co-op pairs. Treat lore followers and collectors as secondary hypotheses. Recruit a named local group only when access is real; language availability alone does not establish a local need.
- **Research:** compare two or three actual alternatives by first-session friction, reason to return, co-op invitation and item transfer. Ask what participants use today, what would make them switch, and whether a trade or gift solved something they would otherwise do inside the game. Keep warm/community recruitment and cold recruitment separate.
- **Community retention:** measure unaided first completion, voluntary D7 return, friend invite or scheduled replay, spontaneous bridge start, and completion among starters. Track why people skipped or returned. Report World Director, guild events and later Cantos by availability; mark the retention effects of planned events as hypotheses.

### 4.3 Financial assumptions and operating cost

- **Model:** worksheet with owner, dated sources, currency, unit, time window and assumptions for hosting/database, RPC, monitoring, test-wallet support, art/audio, moderation, QA and Canto staffing. Record fees/rent and time per successful transfer separately from spend in normal wallet-free play.
- **Base and downside:** base assumes zero crypto revenue and shows the cost to run the submission and keep the next Canto accessible. Downside raises usage/support or infrastructure cost and records the funding gap. If evaluating cosmetics or supporter offers, show price interest separately from collected revenue; any revenue sensitivity must be labelled as a scenario.
- **Decision:** define what work fits the available budget, spending limits and the point at which to shrink demo scope. Never offer estimated token returns or treat QA trade volume as market demand.

### 4.4 Stretch evidence for a 9-plus self-assessment

| Dimension | Proposed stretch evidence | What to do with a miss |
|---|---|---|
| Clarity | After a brief first-page read, at least 9/10 fresh viewers identify the main audience, retreat decision, optional Solana use and right next link without prompting. Retest changed copy with a new cohort. | Fix the earliest misunderstood phrase, screen or button and measure it again. |
| Demo and pitch | An independent viewer starts a wallet-free game from a public link, sees a fallout from one decision, then follows the same sword through escrow/gift, finality and equip with accessible receipts. Rehearse fallback and label any recorded segment. | Remove friction or narrow claims to the proven route; keep the fallback evidence public. |
| Real-world impact | Two comparable rounds where feasible, with sample sizes and D7 windows reported, show repeated use of the core game and concrete co-op, invitation, or voluntary item-transfer behavior. Report both demand and non-use, including successful transfer and assistance counts. | Treat weak signals as research results, revise segment or scope and retain the real numbers. |

These are internal stretch checks, not official judging weights or a promise of a score. Link the verified results and their limitations beside the corresponding claim in the README and submission. Keep participant identifiers and raw private reports out of the public bundle.

## 5. Official sources

[Dev3pack FAQ](https://hack.dev3pack.xyz/faq) for the historical benchmark. Verify the applicable event under REQ-01. [Playwright browser projects](https://playwright.dev/docs/browsers) for the shared browser run.
