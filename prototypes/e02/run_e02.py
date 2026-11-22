"""E-02 measurement driver (#17, disposable). Runs every machine-measurable E-02 criterion for both formats.

Usage: python prototypes/e02/run_e02.py   (env GODOT = Godot 4.7.2 console binary, JAVA_HOME = Temurin 25)
Writes prototypes/e02/results/e02_results.txt and the canonical dumps. Exit 1 if any check fails.
Criteria: docs/planning/RESEARCH_AND_REFERENCE_PLAN.md §5.1 E-02 (b), (c) diff/merge counts, (d), (e).
"""
import hashlib
import os
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

E02 = Path(__file__).resolve().parent
PROJ = E02 / "godot"
RES = E02 / "results"
GODOT = os.environ.get("GODOT", r"C:\Tools\Godot\Godot_v4.7.2-stable_win64_console.exe")
JDK = Path(os.environ.get("JAVA_HOME", r"D:\Tools\jdk-25.0.5.1+2")) / "bin"
TMP = Path(tempfile.mkdtemp(prefix="e02_"))
log_lines = []
failures = []


def log(s=""):
    print(s)
    log_lines.append(s)


def run(cmd, cwd=None):
    p = subprocess.run([str(c) for c in cmd], capture_output=True, text=True, cwd=cwd)
    return p.returncode, p.stdout + p.stderr


def godot_load(fmt, data, dump=None):
    cmd = [GODOT, "--headless", "--path", PROJ, "--script", "res://e02_load.gd", "--", f"--format={fmt}", f"--data={data.as_posix()}"]
    return run(cmd + ([f"--dump={dump}"] if dump else []))


def java_load(fmt, data, expect=None):
    cmd = [JDK / "java", "-cp", TMP / "build", "E02Load", f"--format={fmt}", f"--data={data}", f"--rules={PROJ / 'rules.json'}"]
    return run(cmd + ([f"--expect={expect}"] if expect else []))


def check(name, ok, detail=""):
    log(f"[{'PASS' if ok else 'FAIL'}] {name}{' -- ' + detail if detail else ''}")
    if not ok:
        failures.append(name)


def e02_lines(out):
    return [l for l in out.splitlines() if l.startswith("E02 ")]


def copy_data(fmt, name):
    dst = TMP / f"{fmt}_{name}"
    shutil.copytree(PROJ / "data" / fmt, dst)
    return dst


def edit(path, old, new):
    text = path.read_bytes().decode("utf-8")  # bytes, so Windows newline translation never touches other lines
    assert old in text, f"{old!r} not in {path}"
    path.write_bytes(text.replace(old, new, 1).encode("utf-8"))


def numstat(repo):
    _, out = run(["git", "-c", "core.autocrlf=false", "diff", "--numstat"], cwd=repo)
    rows = [l.split("\t") for l in out.strip().splitlines()]
    return [(int(a), int(d), f) for a, d, f in rows]


def git(repo, *args):
    code, out = run(["git", "-c", "user.name=e02", "-c", "user.email=e02@invalid", "-c", "core.autocrlf=false", *args], cwd=repo)
    assert code == 0 or args[0] == "merge", out
    return code, out


# Seeded errors: (case, file, old text, new text, expected field in the message). "duplicate" copies a file instead.
SEEDS = {
    "json": [
        ("missing required field", "skills/rending_strike.json", '  "class_id": "core:class.knight",\n', "", "class_id"),
        ("wrong type", "skills/rending_strike.json", '"max_rank": 3,', '"max_rank": "three",', "max_rank"),
        ("unknown referenced id", "skills/rending_strike.json", '"core:status.bleed"', '"core:status.bleeed"', "effects[0].status_id"),
        ("duplicate id", "statuses/stun.json", None, "statuses/stun_copy.json", "id"),
        ("out-of-range value", "skills/rending_strike.json", '"accuracy": 90,', '"accuracy": 150,', "accuracy"),
    ],
    "tres": [
        ("missing required field", "skills/rending_strike.tres", 'class_id = "core:class.knight"\n', "", "class_id"),
        ("wrong type", "skills/rending_strike.tres", "max_rank = 3\n", 'max_rank = "three"\n', "max_rank"),
        ("unknown referenced id", "skills/rending_strike.tres", '"core:status.bleed"', '"core:status.bleeed"', "effects[0].status_id"),
        ("duplicate id", "statuses/stun.tres", None, "statuses/stun_copy.tres", "id"),
        ("out-of-range value", "skills/rending_strike.tres", "accuracy = 90\n", "accuracy = 150\n", "accuracy"),
    ],
}
# Extra probes, not criteria: how each format reacts to errors the 5 seeds do not cover.
PROBES = {
    "json": [
        ("wrong type, numeric string", "skills/rending_strike.json", '"max_rank": 3,', '"max_rank": "2",'),
        ("misspelled field name", "skills/rending_strike.json", '"crit": 5,', '"crti": 5,'),
        ("syntax error (trailing comma)", "statuses/bleed.json", '"resist": "vit"', '"resist": "vit",'),
    ],
    "tres": [
        ("wrong type, numeric string", "skills/rending_strike.tres", "max_rank = 3\n", 'max_rank = "2"\n'),
        ("misspelled field name", "skills/rending_strike.tres", "crit = 5\n", "crti = 5\n"),
        ("syntax error (unclosed string)", "statuses/bleed.tres", 'resist = "vit"', 'resist = "vit'),
    ],
}


