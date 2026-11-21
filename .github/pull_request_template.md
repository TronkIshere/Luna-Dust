<!-- Title: [<KEY>] <summary>. Rules: docs/planning/execution/GITHUB_WORKFLOW.md §5–§6 and CONTRIBUTING.md. -->

Closes #<issue-number>

## Summary
<!-- What changed and why, in a few lines. Scope must match the linked issue. -->

## Acceptance Criteria evidence
<!-- One line per AC from the issue, each with a link (CI run, report, screenshot, recording, decision record). "Works locally" is not evidence. -->
- [ ] AC 1 — <evidence link>

## Tests and checks run
<!-- Exact commands and results, plus the CI run link once CI exists. -->
- `python scripts/planning/issue_context.py check --issue <N> --offline` — <result>
- CI: <link or "not yet available">

## Documents updated
- <path> — <what changed> (or "none")

## Contract change notes
<!-- Required when contracts/, content/schemas/, migrations, BlockchainPort or world-state/event schemas change (GITHUB_WORKFLOW.md §8). -->
- None / <version bump, affected issues, consumer approvals>

## External reference code
<!-- CONTRIBUTING.md §6: copyleft is study only; permissive code needs team approval and attribution. -->
- None / <source repository, commit, licence, approval link>

## Checklist
- [ ] Branch follows `<prefix>/<issue-number>-<issue-key-lowercase>` and was created from `origin/master` when the issue was Ready
- [ ] Diff contains only files within the issue's scope
- [ ] Context document §M updated (`docs/planning/issue-context/ISSUE-<NNNN>.md`: status `IN REVIEW`, branch, tests, AC status)
- [ ] Review requested from a qualified independent reviewer (GITHUB_WORKFLOW §5.1). Only if none is available: the owner's solo-review exception comment, linked here, stating why
- [ ] Merge explicitly authorized by the owner for this PR (GITHUB_WORKFLOW §6.1). Review is not merge authorization
