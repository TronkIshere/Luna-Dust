<!-- issue-context
issue: 114
key: P6-INT-02
schema: 1
generated: 2026-11-26
-->
# Issue #114 — P6-INT-02: execution context

> Execution and handoff packet for [#114](https://github.com/TronkIshere/Luna-Dust/issues/114). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 114 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#114](https://github.com/TronkIshere/Luna-Dust/issues/114) |
| Title | [P6-INT-02] Integration IP-4b — Canto I pack activated by the server with matching client assets, migration on real content |
| Key | `P6-INT-02` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Integration |
| Type | integration |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Proves the episodic model on real Canto I content.
- **Expected result:** The server activates the Canto I pack. A content-version bump migrates real saves.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#115](ISSUE-0115.md) `P6-QA-02` (integration/acceptance checkpoint).

**Included**

- Activation, "update required" path, migration with real Canto I saves, a World Director modifier on the Canto I region

**Excluded**

- Release operations (P7)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #111 `P6-LO-01` World Director foundation — world-state variable(s), modifier activation, pinning, risk-preview display, audit | Integration dependency | The team can activate a modifier for a region via config/admin API without a client update. It is shown in the risk preview and audited. | [ISSUE-0111.md](ISSUE-0111.md) | OPEN |
| #113 `P6-INT-01` Integration — Canto I content: rules + level design + narrative + art + audio + onboarding, playable in sequence | Integration dependency | Canto I playable from start to its ending hook with all content integrated. | [ISSUE-0113.md](ISSUE-0113.md) | OPEN |

#### #111 `P6-LO-01`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Backend module + client display + tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #111 is CLOSED with accepted evidence; [ISSUE-0111.md](ISSUE-0111.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #113 `P6-INT-01`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Integrated Canto I build
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #113 is CLOSED with accepted evidence; [ISSUE-0113.md](ISSUE-0113.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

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

**Integration contract:** this issue combines the outputs of [#111](ISSUE-0111.md) `P6-LO-01`, [#113](ISSUE-0113.md) `P6-INT-01`. Two completed issues are not assumed compatible: list each upstream interface from its §M, verify data/event flow across each boundary, and if contracts conflict, fix the owning side via a change note — never patch around it inside the integration.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 114 --json state,title` and `gh api repos/{owner}/{repo}/issues/114/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/114-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c integration/114-p6-int-02 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Read §M ("Final interfaces and contracts") of **every** upstream context document in §D and list the interfaces being joined (§F).
7. Create the short-lived `integration/...` branch from `master` (all upstream PRs must already be merged).
8. Write the combined end-to-end tests first; then wire the components. Fix defects in the owning area via small PRs that reference this issue. Merge only when the combined AC pass on the integrated build.
9. Issue guidance: **Skills:** `/regression-suite`, `/security-audit`
10. Issue guidance: Skill rules for this phase: P6 plan §12.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 114 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-INT-02] …" --body "Closes #114 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Evidence in staging
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0114.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Pack activation works only with the matching client version (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | Saves created before a Canto I content bump load correctly afterwards (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | A modifier activated on the Canto I region appears in the risk preview without a client update | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Integration tests exercise the combined system end-to-end (not only the individual components) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Contract compatibility between all upstream components verified on the integrated build | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |

## J. Test and validation strategy

- End-to-end tests of the combined system (not only the components).
- Contract compatibility between all upstream components on the integrated build.
- **Tests/measurements named by the AC:** Pack activation works only with the matching client version (test) · Saves created before a Canto I content bump load correctly afterwards (test) · Integration tests exercise the combined system end-to-end (not only the individual components)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#111](ISSUE-0111.md) `P6-LO-01` (OPEN), [#113](ISSUE-0113.md) `P6-INT-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#115](ISSUE-0115.md) `P6-QA-02`
- **Downstream consumers (wait for this issue):** [#115](ISSUE-0115.md) `P6-QA-02`
- **Readiness at generation:** NOT READY — 2 hard prerequisite(s) open: #111, #113.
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0114.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-28
- **Branch:** integration/114-p6-int-02
- **PR:** [#377](https://github.com/TronkIshere/Luna-Dust/pull/377)
- **Last verified commit:** cd83ccc, the verified #113 chapter and closure evidence.
- **Merged commit:** 7ab53e7da1555a216ed8c7e9f1618aafbadd03c9
- **Work completed:** Packaged clients declare the bundled Canto and core manifests. The Canto co-op Embark enforces the active pack using existing compatibility rules. Verified activation, a real pre-bump V4 save and World Director preview in isolated staging.
- **Files changed:** Godot manifest extraction, Canto co-op Embark compatibility and update message, the staging validator and acceptance evidence.
- **Tests run and results:** The Windows/Java/PostgreSQL IP-4b runner passed activation v1 and v2, stale and missing header rejection, cold replay of both existing company projections, two resumed settlements, and two new Windows clients displaying the activated risk and extracting. [Staging evidence](../phases/evidence/P6_INT02_PACK.md).
- **AC status:** All five AC verified on staged production Canto data. The exact reviewed head and master both passed 12/12. [Evidence and review](https://github.com/TronkIshere/Luna-Dust/pull/377#issuecomment-7232706682).
- **Final interfaces and contracts:** Existing X-Content-Packs declaration, v2/co-op envelopes and World Director Ruins modifier. The compatible staging bump increments the manifest without changing production IDs or saved-state formats.
- **Known limitations / remaining work:** The staging bump verifies compatible content. Changes to simulation rules or removals of released IDs require the existing archive/migration procedure.
- **Blockers:** —
- **Decisions made during execution:** Use the existing Ruins modifier, the production V4 Canto content and a staging-only manifest bump. Existing archive policies remain in force.
- **Downstream implications:** #115 consumes the verified Canto package and the staged World Director activation.
- **Next exact action:** Start #115 on the verified Canto I build and staged World Director evidence.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0111.md, ISSUE-0113.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
