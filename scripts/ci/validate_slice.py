"""Play and replay the packaged IP-1 Windows or Linux slice."""

import argparse
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile

from package_local import BINARY, PLATFORM, WINDOWS, WORKSPACE


def run_case(package, output, name, outcome, *, seed=1, effects='normal', enemy='foe', render=False,
             playtest_log=False, shake=True, flicker=True):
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
    if not shake:
        command.append('--no-combat-shake')
    if not flicker:
        command.append('--no-combat-flicker')
    if render:
        command.append(f'--ip1-capture={capture}')
    if playtest_log:
        command.append(f'--ip1-playtest-log={capture / "playtest"}')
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
    parser.add_argument('--check-playtest-log', action='store_true')
    parser.add_argument('--check-combat-accessibility', action='store_true')
    args = parser.parse_args()
    root = (WORKSPACE / 'build').resolve()
    package = args.package.resolve()
    output = args.output.resolve()
    if not package.is_relative_to(root) or not output.is_relative_to(root):
        parser.error('Package and outputs must stay under the workspace build directory.')
    victory = run_case(package, output, 'victory', 'victory', render=args.render)
    defeat = run_case(package, output, 'defeat', 'defeat')
    if args.check_playtest_log:
        check_playtest_log(package, output, defeat)
    if args.check_combat_accessibility:
        check_combat_accessibility(package, output, victory)


def check_combat_accessibility(package, output, baseline):
    for name, shake, flicker in (('shake-off', False, True), ('flicker-off', True, False),
                                 ('both-off', False, False)):
        replay = run_case(package, output, name, 'victory', shake=shake, flicker=flicker)
        if replay != baseline:
            raise RuntimeError(f'{name} changed the authoritative combat trace')
    print('PASS combat accessibility: all four settings preserve the authority trace and hash')


def check_playtest_log(package, output, baseline):
    with tempfile.TemporaryDirectory(dir=output, prefix='playtest-compare-') as temporary:
        target = Path(temporary)
        checked = run_case(package, target, 'opt-in', 'defeat', playtest_log=True)
        logs = list((target / 'opt-in' / 'playtest').glob('*.jsonl'))
        if checked != baseline or (output / 'defeat' / 'playtest').exists():
            raise RuntimeError('Local logging changed the authority trace or created data before opt-in')
        if len(logs) != 1:
            raise RuntimeError('Expected one opted-in JSONL log')
        rows = [json.loads(line) for line in logs[0].read_text(encoding='utf-8').splitlines()]
        events = [row['event'] for row in rows]
        need = {'session_started', 'session_ended', 'expedition_started', 'last_breath', 'death', 'expedition_outcome'}
        if not need.issubset(events) or events[0] != 'session_started' or events[-1] != 'session_ended':
            raise RuntimeError(f'Incomplete played log: {events}')
        print(f'PASS local opt-in wrote {len(rows)} events with unchanged authority state {checked["state_hash"]}')


if __name__ == '__main__':
    sys.exit(main())
