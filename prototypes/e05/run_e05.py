"""E-05 measurement driver (#20, disposable). Runs criteria (a), (b), (c) of RESEARCH_AND_REFERENCE_PLAN §5.1 E-05.

Usage: python prototypes/e05/run_e05.py [SEEDS]   (default 200 seeds; env GODOT = Godot 4.7.2 console binary, JAVA_HOME = Temurin 25)
Writes prototypes/e05/results/. Exit 1 if any check fails.
"""
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
import time
from pathlib import Path

E05 = Path(__file__).resolve().parent
RES = E05 / "results"
GODOT = os.environ.get("GODOT", r"C:\Tools\Godot\Godot_v4.7.2-stable_win64_console.exe")
JDK = Path(os.environ.get("JAVA_HOME", r"D:\Tools\jdk-25.0.5.1+2")) / "bin"
SEEDS = int(sys.argv[1]) if len(sys.argv) > 1 else 200
TMP = Path(tempfile.mkdtemp(prefix="e05_"))
log_lines, failures = [], []


def log(s=""):
    print(s)
    log_lines.append(s)


def run(cmd):
    p = subprocess.run([str(c) for c in cmd], capture_output=True, text=True)
    return p.returncode, (p.stdout + p.stderr).strip()


def check(name, ok, detail=""):
    log(f"[{'PASS' if ok else 'FAIL'}] {name}{' -- ' + detail if detail else ''}")
    if not ok:
        failures.append(name)


def produce(name, *flags):
    rc, out = run([JDK / "java", "-cp", TMP / "build", "E05Producer", f"--seeds=1..{SEEDS}", f"--out={TMP / name}", *flags])
    log(f"  {out}")
    return TMP / name


def scan(d):
    rc, out = run([sys.executable, E05 / "e05_scan.py", d])
    log("  " + out.replace("\n", "\n  "))
    counts = dict(kv.split("=") for kv in out.splitlines()[0].split()[2:])
    return rc, {k: int(v) for k, v in counts.items()}


def digest(d, pattern):
    h = hashlib.sha256()
    for f in sorted(d.glob(pattern)):
        h.update(f.read_bytes())
    return h.hexdigest()


def final_hashes(d):
    return [json.loads(f.read_text().splitlines()[-1])["state_hash"] for f in sorted(d.glob("*.truth.jsonl"))]


def render(src, out):
    return run([GODOT, "--headless", "--path", E05 / "godot", "--script", "res://e05_render.gd", "--", f"--in={src.as_posix()}", f"--out={out.as_posix()}"])


t0 = time.time()
RES.mkdir(exist_ok=True)
log(f"E-05 run, {time.strftime('%Y-%m-%d %H:%M')}, seeds 1..{SEEDS}")
log(run([JDK / "java", "-version"])[1].splitlines()[-1])
log(run([GODOT, "--version"])[1].splitlines()[-1])
rc, out = run([JDK / "javac", "-d", TMP / "build", E05 / "java" / "E05Producer.java"])
check("javac E05Producer.java", rc == 0, out)

log("\n(a) schema draft file")
schema_file = E05 / "schema" / "e05_client_payload.draft.schema.json"
schema = json.loads(schema_file.read_text(encoding="utf-8"))
defs = schema["$defs"]
check("schema draft exists and parses", "DRAFT" in schema["title"], f"{schema_file.name}, {len(defs)} $defs")
check("schema covers intents, statuses and the distortion flag",
      {"presented_intent", "presented_status"} <= set(defs) and defs["round_view"]["properties"]["frame"]["enum"] == ["normal", "fractured"])

log("\n(b) hidden-truth scan, distortion on")
main = produce("main")
rc, c = scan(main)
check("scan: 0 leaks over all client payloads", rc == 0 and c["leaks"] == 0, f"payloads={c['payloads']} leaks={c['leaks']}")
check("scan: GDD 8.4 rules hold (fractured frame on every distorted round, no lie about lethal certainty)", c["rule_violations"] == 0)
check(">= 100 seeded turns with the distortion active", c["turns_distortion_active"] >= 100, f"turns={c['turns_distortion_active']}")
check("distortion actually exercised", c["distorted_intents"] > 0, f"distorted intents={c['distorted_intents']}")

log("\n(b) negative controls: the scan must catch seeded leaks")
for leak in ("field", "per_viewer"):
    rc, n = scan(produce(f"leak_{leak}", f"--leak={leak}"))
    check(f"seeded leak '{leak}' detected", rc == 1 and n["leaks"] > 0, f"leaks={n['leaks']}")

log("\n(b) determinism and outcome independence")
again = produce("again")
check("same seeds -> byte-identical client and truth streams",
      digest(main, "*.client.jsonl") == digest(again, "*.client.jsonl") and digest(main, "*.truth.jsonl") == digest(again, "*.truth.jsonl"),
      f"client sha256 {digest(main, '*.client.jsonl')[:16]}")
off = produce("off", "--distortion=off")
same = sum(a == b for a, b in zip(final_hashes(main), final_hashes(off)))
check("distortion on/off -> identical final state hash per seed", same == SEEDS, f"{same}/{SEEDS} equal")
rc, o = scan(off)
check("scan with distortion off: 0 leaks, 0 fractured rounds", rc == 0 and o["fractured_rounds"] == 0)

log("\n(c) one render path")
rc, out = render(main, TMP / "render_main.txt")
log("  " + out.splitlines()[-1])
check("Godot renders every round_view without errors", rc == 0 and "ERROR" not in out and f"views={c['round_views']} " in out,
      f"expected views={c['round_views']}")
src = re.sub(r"(?m)^\s*#.*$", "", (E05 / "godot" / "e05_render.gd").read_text(encoding="utf-8"))
conds = re.findall(r"(?m)^.*\b(?:if|elif|else|match|while|and|or|not)\b.*$", src)
dist = [l for l in conds if re.search(r"frame|fractur|distort|unreliab|true_|truth", l)]
check("0 conditionals on distortion in the client rendering code", not dist, f"conditionals in e05_render.gd: {len(conds)} total, {len(dist)} on distortion")
pair = TMP / "pair"
pair.mkdir()
view = next(json.loads(l) for l in (main / "seed_0001.client.jsonl").read_text().splitlines() if '"frame":"fractured"' in l)
(pair / "a.client.jsonl").write_text(json.dumps(view) + "\n" + json.dumps(dict(view, frame="normal")) + "\n")
render(pair, TMP / "pair.txt")
blocks = (TMP / "pair.txt").read_text().split("\n[frame")
check("same view with frame fractured vs normal: only the frame line differs",
      blocks[1].splitlines()[1:] == blocks[2].splitlines()[1:], f"{len(blocks[1].splitlines())} lines compared")

(RES / "e05_render_seed_0001.txt").write_text((TMP / "render_main.txt").read_text().split("\n== ")[0] + "\n")
for f in ("seed_0001.client.jsonl", "seed_0001.truth.jsonl"):
    shutil.copy(main / f, RES / f)
log(f"\nscan counts (distortion on): {json.dumps(c)}")
log(f"elapsed {time.time() - t0:.1f} s; {len(failures)} failed")
(RES / "e05_results.txt").write_text("\n".join(log_lines) + "\n", encoding="utf-8")
shutil.rmtree(TMP, ignore_errors=True)
sys.exit(1 if failures else 0)
