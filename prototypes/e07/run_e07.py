"""E-07 driver: builds, packages, tests and measures both options on AM-1.
Usage: python run_e07.py <step> [...]   steps: build package cases vectors replay latency startup iterate linux security all
Writes raw outputs to build/ and a summary to results/e07_results.json (merged across steps)."""
import json, os, shutil, statistics, subprocess, sys, time, pathlib, math

H = pathlib.Path(__file__).resolve().parent
B = H / "build"
DIST = B / "dist"
GODOT = os.environ.get("GODOT", r"C:\Tools\Godot\Godot_v4.7.2-stable_win64_console.exe")
JDK = pathlib.Path(os.environ.get("JDK", r"D:\Tools\jdk-25.0.5.1+2"))
WSL_JDK = "~/e07_tools/jdk-25.0.5.1+2"
RESULTS = H / "results" / "e07_results.json"
EXE = {"Windows": ".exe", "Linux": ".x86_64"}

def log(*a):
    print(*a, flush=True)

def run(cmd, **kw):
    r = subprocess.run([str(c) for c in cmd], capture_output=True, text=True, **kw)
    if r.returncode != 0:
        raise SystemExit(f"FAILED ({r.returncode}): {cmd}\n{r.stdout}\n{r.stderr}")
    return r.stdout

def save(key, value):
    data = json.loads(RESULTS.read_text()) if RESULTS.exists() else {}
    data[key] = value
    RESULTS.write_text(json.dumps(data, indent=1))

def dirsize(p):
    return sum(f.stat().st_size for f in pathlib.Path(p).rglob("*") if f.is_file())

def pct(values, q):
    """Nearest-rank percentile."""
    v = sorted(values)
    return v[max(0, math.ceil(q / 100 * len(v)) - 1)]

def wsl_path(p):
    p = str(pathlib.Path(p).resolve())
    return "/mnt/" + p[0].lower() + p[2:].replace("\\", "/")

def godot_export(project, preset, out_dir, name):
    out_dir.mkdir(parents=True, exist_ok=True)
    run([GODOT, "--headless", "--path", project, "--import"])
    run([GODOT, "--headless", "--path", project, "--export-release", preset, out_dir / (name + EXE[preset])])

def godot_headless(project, *user_args):
    return run([GODOT, "--headless", "--path", project, "--", *user_args])

# ---------------------------------------------------------------- option A (Java-authoritative)

def a_build():
    shutil.rmtree(B / "a", ignore_errors=True)
    run([JDK / "bin" / "javac", "-d", B / "a", *sorted((H / "a" / "java").glob("*.java"))])
    run([JDK / "bin" / "jar", "--create", "--file", B / "a" / "e07server.jar", "-C", B / "a", "."])

def wsl_clear(d):
    if d.exists():
        run(["wsl", "-d", "Ubuntu-24.04", "--", "bash", "-lc", f"rm -rf '{wsl_path(d)}'"])

def a_package(os_name):
    d = DIST / f"a-{os_name.lower()}"
    if os_name == "Linux":
        wsl_clear(d)
    shutil.rmtree(d, ignore_errors=True)
    godot_export(H / "a" / "godot", os_name, d, "E07A")
    (d / "server").mkdir()
    shutil.copy(B / "a" / "e07server.jar", d / "server")
    shutil.copy(H / "a" / "content.json", d / "server")
    shutil.copy(H / "shared" / "golden.json", d / "server")
    jlink = ["--add-modules", "java.base,jdk.httpserver", "--strip-debug", "--no-header-files", "--no-man-pages"]
    if os_name == "Windows":
        run([JDK / "bin" / "jlink", *jlink, "--output", d / "runtime"])
    else:  # a Linux runtime must be linked by a Linux JDK (WSL Ubuntu-24.04)
        run(["wsl", "-d", "Ubuntu-24.04", "--", "bash", "-lc",
             f"rm -rf /tmp/e07_rt && {WSL_JDK}/bin/jlink {' '.join(jlink)} --output /tmp/e07_rt && rm -rf '{wsl_path(d)}/runtime' && cp -r /tmp/e07_rt '{wsl_path(d)}/runtime'"])
    return d

