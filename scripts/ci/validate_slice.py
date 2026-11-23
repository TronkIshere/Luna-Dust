"""Play and replay the packaged IP-1 Windows or Linux slice."""

import argparse
import json
import os
from pathlib import Path
import subprocess
import sys

from package_local import BINARY, PLATFORM, WINDOWS, WORKSPACE


def run_case(package, output, name, outcome, *, seed=1, effects='normal', enemy='foe', render=False):
    output.mkdir(parents=True, exist_ok=True)
    capture = output / name
    capture.mkdir(parents=True, exist_ok=True)
    log = capture / 'game.log'
    replay = capture / 'replay.json'
    replay.unlink(missing_ok=True)
    env = os.environ.copy()
    for key in ('JAVA_HOME', 'JDK_HOME', 'GODOT'):
        env.pop(key, None)
    env['PATH'] = str(package)
    env['LUNADUST_TEST_SEED'] = str(seed)
    env['LUNADUST_TEST_TRACE'] = str(replay)
    for key in ('TEMP', 'TMP', 'TMPDIR'):
        env[key] = str(capture)
    if not WINDOWS:
        for kind in ('DATA', 'CACHE', 'CONFIG'):
            env[f'XDG_{kind}_HOME'] = str(capture / kind.lower())

    command = [str(package / BINARY)]
    if not render:
        command.append('--headless')
    command += ['--log-file', str(log), '--', f'--ip1={outcome}', f'--ip1-effects={effects}',
                f'--ip1-enemy={enemy}']
    if render:
        command.append(f'--ip1-capture={capture}')
    options = {}
    if WINDOWS:
        startup = subprocess.STARTUPINFO()
        startup.dwFlags |= subprocess.STARTF_USESHOWWINDOW
        options['startupinfo'] = startup
    result = subprocess.run(command, cwd=package, env=env, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                            timeout=50, encoding='utf-8', errors='replace', **options)
    recording = log.read_text(encoding='utf-8') if log.exists() else result.stdout
    for marker in ('IP1 ROOM gate', 'IP1 ROOM hall', 'IP1 ROOM crypt', 'IP1 COMBAT', 'IP1 ACTION',
                   f'IP1 PASS {outcome}'):
        if marker not in recording:
            raise RuntimeError(f'{name}: missing {marker!r}.\n{recording}\n{result.stdout}')
    if result.returncode != 0 or 'ERROR:' in recording or not replay.is_file():
        raise RuntimeError(f'{name}: exit {result.returncode}, incomplete recording or no authoritative replay.\n{recording}')

    logged = json.loads(replay.read_text(encoding='utf-8'))
    java_name = 'java.exe' if WINDOWS else 'java'
    java = package / 'runtime' / 'bin' / java_name
    verified = subprocess.run([str(java), '-XX:-UsePerfData', '-jar', str(package / 'rules.jar'),
                               '--replay', str(package), str(replay)], cwd=package, env=env,
                              capture_output=True, encoding='utf-8', errors='replace', timeout=25, **options)
    expected = f'REPLAY MATCH {outcome} {logged["state_hash"]}'
    if verified.returncode != 0 or expected not in verified.stdout:
        raise RuntimeError(f'{name}: replay differs.\n{verified.stdout}\n{verified.stderr}')
    (capture / 'replay.log').write_text(verified.stdout, encoding='utf-8')
    print(f'PASS {PLATFORM} {name}: {len(logged["commands"])} commands, {len(logged["events"])} events, '
          f'{logged["state_hash"]}', flush=True)
    return logged


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('package', type=Path)
    parser.add_argument('--output', type=Path, default=WORKSPACE / 'build' / 'ip1' / PLATFORM)
    parser.add_argument('--render', action='store_true')
    args = parser.parse_args()
    root = (WORKSPACE / 'build').resolve()
    package = args.package.resolve()
    output = args.output.resolve()
    if not package.is_relative_to(root) or not output.is_relative_to(root):
        parser.error('Package and outputs must stay under the workspace build directory.')
    run_case(package, output, 'victory', 'victory', render=args.render)
    run_case(package, output, 'defeat', 'defeat')


if __name__ == '__main__':
    sys.exit(main())
