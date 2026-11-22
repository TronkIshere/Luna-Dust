"""E-04 (#19) negative controls: seed one bug at a time, run the suite, expect it to FAIL, restore the file.
Run: python prototypes/e04/e04_mutate.py   (GODOT env var overrides the AM-1 console binary). Exit 1 if a bug is missed."""
import os, pathlib, subprocess, sys

root = pathlib.Path(__file__).parent
G = os.environ.get("GODOT", r"C:\Tools\Godot\Godot_v4.7.2-stable_win64_console.exe")
SEEDS = "--seeds=20"
# (id, description, [(file, old, new, expected occurrences)])
MUTANTS = [
    ("M1", "presentation and rules share the global RNG (FM-6)", [
        ("e04_rules.gd", "_rng.seed = battle_seed", "seed(battle_seed)", 1),
        ("e04_rules.gd", "_rng.randi_range(", "randi_range(", 2),
        # the now unused _rng starts at a random state (Godot randomizes new RNG instances): keep it out of the hash
        ("e04_rules.gd", "str(_rng.state)", "\"global\"", 1),
        ("e04_stage.gd", "vfx.randf_range(", "randf_range(", 3)]),
    ("M2", "presentation reads the rules RNG instance it was handed (FM-6)", [
        ("e04_tests.gd", "stage.setup(rules.state.units.duplicate(true))",
         "stage.setup(rules.state.units.duplicate(true))\n\tstage.vfx = rules._rng", 1)]),
    ("M3", "an animation callback writes the outcome (REC-2, FM-1)", [
        ("e04_stage.gd", "\tcue.emit(\"hit\")", "\tcue.emit(\"hit\")\n\te[\"_live\"].hp -= 1", 1),
        ("e04_rules.gd", "return state.log.slice(first).duplicate(true)",
         "var out: Array = state.log.slice(first).duplicate(true)\n\tfor e in out: e[\"_live\"] = foe\n\treturn out", 1)]),
    ("M4", "skip drops the last event of a replay (FM-1)", [
        ("e04_player.gd", "\tfor e: Dictionary in events:", "\tfor e: Dictionary in (events.slice(0, -1) if _stage.skip else events):", 1)]),
    ("M5", "a re-fired hit point at 4x acknowledges the hit twice (FM-2)", [
        ("e04_player.gd", "\t\tconsumed.append(e.seq)",
         "\t\tconsumed.append(e.seq)\n\t\tif _stage.speed > 1.0 and e.type == \"hit_resolved\": consumed.append(e.seq)", 1)]),
    ("M6", "the death tween loops forever at 4x, so its await never returns (FM-8)", [
        ("e04_stage.gd", "\tt.tween_callback(u.hide)", "\tt.tween_callback(u.hide)\n\tt.set_loops(0 if speed > 1.0 else 1)", 1)]),
    ("M7", "damage numbers never free themselves (FM-7)", [
        ("e04_stage.gd", "\tt.tween_callback(l.queue_free)", "\tpass", 1)]),
]

missed = 0
for mid, desc, patches in MUTANTS:
    saved = {}
    try:
        for f, old, new, n in patches:
            p = root / f
            saved.setdefault(p, p.read_text(encoding="utf-8"))
            text = p.read_text(encoding="utf-8")
            assert text.count(old) == n, f"{mid}: '{old}' found {text.count(old)}x in {f}, expected {n}"
            p.write_text(text.replace(old, new), encoding="utf-8", newline="\n")
        r = subprocess.run([G, "--headless", "--fixed-fps", "60", "--path", str(root), "--script", "res://e04_tests.gd",
                            "--", SEEDS], capture_output=True, text=True, timeout=300)
    finally:
        for p, t in saved.items():
            p.write_text(t, encoding="utf-8", newline="\n")
    table = [l for l in r.stdout.splitlines() if l.split()[:1] and l.split()[0] in ("on", "off", "x4", "skip", "skip_mid")]
    # Caught only when the suite ran to its verdict and failed it; a compile error or hang does not count.
    caught = r.returncode == 1 and "RESULT: FAIL" in r.stdout
    missed += not caught
    print(f"{mid} {desc}: exit={r.returncode} {'CAUGHT' if caught else 'MISSED'}")
    print("    mode " + " ".join(f"{k:>12}" for k in ["runs", "hash_mismatch", "dropped", "duplicated", "unknown_id",
                                                       "out_of_order", "timeouts", "orphan_nodes", "events", "frames"]))
    for l in table:
        print("    " + l)
print(f"mutants caught: {len(MUTANTS) - missed}/{len(MUTANTS)}")
raise SystemExit(1 if missed else 0)
