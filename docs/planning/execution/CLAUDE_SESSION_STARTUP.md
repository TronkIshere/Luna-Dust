# Claude Session Startup

> Paste the prompt below into every new Claude session that works on Luna Dust issues. It keeps context cost low: Claude reads the stable project context, the target issue's context document and its **direct** prerequisites' context documents, not the whole project. Rules for maintaining context documents: [ISSUE_CONTEXT_WORKFLOW.md](ISSUE_CONTEXT_WORKFLOW.md).

## Paste-ready prompt

```text
You are continuing work on the Luna Dust repository (TronkIshere/Luna-Dust).
Target issue(s): #<N> [, #<M> ...]   Mode: <start | continue | integrate | recover>
Stated prerequisites (optional): #<P1>, #<P2>

Follow docs/planning/execution/CLAUDE_SESSION_STARTUP.md exactly:
1. Read docs/planning/execution/PROJECT_CONTEXT.md.
2. Read docs/planning/issue-context/ISSUE-<NNNN>.md for each target issue.
3. Read §M (and only the sections it points to) of every direct prerequisite context document listed in the target's §D.
4. Verify on GitHub: the target's state and that every native "blocked by" issue is closed.
   Do not trust my statement or the context document over GitHub.
5. Read only the authoritative documents and sections named in the target's §C/§H, and only the source files and tests relevant to it.
6. Check git: branch, clean tree, existing branch for the issue, merged prerequisite commits.
7. Report a short understanding (goal, prerequisites verified, contracts, files, AC/tests, risks, first action)
   BEFORE editing anything. Stop and ask if the issue is not Ready, a decision is missing, or the context is stale or contradictory.
Do not reread every project document. Do not make owner or ADR decisions. Do not commit, push or merge without my authorization.
```

## The procedure (what the prompt refers to)

### Step 1. Identify the target

- Get the issue number(s) and the mode:
  - **start:** a new issue.
  - **continue:** resume a previous session's work.
  - **integrate:** an integration issue.
  - **recover:** after an interrupted session.
- Find the context documents through [issue-context/INDEX.md](../issue-context/INDEX.md): `ISSUE-<4-digit number>.md`.

### Step 2. Load context (cheap, in this order)

1. [PROJECT_CONTEXT.md](PROJECT_CONTEXT.md) holds the stable facts and hard constraints.
2. The target `ISSUE-NNNN.md`, all sections A–M.
3. For **each direct prerequisite** in §D, read its `ISSUE-NNNN.md` §M: final interfaces and contracts, known limitations, downstream implications. Read other sections only if §M points to them. For **inherited upstream context** in §D, read only the named decision or interface.
4. Read the authoritative documents only at the sections named in §C and §H.

Do **not** read all project documents, all phase plans or the whole issue tree by default.

### Step 3. Verify against reality (GitHub and git win over documents)

```bash
gh issue view <N> --json number,title,state,labels,milestone
gh api 'repos/{owner}/{repo}/issues/<N>/dependencies/blocked_by' --jq '.[] | "\(.number) \(.state)"'
git fetch origin && git status && git branch -a --list "*/<N>-*"
python scripts/planning/issue_context.py check --issue <N>
```

The `gh` commands were verified on this repository. `check --issue` validates the context document against GitHub: title, prerequisites, AC sync and stale ADR status.

- **Ready** means:
  - the issue is open;
  - every native "blocked by" issue is closed;
  - each prerequisite's §M shows `DONE` with a merged commit;
  - the merged code or documents named there exist on `origin/master`.
- If the user says "#X is complete" but GitHub shows it open, or its §M is not `DONE`: **stop and report.** Do not proceed on the claim.
- If a decision issue in §F is still OPEN and is upstream of this issue, implementation is **blocked**. Report it. Do not pick an option.

### Step 4. Combine prerequisite outputs (two or more prerequisites)

For each prerequisite, write one line: *what it delivered → which interface or contract this issue consumes → where it lives (path, version)*. Then check for conflicts:

- two prerequisites assume different versions of the same contract;
- a prerequisite's §M "Known limitations" removes something this issue needs;
- an "Upstream change notice" in the target's §M invalidates part of §D or §F.

A conflict is a blocker. Record it in §M and in an issue comment, and propose a change note or a new issue. Never patch around it silently.

### Step 5. Report understanding before editing

Write five to ten lines:

- the goal;
- the prerequisites verified (with evidence);
- the contracts consumed and produced;
- the files to create or modify;
- the AC and how each will be verified;
- the risks or open questions;
- the first action.

Then proceed. If anything is unclear, stale or contradictory, investigate the authoritative source first. If it is still unresolved, ask.

### Step 6. Work

- Create the branch named in §M (`<prefix>/<issue-number>-<issue-key-lowercase>`) from `origin/master` **only when Ready**, or continue the existing one.
- Update §M at the start (Status `IN PROGRESS`, date, branch), at meaningful milestones, and before the PR. Follow [ISSUE_CONTEXT_WORKFLOW.md](ISSUE_CONTEXT_WORKFLOW.md).
- Stay within the issue's Included scope. Out-of-scope discoveries become new issues.

### Step 7. Finish the session

- Always leave §M current:
  - status;
  - last verified commit;
  - tests run and their results;
  - AC status;
  - the next exact action;
  - a row in the session log.
- Use [SESSION_HANDOFF_TEMPLATE.md](SESSION_HANDOFF_TEMPLATE.md) for the summary you give the user.
- Commit, push or merge only when authorized.

## Recovery after an interrupted session

1. Read the target's §M: status, branch, last verified commit, next exact action, session log.
2. Compare it with reality:
   - `git log --oneline origin/master..<branch>`;
   - `git status` for uncommitted work;
   - `gh pr list --head <branch>`;
   - CI status of the last push.
3. Reconcile differences:
   - **Code exists that §M doesn't mention:** inspect it, record it in §M, and re-run the tests before trusting it.
   - **§M claims something the code doesn't show:** treat the claim as not done.
   - **Uncommitted changes from the previous session:** never discard them. Report them and ask.
4. Re-run the readiness check (Step 3). A prerequisite may have been reopened, or an upstream change notice may have arrived.
5. Add a session-log row ("recovered from …") and continue from the next exact action.

## When the context document is incomplete or stale

Investigate before coding:

- **`check` reports drift** (title, AC, prerequisites): run `python scripts/planning/issue_context.py generate <N> --refresh`. It regenerates A–L from GitHub and keeps §M.
- **§F shows an ADR as OPEN but its issue is closed:** read the recorded decision in ARCHITECTURE_DECISIONS_TO_RESOLVE.md, then refresh.
- **The document references missing files:** check git history and the prerequisites' §M. Record what you find.
