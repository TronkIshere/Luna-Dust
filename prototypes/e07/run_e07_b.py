"""Option B steps for run_e07.py (GDScript rules in Godot + Java authoritative validation)."""
import json, shutil, subprocess, time
import run_e07 as R

def b_build():
    shutil.rmtree(R.B / "b", ignore_errors=True)
    R.run([R.JDK / "bin" / "javac", "-d", R.B / "b", *sorted((R.H / "b" / "java").glob("*.java"))])

def b_package(os_name):
    # Only the Godot export ships to players; the Java validator runs on the backend.
    d = R.DIST / f"b-{os_name.lower()}"
    shutil.rmtree(d, ignore_errors=True)
    R.godot_export(R.H / "b" / "godot", os_name, d, "E07B")
    return d

def b_exe():
    return R.DIST / "b-windows" / "E07B.exe"

def java(*args):
    return R.run([R.JDK / "bin" / "java", "-cp", R.B / "b", *args])

def b_cases(cases, out):
    R.run_exe(b_exe(), f"--cases={cases}", f"--out={out}")

def b_vectors(vec):
    gd, j = R.B / "e07_b_vectors.out", R.B / "e07_bjava_vectors.out"
    R.run_exe(b_exe(), f"--vectors={vec}", f"--out={gd}")
    java("E07Cli", "vectors", R.H / "b" / "content.json", vec, j)
    return gd, j

def b_replay(g):
    out = R.B / "e07_b_replay.txt"
    R.run_exe(b_exe(), f"--replay={g}", "--n=10", f"--out={out}")
    j = java("E07Cli", "replay", R.H / "b" / "content.json", g, "10")
    return {"gd": [l.split()[-1] for l in out.read_text().splitlines()], "java": [l.split()[-1] for l in j.splitlines()]}

def b_latency():
    out = R.B / "e07_b_latency.out"
    R.run_exe(b_exe(), f"--vectors={R.B / 'e07_latency_vectors.json'}", f"--out={out}")
    return [int(x) / 1000 for x in (R.B / "e07_b_latency.out.lat").read_text().split()]

def b_iterate():
    """Dev loop B: the game runs from source and reloads content.json / rules.gd (CACHE_MODE_IGNORE) when their text changes."""
    probe, out = R.H / "shared" / "e07_probe.json", R.B / "e07_b_watch.txt"
    out.write_text("")
    content, rules_src = R.H / "b" / "godot" / "content.json", R.H / "b" / "godot" / "rules.gd"
    orig, make = R.data_editor(content)
    orig_src, make_src = R.logic_editor(rules_src, "dmg = tdiv(dmg * 3, 2)")
    cli = subprocess.Popen([R.GODOT, "--headless", "--path", R.H / "b" / "godot", "--", f"--watch={probe}", f"--out={out}"],
                           stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    res = {"data_s": [], "logic_s": []}
    try:
        R.wait_change(out, "")
        for k in range(1, 6):
            dt, _ = R.edit_and_time(content, make, out, k); res["data_s"].append(dt); time.sleep(0.5)
        content.write_text(orig, newline="\n"); R.wait_change(out, out.read_text())
        for k in range(1, 6):
            dt, _ = R.edit_and_time(rules_src, make_src, out, k); res["logic_s"].append(dt); time.sleep(0.5)
    finally:
        content.write_text(orig, newline="\n"); rules_src.write_text(orig_src, newline="\n")
        cli.kill()
    return res

def b_security():
    """Settlement claims against the Java validator: honest, forged hash, forged setup."""
    g = R.H / "shared" / "golden.json"
    honest = R.B / "e07_claim_honest.json"
    R.run_exe(b_exe(), f"--claim={g}", f"--out={honest}")
    c = json.loads(honest.read_text())
    forged_hash = dict(c, claimed_hash="00000000")
    (R.B / "e07_claim_forged_hash.json").write_text(json.dumps(forged_hash))
    # a modified client weakens every enemy to 1 hp and reports the hash of its own (consistent) run
    weak = json.loads(g.read_text())
    for u in weak["setup"]["units"]:
        if u["side"] == 1:
            u["hp"] = 1
    (R.B / "e07_weak_setup.json").write_text(json.dumps(weak))
    forged_setup = R.B / "e07_claim_forged_setup.json"
    R.run_exe(b_exe(), f"--claim={R.B / 'e07_weak_setup.json'}", f"--out={forged_setup}")
    claims = [honest, R.B / "e07_claim_forged_hash.json", forged_setup]
    lines = []
    for extra in ([], [f"--server-setup={g}"]):  # trusting the claim's setup, then the server's own stored setup
        r = subprocess.run([R.JDK / "bin" / "java", "-cp", R.B / "b", "E07Validator", R.H / "b" / "content.json", *extra, *claims],
                           capture_output=True, text=True)
        lines += r.stdout.strip().splitlines()
    R.log("\n".join(lines))
    R.save("security_b_validator", lines)

def b_linux():
    d = R.DIST / "b-linux"
    wd = R.wsl_path(d)
    shutil.copy(R.H / "shared" / "cases.json", d)
    shutil.copy(R.H / "shared" / "golden.json", d)
    # explicit paths: wsl.exe expands $PWD in its own shell (the Windows cwd); stale /tmp outputs are removed first
    sh = (f"rm -f /tmp/e07_b_*_linux.txt; cd '{wd}' && chmod +x E07B.x86_64 && ./E07B.x86_64 --headless -- --cases='{wd}/cases.json' --out=/tmp/e07_b_cases_linux.txt >/dev/null 2>&1; "
          f"tail -1 /tmp/e07_b_cases_linux.txt; ./E07B.x86_64 --headless -- --replay='{wd}/golden.json' --n=10 --out=/tmp/e07_b_replay_linux.txt >/dev/null 2>&1; "
          f"cat /tmp/e07_b_replay_linux.txt; {R.WSL_JDK}/bin/java -cp '{R.wsl_path(R.B / 'b')}' E07Cli replay '{R.wsl_path(R.H / 'b' / 'content.json')}' '{wd}/golden.json' 10")
    return R.run(["wsl", "-d", "Ubuntu-24.04", "--", "bash", "-lc", sh]).strip().splitlines()
