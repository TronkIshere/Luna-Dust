# Session Handoff Template

> Use at the **end** of every session (summary to the user and session-log row in §M) and at the **start** of a session that continues, integrates or recovers work. The durable copy of the state is always the issue's context document §M ([ISSUE_CONTEXT_WORKFLOW.md](ISSUE_CONTEXT_WORKFLOW.md)). This template is the format, not a second store.

## A. Single issue

```markdown
### Handoff — #<N> `<KEY>` — <YYYY-MM-DD>
- Mode: start | continue | recover
- GitHub: <open/closed>; native blockers: <#.. closed / #.. OPEN>
- Branch: <prefix>/<N>-<key> @ <short SHA> (pushed: yes/no) · PR: <url or —>
- Done this session: <bullets, factual>
- Files changed: <paths>
- Tests run: <command> → <result> (<CI link>)
- AC status: <k>/<n> verified (evidence links); unverified: <list>
- Contracts touched: <none | contract/schema/API + change-note link>
- Blockers / open questions: <none | ...>
- Next exact action: <one concrete step>
- Read next session: ISSUE-<N>.md §M, <other files>
```

## B. Multiple prerequisites (two or more completed upstream issues)

Fill this **before editing**, from each prerequisite's §M and from GitHub:

```markdown
### Upstream synthesis — #<N> `<KEY>`
| Prerequisite | Verified closed? | Merged commit | What it delivered (paths/versions) | Interface this issue consumes | Known limitations that matter |
|---|---|---|---|---|---|
| #<P1> `<KEY>` | yes (<date>) | <sha> | ... | ... | ... |
| #<P2> `<KEY>` | yes (<date>) | <sha> | ... | ... | ... |

Inherited decisions (from §D "Inherited upstream context"): ADR-xx → <recorded option>, ...
Conflicts between prerequisites: <none | describe → blocker, change note / new issue #..>
Upstream change notices pending in §M: <none | list + acknowledged>
Combined contract this issue builds on: <one paragraph>
```

## C. Integration issue

```markdown
### Integration plan — #<N> `<KEY>`
| Upstream | Output combined | Boundary (interface/event/data) | Expected behaviour across it | Compatibility check |
|---|---|---|---|---|
| #<A> | ... | ... | ... | contract test / conformance / schema version |

Data/event flow: <A> → <B> → <C> (one line per path)
Integration test cases: <list mapped to the issue's AC>
Failure conditions and handling: <e.g., contract mismatch → change note in owning issue; never patch inside the integration>
Integrated build evidence: <recordings, CI runs>
```

## D. Continuing a previous session

```markdown
### Continuation — #<N>
- §M said: status <..>, last verified commit <sha>, next action "<..>"
- Reality: branch head <sha>; commits since: <n>; uncommitted changes: <none | listed, NOT discarded>; PR/CI: <..>
- Differences reconciled: <list>
- Resuming at: <step>
```

## E. Recovery after an interrupted session

```markdown
### Recovery — #<N> — <date>
- Interruption evidence: <e.g., §M IN PROGRESS, last log row <date>, unpushed commits, failing CI>
- Work found but not recorded in §M: <files/commits> → verified by <tests> | not trusted yet
- Work claimed in §M but not found: <list> → treated as NOT done
- Readiness re-check: blockers <..>, upstream change notices <..>
- Decision: continue on <branch> | restart from origin/master (only with user approval; nothing discarded)
```

## F. §M session-log row

```markdown
| <YYYY-MM-DD> | <mode>: <one-line outcome>; tests <pass/fail>; next: <action> |
```