def main():
    log(f"E-02 results. Godot: {GODOT}; JDK: {JDK}; temp: {TMP}")
    code, out = run([GODOT, "--version"])
    log(f"godot --version: {out.strip()}")
    code, out = run([JDK / "java", "--version"])
    log(f"java --version: {out.splitlines()[0]}")
    run([GODOT, "--headless", "--path", PROJ, "--import"])
    code, out = run([JDK / "javac", "-d", TMP / "build", E02 / "java" / "E02Load.java"])
    check("javac E02Load.java", code == 0, out.strip())
    RES.mkdir(exist_ok=True)

    log("\n== AC1 / (d): load in Godot, then Java asserts the same field values ==")
    sha = {}
    for fmt in ("json", "tres"):
        dump = RES / f"godot_{fmt}_dump.txt"
        code, out = godot_load(fmt, PROJ / "data" / fmt, dump)
        log("\n".join(e02_lines(out)))
        check(f"Godot loads 6 {fmt} definitions", code == 0 and "defs=6 class=1 skill=2 status=3" in out)
        sha[fmt] = hashlib.sha256(dump.read_bytes()).hexdigest()
        code, out = java_load(fmt, PROJ / "data" / fmt, dump)
        log("\n".join(e02_lines(out)))
        check(f"(d) Java loads 6 {fmt} definitions and asserts all Godot field values", code == 0 and "E02 ASSERT OK" in out)
    check("same definitions: Godot json dump == Godot tres dump", sha["json"] == sha["tres"], sha["json"])

    log("\n== (b) seeded errors: detected at load, message names file and field ==")
    for fmt, seeds in SEEDS.items():
        for i, (case, rel, old, new, field) in enumerate(seeds, 1):
            d = copy_data(fmt, f"seed{i}")
            if old is None:
                shutil.copy(d / rel, d / new)
            else:
                edit(d / rel, old, new)
            for who, fn in (("godot", godot_load), ("java", java_load)):
                code, out = fn(fmt, d)
                errs = [l for l in e02_lines(out) if l.startswith("E02 ERROR")]
                hit = [l for l in errs if (rel.split("/")[-1] in l or (old is None and new.split("/")[-1] in l)) and f": {field}:" in l]
                log(f"  {fmt} seed {i} ({case}) {who}: exit={code}")
                for l in errs:
                    log(f"    {l}")
                check(f"(b) {fmt} {who} seed {i} {case}", code != 0 and bool(hit))
    log("\n-- probes (not criteria; recorded for the report) --")
    for fmt, probes in PROBES.items():
        for i, (case, rel, old, new) in enumerate(probes, 1):
            d = copy_data(fmt, f"probe{i}")
            edit(d / rel, old, new)
            for who, fn in (("godot", godot_load), ("java", java_load)):
                code, out = fn(fmt, d)
                detail = [l for l in out.splitlines() if l.startswith(("E02 ERROR", "E02 OK", "ERROR:")) or "Parse Error" in l]
                log(f"  {fmt} probe {i} ({case}) {who}: exit={code}")
                for l in detail:
                    log(f"    {l.strip()}")

    log("\n== (e) rename and move definition files; every reference still resolves ==")
    for fmt in ("json", "tres"):
        d = copy_data(fmt, "renamed")
        (d / "moved" / "deeper").mkdir(parents=True)
        (d / f"skills/shield_bash.{fmt}").rename(d / f"moved/deeper/bash_v2.{fmt}")
        (d / f"statuses/bleed.{fmt}").rename(d / f"moved/b.{fmt}")
        (d / f"classes/knight.{fmt}").rename(d / f"k.{fmt}")
        log(f"  {fmt}: skills/shield_bash -> moved/deeper/bash_v2, statuses/bleed -> moved/b, classes/knight -> k")
        dump = TMP / f"renamed_{fmt}_dump.txt"
        code, out = godot_load(fmt, d, dump)
        log("\n".join("    " + l for l in e02_lines(out) if not l.startswith("E02 DEF")))
        same = code == 0 and hashlib.sha256(dump.read_bytes()).hexdigest() == sha[fmt]
        check(f"(e) {fmt} Godot: loads after rename/move, dump identical to baseline", same)
        code, out = java_load(fmt, d, RES / f"godot_{fmt}_dump.txt")
        log("\n".join("    " + l for l in e02_lines(out) if not l.startswith("E02 DEF")))
        check(f"(e) {fmt} Java: loads after rename/move, all baseline field values equal", code == 0 and "E02 ASSERT OK" in out)

    log("\n== (c) diff of a one-field change (threshold <= 3 changed lines) and merge of two edits ==")
    for fmt in ("json", "tres"):
        repo = TMP / f"repo_{fmt}"
        shutil.copytree(PROJ / "data" / fmt, repo)
        git(repo, "init", "-q", "-b", "main")
        git(repo, "add", "-A")
        git(repo, "commit", "-q", "-m", "base")
        sep = ": " if fmt == "json" else " = "
        q = '"' if fmt == "json" else ""
        rs, sb = f"skills/rending_strike.{fmt}", f"skills/shield_bash.{fmt}"
        # 1) hand edit in a text editor
        edit(repo / rs, f"{q}accuracy{q}{sep}90", f"{q}accuracy{q}{sep}85")
        ns = numstat(repo)
        log(f"  {fmt} hand edit accuracy 90->85: numstat {ns}")
        _, out = run(["git", "-c", "core.autocrlf=false", "diff", "-U0"], cwd=repo)
        log("    " + "\n    ".join(l for l in out.splitlines() if l[:1] in "+-" and not l.startswith(("+++", "---"))))
        changed = max(sum(a for a, _, _ in ns), sum(d for _, d, _ in ns))
        check(f"(c) {fmt} hand edit: one-field change <= 3 changed lines", changed <= 3, f"{changed} changed line(s)")
        git(repo, "checkout", "-q", "--", ".")
        # 2) the same change written by Godot (load, set, save): what the inspector or an in-Godot tool produces
        code, out = run([GODOT, "--headless", "--path", PROJ, "--script", "res://e02_resave.gd", "--",
                         f"--file={(repo / rs).as_posix()}", "--field=accuracy", "--value=85"])
        ns = numstat(repo)
        log(f"  {fmt} Godot-saved edit accuracy 90->85 (exit {code}): numstat {ns}")
        _, out = run(["git", "-c", "core.autocrlf=false", "diff", "-U0"], cwd=repo)
        diff = [l for l in out.splitlines() if l[:1] in "+-" and not l.startswith(("+++", "---"))]
        log("    " + "\n    ".join(diff[:12]) + (f"\n    ... {len(diff) - 12} more" if len(diff) > 12 else ""))
        changed = max(sum(a for a, _, _ in ns), sum(d for _, d, _ in ns))
        log(f"  (info) {fmt} Godot-saved edit: {changed} changed line(s)")
        git(repo, "checkout", "-q", "--", ".")
        # 3) two edits to different definitions on two branches, then merge
        git(repo, "switch", "-q", "-c", "a")
        edit(repo / rs, f"{q}crit{q}{sep}5", f"{q}crit{q}{sep}10")
        git(repo, "commit", "-q", "-am", "a: rending_strike crit")
        git(repo, "switch", "-q", "main")
        git(repo, "switch", "-q", "-c", "b")
        edit(repo / sb, f"{q}cost{q}{sep}1", f"{q}cost{q}{sep}2")
        git(repo, "commit", "-q", "-am", "b: shield_bash cost")
        code, out = git(repo, "merge", "-q", "--no-edit", "a")
        log(f"  {fmt} merge a (rending_strike crit) into b (shield_bash cost): exit={code} {out.strip()}")
        check(f"(c) {fmt} two edits to different definitions merge without conflict", code == 0)
        dump = TMP / f"merged_{fmt}_dump.txt"
        code, out = godot_load(fmt, repo, dump)
        merged = dump.read_text() if code == 0 else ""
        check(f"(c) {fmt} merged data loads with both edits",
              "core:skill.rending_strike|crit=10" in merged and "core:skill.shield_bash|cost=2" in merged)

    for fmt in ("json", "tres"):
        files = sorted((PROJ / "data" / fmt).rglob(f"*.{fmt}"))
        lines = sum(len(f.read_text(encoding="utf-8").splitlines()) for f in files)
        log(f"(info) {fmt}: {len(files)} files, {lines} lines, {sum(f.stat().st_size for f in files)} bytes")

    log(f"\nSUMMARY: {'ALL PASS' if not failures else 'FAILURES: ' + '; '.join(failures)}")
    (RES / "e02_results.txt").write_text("\n".join(log_lines).replace(str(TMP), "<tmp>").replace(str(E02), "<e02>") + "\n", encoding="utf-8")
    shutil.rmtree(TMP, ignore_errors=True)
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