def a_exe():
    return DIST / "a-windows" / "E07A.exe"

def a_args():
    return ["--spawn"]

# ---------------------------------------------------------------- shared steps

def baseline_package(os_name):
    d = DIST / f"baseline-{os_name.lower()}"
    shutil.rmtree(d, ignore_errors=True)
    godot_export(H / "baseline", os_name, d, "E07Base")
    return d

def step_build():
    a_build()
    b_build()

def step_package():
    out = {}
    for os_name in ("Windows", "Linux"):
        base = dirsize(baseline_package(os_name))
        a = dirsize(a_package(os_name))
        b = dirsize(b_package(os_name))
        out[os_name] = {"baseline_bytes": base, "a_bytes": a, "b_bytes": b,
                        "a_added_mb": round((a - base) / 2**20, 2), "b_added_mb": round((b - base) / 2**20, 2)}
        log(os_name, out[os_name])
    save("packaging", out)

def run_exe(exe, *args, timeout=600):
    return run([exe, "--headless", "--", *args], timeout=timeout)

def step_cases():
    cases = H / "shared" / "cases.json"
    a_out, b_out = B / "e07_a_cases.txt", B / "e07_b_cases.txt"
    run_exe(a_exe(), *a_args(), f"--cases={cases}", f"--out={a_out}")
    b_cases(cases, b_out)
    j = subprocess.run([JDK / "bin" / "java", "-cp", B / "b", "E07Cli", "cases", H / "b" / "content.json", cases], capture_output=True, text=True).stdout
    (B / "e07_bjava_cases.txt").write_text(j)
    res = {"A (Godot client -> Java server)": a_out.read_text(), "B (GDScript rules)": b_out.read_text(), "B (Java validator rules)": j}
    for k, v in res.items():
        log(k, "->", v.strip().splitlines()[-1])
    save("cases", {k: v.strip().splitlines() for k, v in res.items()})

def step_vectors():
    vec = H / "shared" / "vectors.json"
    a_out = B / "e07_a_vectors.out"
    run_exe(a_exe(), *a_args(), f"--vectors={vec}", f"--out={a_out}")
    gd_out, j_out = b_vectors(vec)
    a_l, g_l, j_l = (p.read_text().splitlines() for p in (a_out, gd_out, j_out))
    n = len(json.loads(vec.read_text())["vectors"])
    agree_b = sum(1 for x, y in zip(g_l, j_l) if x == y)
    agree_ab = sum(1 for x, y in zip(a_l, g_l) if x == y)
    first_diff = next((f"{x}\n{y}" for x, y in zip(g_l, j_l) if x != y), None)
    r = {"vectors": n, "commands": sum(len(v["commands"]) for v in json.loads(vec.read_text())["vectors"]),
         "b_gdscript_vs_java_agree": agree_b, "a_vs_b_gdscript_agree": agree_ab, "first_b_diff": first_diff}
    log(r)
    save("conformance", r)
    lat = [int(x) / 1000 for x in (B / "e07_a_vectors.out.lat").read_text().split()]
    save("latency_a_vectors_run", {"n": len(lat), "p50_ms": pct(lat, 50), "p95_ms": pct(lat, 95), "max_ms": max(lat)})

def step_replay():
    g = H / "shared" / "golden.json"
    a_out = B / "e07_a_replay.txt"
    run_exe(a_exe(), *a_args(), f"--replay={g}", "--n=10", f"--out={a_out}")
    a_h = [l.split()[-1] for l in a_out.read_text().splitlines()]
    b_h = b_replay(g)
    r = {"A": a_h, "B_gdscript": b_h["gd"], "B_java_validator": b_h["java"],
         "A_identical": len(set(a_h)) == 1, "B_identical": len(set(b_h["gd"] + b_h["java"])) == 1}
    log(r)
    save("replay_windows", r)

