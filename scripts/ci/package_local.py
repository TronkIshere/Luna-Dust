"""Build or smoke-test the platform-native Luna Dust prototype package."""

import argparse
import os
from pathlib import Path
import re
import shutil
import statistics
import subprocess
import sys
import tempfile
import time

from validate_local import ROOT

WORKSPACE = Path(ROOT).resolve()
WINDOWS = os.name == 'nt'
PLATFORM = 'windows' if WINDOWS else 'linux'
BINARY = 'luna-dust.exe' if WINDOWS else 'luna-dust.x86_64'


def run(*args):
    subprocess.run(args, check=True, cwd=WORKSPACE, timeout=120)


def build(package):
    export = WORKSPACE / 'build' / 'godot' / PLATFORM
    if not (export / BINARY).is_file():
        raise FileNotFoundError(f'{export / BINARY} is missing. Export the game first.')
    if package.exists():
        raise FileExistsError(f'Output already exists: {package}')
    package.parent.mkdir(parents=True, exist_ok=True)

    with tempfile.TemporaryDirectory(dir=package.parent, prefix='luna-stage-') as temp:
        root = Path(temp)
        staged = root / 'package'
        shutil.copytree(export, staged)
        classes = root / 'classes'
        classes.mkdir()
        main = sorted(str(path) for sub in ('rules', 'runtime')
                      for path in (WORKSPACE / 'server' / sub / 'src' / 'main').rglob('*.java'))
        run('javac', '--add-modules', 'jdk.httpserver', '-d', str(classes), *main)
        run('jar', '--create', '--file', str(staged / 'rules.jar'), '--main-class',
            'lunadust.runtime.RuntimeServer', '-C', str(classes), '.')
        run('jlink', '--add-modules', 'jdk.httpserver', '--strip-debug', '--no-man-pages',
            '--no-header-files', '--compress=zip-6', '--output', str(staged / 'runtime'))
        staged.rename(package)

    engine_bytes = (package / BINARY).stat().st_size + (package / 'luna-dust.pck').stat().st_size
    package_bytes = sum(path.stat().st_size for path in package.rglob('*') if path.is_file())
    print(f'{PLATFORM} package: {package_bytes} bytes total, {package_bytes - engine_bytes} bytes beyond Godot + PCK.')


def smoke(package):
    def launch(root, log_path, expected_code, expected_text):
        env = os.environ.copy()
        for name in ('JAVA_HOME', 'JDK_HOME', 'GODOT'):
            env.pop(name, None)
        env['PATH'] = str(root)
        env['TMPDIR'] = str(log_path.parent)
        env['TMP'] = str(log_path.parent)
        env['TEMP'] = str(log_path.parent)
        if not WINDOWS:
            for folder in ('DATA', 'CACHE', 'CONFIG'):
                env[f'XDG_{folder}_HOME'] = str(log_path.parent / folder.lower())
        start = time.monotonic()
        outcome = subprocess.run([str(root / BINARY), '--headless', '--log-file', str(log_path),
                                  '--', '--runtime-smoke'],
                                 env=env, cwd=root, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                                 text=True, encoding='utf-8', errors='replace', timeout=15)
        elapsed = time.monotonic() - start
        log = log_path.read_text(encoding='utf-8') if log_path.exists() else outcome.stdout
        if outcome.returncode != expected_code or expected_text not in log:
            raise RuntimeError(f'Package got exit {outcome.returncode}, expected {expected_code}.\n{log}\n{outcome.stdout}')
        if 'SCRIPT ERROR:' in log or 'ERROR:' in log:
            raise RuntimeError(log)
        reported = re.search(r'RUNTIME STARTUP MS (\d+)', log)
        return elapsed, int(reported[1]) if reported is not None else None

    with tempfile.TemporaryDirectory(dir=package.parent, prefix='luna-smoke-') as temp:
        root = Path(temp)
        times = [launch(package, root / f'start-{index}.log', 0, 'RUNTIME READY') for index in range(3)]
        broken = root / 'without-runtime'
        broken.mkdir()
        for filename in (BINARY, 'luna-dust.pck'):
            shutil.copy2(package / filename, broken / filename)
        missing_time, _ = launch(broken, root / 'missing.log', 2, 'RUNTIME ERROR runtime_missing')
        ready_times = [elapsed for _, elapsed in times]
        if any(elapsed is None for elapsed in ready_times):
            raise RuntimeError("Runtime startup stopwatch was missing")
        print(f'PASS {PLATFORM} spawn + readiness + health with external tools removed from PATH')
        print(f'PASS {PLATFORM} missing runtime reports an explicit error in {missing_time:.3f} s')
        print(f'{PLATFORM} median packaged process startup and exit: {statistics.median(t for t, _ in times):.3f} s')
        print(f'{PLATFORM} median Java spawn and readiness: {statistics.median(ready_times):.0f} ms')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--output', type=Path, default=WORKSPACE / 'build' / 'packages' / PLATFORM)
    parser.add_argument('--smoke-only', action='store_true')
    args = parser.parse_args()
    package = args.output.resolve()
    build_root = (WORKSPACE / 'build').resolve()
    if package == build_root or not package.is_relative_to(build_root):
        parser.error('Package output must be inside the workspace build directory.')
    if not args.smoke_only:
        build(package)
    smoke(package)


if __name__ == '__main__':
    sys.exit(main())
