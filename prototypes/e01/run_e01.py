"""E-01 measurement driver (disposable prototype, #16). Standard library only.

Run from the repository root on branch research/16-p1-gd-e01:
    python prototypes/e01/run_e01.py
GODOT defaults to the AM-1 path. Writes prototypes/e01/results/e01_results.txt and one rendered frame per variant.
"""
import os
import re
import shutil
import subprocess
import sys
import tarfile
import tempfile
import io
from pathlib import Path

GODOT = os.environ.get("GODOT", r"C:\Tools\Godot\Godot_v4.7.2-stable_win64_console.exe")
ROOT = Path(__file__).resolve().parent
PROJECT = ROOT / "godot"
REL = "prototypes/e01/godot"
VARIANTS = ["comp", "inh"]
out_lines: list[str] = []


def log(line: str = "") -> None:
    print(line)
    out_lines.append(line)


def git(*args: str) -> str:
    return subprocess.run(["git", *args], capture_output=True, text=True, check=True, encoding="utf-8").stdout


def godot(project: Path, *args: str, timeout: int = 120) -> subprocess.CompletedProcess:
    return subprocess.run([GODOT, "--path", str(project), *args], capture_output=True, text=True,
                          encoding="utf-8", errors="replace", timeout=timeout)


def run_tests(project: Path, variant: str) -> tuple[int, list[str]]:
    p = godot(project, "--headless", "--script", "res://tests/e01_tests.gd", "--", variant)
    lines = [l for l in (p.stdout + p.stderr).splitlines() if l.startswith("E01 ")]
    return p.returncode, lines


def classes_in(commit: str, path: str) -> tuple[str, str]:
    """(class_name, extends) of a .gd file at a commit."""
    text = git("show", f"{commit}:{path}")
    cn = re.search(r"^class_name\s+(\w+)", text, re.M)
    ex = re.search(r"^extends\s+(\S+)", text, re.M)
    return (cn.group(1) if cn else "-", ex.group(1) if ex else "-")


def extended_by_any(commit: str, variant: str, class_name: str) -> list[str]:
    files = git("ls-tree", "-r", "--name-only", commit, f"{REL}/{variant}").split()
    return [f for f in files if f.endswith(".gd")
            and re.search(rf"^extends\s+{class_name}\b", git("show", f"{commit}:{f}"), re.M)]


def size_of(commit: str, variant: str) -> str:
    files = [f for f in git("ls-tree", "-r", "--name-only", commit, f"{REL}/{variant}").split()]
    gd = [f for f in files if f.endswith(".gd")]
    tscn = [f for f in files if f.endswith(".tscn")]
    gd_lines = sum(len(git("show", f"{commit}:{f}").splitlines()) for f in gd)
    tscn_lines = sum(len(git("show", f"{commit}:{f}").splitlines()) for f in tscn)
    classes = [classes_in(commit, f) for f in gd]
    return (f"{len(gd)} .gd ({gd_lines} lines), {len(tscn)} .tscn ({tscn_lines} lines), "
            f"{len(files)} files incl. .uid; classes: " + ", ".join(f"{c} extends {e}" for c, e in classes))


