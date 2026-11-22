"""E-03 (#18) check that the tests bite: seed one bug at a time into e03_flow.gd, run the tests, restore.
Run: python prototypes/e03/e03_mutate.py   (the GODOT env var overrides the AM-1 console binary path)"""
import os, pathlib, subprocess

root = pathlib.Path(__file__).parent
flow = root / "e03_flow.gd"
orig = flow.read_bytes().decode("utf-8")
G = os.environ.get("GODOT", r"C:\Tools\Godot\Godot_v4.7.2-stable_win64_console.exe")
MUTANTS = [
    ("M1 turn order reversed", "return sa > sb or", "return sa < sb or"),
    ("M2 ints not restored after JSON load", "state = _ints(parsed)", "state = parsed"),
    ("M3 dead units still get turns", 'if state["units"][id]["hp"] > 0 and not id in', "if not id in"),
    ("M4 auto event not in the table", 'return "next_round"', 'return "next_rnd"'),
    ("M5 retreat guard removed", 'return state["units"][state["actor"]]["side"] == "party"', "return true"),
    ("M6 combat end not checked after a turn", 'return "side_wiped" if', 'return "next_turn" if false and'),
]
caught = 0
try:
    for name, a, b in MUTANTS:
        assert a in orig, name
        flow.write_bytes(orig.replace(a, b, 1).encode("utf-8"))
        p = subprocess.run([G, "--headless", "--path", str(root), "--script", "res://e03_tests.gd"],
                           capture_output=True, text=True, timeout=60)
        lines = [l for l in p.stdout.splitlines() if l.startswith(("E03 FAIL ", "E03 SUMMARY"))]
        caught += p.returncode != 0
        print(f"--- {name}: exit {p.returncode}")
        print("\n".join(lines))
finally:
    flow.write_bytes(orig.encode("utf-8"))
print(f"E03 MUTANTS caught {caught}/{len(MUTANTS)}")
raise SystemExit(0 if caught == len(MUTANTS) else 1)
