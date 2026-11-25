# Developer session checklist (#75)

Use this for each `developer` session from [protocol §5.1](../P4_PLAYTEST_PROTOCOL.md#51-who-plays-and-recruitment). Play at least 3 sessions, on different days, on a fresh install each time. One session is the 2-hour soak.

1. **Fresh install.** Download `luna-dust-p4-74-3-windows.zip` from the [`p4-74-playtest-3`](https://github.com/TronkIshere/Luna-Dust/releases/tag/p4-74-playtest-3) pre-release and unzip it into a new folder, and delete `%APPDATA%\Godot\app_userdata\Luna Dust`. This gives a new company and shows onboarding again.
2. **Start the log.** Start the game and tick **Save local playtest log** on Boot. Start a timer.
3. **Play.** Play for 40 minutes. Then you may keep going for up to 15 more minutes, or stop ([§1](../P4_PLAYTEST_PROTOCOL.md#1-session-format) step 4). Write down the minute you stop.
4. **Answer before reading anything.** Before opening the log, answer [§3](../P4_PLAYTEST_PROTOCOL.md#3-interview-script) Q1–Q8 in a copy of [tester-sheet-template.json](tester-sheet-template.json). Name the character for Q2 by its ID, as shown in the Sanctuary or Memorial (for example `knight_1`). Record each unfair death in `complaints` as `{"character": "<id>"}`.
5. **Fill in the session details.** Copy the newest `.jsonl` file from `%APPDATA%\Godot\app_userdata\Luna Dust\playtest\` next to the sheet. Set `session_id` to its file name and `stop_ms` to your stop minute × 60000.
6. **Keep raw data private.** Raw logs and sheets stay out of the repository ([§4.3](../P4_PLAYTEST_PROTOCOL.md#43-data-handling-rules)). Share them privately with whoever runs #76.

The metrics are computed with:

```text
python scripts/ci/g1_metrics.py --session developer <log.jsonl> <sheet.json> [--session ...] --output report.json
```
