# Issue Audit Report — all 144 issues and 263 dependencies

> Audit date 2026-11-20. Method:
> - Every issue body was fetched from GitHub and parsed section by section.
> - Every native "blocked by" relationship was fetched (REST and GraphQL `blockedBy`).
> - Bodies were compared with the native dependencies, the phase plans' §4 tables and [INTEGRATION_CHECKPOINTS.md](INTEGRATION_CHECKPOINTS.md).
> - Every issue-specific acceptance criterion was read.
>
> Corrections were applied to GitHub the same day. The matrix reflects the **corrected** state. Readiness verdict: [EXECUTION_READINESS_AUDIT.md](EXECUTION_READINESS_AUDIT.md).

## 1. Summary

| Check | Result |
|-------|--------|
| Issues audited | **144 of 144** (#1–#144). All open, none assigned, no PRs. |
| Labels and milestones | 144/144 have exactly one `phase:` label, one type label and the matching phase milestone |
| Body structure | 144/144 have all sections: Context, Objective, Scope (included/excluded), Prerequisites, Implementation guidance, Deliverables, Acceptance Criteria, Definition of Done, Dependencies, Branch and PR. An **Execution context** section was added to all 144. |
| Prerequisites vs. native dependencies | 144/144: the body's prerequisite list and its "Blocked by" line both equal the native relationships. Every "Blocks" line equals the reverse relationships. |
| Native relationships | **263** checked. **0 cycles.** |
| Integration issues | 13. Each has 2–9 upstream blockers, and every upstream list matches INTEGRATION_CHECKPOINTS.md. |
| Gate coverage | Every issue is upstream of its phase gate, except #131 `P8-DEC-38` and #132 `P8-LO-02`. These are intentionally beyond the P8 first-cycle gate, which allows "explicitly deferred with a reason". |
| Phase-plan dependency tables | All rows in P0–P9 §4 match the native relationships. The plans' E-xx/R-x shorthand and arrow rows resolve correctly. |
| Acceptance criteria | 776 AC in total. 634 are issue-specific; the rest are type-standard. After classification, 734 have an explicit verification method (test, measurement, recording, sign-off, document or artifact inspection, GitHub check, milestone query). The other 42 use "evidence link + reviewer confirms as worded". No AC is vague in the sense of "works correctly", "implement the system" or "test the feature". |
| Issues corrected | **17** (§2), plus the context link on all 144 |
| Issues missing context | 0. 144 context documents exist and are linked from their bodies. |

## 2. Corrections applied to GitHub

| Issue | Defect found | Correction |
|-------|-------------|-----------|
| #3 `P0-ENV-01` | Three generic code AC. "Automated tests … pass in CI" was **unsatisfiable**: CI is created by #5, which is blocked by #3. | Removed them. Added two verifiable template AC that also wire templates to the context system. |
| #4 `P0-ENV-02` | Generic code AC on an environment-guide issue | Replaced with two verifiable AC (every command run verbatim; versions and dates recorded) |
| #5 `P0-ENV-03` | "Contract compatibility" and "error cases" AC inapplicable in P0 | Replaced them with a failing-build demonstration. Added the offline context check to CI scope and AC. |
| #2 `P0-DOC-01` | The baseline scope omitted the new context system | Scope, AC and deliverable now include `docs/planning/issue-context/` and `scripts/planning/`. Added an AC: validator reports 0 errors on master. |
| #9 `P1-REF-01` | Research-note AC on an issue that produces no note | Replaced with a re-checkability AC (date checked, commit SHA) |
| #38 `P1-GATE-G0` | Phase-closure AC ("every issue in the milestone closed", "each phase exit criterion") that a mid-phase gate can never meet | Replaced with G0-specific evidence and recording AC |
| #102 `P6-GATE-ENTRY` | Same defect on an entry check | Replaced with entry-criteria evidence, plus a branch check that blocked issues have not started |
| #79 `P5-ADR-08` | **Coverage gap:** ADR-09 (online transport) is due "P5 (online)", but no issue decided it | Added ADR-09 (online) to scope, deliverables and AC. Title updated. |
| #39, #54, #72, #78, #98, #116, #126, #134, #144 | Placeholder scope ("As described in the objective / anything outside") | Explicit included and excluded gate scope |
| All 144 | No link to an execution context; no handoff step in the DoD | Added an "Execution context" section and a DoD item "Context document §M updated …" |

Nothing was removed from any body except the specific inapplicable AC listed above. No dependency, label, milestone or state was changed: the audit found none wrong. Original bodies are preserved in the audit snapshot (not in the repository).

## 3. Dependency audit

1. **Truthfulness:** no issue can start before its true prerequisites.
   - Every prerequisite stated in the bodies and phase plans is a native relationship.
   - Every native relationship has a stated reason: its kind (Hard, Decision, Integration or Phase gate) in the body.
2. **Multiple prerequisites:** all are represented. 55 issues have two or more native blockers.
3. **Soft dependencies:** 33. None is also a hard blocker, and none is downstream of its issue (which would be impossible). They are recorded in bodies and context documents only, as designed.
4. **ADR gating:**
   - Every P2+ issue is transitively behind #39 `P1-GATE-01`, whose AC require ADR-01/02/03/04 part 1/05/07 part 1/09 local/10 initial to be recorded.
   - P5 platform work is directly behind #79/#80/#81.
   - Pack-dependent work is behind #96.
   - World Director activation is behind #50.
   - P9 is behind #135.
   - Each context document's §F states which open ADRs block it.
5. **Phase closure:** every gate depends on its phase's validation issues. The gate AC require evidence per exit criterion, so closing the component issues cannot close a phase on its own.
6. **Unnecessary serialization:** none found that should be removed. Every hard edge is justified by an output the issue consumes. 35 edges are **transitively redundant** (implied by another path). They were kept because they make the decision or evidence input explicit and add no extra waiting. They are:
   #7 `P0-GATE-01` ← #1, #3; #31 `P1-ADR-02` ← #18; #33 `P1-ADR-04` ← #17; #34 `P1-ADR-05` ← #22; #37 `P1-INT-01` ← #30; #39 `P1-GATE-01` ← #10, #11, #12, #13, #14, #26; #42 `P2-GD-03` ← #32; #43 `P2-GD-04` ← #32; #48 `P2-RL-03` ← #32; #51 `P2-RT-01` ← #34; #52 `P2-INT-01` ← #46; #59 `P3-INT-01` ← #55; #70 `P3-INT-03` ← #59; #86 `P5-BE-05` ← #83; #87 `P5-BE-06` ← #83; #88 `P5-INT-01` ← #84, #85; #90 `P5-BE-07` ← #72, #78; #91 `P5-BE-08` ← #86; #93 `P5-INT-02` ← #90; #102 `P6-GATE-ENTRY` ← #78; #104 `P6-DATA-01` ← #96; #111 `P6-LO-01` ← #50; #134 `P8-GATE-01` ← #127; #135 `P9-ADR-10` ← #36; #139 `P9-SOL-04` ← #98; #141 `P9-INT-01` ← #136, #137.
7. **Documented early starts** (deliberate exceptions to "phase N+1 waits for gate N"):
   - #44 `P2-ART-01` after G0. This is now stated in the P2 plan's entry criteria.
   - #73 `P4-QA-02` after P0.
   - #99/#101 (P6 decisions), #122 `P7-DEC-05` and #128 `P8-DEC-39` after P0.
   - #121 `P7-OPS-01` after P5.
   - The P5 platform track after P1.
   - P6 pre-production (#103, #107, #108) after G1 + D-34.
   - #92 `P5-GD-01` after #84 + the P2 gate. Its completion waits for #90 (soft). The P5 plan and PARALLEL_EXECUTION_PLAN had placed it "after G1" and were corrected.
8. **Critical path:** unchanged (P0 → … → G2, [PARALLEL_EXECUTION_PLAN.md](PARALLEL_EXECUTION_PLAN.md)). After G1, the P5 authority track (#90 → #91 → #93 → #94 → #98) is still on it.

## 4. Matrix (all 144 issues, corrected state)

How to read the columns:

- **Scope incl/excl:** number of included and excluded scope items.
- **Hard deps:** count, and ✓ when body = native.
- **AC specific/total:** issue-specific AC versus all AC, including type-standard AC.
- **AC with explicit method:** classified in §I of each context document.
- **Upstream open ADRs:** ADRs that must be decided before the issue can start.
- **Executable by a new session:** whether the context document plus its prerequisites' §M are sufficient. P5+ documents are refreshed at phase entry (rolling wave, ISSUE_CONTEXT_WORKFLOW §4).

| # | Key | Type | Objective | Scope incl/excl | Hard deps (= native) | Soft | Branch | Deliverables | AC specific/total | AC with explicit method | DoD items | Upstream open ADRs (blocking) | Context | Executable by a new session | Correction applied |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| [#1](https://github.com/TronkIshere/Luna-Dust/issues/1) | `P0-DEC-01` | decision | ✓ | 3/2 | 0 ✓ | — | docs/ | 2 | 6/6 | 5/6 | 9 | — | [ctx](../issue-context/ISSUE-0001.md) | Owner decides; Claude prepares only | — |
| [#2](https://github.com/TronkIshere/Luna-Dust/issues/2) | `P0-DOC-01` | documentation | ✓ | 3/1 | 0 ✓ | — | docs/ | 1 | 6/6 | 6/6 | 8 | — | [ctx](../issue-context/ISSUE-0002.md) | Yes | Scope/AC extended to publish the issue-context system and its validator; validator run added as AC |
| [#3](https://github.com/TronkIshere/Luna-Dust/issues/3) | `P0-ENV-01` | implementation | ✓ | 5/2 | 0 ✓ | — | feature/ | 4 | 6/6 | 6/6 | 8 | — | [ctx](../issue-context/ISSUE-0003.md) | Yes | Removed 3 generic code AC (unsatisfiable: CI is created later by #5, which is blocked by #3); added 2 verifiable template AC tied to the context system |
| [#4](https://github.com/TronkIshere/Luna-Dust/issues/4) | `P0-ENV-02` | implementation | ✓ | 5/2 | 0 ✓ | 1 | feature/ | 3 | 5/5 | 5/5 | 8 | — | [ctx](../issue-context/ISSUE-0004.md) | Yes | Removed 3 generic code AC (no code or CI in this issue); added 2 verifiable environment-guide AC |
| [#5](https://github.com/TronkIshere/Luna-Dust/issues/5) | `P0-ENV-03` | implementation | ✓ | 4/2 | 1 ✓ | — | feature/ | 2 | 5/6 | 6/6 | 8 | — | [ctx](../issue-context/ISSUE-0005.md) | Yes | Replaced inapplicable generic AC (no contracts/error model in P0); added the offline context check to CI |
| [#6](https://github.com/TronkIshere/Luna-Dust/issues/6) | `P0-PLN-01` | documentation | ✓ | 3/1 | 1 ✓ | — | docs/ | 1 | 4/4 | 4/4 | 8 | — | [ctx](../issue-context/ISSUE-0006.md) | Yes | — |
| [#7](https://github.com/TronkIshere/Luna-Dust/issues/7) | `P0-GATE-01` | gate | ✓ | 1/1 | 6 ✓ | — | docs/ | 1 | 7/7 | 7/7 | 9 | — | [ctx](../issue-context/ISSUE-0007.md) | Yes | — |
| [#8](https://github.com/TronkIshere/Luna-Dust/issues/8) | `P1-PLN-01` | documentation | ✓ | 3/1 | 1 ✓ | — | docs/ | 1 | 5/5 | 4/5 | 8 | — | [ctx](../issue-context/ISSUE-0008.md) | Yes | — |
| [#9](https://github.com/TronkIshere/Luna-Dust/issues/9) | `P1-REF-01` | research | ✓ | 3/2 | 1 ✓ | — | research/ | 1 | 4/4 | 4/4 | 8 | — | [ctx](../issue-context/ISSUE-0009.md) | Yes | Replaced research-note AC (this issue produces no research note) with a re-checkability AC |
| [#10](https://github.com/TronkIshere/Luna-Dust/issues/10) | `P1-GD-R1` | research | ✓ | 5/1 | 1 ✓ | — | research/ | 1 | 5/5 | 5/5 | 8 | — | [ctx](../issue-context/ISSUE-0010.md) | Yes | — |
| [#11](https://github.com/TronkIshere/Luna-Dust/issues/11) | `P1-GD-R2` | research | ✓ | 3/1 | 1 ✓ | — | research/ | 1 | 5/5 | 5/5 | 8 | — | [ctx](../issue-context/ISSUE-0011.md) | Yes | — |
| [#12](https://github.com/TronkIshere/Luna-Dust/issues/12) | `P1-GD-R3` | research | ✓ | 3/1 | 1 ✓ | — | research/ | 1 | 4/4 | 4/4 | 8 | — | [ctx](../issue-context/ISSUE-0012.md) | Yes | — |
| [#13](https://github.com/TronkIshere/Luna-Dust/issues/13) | `P1-BE-R4` | research | ✓ | 4/1 | 1 ✓ | — | research/ | 1 | 5/5 | 5/5 | 8 | — | [ctx](../issue-context/ISSUE-0013.md) | Yes | — |
| [#14](https://github.com/TronkIshere/Luna-Dust/issues/14) | `P1-SOL-R5` | research | ✓ | 6/1 | 1 ✓ | — | research/ | 1 | 5/5 | 5/5 | 8 | — | [ctx](../issue-context/ISSUE-0014.md) | Yes | — |
| [#15](https://github.com/TronkIshere/Luna-Dust/issues/15) | `P1-NAR-R6` | research | ✓ | 2/1 | 1 ✓ | — | research/ | 2 | 4/4 | 4/4 | 8 | — | [ctx](../issue-context/ISSUE-0015.md) | Yes | — |
| [#16](https://github.com/TronkIshere/Luna-Dust/issues/16) | `P1-GD-E01` | experiment | ✓ | 2/1 | 1 ✓ | 1 | research/ | 2 | 8/8 | 7/8 | 10 | — | [ctx](../issue-context/ISSUE-0016.md) | Yes | — |
| [#17](https://github.com/TronkIshere/Luna-Dust/issues/17) | `P1-GD-E02` | experiment | ✓ | 3/1 | 1 ✓ | 1 | research/ | 2 | 9/9 | 9/9 | 10 | — | [ctx](../issue-context/ISSUE-0017.md) | Yes | — |
| [#18](https://github.com/TronkIshere/Luna-Dust/issues/18) | `P1-GD-E03` | experiment | ✓ | 3/1 | 1 ✓ | 1 | research/ | 2 | 8/8 | 7/8 | 10 | — | [ctx](../issue-context/ISSUE-0018.md) | Yes | — |
| [#19](https://github.com/TronkIshere/Luna-Dust/issues/19) | `P1-GD-E04` | experiment | ✓ | 2/1 | 1 ✓ | 2 | research/ | 2 | 8/8 | 8/8 | 10 | — | [ctx](../issue-context/ISSUE-0019.md) | Yes | — |
| [#20](https://github.com/TronkIshere/Luna-Dust/issues/20) | `P1-GD-E05` | experiment | ✓ | 1/1 | 1 ✓ | 1 | research/ | 2 | 8/8 | 8/8 | 10 | — | [ctx](../issue-context/ISSUE-0020.md) | Yes | — |
| [#21](https://github.com/TronkIshere/Luna-Dust/issues/21) | `P1-ART-E06` | experiment | ✓ | 2/1 | 1 ✓ | — | research/ | 3 | 8/8 | 8/8 | 10 | — | [ctx](../issue-context/ISSUE-0021.md) | Yes | — |
| [#22](https://github.com/TronkIshere/Luna-Dust/issues/22) | `P1-RB-E07` | experiment | ✓ | 3/2 | 1 ✓ | 3 | research/ | 2 | 9/9 | 9/9 | 10 | — | [ctx](../issue-context/ISSUE-0022.md) | Yes | — |
| [#23](https://github.com/TronkIshere/Luna-Dust/issues/23) | `P1-RB-E08` | experiment | ✓ | 2/1 | 1 ✓ | 1 | research/ | 2 | 8/8 | 8/8 | 10 | — | [ctx](../issue-context/ISSUE-0023.md) | Yes | — |
| [#24](https://github.com/TronkIshere/Luna-Dust/issues/24) | `P1-RB-E09` | experiment | ✓ | 2/1 | 1 ✓ | — | research/ | 2 | 7/7 | 7/7 | 10 | — | [ctx](../issue-context/ISSUE-0024.md) | Yes | — |
| [#25](https://github.com/TronkIshere/Luna-Dust/issues/25) | `P1-BE-E10` | experiment | ✓ | 3/1 | 1 ✓ | 1 | research/ | 2 | 7/7 | 7/7 | 10 | — | [ctx](../issue-context/ISSUE-0025.md) | Yes | — |
| [#26](https://github.com/TronkIshere/Luna-Dust/issues/26) | `P1-BE-E11` | experiment | ✓ | 1/1 | 1 ✓ | 1 | research/ | 2 | 8/8 | 8/8 | 10 | — | [ctx](../issue-context/ISSUE-0026.md) | Yes | — |
| [#27](https://github.com/TronkIshere/Luna-Dust/issues/27) | `P1-SOL-E12` | experiment | ✓ | 2/1 | 1 ✓ | 1 | research/ | 2 | 8/8 | 7/8 | 10 | — | [ctx](../issue-context/ISSUE-0027.md) | Yes | — |
| [#28](https://github.com/TronkIshere/Luna-Dust/issues/28) | `P1-SOL-E13` | experiment | ✓ | 1/1 | 1 ✓ | 1 | research/ | 2 | 8/8 | 8/8 | 10 | — | [ctx](../issue-context/ISSUE-0028.md) | Yes | — |
| [#29](https://github.com/TronkIshere/Luna-Dust/issues/29) | `P1-SOL-E14` | experiment | ✓ | 2/1 | 1 ✓ | 1 | research/ | 2 | 8/8 | 8/8 | 10 | — | [ctx](../issue-context/ISSUE-0029.md) | Yes | — |
| [#30](https://github.com/TronkIshere/Luna-Dust/issues/30) | `P1-ADR-01` | architecture | ✓ | 2/1 | 8 ✓ | — | docs/ | 2 | 5/5 | 5/5 | 9 | — | [ctx](../issue-context/ISSUE-0030.md) | Decision owner approves; Claude drafts | — |
| [#31](https://github.com/TronkIshere/Luna-Dust/issues/31) | `P1-ADR-02` | architecture | ✓ | 1/1 | 4 ✓ | — | docs/ | 1 | 5/5 | 5/5 | 9 | 01 | [ctx](../issue-context/ISSUE-0031.md) | Decision owner approves; Claude drafts | — |
| [#32](https://github.com/TronkIshere/Luna-Dust/issues/32) | `P1-ADR-03` | architecture | ✓ | 2/1 | 4 ✓ | — | docs/ | 2 | 6/6 | 6/6 | 9 | — | [ctx](../issue-context/ISSUE-0032.md) | Decision owner approves; Claude drafts | — |
| [#33](https://github.com/TronkIshere/Luna-Dust/issues/33) | `P1-ADR-04` | architecture | ✓ | 1/1 | 2 ✓ | — | docs/ | 1 | 5/5 | 5/5 | 9 | 01 | [ctx](../issue-context/ISSUE-0033.md) | Decision owner approves; Claude drafts | — |
| [#34](https://github.com/TronkIshere/Luna-Dust/issues/34) | `P1-ADR-05` | architecture | ✓ | 1/1 | 3 ✓ | — | docs/ | 1 | 5/5 | 5/5 | 9 | 01 | [ctx](../issue-context/ISSUE-0034.md) | Decision owner approves; Claude drafts | — |
| [#35](https://github.com/TronkIshere/Luna-Dust/issues/35) | `P1-ADR-07` | architecture | ✓ | 1/1 | 1 ✓ | — | docs/ | 1 | 5/5 | 5/5 | 9 | — | [ctx](../issue-context/ISSUE-0035.md) | Decision owner approves; Claude drafts | — |
| [#36](https://github.com/TronkIshere/Luna-Dust/issues/36) | `P1-ADR-10` | architecture | ✓ | 1/1 | 4 ✓ | — | docs/ | 1 | 5/5 | 5/5 | 9 | — | [ctx](../issue-context/ISSUE-0036.md) | Decision owner approves; Claude drafts | — |
| [#37](https://github.com/TronkIshere/Luna-Dust/issues/37) | `P1-INT-01` | integration | ✓ | 3/1 | 9 ✓ | — | integration/ | 1 | 6/6 | 6/6 | 9 | 01 | [ctx](../issue-context/ISSUE-0037.md) | Yes | — |
| [#38](https://github.com/TronkIshere/Luna-Dust/issues/38) | `P1-GATE-G0` | gate | ✓ | 2/1 | 3 ✓ | — | docs/ | 1 | 6/6 | 6/6 | 9 | — | [ctx](../issue-context/ISSUE-0038.md) | Yes | Replaced two phase-closure AC that G0 (a mid-phase gate) could never satisfy |
| [#39](https://github.com/TronkIshere/Luna-Dust/issues/39) | `P1-GATE-01` | gate | ✓ | 2/2 | 8 ✓ | — | docs/ | 1 | 7/7 | 5/7 | 9 | 01, 08 | [ctx](../issue-context/ISSUE-0039.md) | Yes | Placeholder scope replaced with explicit gate scope and exclusions |
| [#40](https://github.com/TronkIshere/Luna-Dust/issues/40) | `P2-GD-01` | implementation | ✓ | 3/1 | 1 ✓ | — | feature/ | 2 | 4/7 | 6/7 | 8 | 01, 02, 03, 05 | [ctx](../issue-context/ISSUE-0040.md) | Yes | — |
| [#41](https://github.com/TronkIshere/Luna-Dust/issues/41) | `P2-GD-02` | implementation | ✓ | 1/1 | 1 ✓ | 1 | feature/ | 1 | 3/6 | 6/6 | 8 | 01, 02, 03 | [ctx](../issue-context/ISSUE-0041.md) | Yes | — |
| [#42](https://github.com/TronkIshere/Luna-Dust/issues/42) | `P2-GD-03` | implementation | ✓ | 2/1 | 2 ✓ | — | feature/ | 1 | 3/6 | 6/6 | 8 | 01, 02, 03 | [ctx](../issue-context/ISSUE-0042.md) | Yes | — |
| [#43](https://github.com/TronkIshere/Luna-Dust/issues/43) | `P2-GD-04` | implementation | ✓ | 1/1 | 2 ✓ | — | feature/ | 1 | 3/6 | 5/6 | 8 | 01, 02, 03 | [ctx](../issue-context/ISSUE-0043.md) | Yes | — |
| [#44](https://github.com/TronkIshere/Luna-Dust/issues/44) | `P2-ART-01` | implementation | ✓ | 2/1 | 1 ✓ | — | feature/ | 2 | 3/6 | 6/6 | 8 | — | [ctx](../issue-context/ISSUE-0044.md) | Yes | — |
| [#45](https://github.com/TronkIshere/Luna-Dust/issues/45) | `P2-RL-01` | implementation | ✓ | 5/1 | 1 ✓ | — | feature/ | 1 | 4/7 | 6/7 | 8 | 01, 03, 05, 07 | [ctx](../issue-context/ISSUE-0045.md) | Yes | — |
| [#46](https://github.com/TronkIshere/Luna-Dust/issues/46) | `P2-DATA-01` | implementation | ✓ | 2/1 | 1 ✓ | — | feature/ | 1 | 3/6 | 5/6 | 8 | 01, 04 | [ctx](../issue-context/ISSUE-0046.md) | Yes | — |
| [#47](https://github.com/TronkIshere/Luna-Dust/issues/47) | `P2-RL-02` | implementation | ✓ | 2/1 | 2 ✓ | — | feature/ | 1 | 3/6 | 6/6 | 8 | 01, 03, 07 | [ctx](../issue-context/ISSUE-0047.md) | Yes | — |
| [#48](https://github.com/TronkIshere/Luna-Dust/issues/48) | `P2-RL-03` | implementation | ✓ | 2/1 | 3 ✓ | 1 | feature/ | 1 | 3/6 | 6/6 | 8 | 01, 03, 07 | [ctx](../issue-context/ISSUE-0048.md) | Yes | — |
| [#49](https://github.com/TronkIshere/Luna-Dust/issues/49) | `P2-RL-04` | experiment | ✓ | 1/1 | 2 ✓ | — | research/ | 1 | 8/8 | 8/8 | 10 | 01, 03, 07 | [ctx](../issue-context/ISSUE-0049.md) | Yes | — |
| [#50](https://github.com/TronkIshere/Luna-Dust/issues/50) | `P2-ADR-12` | architecture | ✓ | 1/1 | 1 ✓ | — | docs/ | 1 | 5/5 | 5/5 | 9 | — | [ctx](../issue-context/ISSUE-0050.md) | Decision owner approves; Claude drafts | — |
| [#51](https://github.com/TronkIshere/Luna-Dust/issues/51) | `P2-RT-01` | implementation | ✓ | 1/1 | 3 ✓ | — | feature/ | 1 | 3/6 | 6/6 | 8 | 05, 09 | [ctx](../issue-context/ISSUE-0051.md) | Yes | — |
| [#52](https://github.com/TronkIshere/Luna-Dust/issues/52) | `P2-INT-01` | integration | ✓ | 1/1 | 8 ✓ | — | integration/ | 1 | 5/5 | 5/5 | 9 | 01 | [ctx](../issue-context/ISSUE-0052.md) | Yes | — |
| [#53](https://github.com/TronkIshere/Luna-Dust/issues/53) | `P2-QA-01` | testing | ✓ | 1/1 | 2 ✓ | — | feature/ | 1 | 6/6 | 4/6 | 8 | 01 | [ctx](../issue-context/ISSUE-0053.md) | Yes | — |
| [#54](https://github.com/TronkIshere/Luna-Dust/issues/54) | `P2-GATE-01` | gate | ✓ | 2/2 | 1 ✓ | — | docs/ | 1 | 5/5 | 5/5 | 9 | 01 | [ctx](../issue-context/ISSUE-0054.md) | Yes | Placeholder scope replaced with explicit gate scope and exclusions |
| [#55](https://github.com/TronkIshere/Luna-Dust/issues/55) | `P3-RL-01` | implementation | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 4/7 | 6/7 | 8 | 01, 03, 07 | [ctx](../issue-context/ISSUE-0055.md) | Yes | — |
| [#56](https://github.com/TronkIshere/Luna-Dust/issues/56) | `P3-RL-02` | implementation | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 3/6 | 6/6 | 8 | 01, 03, 07 | [ctx](../issue-context/ISSUE-0056.md) | Yes | — |
| [#57](https://github.com/TronkIshere/Luna-Dust/issues/57) | `P3-RL-03` | implementation | ✓ | 1/1 | 1 ✓ | 1 | feature/ | 1 | 3/6 | 6/6 | 8 | 01, 03, 07 | [ctx](../issue-context/ISSUE-0057.md) | Yes | — |
| [#58](https://github.com/TronkIshere/Luna-Dust/issues/58) | `P3-GD-01` | implementation | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 3/6 | 6/6 | 8 | 01, 02, 03 | [ctx](../issue-context/ISSUE-0058.md) | Yes | — |
| [#59](https://github.com/TronkIshere/Luna-Dust/issues/59) | `P3-INT-01` | integration | ✓ | 1/1 | 4 ✓ | — | integration/ | 1 | 5/5 | 5/5 | 9 | 01 | [ctx](../issue-context/ISSUE-0059.md) | Yes | — |
| [#60](https://github.com/TronkIshere/Luna-Dust/issues/60) | `P3-RL-04` | implementation | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 3/6 | 6/6 | 8 | 01, 03, 07, 12 | [ctx](../issue-context/ISSUE-0060.md) | Yes | — |
| [#61](https://github.com/TronkIshere/Luna-Dust/issues/61) | `P3-RL-05` | implementation | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 3/6 | 6/6 | 8 | 01, 03, 07 | [ctx](../issue-context/ISSUE-0061.md) | Yes | — |
| [#62](https://github.com/TronkIshere/Luna-Dust/issues/62) | `P3-GD-02` | implementation | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 3/6 | 6/6 | 8 | 01, 02, 03 | [ctx](../issue-context/ISSUE-0062.md) | Yes | — |
| [#63](https://github.com/TronkIshere/Luna-Dust/issues/63) | `P3-INT-02` | integration | ✓ | 1/1 | 4 ✓ | — | integration/ | 1 | 5/5 | 5/5 | 9 | 01 | [ctx](../issue-context/ISSUE-0063.md) | Yes | — |
| [#64](https://github.com/TronkIshere/Luna-Dust/issues/64) | `P3-RL-06` | implementation | ✓ | 2/1 | 1 ✓ | 2 | feature/ | 1 | 3/6 | 6/6 | 8 | 01, 03, 07 | [ctx](../issue-context/ISSUE-0064.md) | Yes | — |
| [#65](https://github.com/TronkIshere/Luna-Dust/issues/65) | `P3-GD-03` | implementation | ✓ | 1/1 | 1 ✓ | 1 | feature/ | 1 | 3/6 | 6/6 | 8 | 01, 02, 03 | [ctx](../issue-context/ISSUE-0065.md) | Yes | — |
| [#66](https://github.com/TronkIshere/Luna-Dust/issues/66) | `P3-RL-07` | implementation | ✓ | 1/1 | 1 ✓ | 2 | feature/ | 1 | 3/6 | 6/6 | 8 | 01, 03, 07 | [ctx](../issue-context/ISSUE-0066.md) | Yes | — |
| [#67](https://github.com/TronkIshere/Luna-Dust/issues/67) | `P3-GD-04` | implementation | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 3/6 | 6/6 | 8 | 01, 02, 03 | [ctx](../issue-context/ISSUE-0067.md) | Yes | — |
| [#68](https://github.com/TronkIshere/Luna-Dust/issues/68) | `P3-QA-01` | implementation | ✓ | 2/1 | 1 ✓ | — | feature/ | 1 | 2/5 | 4/5 | 8 | — | [ctx](../issue-context/ISSUE-0068.md) | Yes | — |
| [#69](https://github.com/TronkIshere/Luna-Dust/issues/69) | `P3-QA-02` | testing | ✓ | 1/1 | 3 ✓ | 4 | feature/ | 1 | 4/4 | 3/4 | 8 | 01 | [ctx](../issue-context/ISSUE-0069.md) | Yes | — |
| [#70](https://github.com/TronkIshere/Luna-Dust/issues/70) | `P3-INT-03` | integration | ✓ | 1/1 | 7 ✓ | — | integration/ | 1 | 5/5 | 4/5 | 9 | 01 | [ctx](../issue-context/ISSUE-0070.md) | Yes | — |
| [#71](https://github.com/TronkIshere/Luna-Dust/issues/71) | `P3-QA-03` | testing | ✓ | 1/1 | 2 ✓ | — | feature/ | 1 | 4/4 | 3/4 | 8 | 01 | [ctx](../issue-context/ISSUE-0071.md) | Yes | — |
| [#72](https://github.com/TronkIshere/Luna-Dust/issues/72) | `P3-GATE-01` | gate | ✓ | 2/2 | 1 ✓ | — | docs/ | 1 | 5/5 | 5/5 | 9 | 01 | [ctx](../issue-context/ISSUE-0072.md) | Yes | Placeholder scope replaced with explicit gate scope and exclusions |
| [#73](https://github.com/TronkIshere/Luna-Dust/issues/73) | `P4-QA-02` | documentation | ✓ | 1/1 | 1 ✓ | 1 | docs/ | 1 | 4/4 | 3/4 | 8 | — | [ctx](../issue-context/ISSUE-0073.md) | Yes | — |
| [#74](https://github.com/TronkIshere/Luna-Dust/issues/74) | `P4-QA-01` | implementation | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 3/6 | 5/6 | 8 | — | [ctx](../issue-context/ISSUE-0074.md) | Yes | — |
| [#75](https://github.com/TronkIshere/Luna-Dust/issues/75) | `P4-QA-03` | testing | ✓ | 1/1 | 2 ✓ | — | feature/ | 1 | 4/4 | 4/4 | 8 | — | [ctx](../issue-context/ISSUE-0075.md) | Yes | — |
| [#76](https://github.com/TronkIshere/Luna-Dust/issues/76) | `P4-QA-04` | testing | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 4/4 | 3/4 | 8 | — | [ctx](../issue-context/ISSUE-0076.md) | Yes | — |
| [#77](https://github.com/TronkIshere/Luna-Dust/issues/77) | `P4-DEC-01` | decision | ✓ | 3/1 | 1 ✓ | — | docs/ | 1 | 5/5 | 5/5 | 9 | — | [ctx](../issue-context/ISSUE-0077.md) | Owner decides; Claude prepares only | — |
| [#78](https://github.com/TronkIshere/Luna-Dust/issues/78) | `P4-GATE-01` | gate | ✓ | 2/2 | 1 ✓ | — | docs/ | 1 | 4/4 | 4/4 | 9 | — | [ctx](../issue-context/ISSUE-0078.md) | Yes | Placeholder scope replaced with explicit gate scope and exclusions |
| [#79](https://github.com/TronkIshere/Luna-Dust/issues/79) | `P5-ADR-08` | architecture | ✓ | 2/1 | 1 ✓ | — | docs/ | 2 | 6/6 | 6/6 | 9 | 01, 08, 09 | [ctx](../issue-context/ISSUE-0079.md) | Decision owner approves; Claude drafts | Added ADR-09 (online) — previously no issue decided it although ADR-09 is due "P5 (online)" |
| [#80](https://github.com/TronkIshere/Luna-Dust/issues/80) | `P5-ADR-06` | architecture | ✓ | 1/1 | 1 ✓ | — | docs/ | 1 | 5/5 | 5/5 | 9 | 07 | [ctx](../issue-context/ISSUE-0080.md) | Decision owner approves; Claude drafts | — |
| [#81](https://github.com/TronkIshere/Luna-Dust/issues/81) | `P5-ADR-11` | architecture | ✓ | 1/1 | 1 ✓ | — | docs/ | 1 | 5/5 | 5/5 | 9 | — | [ctx](../issue-context/ISSUE-0081.md) | Decision owner approves; Claude drafts | — |
| [#82](https://github.com/TronkIshere/Luna-Dust/issues/82) | `P5-BE-01` | implementation | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 3/6 | 6/6 | 8 | 01, 07, 08 | [ctx](../issue-context/ISSUE-0082.md) | Yes, after phase-entry refresh | — |
| [#83](https://github.com/TronkIshere/Luna-Dust/issues/83) | `P5-BE-02` | implementation | ✓ | 1/1 | 2 ✓ | — | feature/ | 1 | 3/6 | 6/6 | 8 | 01, 06, 07, 08 | [ctx](../issue-context/ISSUE-0083.md) | Yes, after phase-entry refresh | — |
| [#84](https://github.com/TronkIshere/Luna-Dust/issues/84) | `P5-BE-03` | implementation | ✓ | 1/1 | 2 ✓ | — | feature/ | 1 | 3/6 | 6/6 | 8 | 01, 06, 07, 08, 11 | [ctx](../issue-context/ISSUE-0084.md) | Yes, after phase-entry refresh | — |
| [#85](https://github.com/TronkIshere/Luna-Dust/issues/85) | `P5-BE-04` | implementation | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 3/6 | 6/6 | 8 | 01, 06, 07, 08 | [ctx](../issue-context/ISSUE-0085.md) | Yes, after phase-entry refresh | — |
| [#86](https://github.com/TronkIshere/Luna-Dust/issues/86) | `P5-BE-05` | implementation | ✓ | 1/1 | 2 ✓ | — | feature/ | 1 | 4/7 | 7/7 | 8 | 01, 06, 07, 08 | [ctx](../issue-context/ISSUE-0086.md) | Yes, after phase-entry refresh | — |
| [#87](https://github.com/TronkIshere/Luna-Dust/issues/87) | `P5-BE-06` | implementation | ✓ | 1/1 | 2 ✓ | — | feature/ | 1 | 2/5 | 5/5 | 8 | 01, 06, 07, 08, 11 | [ctx](../issue-context/ISSUE-0087.md) | Yes, after phase-entry refresh | — |
| [#88](https://github.com/TronkIshere/Luna-Dust/issues/88) | `P5-INT-01` | integration | ✓ | 1/1 | 4 ✓ | — | integration/ | 1 | 5/5 | 4/5 | 9 | — | [ctx](../issue-context/ISSUE-0088.md) | Yes, after phase-entry refresh | — |
| [#89](https://github.com/TronkIshere/Luna-Dust/issues/89) | `P5-DEC-40` | decision | ✓ | 2/1 | 1 ✓ | — | docs/ | 1 | 4/4 | 3/4 | 9 | — | [ctx](../issue-context/ISSUE-0089.md) | Owner decides; Claude prepares only | — |
| [#90](https://github.com/TronkIshere/Luna-Dust/issues/90) | `P5-BE-07` | implementation | ✓ | 3/1 | 4 ✓ | — | feature/ | 1 | 4/7 | 7/7 | 8 | 01, 06, 07, 08, 11 | [ctx](../issue-context/ISSUE-0090.md) | Yes, after phase-entry refresh | — |
| [#91](https://github.com/TronkIshere/Luna-Dust/issues/91) | `P5-BE-08` | implementation | ✓ | 1/1 | 2 ✓ | — | feature/ | 1 | 3/6 | 6/6 | 8 | 01, 06, 07, 08, 11 | [ctx](../issue-context/ISSUE-0091.md) | Yes, after phase-entry refresh | — |
| [#92](https://github.com/TronkIshere/Luna-Dust/issues/92) | `P5-GD-01` | implementation | ✓ | 1/1 | 2 ✓ | 1 | feature/ | 1 | 3/6 | 6/6 | 8 | 01, 02, 03 | [ctx](../issue-context/ISSUE-0092.md) | Yes, after phase-entry refresh | — |
| [#93](https://github.com/TronkIshere/Luna-Dust/issues/93) | `P5-INT-02` | integration | ✓ | 1/1 | 3 ✓ | — | integration/ | 1 | 5/5 | 5/5 | 9 | — | [ctx](../issue-context/ISSUE-0093.md) | Yes, after phase-entry refresh | — |
| [#94](https://github.com/TronkIshere/Luna-Dust/issues/94) | `P5-QA-01` | testing | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 4/4 | 3/4 | 8 | — | [ctx](../issue-context/ISSUE-0094.md) | Yes, after phase-entry refresh | — |
| [#95](https://github.com/TronkIshere/Luna-Dust/issues/95) | `P5-DATA-01` | experiment | ✓ | 1/1 | 2 ✓ | — | research/ | 1 | 8/8 | 8/8 | 10 | 01, 04 | [ctx](../issue-context/ISSUE-0095.md) | Yes, after phase-entry refresh | — |
| [#96](https://github.com/TronkIshere/Luna-Dust/issues/96) | `P5-ADR-04B` | architecture | ✓ | 1/1 | 1 ✓ | — | docs/ | 1 | 5/5 | 5/5 | 9 | 04 | [ctx](../issue-context/ISSUE-0096.md) | Decision owner approves; Claude drafts | — |
| [#97](https://github.com/TronkIshere/Luna-Dust/issues/97) | `P5-INT-03` | integration | ✓ | 1/1 | 2 ✓ | — | integration/ | 1 | 4/4 | 4/4 | 9 | — | [ctx](../issue-context/ISSUE-0097.md) | Yes, after phase-entry refresh | — |
| [#98](https://github.com/TronkIshere/Luna-Dust/issues/98) | `P5-GATE-01` | gate | ✓ | 2/2 | 2 ✓ | — | docs/ | 1 | 6/6 | 6/6 | 9 | — | [ctx](../issue-context/ISSUE-0098.md) | Yes, after phase-entry refresh | Placeholder scope replaced with explicit gate scope and exclusions |
| [#99](https://github.com/TronkIshere/Luna-Dust/issues/99) | `P6-DEC-21` | decision | ✓ | 1/1 | 1 ✓ | — | docs/ | 1 | 4/4 | 3/4 | 9 | — | [ctx](../issue-context/ISSUE-0099.md) | Owner decides; Claude prepares only | — |
| [#100](https://github.com/TronkIshere/Luna-Dust/issues/100) | `P6-DEC-01` | decision | ✓ | 1/1 | 1 ✓ | — | docs/ | 1 | 4/4 | 3/4 | 9 | — | [ctx](../issue-context/ISSUE-0100.md) | Owner decides; Claude prepares only | — |
| [#101](https://github.com/TronkIshere/Luna-Dust/issues/101) | `P6-DEC-32` | decision | ✓ | 1/1 | 1 ✓ | — | docs/ | 1 | 4/4 | 4/4 | 9 | — | [ctx](../issue-context/ISSUE-0101.md) | Owner decides; Claude prepares only | — |
| [#102](https://github.com/TronkIshere/Luna-Dust/issues/102) | `P6-GATE-ENTRY` | gate | ✓ | 2/3 | 5 ✓ | — | docs/ | 1 | 4/4 | 4/4 | 9 | — | [ctx](../issue-context/ISSUE-0102.md) | Yes, after phase-entry refresh | Placeholder scope replaced with explicit gate scope and exclusions; Replaced two phase-closure AC that an entry check could never satisfy |
| [#103](https://github.com/TronkIshere/Luna-Dust/issues/103) | `P6-NAR-01` | content | ✓ | 1/1 | 2 ✓ | — | feature/ | 1 | 4/4 | 3/4 | 9 | 04 | [ctx](../issue-context/ISSUE-0103.md) | Team-authored; Claude integrates only | — |
| [#104](https://github.com/TronkIshere/Luna-Dust/issues/104) | `P6-DATA-01` | implementation | ✓ | 1/1 | 2 ✓ | 1 | feature/ | 1 | 2/5 | 4/5 | 8 | 01, 04 | [ctx](../issue-context/ISSUE-0104.md) | Yes, after phase-entry refresh | — |
| [#105](https://github.com/TronkIshere/Luna-Dust/issues/105) | `P6-RL-01` | implementation | ✓ | 1/1 | 1 ✓ | 1 | feature/ | 1 | 3/6 | 5/6 | 8 | 01, 03, 07 | [ctx](../issue-context/ISSUE-0105.md) | Yes, after phase-entry refresh | — |
| [#106](https://github.com/TronkIshere/Luna-Dust/issues/106) | `P6-LD-01` | content | ✓ | 1/1 | 2 ✓ | — | feature/ | 1 | 4/4 | 4/4 | 9 | 04 | [ctx](../issue-context/ISSUE-0106.md) | Team-authored; Claude integrates only | — |
| [#107](https://github.com/TronkIshere/Luna-Dust/issues/107) | `P6-ART-01` | content | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 4/4 | 4/4 | 9 | — | [ctx](../issue-context/ISSUE-0107.md) | Team-authored; Claude integrates only | — |
| [#108](https://github.com/TronkIshere/Luna-Dust/issues/108) | `P6-AUD-01` | content | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 4/4 | 3/4 | 9 | — | [ctx](../issue-context/ISSUE-0108.md) | Team-authored; Claude integrates only | — |
| [#109](https://github.com/TronkIshere/Luna-Dust/issues/109) | `P6-NAR-02` | content | ✓ | 1/1 | 2 ✓ | — | feature/ | 1 | 3/3 | 3/3 | 9 | 04 | [ctx](../issue-context/ISSUE-0109.md) | Team-authored; Claude integrates only | — |
| [#110](https://github.com/TronkIshere/Luna-Dust/issues/110) | `P6-GD-01` | implementation | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 2/5 | 5/5 | 8 | 01, 02, 03 | [ctx](../issue-context/ISSUE-0110.md) | Yes, after phase-entry refresh | — |
| [#111](https://github.com/TronkIshere/Luna-Dust/issues/111) | `P6-LO-01` | implementation | ✓ | 1/1 | 2 ✓ | — | feature/ | 1 | 3/6 | 5/6 | 8 | 04, 12 | [ctx](../issue-context/ISSUE-0111.md) | Yes, after phase-entry refresh | — |
| [#112](https://github.com/TronkIshere/Luna-Dust/issues/112) | `P6-QA-01` | implementation | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 2/5 | 5/5 | 8 | — | [ctx](../issue-context/ISSUE-0112.md) | Yes, after phase-entry refresh | — |
| [#113](https://github.com/TronkIshere/Luna-Dust/issues/113) | `P6-INT-01` | integration | ✓ | 1/1 | 6 ✓ | — | integration/ | 1 | 5/5 | 5/5 | 9 | — | [ctx](../issue-context/ISSUE-0113.md) | Yes, after phase-entry refresh | — |
| [#114](https://github.com/TronkIshere/Luna-Dust/issues/114) | `P6-INT-02` | integration | ✓ | 1/1 | 2 ✓ | — | integration/ | 1 | 5/5 | 4/5 | 9 | — | [ctx](../issue-context/ISSUE-0114.md) | Yes, after phase-entry refresh | — |
| [#115](https://github.com/TronkIshere/Luna-Dust/issues/115) | `P6-QA-02` | testing | ✓ | 1/1 | 2 ✓ | — | feature/ | 1 | 4/4 | 3/4 | 8 | — | [ctx](../issue-context/ISSUE-0115.md) | Yes, after phase-entry refresh | — |
| [#116](https://github.com/TronkIshere/Luna-Dust/issues/116) | `P6-GATE-01` | gate | ✓ | 2/2 | 1 ✓ | — | docs/ | 1 | 5/5 | 5/5 | 9 | — | [ctx](../issue-context/ISSUE-0116.md) | Yes, after phase-entry refresh | Placeholder scope replaced with explicit gate scope and exclusions |
| [#117](https://github.com/TronkIshere/Luna-Dust/issues/117) | `P7-QA-01` | testing | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 3/3 | 3/3 | 8 | — | [ctx](../issue-context/ISSUE-0117.md) | Yes, after phase-entry refresh | — |
| [#118](https://github.com/TronkIshere/Luna-Dust/issues/118) | `P7-QA-02` | testing | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 3/3 | 3/3 | 8 | — | [ctx](../issue-context/ISSUE-0118.md) | Yes, after phase-entry refresh | — |
| [#119](https://github.com/TronkIshere/Luna-Dust/issues/119) | `P7-QA-03` | testing | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 2/2 | 2/2 | 8 | — | [ctx](../issue-context/ISSUE-0119.md) | Yes, after phase-entry refresh | — |
| [#120](https://github.com/TronkIshere/Luna-Dust/issues/120) | `P7-QA-04` | testing | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 3/3 | 3/3 | 8 | — | [ctx](../issue-context/ISSUE-0120.md) | Yes, after phase-entry refresh | — |
| [#121](https://github.com/TronkIshere/Luna-Dust/issues/121) | `P7-OPS-01` | implementation | ✓ | 1/1 | 1 ✓ | 1 | feature/ | 1 | 3/6 | 5/6 | 8 | — | [ctx](../issue-context/ISSUE-0121.md) | Yes, after phase-entry refresh | — |
| [#122](https://github.com/TronkIshere/Luna-Dust/issues/122) | `P7-DEC-05` | decision | ✓ | 1/1 | 1 ✓ | — | docs/ | 1 | 4/4 | 4/4 | 9 | — | [ctx](../issue-context/ISSUE-0122.md) | Owner decides; Claude prepares only | — |
| [#123](https://github.com/TronkIshere/Luna-Dust/issues/123) | `P7-OPS-02` | implementation | ✓ | 1/1 | 2 ✓ | — | feature/ | 1 | 2/5 | 4/5 | 8 | — | [ctx](../issue-context/ISSUE-0123.md) | Yes, after phase-entry refresh | — |
| [#124](https://github.com/TronkIshere/Luna-Dust/issues/124) | `P7-QA-05` | testing | ✓ | 1/1 | 5 ✓ | — | feature/ | 1 | 3/3 | 3/3 | 8 | — | [ctx](../issue-context/ISSUE-0124.md) | Yes, after phase-entry refresh | — |
| [#125](https://github.com/TronkIshere/Luna-Dust/issues/125) | `P7-INT-01` | integration | ✓ | 1/1 | 2 ✓ | — | integration/ | 1 | 5/5 | 4/5 | 9 | — | [ctx](../issue-context/ISSUE-0125.md) | Yes, after phase-entry refresh | — |
| [#126](https://github.com/TronkIshere/Luna-Dust/issues/126) | `P7-GATE-G2` | release | ✓ | 2/2 | 1 ✓ | — | docs/ | 1 | 5/5 | 5/5 | 9 | — | [ctx](../issue-context/ISSUE-0126.md) | Yes, after phase-entry refresh | Placeholder scope replaced with explicit gate scope and exclusions |
| [#127](https://github.com/TronkIshere/Luna-Dust/issues/127) | `P8-OPS-01` | implementation | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 2/5 | 4/5 | 8 | — | [ctx](../issue-context/ISSUE-0127.md) | Yes, after phase-entry refresh | — |
| [#128](https://github.com/TronkIshere/Luna-Dust/issues/128) | `P8-DEC-39` | decision | ✓ | 1/1 | 1 ✓ | — | docs/ | 1 | 4/4 | 3/4 | 9 | — | [ctx](../issue-context/ISSUE-0128.md) | Owner decides; Claude prepares only | — |
| [#129](https://github.com/TronkIshere/Luna-Dust/issues/129) | `P8-LO-01` | implementation | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 3/6 | 4/6 | 8 | 04, 12 | [ctx](../issue-context/ISSUE-0129.md) | Yes, after phase-entry refresh | — |
| [#130](https://github.com/TronkIshere/Luna-Dust/issues/130) | `P8-INT-01` | integration | ✓ | 1/1 | 3 ✓ | — | integration/ | 1 | 5/5 | 5/5 | 9 | — | [ctx](../issue-context/ISSUE-0130.md) | Yes, after phase-entry refresh | — |
| [#131](https://github.com/TronkIshere/Luna-Dust/issues/131) | `P8-DEC-38` | decision | ✓ | 1/1 | 1 ✓ | — | docs/ | 1 | 3/3 | 3/3 | 9 | — | [ctx](../issue-context/ISSUE-0131.md) | Owner decides; Claude prepares only | — |
| [#132](https://github.com/TronkIshere/Luna-Dust/issues/132) | `P8-LO-02` | implementation | ✓ | 1/1 | 2 ✓ | — | feature/ | 1 | 2/5 | 5/5 | 8 | 04, 12 | [ctx](../issue-context/ISSUE-0132.md) | Yes, after phase-entry refresh | — |
| [#133](https://github.com/TronkIshere/Luna-Dust/issues/133) | `P8-NAR-01` | content | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 4/4 | 4/4 | 9 | 04 | [ctx](../issue-context/ISSUE-0133.md) | Team-authored; Claude integrates only | — |
| [#134](https://github.com/TronkIshere/Luna-Dust/issues/134) | `P8-GATE-01` | gate | ✓ | 2/2 | 3 ✓ | — | docs/ | 1 | 5/5 | 5/5 | 9 | — | [ctx](../issue-context/ISSUE-0134.md) | Yes, after phase-entry refresh | Placeholder scope replaced with explicit gate scope and exclusions |
| [#135](https://github.com/TronkIshere/Luna-Dust/issues/135) | `P9-ADR-10` | architecture | ✓ | 1/1 | 2 ✓ | — | docs/ | 1 | 5/5 | 5/5 | 9 | 10 | [ctx](../issue-context/ISSUE-0135.md) | Decision owner approves; Claude drafts | — |
| [#136](https://github.com/TronkIshere/Luna-Dust/issues/136) | `P9-SOL-01` | implementation | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 2/5 | 5/5 | 8 | 10 | [ctx](../issue-context/ISSUE-0136.md) | Yes, after phase-entry refresh | — |
| [#137](https://github.com/TronkIshere/Luna-Dust/issues/137) | `P9-SOL-02` | implementation | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 2/5 | 5/5 | 8 | 10 | [ctx](../issue-context/ISSUE-0137.md) | Yes, after phase-entry refresh | — |
| [#138](https://github.com/TronkIshere/Luna-Dust/issues/138) | `P9-SOL-03` | implementation | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 2/5 | 5/5 | 8 | 10 | [ctx](../issue-context/ISSUE-0138.md) | Yes, after phase-entry refresh | — |
| [#139](https://github.com/TronkIshere/Luna-Dust/issues/139) | `P9-SOL-04` | implementation | ✓ | 1/1 | 2 ✓ | — | feature/ | 1 | 2/5 | 5/5 | 8 | 10 | [ctx](../issue-context/ISSUE-0139.md) | Yes, after phase-entry refresh | — |
| [#140](https://github.com/TronkIshere/Luna-Dust/issues/140) | `P9-SOL-05` | implementation | ✓ | 1/1 | 1 ✓ | — | feature/ | 1 | 2/5 | 5/5 | 8 | 10 | [ctx](../issue-context/ISSUE-0140.md) | Yes, after phase-entry refresh | — |
| [#141](https://github.com/TronkIshere/Luna-Dust/issues/141) | `P9-INT-01` | integration | ✓ | 1/1 | 3 ✓ | — | integration/ | 1 | 4/4 | 4/4 | 9 | — | [ctx](../issue-context/ISSUE-0141.md) | Yes, after phase-entry refresh | — |
| [#142](https://github.com/TronkIshere/Luna-Dust/issues/142) | `P9-QA-01` | testing | ✓ | 1/1 | 3 ✓ | — | feature/ | 1 | 3/3 | 2/3 | 8 | — | [ctx](../issue-context/ISSUE-0142.md) | Yes, after phase-entry refresh | — |
| [#143](https://github.com/TronkIshere/Luna-Dust/issues/143) | `P9-DOC-01` | documentation | ✓ | 1/1 | 1 ✓ | — | docs/ | 1 | 3/3 | 2/3 | 8 | — | [ctx](../issue-context/ISSUE-0143.md) | Yes, after phase-entry refresh | — |
| [#144](https://github.com/TronkIshere/Luna-Dust/issues/144) | `P9-GATE-01` | gate | ✓ | 2/2 | 1 ✓ | — | docs/ | 1 | 5/5 | 5/5 | 9 | — | [ctx](../issue-context/ISSUE-0144.md) | Yes, after phase-entry refresh | Placeholder scope replaced with explicit gate scope and exclusions |
