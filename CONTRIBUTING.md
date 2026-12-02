# Contributing to Luna Dust

This guide summarises the conventions every issue follows. The full and only workflow definition is [docs/planning/execution/GITHUB_WORKFLOW.md](docs/planning/execution/GITHUB_WORKFLOW.md). Where this summary and that document differ, GITHUB_WORKFLOW.md wins: fix this file in the same PR.

Before starting work, read [PROJECT_CONTEXT.md](docs/planning/execution/PROJECT_CONTEXT.md) (hard constraints) and follow [CLAUDE_SESSION_STARTUP.md](docs/planning/execution/CLAUDE_SESSION_STARTUP.md).

## 1. Issues

- Every piece of work has a GitHub issue. Open one with a template from [.github/ISSUE_TEMPLATE/](.github/ISSUE_TEMPLATE/): **Task**, **Experiment**, **Decision** or **Integration**.
- Each issue has exactly one `phase:P*` label, exactly one `type:*` label and its phase milestone ([GITHUB_WORKFLOW.md §2](docs/planning/execution/GITHUB_WORKFLOW.md#2-labels-and-milestones)).
- Each issue has an execution context document, `docs/planning/issue-context/ISSUE-<NNNN>.md`. Create it with `python scripts/planning/issue_context.py generate <N>`. Its §M (handoff state) is kept current by whoever works on the issue ([ISSUE_CONTEXT_WORKFLOW.md](docs/planning/execution/ISSUE_CONTEXT_WORKFLOW.md)).
- An issue is **Ready** only when every native "blocked by" issue is closed and accepted ([§3.1](docs/planning/execution/GITHUB_WORKFLOW.md#31-issue-states)).

## 2. Branches

- Name: `<prefix>/<issue-number>-<issue-key-lowercase>[-<short-words>]`, e.g. `feature/45-p2-rl-01`. Prefixes: `feature/`, `fix/`, `research/`, `integration/`, `docs/` ([§4.1](docs/planning/execution/GITHUB_WORKFLOW.md#41-naming-deterministic-so-sessions-can-find-the-branch)).
- One issue per branch. Branch from `origin/master` only when the issue is Ready. Never push feature work directly to `master` ([§4.2](docs/planning/execution/GITHUB_WORKFLOW.md#42-rules)).

## 3. Pull requests and review

- Title `[<KEY>] <summary>`; the body follows the [pull request template](.github/pull_request_template.md): `Closes #<N>`, AC evidence, tests run, documents updated, contract change notes, context §M updated ([§5](docs/planning/execution/GITHUB_WORKFLOW.md#5-pull-requests)).
- Required before merge: CI green (once [#5](https://github.com/TronkIshere/Luna-Dust/issues/5) adds it) review under [GITHUB_WORKFLOW §5.1](docs/planning/execution/GITHUB_WORKFLOW.md): by default **≥ 1 approving review by a qualified independent reviewer** (not the author). Only when no such reviewer is available may the Project Owner personally post a documented `Solo-review exception (GITHUB_WORKFLOW §5.1)` comment. That comment is not a GitHub approving review and must never be presented as one. Reviewers check the diff against the issue's scope and every AC against its evidence.
- Changes to shared contracts (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) need a change note approved by every consuming side ([§8](docs/planning/execution/GITHUB_WORKFLOW.md#8-shared-contracts-coordinating-conflicting-changes)).

For PRs covered by an explicit temporary arrangement in [GITHUB_WORKFLOW §5.1](docs/planning/execution/GITHUB_WORKFLOW.md#51-review-policy-hybrid), follow its recorded review and merge terms.

## 4. Merging

- **Who may merge:** only the repository owner, until [#1](https://github.com/TronkIshere/Luna-Dust/issues/1) `P0-DEC-01` records the team and its reviewer roles; the authorised roles will then be recorded here. Authors never merge their own PR without review under §5.1 **and** the owner's explicit authorization of that specific merge. Review and merge authorization are separate requirements. Claude sessions open PRs but merge only with the owner's explicit authorisation for that PR ([§6.1](docs/planning/execution/GITHUB_WORKFLOW.md#61-who-may-merge)).
- Squash-merge by default; merge commits only for `integration/` branches; no rebase-merge.
- Branch protection is unavailable on this plan, so the merger ticks the [manual pre-merge checklist (§6.3)](docs/planning/execution/GITHUB_WORKFLOW.md#63-manual-pre-merge-checklist-replaces-branch-protection) in a PR comment.

## 5. Definition of Done

An issue is done only when ([§3](docs/planning/execution/GITHUB_WORKFLOW.md#3-issue-lifecycle-and-the-six-kinds-of-done)):

- every Acceptance Criterion is checked with linked evidence (PR, CI run, report, recording or decision record — "works locally" is not evidence);
- required checks passed; the PR was reviewed under GITHUB_WORKFLOW §5.1 (a non-author approval, or a documented solo-review exception); and its merge was explicitly authorized and done;
- deliverables exist at the stated paths and the named documents are updated; new files follow [the repository layout](docs/REPOSITORY_LAYOUT.md) (`python scripts/ci/check_layout.py`);
- integration requirements are satisfied;
- context §M is `DONE` with the merged commit, and downstream (**Blocks**) issues were notified.

Code complete, PR approved, merge complete, issue complete, integration complete and phase gate complete are different things; never conflate them.

## 6. Reference-code licence policy

Luna Dust studies many external repositories ([RESEARCH_AND_REFERENCE_PLAN.md](docs/planning/RESEARCH_AND_REFERENCE_PLAN.md)). Before any use, a reference's licence must be verified ([#9](https://github.com/TronkIshere/Luna-Dust/issues/9) `P1-REF-01`). Then:

| Licence | Allowed use |
|---|---|
| **Copyleft** (GPL, AGPL and other copyleft licences) | **Study only.** Read it for ideas; never copy, translate or closely paraphrase its code, data or assets into this repository, including prototypes on `research/` branches. |
| **Permissive** (MIT, Apache-2.0, BSD and similar) | May be adapted **only with team approval** recorded on the issue or PR, and **with attribution**: keep the original copyright and licence notice, and name the source repository, commit and licence in the file header and the PR body. |
| **Non-standard, unclear or none** | Not used until the licence is reviewed and the outcome recorded on the issue. No licence means all rights reserved: study only. |

- A PR that adds adapted external code states it in the template's licence section; reviewers check it.
- If copied code under a disallowed licence is found, remove it and record the incident on the issue (P1 plan risk "Licence misuse").
- Creative work — canonical story, characters, dialogue, quests, music and final art — is written by the team, never by Claude ([PROJECT_CONTEXT.md §4](docs/planning/execution/PROJECT_CONTEXT.md#4-hard-constraints-for-every-issue)).
