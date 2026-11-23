<!-- issue-context
issue: 14
key: P1-SOL-R5
schema: 1
generated: 2026-11-20
-->
# Issue #14 — P1-SOL-R5: execution context

> Execution and handoff packet for [#14](https://github.com/TronkIshere/Luna-Dust/issues/14). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 14 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#14](https://github.com/TronkIshere/Luna-Dust/issues/14) |
| Title | [P1-SOL-R5] Research R-5 — Solana source code: accounts, programs, wallets, transactions, SPL Token, NFTs, Java clients |
| Key | `P1-SOL-R5` |
| Phase | P1 — Research and Technical Spikes ([plan](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md)) |
| Workstream | Solana simulation |
| Type | research |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Solana learning starts in P1 so the team understands what a real integration module looks like in code. Educational only — no real money.
- **Expected result:** A research note grounded in official examples and Java client source code.
- **Contribution to the phase:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- **Feeds:** [#36](ISSUE-0036.md) `P1-ADR-10` (integration/acceptance checkpoint).

**Included**

- Account model and ownership, programs and instructions
- Wallets and signing (message vs. transaction)
- Transaction construction, lifecycle, confirmation levels, expiry
- SPL Token concepts, NFT/Metaplex concepts (licence review)
- Backend-to-chain boundaries. Java client options (solanaj, Sava, raw JSON-RPC).
- Game-side inventory vs. on-chain ownership

**Excluded**

- Any mainnet or devnet use. Any connection to the game economy.

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P1:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- Educational simulation only: no real money, no mainnet, no token launch, no real NFT trading. Devnet only with explicit owner approval (C-8, ADR-10).
- The game must remain fully playable with the blockchain adapter disabled; chain work is never on the Canto I critical path.
- Shape under evaluation: a `BlockchainPort` in the Java backend, a transactional outbox, mock and local-validator adapters, reconciliation, wallet linking via message signing (no funds) ([TECHNICAL_ARCHITECTURE §10](../../TECHNICAL_ARCHITECTURE.md)).
- P1 spikes (E-12…E-14) are standalone and never connect to the game economy; the integrated module is P9.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/planning/RESEARCH_AND_REFERENCE_PLAN.md](../RESEARCH_AND_REFERENCE_PLAN.md) — §3

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #9 `P1-REF-01` Verify reference repositories — licence, activity, Godot/Java version, actual module paths | Hard dependency | Verify or replace every reference so research notes study real, permitted, relevant source code. | [ISSUE-0009.md](ISSUE-0009.md) | OPEN |

#### #9 `P1-REF-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** RESEARCH_AND_REFERENCE_PLAN.md §4 updated: status VERIFIED/DROPPED per reference with verified facts
- **Decisions/contracts it establishes:** Findings and recommendations in its research note.
- **Check before starting:** #9 is CLOSED with accepted evidence; [ISSUE-0009.md](ISSUE-0009.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** backend module behind `BlockchainPort` (P9); P1 spikes live only on `research/` branches.
- **Paths named by the issue:**
  - `docs/research/R-5_SOLANA.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-10 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-10 | Solana simulation architecture (initial P1, final P9) | [#36](ISSUE-0036.md) `P1-ADR-10` | OPEN | Downstream: this issue provides evidence for it |
| ADR-10 | Solana simulation architecture (initial P1, final P9) | [#135](ISSUE-0135.md) `P9-ADR-10` | OPEN | Downstream: this issue provides evidence for it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 14 --json state,title` and `gh api repos/{owner}/{repo}/issues/14/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/14-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c research/14-p1-sol-r5 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Use only references marked VERIFIED by #9 `P1-REF-01` (or verify them yourself in that issue's format). Read-only: no forks, PRs or issues on external projects; copyleft code is study-only.
7. Cite file paths and the commit SHA studied; separate "learn" from "do not copy".
8. Write the note at the deliverable path following RESEARCH_AND_REFERENCE_PLAN §3.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 14 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P1-SOL-R5] …" --body "Closes #14 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/planning/RESEARCH_AND_REFERENCE_PLAN.md`.
- **Create / deliver:** docs/research/R-5_SOLANA.md (paths: `docs/research/R-5_SOLANA.md`)
- **Modify (documentation):** docs/research/R-5_SOLANA.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0014.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; production paths (`game/`, `server/`, `content/`, `contracts/`): prototypes stay on the research branch; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every R-5 question is answered with cited source files from official examples and at least one Java client | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | A comparison of Java client options exists (features, maturity, licence, Java version) | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | A diagram of the backend ↔ chain boundary is included as input to ADR-10 | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | Licence status of Metaplex sources is explicitly recorded | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 5 | Research note follows the record template (RESEARCH_AND_REFERENCE_PLAN §3) and cites verified sources | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |

## J. Test and validation strategy

- No automated tests. Verification = every claim cites a verified source file and commit.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#9](ISSUE-0009.md) `P1-REF-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** [#10](ISSUE-0010.md) `P1-GD-R1`, [#11](ISSUE-0011.md) `P1-GD-R2`, [#12](ISSUE-0012.md) `P1-GD-R3`, [#13](ISSUE-0013.md) `P1-BE-R4`, [#15](ISSUE-0015.md) `P1-NAR-R6`
- **Integration point:** [#36](ISSUE-0036.md) `P1-ADR-10`
- **Downstream consumers (wait for this issue):** [#36](ISSUE-0036.md) `P1-ADR-10`, [#39](ISSUE-0039.md) `P1-GATE-01`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #9.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/research/R-5_SOLANA.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0014.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-23
- **Branch:** `research/14-p1-sol-r5`
- **PR:** [#175](https://github.com/TronkIshere/Luna-Dust/pull/175)
- **Last verified commit:** `f309b549e28f4aabaa09dac4dc75b2eef20264f5` (combined master, 5/5 local checks).
- **Merged commit:** [`65c7867`](https://github.com/TronkIshere/Luna-Dust/commit/65c7867cd05a2f7ff1a25e87030c0830e85a174b)
- **Work completed:** Inspected pinned reference sources and prepared the R-5 note, SDK comparison and proposed simulation boundary.
- **Files changed:** [R-5_SOLANA.md](../../research/R-5_SOLANA.md), this §M.
- **Tests run and results:** Source inspection and repository validation. Full validation output is attached to the PR.
- **AC status:** Accepted for closure under the owner's AI-assisted review instruction. Evidence and limitations are recorded in [PR #175](https://github.com/TronkIshere/Luna-Dust/pull/175).
- **Final interfaces and contracts:** Research only. The proposed boundary is input to ADR-10.
- **Known limitations / remaining work:** E-12 through E-14 provide runtime evidence. SDK compatibility and local-validator behavior have not been measured in R-5.
- **Blockers:** None for this issue.
- **Decisions made during execution:** Compared both pinned Java SDKs with raw JSON-RPC as a baseline.
- **Downstream implications:** #36 can evaluate the proposed Java port and use upcoming spike results to choose the client. #39 can use the accepted R-5 note as research evidence after merge.
- **Next exact action:** Use the accepted results in the downstream issues listed above.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0009.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