def main() -> int:
    head = git("rev-parse", "HEAD").strip()
    log(f"E-01 results. HEAD {head}")
    log(f"Godot: {godot(PROJECT, '--headless', '--version').stdout.strip()}")
    failures = 0

    # 1. Spec tests at HEAD (AC 1, AC 5).
    log("\n== 1. Spec tests at HEAD (tests/e01_tests.gd, same file for both variants) ==")
    godot(PROJECT, "--headless", "--import", timeout=300)
    for v in VARIANTS:
        code, lines = run_tests(PROJECT, v)
        log(f"$ godot --headless --path {REL} --script res://tests/e01_tests.gd -- {v}   -> exit {code}")
        for l in lines:
            log("  " + l)
        failures += code != 0

    # 2. One rendered frame of each baseline battle scene (AC 1: the 3 units are shown).
    log("\n== 2. Rendered frame of res://<variant>/battle.tscn (Movie Maker, frame 2 of 2) ==")
    results = ROOT / "results"
    results.mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(prefix="e01_frames_") as tmp:
        for v in VARIANTS:
            p = godot(PROJECT, "--write-movie", str(Path(tmp) / f"{v}.png"), "--fixed-fps", "10",
                      "--quit-after", "2", f"res://{v}/battle.tscn")
            frame = Path(tmp) / f"{v}00000001.png"
            ok = p.returncode == 0 and frame.exists()
            if ok:
                shutil.copy(frame, results / f"e01_{v}_battle.png")
            log(f"{v}: exit {p.returncode}, frame {'saved as results/e01_' + v + '_battle.png' if ok else 'MISSING'}")
            failures += not ok

    # 3. Spec tests at every commit of the branch (red/green trail).
    log("\n== 3. Spec tests at every branch commit (git archive of the commit, import, run) ==")
    commits = [l.split("\t", 1) for l in git("log", "--reverse", "--format=%H\t%s", "origin/master..HEAD").splitlines()]
    for sha, subject in commits:
        with tempfile.TemporaryDirectory(prefix="e01_commit_") as tmp:
            data = subprocess.run(["git", "archive", sha, REL], capture_output=True, check=True).stdout
            tarfile.open(fileobj=io.BytesIO(data)).extractall(tmp, filter="data")
            proj = Path(tmp) / REL
            godot(proj, "--headless", "--import", timeout=300)
            cells = []
            for v in VARIANTS:
                code, lines = run_tests(proj, v)
                summary = next((l for l in lines if "SUMMARY" in l), "no summary")
                cells.append(f"{v}: exit {code} ({summary.split('SUMMARY ')[-1]})")
        log(f"{sha[:7]} {subject.removeprefix('[P1-GD-E01] ').split(':')[0]:<20} " + " | ".join(cells))

    # 4. Files and classes touched per scripted change (criteria a, b).
    log("\n== 4. Files and classes touched per change commit (criterion b: git diff --stat; criterion a: new base class) ==")
    table = []
    for sha, subject in commits:
        m = re.search(r"E01-CHANGE-(\d) (comp|inh):", subject)
        if not m:
            continue
        change, v = m.groups()
        log(f"\n-- change {change}, {v}: {sha[:7]} {subject}")
        log(f"$ git diff --stat {sha[:7]}^ {sha[:7]}")
        for l in git("diff", "--stat", f"{sha}^", sha).splitlines():
            log("  " + l)
        status = [l.split("\t") for l in git("diff", "--name-status", f"{sha}^", sha).splitlines()]
        outside = [p for _, p in status if not p.startswith(f"{REL}/{v}/")]
        added = [p for s, p in status if s == "A"]
        modified = [p for s, p in status if s in ("M", "D")]
        new_bases = []
        for s, p in status:
            if p.endswith(".gd"):
                cn, ex = classes_in(sha, p)
                users = extended_by_any(sha, v, cn) if s == "A" and cn != "-" else []
                if users:
                    new_bases.append(cn)
                log(f"  class {'added' if s == 'A' else 'modified'}: {cn} extends {ex}"
                    + (f"; extended by {users}" if users else ("; extended by no class" if s == "A" else "")))
        added_src = [p for p in added if not p.endswith(".uid")]
        log(f"  existing files modified: {len(modified)} {[Path(p).name for p in modified]}")
        log(f"  files added: {len(added)} ({len(added_src)} source + {len(added) - len(added_src)} .uid) {[Path(p).name for p in added]}")
        log(f"  new base class: {new_bases or 'none'}; files outside {v}/: {outside or 'none'}")
        table.append((change, v, len(modified), len(added_src), len(added) - len(added_src), new_bases))
        failures += bool(outside)

    log("\n== Summary table ==")
    log("change | variant | existing files modified | source files added | .uid added | new base class | (b) comp <= 3 modified")
    for change, v, mod, add, uid, bases in table:
        verdict = ("PASS" if mod <= 3 else "FAIL") if v == "comp" else "n/a (recorded)"
        log(f"{change} | {v} | {mod} | {add} | {uid} | {', '.join(bases) or 'none'} | {verdict}")

    # 5. Size of each variant before and after the three changes (information).
    base = commits[0][0]
    log("\n== 5. Variant size (information) ==")
    for v in VARIANTS:
        log(f"{v} at {base[:7]} (baseline): {size_of(base, v)}")
        log(f"{v} at {head[:7]} (after 3 changes): {size_of(head, v)}")

    log(f"\nE01 DRIVER {'OK' if failures == 0 else 'FAILURES=' + str(failures)}")
    (results / "e01_results.txt").write_text("\n".join(out_lines) + "\n", encoding="utf-8")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
