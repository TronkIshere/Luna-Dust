# P4 playtest protocol (P4-QA-02)

Issue [#73](https://github.com/TronkIshere/Luna-Dust/issues/73). This protocol turns the G1 criteria in [ROADMAP §3](../../../ROADMAP.md#3-phase-1--playable-prototype--47-months-p2p4-no-accounts-or-online-services-runtime-per-adr-05) into measured metrics and interview questions. Each metric has a pass threshold. The sessions run in [#75](https://github.com/TronkIshere/Luna-Dust/issues/75) on the playtest build from [#74](https://github.com/TronkIshere/Luna-Dust/issues/74). The analysis is [#76](https://github.com/TronkIshere/Luna-Dust/issues/76), and the G1 decision belongs to the owner in [#77](https://github.com/TronkIshere/Luna-Dust/issues/77). This document does not anticipate that decision.

**Who plays (owner direction, [#73](https://github.com/TronkIshere/Luna-Dust/issues/73)).** The P4 sessions are played by **the developer**, together with **automated machine sessions** on the test machine. External testers are optional. The owner removed the 30–60 participant target ([owner delegation](https://github.com/TronkIshere/Luna-Dust/issues/54#issuecomment-7113038037)). Every session carries a source label (§5.1): `developer`, `machine` or `external`. Machine sessions are never reported as human sessions, as in [#71](P3_LOOP_VALIDATION.md).

**Fixed before the first session.** Thresholds, definitions and the script below are frozen when this PR merges. Any change before #75 starts needs a PR. No change is allowed after the first session. #76 reports every metric as written, including failures.

## 1. Session format

| Step | Time | What happens |
|---|---|---|
| 1. Welcome and consent | 5 min | The facilitator reads the consent text (§4) and the tester agrees or leaves. The facilitator assigns a tester code (`T01`, `T02`…). |
| 2. Setup | 2 min | Fresh install of the #74 build, so every tester starts with the founders, Week 1 and no saved company. The facilitator ticks **Save local playtest log** on Boot. |
| 3. Core play | 40 min | The tester plays with no help except for crashes or controls (§2). The facilitator observes and takes notes, without giving advice on tactics or decisions. |
| 4. Free choice | up to 15 min | At 40 minutes the facilitator says the standard line: *"That's the required part. You're welcome to stop now or keep playing for up to 15 more minutes. Either is completely fine."* The facilitator writes down the time the tester stops. |
| 5. Interview | 10–15 min | The script in §3, then the in-build response form (§2.2) or the facilitator sheet. |
| 6. Log hand-off | 2 min | The facilitator copies the `.jsonl` file from the log folder (§5.2) and writes the session ID (the file name) on the tester's sheet. |

A session is **complete** when steps 1–5 finished and the log file has `session_started`. Testers who withdraw are not complete (§4.3). An incomplete session is listed in the report with its reason and excluded from every metric.

## 2. Facilitator rules

1. **Same words for everyone.** Read the consent text, the free-choice line and the interview questions exactly as written.
2. **Do not teach.** Answer controls and crash questions only. For a rules question, answer: *"Whatever the game shows you is all there is. What would you guess?"*
3. **Do not name feelings.** Do not use words like "unfair", "attached", "tense" or "hesitate" before the interview asks the question.
4. **Crashes.** Restart the build, note the time, and continue. A blocking crash allows a recorded hotfix between sessions only (#75 scope). A session that loses more than 10 minutes to crashes is not complete.
5. **Notes.** Write observed events with the session clock: pauses at the extraction prompt, spoken reactions to deaths, Last Breaths and breaks. Do not write names, appearance, or anything that identifies the tester.

### 2.1 Data quality gates

| Gate | Threshold | When it fails |
|---|---|---|
| Complete sessions | Reported with n per source label. There is no minimum n. Each metric is reported as a proportion with n and a 95 % Wilson interval. | — |
| Log capture | Log file present and schema-valid for ≥ 90 % of complete sessions (P4 plan §7) | #76 marks log metrics *interview-weighted* for the missing sessions and records it (P4 plan §8) |
| Log integrity | Every `expedition_started` has an `expedition_outcome` with the same `run`, except the last expedition when the tester stopped mid-run | That run is excluded from metrics M3 and M4, and #76 lists it |

### 2.2 Before #75 starts

- [#231](https://github.com/TronkIshere/Luna-Dust/issues/231): out-of-combat deaths log `cause: unreported`. #74 should fix this. Otherwise M5 uses the rule in §6.5 for those deaths.
- The build has no in-game `response` form yet ([P3 log](P3_PLAYTEST_LOG.md): the P4 interview *can* use the same API). If #74 adds one, the tester fills it at the end of step 5. Otherwise the facilitator fills the same three fields on paper, and #76 joins them to the log by session ID. Either way the fields are those of the `response` event in the [log schema](P3_PLAYTEST_LOG_SCHEMA.json).

## 3. Interview script

Ask in order. Do not prompt beyond the follow-ups listed. Write answers as short notes, with quotes when the tester uses strong words. Q1–Q5 map to the G1 metrics, and Q6–Q8 are the P4 decision inputs (§7).

| # | Question (read as written) | Follow-up (only if the answer is vague) | Codes recorded |
|---|---|---|---|
| Q1 | *"If this build were on your computer tonight, would you start it again?"* | *"What would you do first?"* | `wants_to_continue`: yes / no. Unsure counts as no. |
| Q2 | *"Tell me about one of your characters you lost, or almost lost."* | *"Which one was it? What happened?"* | `recalled_character`: the stable ID of the character the tester describes (§6.2), or `none` |
| Q3 | *"Think about a time you could have left the dungeon. What did you do, and why?"* | *"What made it hard, or easy?"* | Extraction reason: `trade_off` (weighed loot, stress, light or party against risk), `automatic` (left without weighing), `never_saw` (did not notice the exit) |
| Q4 | *"Did anything in the game feel unfair?"* | *"When did it happen? Which character?"* | `unfair_death`: yes if the tester calls any death or Last Breath unfair. Also record the character and the moment |
| Q5 | *"After you lost someone, how did you feel about starting the next expedition?"* | — | Free notes, for context to M3 |
| Q6 | *"What did you think when a character got close to breaking, or broke?"* | *"Did you understand what was happening on screen?"* | Notes for D-03, D-04, D-05 |
| Q7 | *"Was there anything you wished you could change after you set out?"* | *"What happened to loot you didn't bring back?"* | Notes for D-06, D-07, D-08 |
| Q8 | *"Which of the four roles did you like least? Would the game lose anything without it?"* | — | Notes for OQ-37 |

The interviewer does not tell the tester whether an answer is "right", and does not explain mechanics until the interview ends.

## 4. Consent and data handling

**Status:** approved by the owner on [#73](https://github.com/TronkIshere/Luna-Dust/issues/73) on 2026-11-25, with the age limit set to 13 and up.

### 4.1 Who may take part

- People aged 13 or older who agree to the text in §4.2. For a tester aged 13–17, a parent or guardian also agrees to §4.2 before the session.
- For `external` sessions, nobody who has played a Luna Dust build before. The developer takes part under the `developer` label (§5.1).
- Volunteers. Any thank-you is outside the game and never in-game currency, Dust, tokens or NFTs. No real-money or blockchain features exist in the build.

### 4.2 Consent text (read aloud, and given on paper or in the invitation)

> Thank you for helping test **Luna Dust**, an early prototype of a dark-fantasy dungeon game. It is unfinished and contains placeholder art and text.
>
> **What you will do.** Play for about 40 minutes, with the option to play up to 15 minutes more, then answer a few questions for about 15 minutes. We are testing the game, not you. There are no right or wrong answers.
>
> **Content.** The game shows character death, fear and stress in a fantasy setting, without graphic gore or shock content. It is suitable for ages 13 and up.
>
> **What we record.**
> 1. A **game log file** that the game saves on this computer. It holds a random session code, game events (for example, an expedition started or a character died) and their timing. It does not contain your name, anything you type or anything about your computer.
> 2. **Written notes** from the interviewer, labelled with a tester code (such as T07) instead of your name. We do not record audio, video or your screen.
>
> **What we do not record.** Your name and contact details are kept only on a separate sign-up list so we can arrange the session. They are never stored with the log or the notes.
>
> **How it is used.** Only the Luna Dust project team reads the log files and notes, to decide whether the game design works. Reports show totals and short anonymous quotes. They never show anything that identifies you.
>
> **Keeping and deleting.** The sign-up list is deleted within 30 days after the last session. The logs and notes are kept until the prototype decision is made, and for up to 12 months after the last session at most, then deleted. Totals in reports are kept.
>
> **Your choice.** Taking part is voluntary. You can stop at any time without giving a reason. You can also ask us to delete your log and notes, by quoting your tester code, until the report is written. After that they are already part of the totals.
>
> Do you agree to take part on these terms?

The facilitator records the answer as `consent: yes` on the tester sheet with the date. With no clear yes, the session does not start.

### 4.3 Data handling rules

| Data | Where it is kept | Who can access it | Retention |
|---|---|---|---|
| Sign-up list (name, contact, slot) | Separate private file or form, never in the repository | Facilitators | Deleted ≤ 30 days after the last session |
| Tester sheet (tester code, consent date, session ID, interview codes and notes) | Private project storage, not the repository | Project team | Deleted at the G1 decision + 12 months at most from the last session |
| Log files (`<session>.jsonl`) | Private project storage, not the repository | Project team | Same as the tester sheet |
| Analysis report (#76) | Repository `docs/` | Repository readers | Kept. Aggregates and anonymous quotes only. |

- The tester code is the only link between a sheet and a log. The sign-up list never contains it.
- A quote is anonymous when it has no name, place, job, or detail that identifies a person.
- **Withdrawal.** Delete the tester's sheet, log and notes on request until #76 is written, and record only "1 withdrawn" in the report.
- **After the session,** the facilitator deletes the log folder on a shared test machine, so the next tester starts clean.
- Raw data is never committed to the repository and never shared outside the project team.

## 5. Recruitment and logistics

### 5.1 Who plays, and recruitment

| Source | How it runs | What it can measure |
|---|---|---|
| `developer` | The developer plays the #74 build by §1, on a fresh install each time. No facilitator is needed: the developer times steps 3–4 themselves and answers §3 on the tester sheet straight after play, **before** reading the log. At least 3 complete developer sessions on different days, one of them the 2-hour soak (P4 plan §7). | Every metric, as self-report. The developer knows the rules and the design intent, so #76 labels these results *developer-biased* and #77 weighs them. |
| `machine` | `python scripts/ci/validate_core_loop.py <package> --session-minutes 45 --tester <0..2> --pace-ms 1500` on the #74 package, with the four #71 policies. | Log metrics only: M3, M4 timing and M5 trace coverage, reported as the machine baseline. Machines have no wishes, memories or sense of fairness, so M1a, M2, the Q3 codes and M5 complaints are **not measured** by them and stay *pending* for people. Machine results never count as G1 human evidence. |
| `external` (optional) | Volunteers who meet §4.1, if the owner invites any. | Every metric, as written. |

Units and thresholds stay as in §6, computed **separately per source**. The unit is the complete session for `developer` and `machine`, and the complete tester for `external`. #76 reports each source in its own column. Metrics no source measured are reported as *pending*, per the owner delegation.

**Machine trace coverage (M5m).** For each machine session, #76 reports the share of `death` rows that a person could trace by §6.5 (a telegraph, or a death after a visible choice). An untraceable machine death is a defect to fix before people play, not a G1 result.

**External volunteers, if invited.** Recruit through the team's personal networks and local player communities, with §4.2 in the invitation. A short screener records only whether the person has played tactical RPGs or roguelikes before, and on which platform. The first 3 external sessions are pilots, reported separately.

### 5.2 Log location

The game writes `<session>.jsonl` under `user://playtest`. With the project name `Luna Dust`, this is `%APPDATA%\Godot\app_userdata\Luna Dust\playtest\` on Windows. The facilitator validates each file against [the schema](P3_PLAYTEST_LOG_SCHEMA.json) at hand-off.

## 6. G1 metrics

Every G1 criterion has at least one metric (M) with a threshold. The unit is the **complete tester** (one complete session per tester), or the complete session for `developer` and `machine` sources (§5.1). "Most" means **more than 50 %**. All log fields come from P3-QA-01 ([#68](https://github.com/TronkIshere/Luna-Dust/issues/68), [schema](P3_PLAYTEST_LOG_SCHEMA.json)). A metric passes only when its measured proportion meets its threshold. Confidence intervals are reported for context, not used to pass or fail.

| G1 criterion (ROADMAP §3) | Metric | Source fields (P3-QA-01) | Pass threshold |
|---|---|---|---|
| Most want to keep playing | **M1a** Share of testers answering yes to Q1 | `response.wants_to_continue` | > 50 % |
| | **M1b** Share of testers who keep playing at least 5 minutes into the free-choice step | `session_started.at_ms`, `expedition_started.at_ms`, `session_ended.at_ms` and the facilitator's stop time | > 50 % |
| Most can name a character they lost or nearly lost | **M2** Share of all testers whose Q2 character ID is one of their own lost or nearly lost characters | `response.recalled_character` ∈ (`death.character` ∪ `last_breath.character`) of the same `session` | > 50 % |
| Players start another expedition after a loss | **M3** Share of testers with an eligible loss who start another expedition after it | `expedition_outcome.outcome`, `death.run`, `expedition_started.at_ms` | ≥ 70 % |
| Players hesitate at extraction | **M4** Share of testers with an extraction prompt who hesitate at least once | `extraction_prompted.decision`, `extraction_decided.elapsed_ms`, `extraction_decided.choice` | > 50 % |
| No "unfair death" complaints that cannot be traced to a telegraph or a choice | **M5** Number of untraced unfair-death complaints | `response.unfair_death`, `death.cause`, `death.telegraph`, `death.choice`, `retreat.kind`, Q4 notes | = 0 |

G1 metrics pass when every metric above passes. #77 owns what follows from a failure.

### 6.1 M1 — wants to keep playing

- **M1a:** count of `wants_to_continue = true` ÷ complete testers.
- **M1b:** a tester continues when the facilitator's stop time is at least 45 minutes into play, and their log has an event with `at_ms` ≥ 2,700,000 (45 minutes after `session_started`) that confirms it. The 5 extra minutes exclude a tester who only finishes the room they are in.
- M1a and M1b must **both** pass. A yes in the interview with no continued play is common politeness, so the behaviour check guards M1a.

### 6.2 M2 — names a character lost or nearly lost

- **Lost:** `death.character` in the tester's log. **Nearly lost:** `last_breath.character` in the tester's log.
- The facilitator maps the character the tester describes in Q2 to its stable ID (for example `knight_1`), using the Sanctuary roster or memorial on screen with the tester, or the description they give. A description that fits no lost or nearly lost character, or `none`, is a miss.
- The denominator is **all complete testers**, including those with no loss or Last Breath. This matches "most can name". #76 also reports how many testers had at least one loss or Last Breath.

### 6.3 M3 — another expedition after a loss

- **Loss:** an expedition whose `expedition_outcome.outcome` is `party_wipe`, or any run with a `death` row for one of the tester's characters.
- **Eligible loss:** its `expedition_outcome` is at least 5 minutes before the tester's stop time, so the tester had time to choose. Testers with no eligible loss are excluded and counted.
- **Pass for a tester:** an `expedition_started` with `at_ms` greater than the first eligible loss's `expedition_outcome.at_ms`.
- Q5 explains why testers did or did not continue. It does not change the count.

### 6.4 M4 — hesitates at extraction

- A **prompt** starts at `extraction_prompted` (the tester reached an exit with `extract` available) and ends at the next `extraction_decided` with the same `run` and `decision` (room).
- **Hesitation at a prompt:** `elapsed_ms` ≥ 5,000, or `choice` ≠ `extract` (the tester pushed on instead of leaving at once). The 5 s threshold is above the 1.5 s decision delay used by the [P3 machine sessions](P3_LOOP_VALIDATION.md#1-test-plan) plus presentation time.
- **Pass for a tester:** hesitation at least once. Testers with no prompt are excluded and counted.
- Q3 is reported next to M4: the share of `trade_off` answers shows whether the hesitation was a weighed decision. If M4 passes but fewer than 50 % of eligible testers give `trade_off`, #76 flags the result as "timing without trade-off" for #77.

### 6.5 M5 — unfair deaths are traceable

- A **complaint** is `unfair_death = true`, with the character and moment from Q4. Each complaint names one death or Last Breath in that tester's log. When the tester cannot say which, the analyst checks every death in that session.
- A complaint is **traced** when the analyst finds one of these in the log:
  1. **Telegraph:** `death.telegraph` ≠ `unreported`. An enemy intent shown on screen targeted that character.
  2. **Choice:** the death followed a choice the tester made with the risk visible: holding a fight they could retreat from (`retreat.kind` was available), pushing on in the dark or hungry (`death.choice` is an exploration command and the cause is light or hunger), or declining extraction earlier in the same run (an `extraction_decided.choice` ≠ `extract`).
  3. **Owner ruling, 2026-11-25 ([#240](https://github.com/TronkIshere/Luna-Dust/issues/240)).** Two more cases count as the risk being visible:
     - `death.telegraph` is `obscured`: the killer's intent was on screen, and stress hid its skill and target. The stress state and the fractured frame are visible.
     - A trap death (`cause: trap`) after `choice: interact`: the tester chose to touch the curio.
- `cause: unreported` with no telegraph is **untraced**. The exception is a death outside combat once #231 is fixed, where `death.cause` names light or hunger. Until then, the analyst may trace an out-of-combat death only through the facilitator's timestamped note of the on-screen warning, and #76 reports how many complaints were traced this way.
- **Pass:** zero untraced complaints. #76 lists every complaint with its trace, and #77 decides on each untraced one.

## 7. Decision inputs for P4 (not G1 criteria)

The P4 Definition of Done requires the statuses of D-03…D-08 and OQ-37. Their [P3 observations](../P3_CORE_GAMEPLAY_SYSTEMS.md#101-closure-record--2026-11-25) were machine-only. #76 reports these together with the G1 metrics. They have no pass threshold, because the decisions belong to #77.

| Decision | Interview | Log |
|---|---|---|
| D-03 Fraying at 75–99, D-04 temperament breaks, D-05 Collapse | Q6: understood or confused, and reaction | `last_breath` counts per tester |
| D-06 Fall and Recover, D-07 loadouts fixed at Embark, D-08 unsecured loot forfeited | Q7 | `retreat.kind = desperate` counts, `expedition_outcome.outcome` |
| OQ-37 three or four classes | Q8: the least-liked role and whether it would be missed | — |

## 8. Analysis hand-off to #76

1. Validate every log against the schema, apply the gates in §2.1 and keep the source labels apart.
2. Join each tester sheet to its log by session ID.
3. Compute M1a–M5 exactly as in §6, and list n, exclusions and the reason for each exclusion.
4. Report each metric as pass or fail against its threshold, with the 95 % Wilson interval.
5. Add the §7 inputs and the coded interview answers, with anonymous quotes.
6. Do not change thresholds or definitions. If a definition turns out to be ambiguous, report both readings and let #77 decide.
