"""E-08 deterministic replay. Reuses the E-07 rules (prototypes/e07, per-command seeded xorshift32, FNV-1a state hash).

Matrix: {Windows 11 AM-1, Linux = WSL2 Ubuntu-24.04 on AM-1} x {Java: Temurin 25, Ubuntu OpenJDK 25 (Linux only); GDScript: Godot 4.7.2 export}.
Each cell: 10 separate processes x 100 in-process replays of shared/golden.json = 1,000 replays.
Pass: 0 mismatches, every hash == golden_hash.txt (committed before the matrix ran).
Usage: python run_e08.py [--golden-only]   (E07_BUILD = folder with the E-07 packaged exports, see README)
"""
import json, os, subprocess, sys, tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
E07 = HERE.parent / "e07"
BUILD = Path(os.environ.get("E07_BUILD", E07 / "build" / "dist"))
JDK_WIN = Path(os.environ.get("JDK", r"D:\Tools\jdk-25.0.5.1+2"))
WSL_TEMURIN = "~/e07_tools/jdk-25.0.5.1+2/bin/java"
WSL_UBUNTU = "/usr/lib/jvm/java-25-openjdk-amd64/bin/java"
GOLDEN = E07 / "shared" / "golden.json"
CONTENT = E07 / "a" / "content.json"
PROCS, PER = 10, 100

def wsl(p): p = str(Path(p).resolve()); return "/mnt/" + p[0].lower() + p[2:].replace("\\", "/")
def sh(cmd): return subprocess.run(cmd, capture_output=True, text=True, check=True).stdout
def bash(script): return sh(["wsl", "-d", "Ubuntu-24.04", "-u", "root", "--", "bash", "-lc", script])

def compile_java(out):
    srcs = [str(E07 / "a" / "java" / f) for f in ("E07Rules.java", "E07Json.java", "E07Cli.java")]
    sh([str(JDK_WIN / "bin" / "javac"), "--release", "25", "-d", str(out), *srcs])

def hashes(text): return [l.split()[-1] for l in text.splitlines() if "replay" in l]

def java_cell(java_cmd, classes, linux):
    args = ["-cp", wsl(classes) if linux else str(classes), "E07Cli", "replay",
            wsl(CONTENT) if linux else str(CONTENT), wsl(GOLDEN) if linux else str(GOLDEN), str(PER)]
    out, version = [], ""
    for _ in range(PROCS):
        if linux:
            out += hashes(bash(" ".join([java_cmd, *[f"'{a}'" for a in args]])))
        else:
            out += hashes(sh([java_cmd, *args]))
    v = bash(f"{java_cmd} -XshowSettings:properties -version 2>&1 | grep -E 'java.vendor =|java.runtime.version'") if linux else \
        subprocess.run([java_cmd, "-XshowSettings:properties", "-version"], capture_output=True, text=True).stderr
    version = " | ".join(l.strip() for l in v.splitlines() if "java.vendor =" in l or "java.runtime.version" in l)
    return out, version

def godot_cell(linux, tmp):
    out = []
    for k in range(PROCS):
        if linux:
            exe = BUILD / "b-linux" / "E07B.x86_64"
            o = f"/tmp/e08_b_{k}.txt"
            bash(f"chmod +x '{wsl(exe)}' && '{wsl(exe)}' --headless -- --replay='{wsl(GOLDEN)}' --n={PER} --out={o} >/dev/null 2>&1; true")
            out += hashes(bash(f"cat {o}"))
        else:
            o = Path(tmp) / f"e08_b_{k}.txt"
            subprocess.run([str(BUILD / "b-windows" / "E07B.exe"), "--headless", "--", f"--replay={GOLDEN}", f"--n={PER}", f"--out={o}"],
                           capture_output=True, text=True, timeout=600)
            out += hashes(o.read_text())
    return out, "Godot 4.7.2 export (E07B, GDScript rules)"

def main():
    with tempfile.TemporaryDirectory(dir=HERE) as tmp:
        classes = Path(tmp) / "classes"; compile_java(classes)
        if "--golden-only" in sys.argv:
            print(hashes(sh([str(JDK_WIN / "bin" / "java"), "-cp", str(classes), "E07Cli", "replay", str(CONTENT), str(GOLDEN), "1"]))[0]); return
        golden = (HERE / "golden_hash.txt").read_text().strip()
        cells = {
            "windows / java / temurin-25": lambda: java_cell(str(JDK_WIN / "bin" / "java"), classes, False),
            "linux-wsl / java / temurin-25": lambda: java_cell(WSL_TEMURIN, classes, True),
            "linux-wsl / java / ubuntu-openjdk-25": lambda: java_cell(WSL_UBUNTU, classes, True),
            "windows / gdscript / godot-4.7.2": lambda: godot_cell(False, tmp),
            "linux-wsl / gdscript / godot-4.7.2": lambda: godot_cell(True, tmp),
        }
        res, ok = {}, True
        for name, fn in cells.items():
            hs, ver = fn()
            bad = sum(1 for h in hs if h != golden)
            cell_ok = len(hs) == PROCS * PER and bad == 0
            ok &= cell_ok
            res[name] = {"runtime": ver, "replays": len(hs), "processes": PROCS, "distinct_hashes": sorted(set(hs)), "mismatches_vs_golden": bad, "pass": cell_ok}
            print(f"{name:40s} replays={len(hs):5d} mismatches={bad} distinct={len(set(hs))} {'PASS' if cell_ok else 'FAIL'}  [{ver}]")
        assert len(res) == 5
        (HERE / "results").mkdir(exist_ok=True)
        (HERE / "results" / "e08_results.json").write_text(json.dumps({"golden_hash": golden, "cells": res, "all_pass": ok}, indent=1) + "\n")
        print("E08", "ALL PASS" if ok else "FAIL"); sys.exit(0 if ok else 1)

if __name__ == "__main__":
    main()
