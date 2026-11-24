# Expedition simulator

The simulator sends normal expedition v2 commands to the Java authority in the packaged game. It uses the bundled JVM, `rules.jar`, expedition content and schemas. Runs use isolated in-memory Sanctuary receipts.

```powershell
python tools/sim/run.py build/packages/p3-69-windows --runs-per-agent 5000 --first-seed 1 --output build/p3-69-simulation.json
```

Create a package with the usual `scripts/ci/validate_local.py` and `scripts/ci/package_local.py` commands. The simulator needs the package directory on the current platform. An optional `--representative-trace` path saves the first completed expedition for the packaged `--expedition-replay` verifier.

The ordinary local validation runs a short simulator smoke. `python scripts/ci/validate_local.py --sim-full` runs the 10,000-expedition gate under the project's local CI workflow.

## Test plan

- Run both agents on the same 5,000 consecutive seeds and the same four-class party in the prototype dungeon. For each agent, require 5,000 accepted terminal outcomes within 240 turns and record the first and last seeds.
- Both agents use the public map to follow the prototype's known main-route IDs; this measures rules outcomes for a known route. The novice picks the first available attacker and interaction member, makes an unassisted curio attempt and uses the first camp option. The competent agent uses the curio key, replenishes light below 50, assigns trap and camp roles, bandages wounded allies and checks hit previews.
- Compare extraction (full or partial), party wipes, deaths per deployed character and median standard-fight rounds with GDD §11. Report deviations as tuning evidence.
- Campaign mode (#71) measures the first permanent death by expedition index with the continuing roster from #70: `--companies 500 --expeditions-per-company 10` runs persistent local companies per agent. Each company hires free Wayfarers to field four, embarks its first four ready members, carries stress and breaks between expeditions and buys no recovery. Seeds run consecutively across companies from `--first-seed`.
- Repeat a smaller identical seed batch to check deterministic command/event outcomes. Replay a representative trace with the packaged Java verifier. Reject incomplete runs or unrecoverable command errors with a seed and agent in the log.