def step_latency():
    """≥ 1,000 commands from the golden setup repeated, measured in the exported release builds."""
    a_out = B / "e07_a_latency.out"
    run_exe(a_exe(), *a_args(), f"--vectors={B / 'e07_latency_vectors.json'}", f"--out={a_out}")
    a = [int(x) / 1000 for x in (pathlib.Path(str(a_out) + ".lat")).read_text().split()]
    b = b_latency()
    r = {"A": {"n": len(a), "p50_ms": pct(a, 50), "p95_ms": pct(a, 95), "max_ms": max(a)},
         "B": {"n": len(b), "p50_ms": pct(b, 50), "p95_ms": pct(b, 95), "max_ms": max(b)}}
    log(r)
    save("latency", r)

def make_latency_vectors():
    g = json.loads((H / "shared" / "golden.json").read_text())
    vecs = [{"id": f"lat{k}", "setup": g["setup"], "commands": g["commands"]} for k in range(25)]  # 25 x 60 = 1,500
    (B / "e07_latency_vectors.json").write_text(json.dumps({"vectors": vecs}))

def cold_start(exe, args, n=10):
    times = []
    for k in range(n):
        rf = B / f"e07_ready_{exe.stem}_{k}.txt"
        rf.unlink(missing_ok=True)
        t0 = time.perf_counter()
        p = subprocess.Popen([exe, "--", *args, f"--ready-file={rf}", "--quit"])
        while not rf.exists():
            if p.poll() is not None and not rf.exists():
                raise SystemExit(f"{exe} exited before ready")
            time.sleep(0.001)
        times.append(time.perf_counter() - t0)
        p.wait(timeout=30)
        time.sleep(1.0)  # let the OS reap the Java child before the next cold start
    return times

def step_startup():
    base = cold_start(DIST / "baseline-windows" / "E07Base.exe", [])
    a = cold_start(a_exe(), a_args())
    b = cold_start(b_exe(), [])
    mb, ma, mbb = statistics.median(base), statistics.median(a), statistics.median(b)
    r = {"baseline_s": base, "a_s": a, "b_s": b, "median_baseline_s": round(mb, 3), "median_a_s": round(ma, 3),
         "median_b_s": round(mbb, 3), "a_added_s": round(ma - mb, 3), "b_added_s": round(mbb - mb, 3)}
    log({k: v for k, v in r.items() if k.startswith("median") or "added" in k})
    save("startup_windows", r)

def wait_change(path, old, timeout=120):
    t_end = time.perf_counter() + timeout
    while time.perf_counter() < t_end:
        try:
            s = path.read_text()
        except OSError:
            s = old
        if s and s != old:
            return s
        time.sleep(0.005)
    raise SystemExit(f"no change in {path} within {timeout}s")

def edit_and_time(edit_path, make_text, out, k):
    old = out.read_text()
    t0 = time.perf_counter()
    edit_path.write_text(make_text(k), newline="\n")
    new = wait_change(out, old)
    return time.perf_counter() - t0, new

def data_editor(path):
    orig = path.read_text()
    def make(k):
        c = json.loads(orig)
        c["weapons"]["test_fixed"]["min"] = c["weapons"]["test_fixed"]["max"] = 10 + 2 * k
        return json.dumps(c, indent=2)
    return orig, make

def logic_editor(path, needle):
    orig = path.read_text()
    assert needle in orig, needle
    return orig, lambda k: orig.replace(needle, needle + f" + {5 * k}")  # crit damage +5k: a visible logic change

