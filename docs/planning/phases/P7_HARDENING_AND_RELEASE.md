# P7 — Canto I Hardening and Release (Detailed Phase Plan)

> Source: [PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md) §4 P7 · G2 criteria: [ROADMAP.md](../../ROADMAP.md) §4 · Issues: [PHASE_ISSUE_INDEX.md](../execution/PHASE_ISSUE_INDEX.md#p7--canto-i-hardening-and-release) · Estimate 4–8 weeks (provisional)

## 1. Overview

| Item | Content |
|------|---------|
| Purpose | Release-grade quality, then the launch of Canto I |
| Objectives | Security delta, representative load, ledger acceptance and a private release candidate after P6.5. G2 and public release are on hold. |
| Why it exists | Trust in permadeath and burning depends on stable saves, settlement and security |
| Expected outcomes | Canto I live, with monitoring and recovery in place |
| Entry criteria | [#116](https://github.com/TronkIshere/Luna-Dust/issues/116) `P6-GATE-01` accepted |
| Exit criteria | ROADMAP G2: Canto I complete start to finish, accepted #306 human pacing evidence against the approximately 90-minute target, no duplicate settlement or item duplication under chaos tests, saves migrate, beta stability acceptable, monitoring and backups in place |
| Phase-level acceptance | [#125](https://github.com/TronkIshere/Luna-Dust/issues/125) `P7-INT-01` then [#126](https://github.com/TronkIshere/Luna-Dust/issues/126) `P7-GATE-G2` |
| Definition of Done | The owner's launch decision is recorded. Release notes published. |

## 2. Approved scope for the current run

[A01–A08 approval, 2026-11-28 ICT](https://github.com/TronkIshere/Luna-Dust/issues/118#issuecomment-7235501323) records the campaign operator's delegated Owner decision.

| Category | Application |
|---|---|
| A01 · Scope | [#118](https://github.com/TronkIshere/Luna-Dust/issues/118) security delta → [#119](https://github.com/TronkIshere/Luna-Dust/issues/119) representative load → [#120](https://github.com/TronkIshere/Luna-Dust/issues/120) full ledger acceptance → accepted [#332](https://github.com/TronkIshere/Luna-Dust/issues/332) → [#125](https://github.com/TronkIshere/Luna-Dust/issues/125) private integration. |
| A02 · Review and merge | The [P7 amendment](https://github.com/TronkIshere/Luna-Dust/issues/118#issuecomment-7235656651) authorizes documented AI-assisted technical review and conditional squash-merge for the scope record and PRs limited to #118, #119, #120 and private #125. Review the exact final head, dependencies, scope, AC evidence and full local validation. Record the checklist before merging and verify master afterward. A changed head requires fresh review and validation. This delegation expires with the approved run. |
| A03 · Defects | Resolve defects within the assigned scope. Track unrelated defects separately. |
| A04 · Thresholds | Define the representative workload and pass thresholds before #119. Maintain 2× expected concurrency and report p95 latency, error rate, settlement throughput and database load. Retain the original thresholds in the evidence. |
| A05 · Economy | The Project Owner is the economy sign-off contact for #120 and may name a qualified reviewer. Preserve the acceptance criteria and the decisions in [#99](https://github.com/TronkIshere/Luna-Dust/issues/99) and [#371](evidence/P7_371_FINANCIAL_PLAN.md). |
| A06 · Infrastructure | Use existing isolated local/staging infrastructure for assigned work. Storefront, signing and release packaging stay deferred. |
| A07 · Developer testing | Reuse QA accounts or provision up to four persistent developer test accounts in isolated development/staging. Run bounded, repeatable batches with existing APIs, scripts and fixtures. Exercise expeditions, rewards, inventory, direct LD sales, barter, co-op, settlement, ownership, retries and reconciliation. Keep labelled synthetic economy and transaction data across sessions, with credentials, wallets and datasets separate from production. Use existing, approved Solana devnet capabilities only where implemented and applicable. |
| A08 · Boundaries | P6.5 stays with its owner. Preserve the P8/P9 decisions and the [#283](https://github.com/TronkIshere/Luna-Dust/issues/283) deferral. Exclude G2, public release, real money, mainnet, valued assets, new features, a new testing framework, a marketplace implementation and a permanent background service. Escalate unresolved critical risks and decisions outside the delegation. |

Cancel [#117](https://github.com/TronkIshere/Luna-Dust/issues/117) and reuse the current validation pipeline. Defer [#123](https://github.com/TronkIshere/Luna-Dust/issues/123) and close [#124](https://github.com/TronkIshere/Luna-Dust/issues/124) by scope decision. Developer play and automation provide synthetic evidence for #120. [#306](https://github.com/TronkIshere/Luna-Dust/issues/306) is deferred for this run and its independent human evidence remains due before G2. The accepted P6 measurements and closed #99, #121 and #122 decisions remain historical records.

## 3. Workstreams

| Workstream | Issues |
|-----------|--------|
| Quality assurance | [#118](https://github.com/TronkIshere/Luna-Dust/issues/118) security, [#119](https://github.com/TronkIshere/Luna-Dust/issues/119) load, [#120](https://github.com/TronkIshere/Luna-Dust/issues/120) ledger and developer testing |
| Operations | Reuse [#121](https://github.com/TronkIshere/Luna-Dust/issues/121) evidence. [#123](https://github.com/TronkIshere/Luna-Dust/issues/123) is deferred. |
| Decisions | [#122](https://github.com/TronkIshere/Luna-Dust/issues/122) `P7-DEC-05`, [#99](https://github.com/TronkIshere/Luna-Dust/issues/99) `P7-DEC-21` (moved from P6 on 2026-11-26; gates #123) |
| Integration and release | [#125](https://github.com/TronkIshere/Luna-Dust/issues/125) `P7-INT-01`, [#126](https://github.com/TronkIshere/Luna-Dust/issues/126) `P7-GATE-G2` |

## 4. Task dependencies

| Task | Hard | Soft | Feeds |
|------|------|------|-------|
| #118, #119, #120 | Accepted [#116](https://github.com/TronkIshere/Luna-Dust/issues/116) | — | Private IP-5 |
| [#125](https://github.com/TronkIshere/Luna-Dust/issues/125) `P7-INT-01` | Accepted #118, #119, #120 and #332 | — | G2 evidence when the Owner lifts the hold |

## 5. Execution order

Work on one assigned issue and one scoped PR at a time in the order in §2. Verify closed and accepted prerequisites before creating the #125 integration branch.

## 6. Integration checkpoints

| Checkpoint | Upstream | Result | Tests | Failure/recovery |
|-----------|----------|--------|-------|------------------|
| [#125](https://github.com/TronkIshere/Luna-Dust/issues/125) `P7-INT-01` IP-5 Private release candidate | #118, #119, #120, #332 | Final-art RC verified end-to-end on production-like development/staging | Existing validation and release checks, labelled pre-RC development/staging save migration without loss, recorded full playthrough, combined end-to-end and contract checks | Public release and G2 remain on hold |

## 7. Testing strategy

Include two-client regression coverage on the release candidate for the shared Sanctuary, direct trade and co-op expeditions. Exercise concurrent offers, retries and disconnects, ledger and inventory reconciliation, timer races, reconnect to separate encounters, and solo play. Use the [P5 acceptance flow](P5_ONLINE_BACKEND_FOUNDATION.md#61-two-client-online-play) with production content. Repeat the [bounty payout and ineligibility checks](P5_ONLINE_BACKEND_FOUNDATION.md#62-abandonment-bounties) against the release ledger.

- Full regression: functional, integration, determinism, contract, migration, E2E.
- Security review and dependency scan.
- Load tests at 2× expected concurrency.
- Ledger reconciliation with zero discrepancies across ≥ 1,000 simulated sessions. Report net supply per session for economy review and distinguish sales transfers from bounty disbursements, rewards and sinks. Verify configured bounty cap and budget, repeat-pair limits and unique inventory and LD movements.
- Reuse the accepted restore drill where applicable.
- Independent human evidence and any public-launch stability disposition remain with G2.

## 8. Risks

| Risk | P/I | Warning signs | Mitigation | Fallback | Gate |
|------|-----|---------------|-----------|----------|------|
| Late settlement/persistence bugs | L/Critical | Beta reconciliation errors | Tested since P5 | Delay G2 | [#126](https://github.com/TronkIshere/Luna-Dust/issues/126) `P7-GATE-G2` |
| Storefront rejection | M/H | Policy conflicts | Decide OQ-05 early | Alternative channel | [#122](https://github.com/TronkIshere/Luna-Dust/issues/122) `P7-DEC-05` |
| Ops immaturity | M/H | Restore drill fails | OPS-01 early | Delay launch | [#121](https://github.com/TronkIshere/Luna-Dust/issues/121) `P7-OPS-01` |

## 9. Deliverables

For this run, deliver the security, load and ledger reports and the private RC evidence. The public release record and release notes belong to the held launch decision.

## 10. Phase closure

[#126](https://github.com/TronkIshere/Luna-Dust/issues/126) `P7-GATE-G2` accepted: every G2 criterion has evidence and the owner records the launch decision.

### 10.1 Owner-directed administrative closure — 2026-11-29 ICT

Project Owner Trọng, as relayed by the project operator, directed that the remaining P7 issues and the phase be closed by Owner decision. “Còn nhiêu issue phase 7, ông cứ đóng. Kêu là quyết định owner. Closed cả phase.” [Recorded decision](https://github.com/TronkIshere/Luna-Dust/issues/126#issuecomment-7243813902).

P7 is **DONE by administrative Owner decision**. The technical engineering scope was accepted through [private IP-5](https://github.com/TronkIshere/Luna-Dust/issues/125#issuecomment-7241824493). Minh's [PR #390](https://github.com/TronkIshere/Luna-Dust/pull/390) was separately Owner-confirmed and merged at `04285ed`. [Milestone 8](https://github.com/TronkIshere/Luna-Dust/milestone/8) is closed with 12 of 12 issues closed.

| Issue | Disposition |
|---|---|
| [#123](https://github.com/TronkIshere/Luna-Dust/issues/123#issuecomment-7243814111) | Administrative closure. Storefront, distribution and public packaging work are deferred. |
| [#306](https://github.com/TronkIshere/Luna-Dust/issues/306#issuecomment-7243814305) | Administrative closure. Independent human new-player evidence remains uncollected. Synthetic developer runs are retained as such. |
| [#126](https://github.com/TronkIshere/Luna-Dust/issues/126#issuecomment-7243813902) | Administrative closure. G2 launch criteria remain unverified and Canto I remains unreleased. |

A later public launch requires fresh Owner authorization and the remaining G2 evidence, including independent human new-player results and distribution checks. P8 remains stopped. The original engineering and release criteria above remain available for future decisions.
