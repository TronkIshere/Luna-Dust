<!-- issue-context
issue: 113
key: P6-INT-01
schema: 1
generated: 2026-11-20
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
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Content streams converge into one coherent experience.
- **Expected result:** Canto I playable from start to its ending hook with all content integrated.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#114](ISSUE-0114.md) `P6-INT-02` (integration/acceptance checkpoint).

**Included**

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
| #105 `P6-RL-01` Canto I systems content in the authoritative rules — enemies, mini-boss, boss mechanics, equipment set | Integration dependency | Mechanics and data for the Canto I enemies, bosses and items. | [ISSUE-0105.md](ISSUE-0105.md) | OPEN |
| #106 `P6-LD-01` Canto I level and encounter design — region room chunks, set pieces, encounter placement | Integration dependency | The playable region layout and encounters, built from the team's plan. | [ISSUE-0106.md](ISSUE-0106.md) | OPEN |
| #107 `P6-ART-01` Canto I art and animation production (per the confirmed asset budget) | Integration dependency | All Canto I sprites, tiles, portraits and animations delivered through the P2 pipeline. | [ISSUE-0107.md](ISSUE-0107.md) | OPEN |
| #108 `P6-AUD-01` Canto I audio and music (team-authored) on the audio-state framework | Integration dependency | Audio-state integration code plus the team's music and sound delivered for Canto I. | [ISSUE-0108.md](ISSUE-0108.md) | OPEN |
| #109 `P6-NAR-02` Canto I narrative and dialogue implementation (team-authored text, tool per OQ-41) | Integration dependency | All Canto I dialogue, readables and quest steps present as data and referenced by ID. | [ISSUE-0109.md](ISSUE-0109.md) | OPEN |
| #110 `P6-GD-01` Onboarding/tutorial flow and accessibility v1 | Integration dependency | A tutorial woven into the first expedition, and the accessibility v1 options. | [ISSUE-0110.md](ISSUE-0110.md) | OPEN |

#### #105 `P6-RL-01`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Rules + content data + tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #105 is CLOSED with accepted evidence; [ISSUE-0105.md](ISSUE-0105.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #106 `P6-LD-01`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Region content in the Canto I pack
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #106 is CLOSED with accepted evidence; [ISSUE-0106.md](ISSUE-0106.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #107 `P6-ART-01`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Assets in the Canto I pack
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #107 is CLOSED with accepted evidence; [ISSUE-0107.md](ISSUE-0107.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #108 `P6-AUD-01`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Audio integration + assets
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #108 is CLOSED with accepted evidence; [ISSUE-0108.md](ISSUE-0108.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #109 `P6-NAR-02`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Narrative data in the Canto I pack
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #109 is CLOSED with accepted evidence; [ISSUE-0109.md](ISSUE-0109.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #110 `P6-GD-01`

- **Why required:** An upstream component that this integration combines.
- **Outputs needed:** Tutorial flow + options menu
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #110 is CLOSED with accepted evidence; [ISSUE-0110.md](ISSUE-0110.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

**Integration contract:** this issue combines the outputs of [#105](ISSUE-0105.md) `P6-RL-01`, [#106](ISSUE-0106.md) `P6-LD-01`, [#107](ISSUE-0107.md) `P6-ART-01`, [#108](ISSUE-0108.md) `P6-AUD-01`, [#109](ISSUE-0109.md) `P6-NAR-02`, [#110](ISSUE-0110.md) `P6-GD-01`. Two completed issues are not assumed compatible: list each upstream interface from its §M, verify data/event flow across each boundary, and if contracts conflict, fix the owning side via a change note — never patch around it inside the integration.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 113 --json state,title` and `gh api repos/{owner}/{repo}/issues/113/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/113-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c integration/113-p6-int-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Read §M ("Final interfaces and contracts") of **every** upstream context document in §D and list the interfaces being joined (§F).
7. Create the short-lived `integration/...` branch from `master` (all upstream PRs must already be merged).
8. Write the combined end-to-end tests first; then wire the components. Fix defects in the owning area via small PRs that reference this issue. Merge only when the combined AC pass on the integrated build.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 113 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-INT-01] …" --body "Closes #113 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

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
| 1 | A full playthrough reaches the ending (recording) | Recorded run of the stated scenario | Video/recording link in the issue or PR | The recording shows the full scenario as worded, without cuts at the critical step |
| 2 | Every story beat in the team's plan occurs in sequence (checklist signed by the narrative lead) | Checklist run | Completed checklist attached (who, when, result per item) | Every checklist item passes or has an accepted, recorded exception |
| 3 | Pack validation, contract and determinism suites pass | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Integration tests exercise the combined system end-to-end (not only the individual components) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Contract compatibility between all upstream components verified on the integrated build | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |

## J. Test and validation strategy

- End-to-end tests of the combined system (not only the components).
- Contract compatibility between all upstream components on the integrated build.
- **Tests/measurements named by the AC:** Pack validation, contract and determinism suites pass · Integration tests exercise the combined system end-to-end (not only the individual components)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#105](ISSUE-0105.md) `P6-RL-01` (OPEN), [#106](ISSUE-0106.md) `P6-LD-01` (OPEN), [#107](ISSUE-0107.md) `P6-ART-01` (OPEN), [#108](ISSUE-0108.md) `P6-AUD-01` (OPEN), [#109](ISSUE-0109.md) `P6-NAR-02` (OPEN), [#110](ISSUE-0110.md) `P6-GD-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#114](ISSUE-0114.md) `P6-INT-02`
- **Downstream consumers (wait for this issue):** [#114](ISSUE-0114.md) `P6-INT-02`
- **Readiness at generation:** NOT READY — 6 hard prerequisite(s) open: #105, #106, #107, #108, #109, #110.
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

- **Status:** NOT STARTED
- **Started:** —
- **Branch:** — (planned: `integration/113-p6-int-01`)
- **PR:** —
- **Last verified commit:** —
- **Merged commit:** —
- **Work completed:** —
- **Files changed:** —
- **Tests run and results:** —
- **AC status:** 0/5 verified
- **Final interfaces and contracts:** —
- **Known limitations / remaining work:** —
- **Blockers:** #105 open, #106 open, #107 open, #108 open, #109 open, #110 open
- **Decisions made during execution:** —
- **Downstream implications:** —
- **Next exact action:** Wait: hard prerequisites #105, #106, #107, #108, #109, #110 are open. Do not create a branch.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0105.md, ISSUE-0106.md, ISSUE-0107.md, ISSUE-0108.md, ISSUE-0109.md, ISSUE-0110.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
