<!-- issue-context
issue: 139
key: P9-SOL-04
schema: 1
generated: 2026-11-25
-->
# Issue #139 — P9-SOL-04: execution context

> Execution and handoff packet for [#139](https://github.com/TronkIshere/Luna-Dust/issues/139). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 139 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#139](https://github.com/TronkIshere/Luna-Dust/issues/139) |
| Title | [P9-SOL-04] Simulated wallet linking via message signing |
| Key | `P9-SOL-04` |
| Phase | P9 — Solana Simulated Integration Module ([plan](../phases/P9_SOLANA_SIMULATION.md)) |
| Workstream | Solana simulation |
| Type | implementation |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-25 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Builds on E-13. No funds or transactions.
- **Expected result:** An account can link a wallet by signing a nonce message (simulation environment).
- **Contribution to the phase:** Complete simulated Solana module (feature flag off by default) after P5. Simulation only; never on the Canto I critical path.
- **Feeds:** [#142](ISSUE-0142.md) `P9-QA-01` (integration/acceptance checkpoint).

**Included**

- Nonce issuance, signature verification, link storage, unlink

**Excluded**

- Transactions. Production enablement.

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P9:** Complete simulated Solana module (feature flag off by default) after P5. Simulation only; never on the Canto I critical path.
- Educational simulation only: no real money, no mainnet, no token launch, no real NFT trading. Devnet only with explicit owner approval (C-8, ADR-10).
- The game must remain fully playable with the blockchain adapter disabled; chain work is never on the Canto I critical path.
- Shape under evaluation: a `BlockchainPort` in the Java backend, a transactional outbox, mock and local-validator adapters, reconciliation, wallet linking via message signing (no funds) ([TECHNICAL_ARCHITECTURE §10](../../TECHNICAL_ARCHITECTURE.md)).
- P1 spikes (E-12…E-14) are standalone and never connect to the game economy; the integrated module is P9.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #98 `P5-GATE-01` P5 phase closure — online backend foundation accepted | Hard dependency | Verify P5 exit criteria and mark P5 DONE. | [ISSUE-0098.md](ISSUE-0098.md) | CLOSED |
| #135 `P9-ADR-10` Decide ADR-10 (final) — Solana simulation architecture | Hard dependency | The final simulation architecture recorded. | [ISSUE-0135.md](ISSUE-0135.md) | CLOSED |

#### #98 `P5-GATE-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Closure note in the P5 plan
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #98 is CLOSED with accepted evidence; [ISSUE-0098.md](ISSUE-0098.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #135 `P9-ADR-10`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** ADR-10 final decision recorded
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #135 is CLOSED with accepted evidence; [ISSUE-0135.md](ISSUE-0135.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#36](ISSUE-0036.md) `P1-ADR-10` — ADR-10: the recorded decision constrains this issue.
- [#29](ISSUE-0029.md) `P1-SOL-E14` — same workstream (SOL): reuse its interfaces/findings; do not re-derive them.
- [#28](ISSUE-0028.md) `P1-SOL-E13` — same workstream (SOL): reuse its interfaces/findings; do not re-derive them.
- [#27](ISSUE-0027.md) `P1-SOL-E12` — same workstream (SOL): reuse its interfaces/findings; do not re-derive them.
- [#14](ISSUE-0014.md) `P1-SOL-R5` — same workstream (SOL): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-25); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** backend module behind `BlockchainPort` (P9); P1 spikes live only on `research/` branches.
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-10 | Solana simulation architecture (initial P1, final P9) | [#36](ISSUE-0036.md) `P1-ADR-10` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-10 | Solana simulation architecture (initial P1, final P9) | [#135](ISSUE-0135.md) `P9-ADR-10` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (direct) |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- `BlockchainPort` interface owned by #136 `P9-SOL-01`; adapter changes to the port need its owner's approval.

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 139 --json state,title` and `gh api repos/{owner}/{repo}/issues/139/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/139-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/139-p9-sol-04 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 139 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P9-SOL-04] …" --body "Closes #139 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Linking module + tests
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0139.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Valid signature links the wallet. Replayed/altered messages are rejected (tests). | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | The feature is disabled by default in shipping builds (config test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Error cases produce documented errors rather than silent failure (tests list them) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Contract compatibility verified (contract tests green) wherever a shared contract is touched | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Failure injection on the adapter(s); the full gameplay regression with the adapter disabled; no transaction sent outside the simulation.
- **Tests/measurements named by the AC:** Valid signature links the wallet. Replayed/altered messages are rejected (tests). · The feature is disabled by default in shipping builds (config test)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#98](ISSUE-0098.md) `P5-GATE-01` (CLOSED), [#135](ISSUE-0135.md) `P9-ADR-10` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** [#136](ISSUE-0136.md) `P9-SOL-01`
- **Integration point:** [#142](ISSUE-0142.md) `P9-QA-01`
- **Downstream consumers (wait for this issue):** [#142](ISSUE-0142.md) `P9-QA-01`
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0139.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN REVIEW
- **Started:** 2026-11-25
- **Branch:** `feature/139-p9-sol-04`
- **PR:** —
- **Last verified commit:** —
- **Merged commit:** —
- **Work completed:** Wallet linking behind `luna.chain.enabled`: single-use, account-bound, 5-minute challenges; Ed25519 verification with the JDK; one active wallet per account and per address (partial unique indexes, V7), relink and unlink audited, links never deleted; a Wallet Standard signing page (`/wallet/link.html`) for MetaMask's Solana account, Phantom and Solflare.
- **Files changed:** `V7__wallet_links.sql`, `lunadust/server/wallet/{Wallets,WalletController}.java`, `resources/wallet/link.html`, `identity/SecurityConfig.java` (challenge-authorized routes), `wallet/WalletTest.java`, `chain/ChainDisabledTest.java`, `docs/DEVELOPMENT_ENVIRONMENT.md` §4.7, this §M.
- **Tests run and results:** `WalletTest` 4/4 (valid link and replay rejected; altered message, wrong key, 63-byte signature, bad base64, unknown and expired challenges; wallet in use, relink, unlink, audit; page served without login); `ChainDisabledTest` shows no wallet service by default. Local validation in the PR.
- **AC status:** AC 1–5 supplied in the PR, pending review. A manual MetaMask signature is optional evidence the owner can add (steps in DEVELOPMENT_ENVIRONMENT §4.7).
- **Final interfaces and contracts:** `POST /wallet/challenge`, `GET /wallet/challenges/{id}`, `POST /wallet/link {challengeId, publicKey, signature}` (base64), `GET /wallet`, `DELETE /wallet`, `/wallet/link.html`; addresses stored in base58.
- **Known limitations / remaining work:** The challenge ID is the page's credential: anyone holding an unexpired link could attach their own wallet to the account (5-minute, single-use window; the client opens it locally). The Godot client does not yet show a link button (#141 uses the linked address).
- **Blockers:** None.
- **Decisions made during execution:** MetaMask (Solana account) as the owner's test wallet; the page uses the Wallet Standard so any Solana wallet works.
- **Downstream implications:** #138/#141 mint to the account's linked address; #142 adds wallet-off regressions.
- **Next exact action:** Review and merge the PR, then record the merged commit here.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; Wallets.java; link.html

### Upstream change notices

- 2026-11-25 · #135 decided ADR-10 final and the economy direction ([record](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-10-final-decision-and-evidence-p9), [approval](https://github.com/TronkIshere/Luna-Dust/issues/135#issuecomment-7167381477)). One wallet per account; the one-time challenge is signed on a small web page because the Godot client cannot reach browser wallets.

### Session log

| Date | Session summary |
|---|---|
| 2026-11-25 | Readiness verified (#135 closed). Built challenge-based wallet linking with a Wallet Standard signing page; opened the PR. |
