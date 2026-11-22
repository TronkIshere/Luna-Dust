"""E-03 (#18) measurement run: the mutation check, then the test suite. Writes results/e03_results_<label>.txt.
Run: python prototypes/e03/run_e03.py <label>   (the GODOT env var overrides the AM-1 console binary path)"""
import datetime, os, pathlib, subprocess, sys

root = pathlib.Path(__file__).parent
G = os.environ.get("GODOT", r"C:\Tools\Godot\Godot_v4.7.2-stable_win64_console.exe")
label = sys.argv[1] if len(sys.argv) > 1 else "run"
commit = subprocess.run(["git", "rev-parse", "--short", "HEAD"], cwd=root, capture_output=True, text=True).stdout.strip()
out = [f"# E-03 run '{label}' at commit {commit} (working tree may differ), {datetime.datetime.now().astimezone():%Y-%m-%d %H:%M:%S %z}"]
code = 0
# Mutants first: their runs also write results/e03_dump_mid_round.json, so the clean run must be last.
for cmd in ([sys.executable, str(root / "e03_mutate.py")],
            [G, "--headless", "--path", str(root), "--script", "res://e03_tests.gd"]):
    p = subprocess.run(cmd, capture_output=True, text=True, timeout=600)
    out += ["", "$ " + " ".join(pathlib.Path(c).name if i < 2 else c for i, c in enumerate(cmd)), p.stdout.rstrip(),
            f"exit={p.returncode}"]
    code |= p.returncode
text = "\n".join(out) + "\n"
(root / "results" / f"e03_results_{label}.txt").write_text(text, encoding="utf-8", newline="\n")
print(text)
raise SystemExit(code)