def a_iterate():
    """Dev loop A: client polls the server; server reloads content on mtime change; a watcher recompiles
    the Java sources and restarts the server when a .java file changes."""
    probe, out = H / "shared" / "e07_probe.json", B / "e07_a_watch.txt"
    out.write_text("")
    content, rules_src = H / "a" / "content.json", H / "a" / "java" / "E07Rules.java"
    srv_cp = B / "a_dev"
    def compile_():
        run([JDK / "bin" / "javac", "-d", srv_cp, *sorted((H / "a" / "java").glob("*.java"))])
    def start():
        return subprocess.Popen([JDK / "bin" / "java", "-cp", srv_cp, "E07Server", "47071", content], stdout=subprocess.DEVNULL)
    compile_(); srv = start()
    cli = subprocess.Popen([GODOT, "--headless", "--path", H / "a" / "godot", "--", f"--watch={probe}", f"--out={out}"], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    wait_change(out, "")
    res = {"data_s": [], "logic_s": []}
    orig, make = data_editor(content)
    orig_src, make_src = logic_editor(rules_src, "dmg = dmg * 3 / 2")
    try:
        for k in range(1, 6):
            dt, _ = edit_and_time(content, make, out, k); res["data_s"].append(dt); time.sleep(0.5)
        content.write_text(orig, newline="\n"); wait_change(out, out.read_text())
        for k in range(1, 6):
            old = out.read_text(); t0 = time.perf_counter()
            rules_src.write_text(make_src(k), newline="\n")
            # the driver acts as the file watcher (no detection delay): compile, then restart the server
            compile_(); srv.kill(); srv.wait(); srv = start()
            wait_change(out, old); res["logic_s"].append(time.perf_counter() - t0); time.sleep(0.5)
    finally:
        content.write_text(orig, newline="\n"); rules_src.write_text(orig_src, newline="\n")
        cli.kill(); srv.kill()
    return res

def step_iterate():
    r = {"A": a_iterate(), "B": b_iterate()}
    for o in ("A", "B"):
        for k in ("data_s", "logic_s"):
            r[o]["median_" + k] = round(statistics.median(r[o][k]), 3)
    log({o: {k: v for k, v in r[o].items() if k.startswith("median")} for o in r})
    save("iteration", r)

# ---------------------------------------------------------------- option B (GDScript rules + Java validation)
# imported in __main__ (run_e07_b imports this module for its helpers)

def step_linux():
    """Linux (WSL2 Ubuntu-24.04 on AM-1): packaged builds start headless, run the cases and the golden replay."""
    r = {}
    a = DIST / "a-linux"
    wa = wsl_path(a)
    sh = (f"rm -f /tmp/e07_a_*_linux.txt; cd '{wa}' && chmod +x E07A.x86_64 runtime/bin/* && ./E07A.x86_64 --headless -- --spawn --port=47072 "
          f"--cases='{wa}/server/cases.json' --out=/tmp/e07_a_cases_linux.txt >/dev/null 2>&1; cat /tmp/e07_a_cases_linux.txt; "
          f"./E07A.x86_64 --headless -- --spawn --port=47072 --replay='{wa}/server/golden.json' --n=10 --out=/tmp/e07_a_replay_linux.txt >/dev/null 2>&1; cat /tmp/e07_a_replay_linux.txt")
    shutil.copy(H / "shared" / "cases.json", a / "server")
    out = run(["wsl", "-d", "Ubuntu-24.04", "--", "bash", "-lc", sh])
    r["A"] = out.strip().splitlines()
    r["B"] = b_linux()
    log(json.dumps(r, indent=1))
    save("linux_wsl", r)

STEPS = {"build": step_build, "package": step_package, "cases": step_cases, "vectors": step_vectors,
         "replay": step_replay, "latency": step_latency, "startup": step_startup, "iterate": step_iterate, "linux": step_linux,
         "security": lambda: b_security()}

if __name__ == "__main__":
    from run_e07_b import b_build, b_package, b_exe, b_cases, b_vectors, b_replay, b_latency, b_iterate, b_linux, b_security
    B.mkdir(exist_ok=True)
    make_latency_vectors()
    for s in (STEPS if sys.argv[1:] == ["all"] else sys.argv[1:]):
        log("== step", s); STEPS[s]()
