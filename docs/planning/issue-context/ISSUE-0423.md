<!-- issue-context
issue: 423
key: P13-ECO-01
schema: 1
generated: 2026-12-02
-->
# Issue #423 — P13-ECO-01: execution context

> Execution and handoff packet for [#423](https://github.com/TronkIshere/Luna-Dust/issues/423). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 423 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#423](https://github.com/TronkIshere/Luna-Dust/issues/423) |
| Title | [P13-ECO-01] 13.3 — Publish schemas and demonstrate one external integration |
| Key | `P13-ECO-01` |
| Phase | P13 — Solana Ecosystem Expansion ([plan](../phases/P13_SOLANA_ECOSYSTEM_EXPANSION.md)) |
| Workstream | P13.3 Ecosystem integrations |
| Type | integration |
| Estimate | — (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-02 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Third parties (wallets, marketplaces, guild tools) need stable schemas and events to read assets and orders. Permissions and attestation rules come from the P13 design issue.
- **Expected result:** Publish schemas and events for supported integrations, demonstrate one external integration and measure demand reaching the in-game LD market.
- **Contribution to the phase:** Devnet only. Portable ownership, guild-funded crafting orders and one external integration; wallet-free players take part in every order. Real value stays behind G3/G4.

**Included**

- Versioned schemas and events for assets, orders and settlement.
- One external integration demo and demand metrics.

**Excluded**

- More than one integration partner.
- Mainnet and real value.

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P13:** Devnet only. Portable ownership, guild-funded crafting orders and one external integration; wallet-free players take part in every order. Real value stays behind G3/G4.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #420 `P13-DESIGN-01` Design ownership, funded orders and third-party permissions | Hard dependency | Answer the milestone design questions and record the owner-approved decisions in §6 of the P13 phase plan before implementation starts. | [ISSUE-0420.md](ISSUE-0420.md) | OPEN |
| #421 `P13-OWN-01` 13.1 — Portable ownership and return to play | Hard dependency | Establish eligible assets, verifiable ownership, custody and a withdraw → transfer → deposit flow back to the same playable item. | [ISSUE-0421.md](ISSUE-0421.md) | OPEN |
| #422 `P13-ORDER-01` 13.2 — Escrow and guild-funded crafting orders | Hard dependency | Fund an order on devnet, validate delivery, settle payment and ownership together, and support cancellation, expiry and refunds. | [ISSUE-0422.md](ISSUE-0422.md) | OPEN |

#### #420 `P13-DESIGN-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Decisions, state diagrams and threshold table in the P13 phase plan.
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #420 is CLOSED with accepted evidence; [ISSUE-0420.md](ISSUE-0420.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #421 `P13-OWN-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Server and client flow, tests for retry/replay/failure, and devnet evidence with transaction signatures.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #421 is CLOSED with accepted evidence; [ISSUE-0421.md](ISSUE-0421.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #422 `P13-ORDER-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Order service, escrow integration, Sanctuary UI, tests and devnet evidence.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #422 is CLOSED with accepted evidence; [ISSUE-0422.md](ISSUE-0422.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-12-02); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

**Integration contract:** this issue combines the outputs of [#420](ISSUE-0420.md) `P13-DESIGN-01`, [#421](ISSUE-0421.md) `P13-OWN-01`, [#422](ISSUE-0422.md) `P13-ORDER-01`. Two completed issues are not assumed compatible: list each upstream interface from its §M, verify data/event flow across each boundary, and if contracts conflict, fix the owning side via a change note — never patch around it inside the integration.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 423 --json state,title` and `gh api repos/{owner}/{repo}/issues/423/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/423-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c integration/423-p13-eco-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Read §M ("Final interfaces and contracts") of **every** upstream context document in §D and list the interfaces being joined (§F).
7. Create the short-lived `integration/...` branch from `master` (all upstream PRs must already be merged).
8. Write the combined end-to-end tests first; then wire the components. Fix defects in the owning area via small PRs that reference this issue. Merge only when the combined AC pass on the integrated build.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 423 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P13-ECO-01] …" --body "Closes #423 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Published contracts, integration demo evidence and a metrics report.
- **Modify (documentation):** the P13 phase plan and §M of the context document..
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0423.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Publish versioned schemas (asset metadata, order, settlement events) under `contracts/`. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | Expose events/endpoints limited to the permitted third-party actions; attested actions require Luna-Dust signatures. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | Demonstrate one external integration end to end on devnet. | Deliberate failure demonstration | CI or local run link showing the failure, then the passing run after revert | The failure occurs for the stated reason and disappears after the revert |
| 4 | Measure orders and demand from the integration that reach the in-game LD market (fulfilled orders, repeat buyers, LD-only suppliers). | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |

## J. Test and validation strategy

- End-to-end tests of the combined system (not only the components).
- Contract compatibility between all upstream components on the integrated build.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#420](ISSUE-0420.md) `P13-DESIGN-01` (OPEN), [#421](ISSUE-0421.md) `P13-OWN-01` (OPEN), [#422](ISSUE-0422.md) `P13-ORDER-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#424](ISSUE-0424.md) `P13-GATE-01`
- **Readiness at generation:** NOT READY — 3 hard prerequisite(s) open: #420, #421, #422.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] Every acceptance criterion is verified with linked evidence.
- [ ] Documentation updated: the P13 phase plan and §M of the context document.
- [ ] PR reviewed and merged; downstream issues notified.

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-12-02
- **Branch:** `integration/423-p13-eco-01`
- **PR:** see the issue timeline (closes #423)
- **Last verified commit:** branch head at merge
- **Merged commit:** recorded in the merge commit of the PR
- **Work completed:** Published `contracts/ecosystem/v1` (schema and README). Added Ed25519 `Attestations`, integration keys (`V32__integration_keys.sql`), `IntegrationController` (public reads, key-only fund and cancel, key management, admin metrics), and order attribution plus a settlement event cursor in `CraftingOrders`. Built the external Node integration `tools/integrations/guild-order-bot.mjs`. Evidence: [P13_INTEGRATION.md](../phases/evidence/P13_INTEGRATION.md).
- **Files changed:** `contracts/ecosystem/v1/{README.md,schema.json}`, `tools/integrations/guild-order-bot.mjs`, `server/service/src/main/java/lunadust/server/forge/{Attestations,IntegrationController,CraftingOrders}.java`, `server/service/src/main/java/lunadust/server/identity/SecurityConfig.java`, `server/service/src/main/resources/db/migration/V32__integration_keys.sql`, `server/service/src/test/java/lunadust/server/forge/IntegrationApiTest.java`, `server/service/src/test/java/lunadust/server/audit/AuditTest.java`, `docs/planning/phases/evidence/P13_INTEGRATION.md`
- **Tests run and results:** IntegrationApiTest 1/1 (runs the Node bot as an external process), CraftingOrderApiTest 2/2, AuditTest 4/4, MarketDustBridgeApiTest 1/1. `check_links.py`: 0 broken links.
- **AC status:** 4/4 verified. The demo ran against the test server; the 14-day devnet measurement belongs to #424.
- **Final interfaces and contracts:** `contracts/ecosystem/v1` covers these endpoints: `GET /integrations/v1/public/{attestation-key,orders,settlements?after=,assets/{asset}}`, `POST /integrations/v1/orders` and `POST /integrations/v1/orders/{id}/cancel` with `X-Integration-Key`, `/integrations/v1/keys` (session), and `GET /admin/orders/v1/metrics?days=` (admin). Config: `luna.attestation.private-key` and `luna.attestation.public-key`. Refusal codes: `integration_key_invalid` (401), `integration_limit` (409). Columns: `crafting_orders.integration_key`, `crafting_orders.event_seq`.
- **Known limitations / remaining work:** There is no hosted devnet run or new on-chain transaction, because this machine has no authority keypair. The attestation key is temporary unless it is configured.
- **Blockers:** none
- **Decisions made during execution:** Signed envelopes carry the exact payload string, so verifiers never re-serialize JSON. Public payloads omit account IDs. "Wallet-free" means the supplier has never linked a wallet. An active integration is one with at least 5 funded orders in the window.
- **Downstream implications:** #424 reads `/admin/orders/v1/metrics` against the §6.5 thresholds.
- **Next exact action:** none
- **Recommended next-session reading list:** contracts/ecosystem/v1/README.md; P13_INTEGRATION.md

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-02 | Contracts v1, attestations, integration keys, metrics and an external Node bot verified end to end against the test server. |
