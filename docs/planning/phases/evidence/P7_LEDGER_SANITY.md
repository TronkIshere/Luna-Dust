# P7 ledger and economy acceptance evidence

[#120](https://github.com/TronkIshere/Luna-Dust/issues/120) · 2026-11-28 ICT · [Execution plan](https://github.com/TronkIshere/Luna-Dust/issues/120#issuecomment-7236495515)

## Environment and method

The measured backend was `768d1dc9d035f8ed8e5d27054bc588a3a9c71215`. PR #381 advanced the branch base to `eb7b4f9d1a94acae224baf392f081143dadfa2b9`. The backend, wire contracts and economy driver scripts match the measured revision. The later change adds character art, client presentation and three Z4 NPC placements. Final-art integration belongs to #125.

Four dedicated developer accounts were registered in the isolated loopback PostgreSQL staging project. They retained the same account identities and balances through service stops and restarts. The staged database still holds their synthetic transactions. Its service processes stop between batches. Credentials are local to the development environment, and the data attachment uses only synthetic aliases. The chain feature stayed disabled.

The bounded developer batches reused the packaged-client [trade](../../../../scripts/ci/validate_trade_pair.py), [co-op](../../../../scripts/ci/validate_coop_pair.py) and [bounty](../../../../scripts/ci/validate_bounty_pair.py) fixtures. The 1,000-session batch used the existing hosted solo start and retreat commands with the Canto I pack active, in four lanes of 250 sessions. All 1,000 client settlement receipts matched their PostgreSQL rows. Forty evenly spaced retries returned the identical receipt and left exactly one persisted settlement per session.

The hosted solo authority rejected a Canto-named route during setup. The measured short batch therefore used its supported generic expedition route. The added Canto I Root Mother co-op attempt reached the boss with both clients. Its success-path fixture exited early after the companies wiped. PostgreSQL recorded two terminal party-wipe effects, released both rosters and awarded zero LD. The loss is included as an observed economy outcome. The accepted [P6 Canto route evidence](https://github.com/TronkIshere/Luna-Dust/pull/375) covers successful Canto extraction.

## Reconciliation and supply

| Flow | Measured change to spendable LD | Integrity evidence |
|---|---:|---|
| 1,000 hosted early-retreat sessions | 0 total and 0 per session | 1,000 matched settlement rows and 40 matched retries |
| Co-op extraction | +24 | +12 each for both participants. Two company effects and released rosters. One Watch Relic went to the host. |
| Canto I co-op loss | 0 | Two terminal party-wipe effects and both rosters released. |
| Bounty payout | +4 | One payout at the 4 LD cap. The reserved budget went from 24 to 20 LD. |
| Player-to-player LD sale | 0 | 4 LD transferred from buyer to seller. Two inventory effects and balanced ledger legs. |
| Barter | 0 | Two inventory effects and zero LD transfer. |
| Sanctuary rest | −10 | One sink reached the ledger. The retried command returned the original receipt. |
| Synthetic staging credit used to seed the trade fixture | +5 fixture LD | Labelled and excluded from the economy net. |

**Net spendable LD from gameplay and bounty activity was +18.** The four player balances totalled **23 LD**, which equals the gameplay net plus **5 LD** of labelled fixture credit. The remaining **20 LD bounty reserve** is tracked outside spendable player balances. Settlement awards, bounty disbursements, transfers, fixture credit and sinks are distinct. Item ownership and burns are checked independently from currency supply, following [#371](P7_371_FINANCIAL_PLAN.md). [#99](P7_99_BUSINESS_MODEL.md) preserves free wallet-free Canto access and separates potential external markets from this in-game measurement.

PostgreSQL reported **zero reconciliation discrepancies**, **zero negative player balances** and **zero duplicate trade ownership effects, co-op settlement effects, bounty pairs or item-burn groups**. The unchanged [CoopApiTest](../../../../server/service/src/test/java/lunadust/server/coop/CoopApiTest.java) verifies same-day repeat-pair rejection, lost-response retries and one payout. The bounty migration also enforces the unordered pair/day constraint and payout amount. The accepted #119 master suite ran six co-op cases, six trade cases and five settlement cases on the same backend tree.

## Reusable evidence and acceptance

The [session dataset](P7_120_ECONOMY_SESSIONS.csv) contains 1,000 short simulation receipts and nine labelled developer or setup observations. The short batch took 5.841 seconds in the isolated stage. These records support ledger reconciliation and subsequent synthetic experiments. Independent human new-player evidence remains with #306.

### Delegated AC3 acceptance

Trọng's delegation, as relayed by the project operator, authorized the AI-assisted assessment of the measured net LD for this issue. The assessment accepted AC3 on 2026-11-28 ICT for the dataset at commit `8a8d970120d1df503d58b70aa99dd305ecbf380e`. The recorded decision covers 1,000 short sessions, 40 matching settlement retries, zero ledger reconciliation discrepancies and +18 spendable LD from developer gameplay and bounty outcomes. The +5 LD setup credit is reported separately. The bounty payout released 4 LD from the restricted reserve into spendable balances. [Delegated economy decision](https://github.com/TronkIshere/Luna-Dust/pull/385#issuecomment-7236870306).

The assessment covers the tested P7 scope. Long-term balance, affordability, anti-farming readiness and successful full Canto I co-op extraction remain separate questions. All 1,000 short sessions ended in early retreat, and the two Canto I co-op observations ended in losses. The decision preserves the existing reward values, bounty limits, Sanctuary costs and economy contracts.

| AC | Evidence status |
|---|---|
| Separate sales, bounty, rewards and sinks. Verify limits and duplicate prevention. | Measured in the paired fixtures, PostgreSQL and unchanged focused tests. |
| Zero discrepancies after at least 1,000 simulated sessions. | Measured. |
| Report net supply per session and obtain economy-owner review. | Accepted for the measured P7 dataset under the [delegated AC3 decision](https://github.com/TronkIshere/Luna-Dust/pull/385#issuecomment-7236870306). |
| Attach the plan, execution and evidence. | Plan, report and session dataset attached. |
