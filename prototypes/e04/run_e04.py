"""E-04 (#19) measurement run: the mutation check, then the test suite. Writes results/e04_results_<label>.txt.
Run: python prototypes/e04/run_e04.py <label>   (the GODOT env var overrides the AM-1 console binary path)"""
import datetime, os, pathlib, subprocess, sys

root = pathlib.Path(__file__).parent
G = os.environ.get("GODOT", r"C:\Tools\Godot\Godot_v4.7.2-stable_win64_console.exe")
label = sys.argv[1] if len(sys.argv) > 1 else "run"
commit = subprocess.run(["git", "rev-parse", "--short", "HEAD"], cwd=root, capture_output=True, text=True).stdout.strip()
out = [f"# E-04 run '{label}' at commit {commit} (working tree may differ), {datetime.datetime.now().astimezone():%Y-%m-%d %H:%M:%S %z}"]
code = 0
# Negative controls first (each restores the files it patched), then the clean 100-seed run.
for cmd in ([sys.executable, str(root / "e04_mutate.py")],
            [G, "--headless", "--fixed-fps", "60", "--path", str(root), "--script", "res://e04_tests.gd"]):
    p = subprocess.run(cmd, capture_output=True, text=True, timeout=600)
    out += ["", "$ " + " ".join(pathlib.Path(c).name if i < 2 else c for i, c in enumerate(cmd)), p.stdout.rstrip(),
            f"exit={p.returncode}"]
    code |= p.returncode
text = "\n".join(out) + "\n"
(root / "results" / f"e04_results_{label}.txt").write_text(text, encoding="utf-8", newline="\n")
print(text)
raise SystemExit(code)
