"""Local validation: the repository's required checks (GITHUB_WORKFLOW §5.2).

Runs every step, never skips one, and exits 1 if any step fails:
  1. issue-context check (offline)
  2. link-checker unit tests
  3. docs link check
  4. Java placeholder build and run
  5. Godot placeholder export (Linux, release)

Godot: set GODOT to the Godot 4.7.2 console binary, or put it on PATH. The Godot export
templates for 4.7.2 must be installed. Paste the full output into the PR as evidence.

--defer-godot (GITHUB_WORKFLOW §5.2 "Godot export deferral"): if Godot 4.7.2 is not installed,
the Godot step is reported BLOCKED instead of FAIL. It is never reported PASS, and a Godot that
is installed but fails still FAILs. Without the flag, a missing Godot is a FAIL.

Usage: python scripts/ci/validate_local.py [--defer-godot]
"""
import os
import shutil
import subprocess
import sys
import time

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
GODOT_VERSION = '4.7.2'
GODOT_NAMES = (f'Godot_v{GODOT_VERSION}-stable_win64_console.exe', f'Godot_v{GODOT_VERSION}-stable_linux.x86_64', 'godot')
BLOCKED = 'BLOCKED'  # step could not run: a deferred environment dependency is missing
PROJECT = os.path.join('scripts', 'env-check', 'godot-empty')
EXPORT = os.path.join(ROOT, 'build', 'godot', 'env-check.x86_64')


def sh(cmd):
    print('$ ' + ' '.join(cmd), flush=True)
    return subprocess.run(cmd, cwd=ROOT).returncode == 0


def find_godot():
    env = os.environ.get('GODOT')
    if env:
        return env if os.path.isfile(env) or shutil.which(env) else None
    return next((p for p in map(shutil.which, GODOT_NAMES) if p), None)


def java_step():
    return (sh(['java', '--version'])
            and sh(['javac', '-d', os.path.join('build', 'env-check'), os.path.join('scripts', 'env-check', 'HelloWorld.java')])
            and sh(['java', '-cp', os.path.join('build', 'env-check'), 'HelloWorld']))


def godot_step():
    godot = find_godot()
    if not godot:
        print(f'Godot {GODOT_VERSION} not found: set GODOT or put the Godot console binary on PATH (docs/DEVELOPMENT_ENVIRONMENT.md).')
        return BLOCKED if '--defer-godot' in sys.argv[1:] else False
    out = subprocess.run([godot, '--version'], capture_output=True, text=True).stdout.strip()
    print(f'godot --version: {out}')
    if not out.startswith(f'{GODOT_VERSION}.stable'):
        print(f'Expected Godot {GODOT_VERSION}.stable')
        return False
    if not os.path.isfile(os.path.join(ROOT, PROJECT, 'project.godot')):
        print(f'{PROJECT} is missing: the Godot placeholder project is delivered by #4 (PR #147).')
        return False
    os.makedirs(os.path.dirname(EXPORT), exist_ok=True)
    for f in (EXPORT, EXPORT[:-len('.x86_64')] + '.pck'):
        if os.path.exists(f):
            os.remove(f)
    ok = (sh([godot, '--headless', '--path', PROJECT, '--import'])
          and sh([godot, '--headless', '--path', PROJECT, '--export-release', 'Linux', EXPORT]))
    missing = [f for f in (EXPORT, EXPORT[:-len('.x86_64')] + '.pck') if not (os.path.isfile(f) and os.path.getsize(f) > 0)]
    for f in missing:
        print(f'Godot export did not produce {os.path.relpath(f, ROOT)} (are the {GODOT_VERSION} export templates installed?)')
    return ok and not missing


STEPS = [
    ('issue-context check (offline)', lambda: sh([sys.executable, os.path.join('scripts', 'planning', 'issue_context.py'), 'check', '--offline'])),
    ('link-checker unit tests', lambda: sh([sys.executable, '-m', 'unittest', 'discover', '-s', os.path.join('scripts', 'ci'), '-p', 'test_*.py'])),
    ('docs link check', lambda: sh([sys.executable, os.path.join('scripts', 'ci', 'check_links.py')])),
    ('Java placeholder build', java_step),
    ('Godot placeholder export', godot_step),
]


def run(steps):
    commit = subprocess.run(['git', 'rev-parse', '--short', 'HEAD'], cwd=ROOT, capture_output=True, text=True).stdout.strip()
    print(f'Local validation at commit {commit or "?"} on {time.strftime("%Y-%m-%d %H:%M:%S %z")}')
    results, start = [], time.monotonic()
    for name, step in steps:
        print(f'\n== {name}', flush=True)
        t = time.monotonic()
        try:
            ok = step()
            ok = BLOCKED if ok == BLOCKED else bool(ok)
        except OSError as e:
            print(f'Could not run: {e}')
            ok = False
        results.append((name, ok, time.monotonic() - t))
    print('\n== Summary')
    for name, ok, secs in results:
        print(f'{ok if ok == BLOCKED else "PASS" if ok else "FAIL"}  {name}  ({secs:.1f} s)')
    print(f'Total: {time.monotonic() - start:.1f} s')
    if any(ok is False for _, ok, _ in results):
        return 1
    if any(ok == BLOCKED for _, ok, _ in results):
        print('Not fully validated: a deferred step is BLOCKED (GITHUB_WORKFLOW §5.2). Record it as BLOCKED, never PASS.')
    return 0


if __name__ == '__main__':
    sys.exit(run(STEPS))
