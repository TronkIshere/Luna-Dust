"""Play ten ranked combat compositions through packaged Godot and replay them in Java."""

import argparse
import copy
import json
import os
from pathlib import Path
import subprocess

from package_local import BINARY, PLATFORM, WINDOWS, WORKSPACE


CASES = (
    ('knight', 'watch_post', ('knight',), 'attack', 'victory', ()),
    ('rogue', 'watch_post', ('rogue',), 'attack', 'victory', ()),
    ('barber', 'watch_post', ('barber_surgeon',), 'attack', 'victory', ()),
    ('dustreader', 'watch_post', ('dustreader',), 'attack', 'victory', ()),
    ('frontline', 'watch_post', ('knight', 'rogue'), 'attack', 'victory', ()),
    ('swap-and-supply', 'watch_post', ('knight', 'dustreader'), 'attack', 'victory', ('move_rank', 'use_item')),
    ('four-classes', 'sealed_watch', ('knight', 'rogue', 'barber_surgeon', 'dustreader'), 'attack', 'victory', ()),
    ('double-width', 'sealed_watch', ('knight_heavy', 'rogue', 'dustreader'), 'attack', 'victory', ()),
    ('retreat', 'watch_post', ('rogue', 'barber_surgeon'), 'retreat', 'retreat', ()),
    ('defeat', 'sealed_watch', ('barber_surgeon', 'rogue'), 'pass', 'defeat', ()),
)
ACCESSIBILITY_OPTIONS = ('baseline', 'distortion_off', 'flicker_reduction', 'colorblind_icons', 'text_size', 'remap')


def run(command, package, env, timeout):
    return subprocess.run(command, cwd=package, env=env, stdout=subprocess.PIPE,
                          stderr=subprocess.STDOUT, encoding='utf-8', errors='replace', timeout=timeout)


def play(package, output, case, render, accessibility=None):
    name, scenario, roles, policy, expected, exercise = case
    if accessibility is not None:
        name = f'{name}-a11y-{accessibility}'
    directory = output / name
    directory.mkdir(parents=True, exist_ok=True)
    config = {'scenario': scenario, 'party_roles': roles, 'policy': policy, 'exercise': exercise}
    if accessibility is not None:
        config['accessibility'] = accessibility
    if expected is not None:
        config['expected_outcome'] = expected
    fixture = directory / 'case.json'
    fixture.write_text(json.dumps(config), encoding='utf-8')
    trace_path = directory / 'trace.json'
    trace_path.unlink(missing_ok=True)
    log = directory / 'game.log'
    log.unlink(missing_ok=True)
    env = os.environ.copy()
    for key in ('GODOT', 'JAVA_HOME', 'JDK_HOME'):
        env.pop(key, None)
    env.update(PATH=str(package), LUNADUST_TEST_SEED='11', LUNADUST_TEST_TRACE=str(trace_path))
    for key in ('TEMP', 'TMP', 'TMPDIR'):
        env[key] = str(directory)
    if not WINDOWS:
        for kind in ('DATA', 'CACHE', 'CONFIG'):
            env[f'XDG_{kind}_HOME'] = str(directory / kind.lower())

    capture = render and name == 'double-width'
    command = [str(package / BINARY)]
    if not capture:
        command.append('--headless')
    command.extend(('--log-file', str(log), '--', f'--p3-combat={fixture}'))
    if capture:
        command.append(f'--p3-capture={directory}')
    result = run(command, package, env, 100)
    recording = log.read_text(encoding='utf-8') if log.exists() else result.stdout
    if result.returncode or 'ERROR:' in recording or 'P3 COMBAT FAIL' in recording or not trace_path.is_file():
        raise RuntimeError(f'{name}: packaged combat failed ({result.returncode}).\n{recording}\n{result.stdout}')
    if accessibility is not None and f'P3 COMBAT ACCESSIBILITY {accessibility}' not in recording.splitlines():
        raise RuntimeError(f'{name}: the game did not apply the requested accessibility option')
    trace = json.loads(trace_path.read_text(encoding='utf-8'))
    outcome = trace['outcome']
    if f'P3 COMBAT PASS {outcome}' not in recording or 'P3 COMBAT ROSTER' not in recording:
        raise RuntimeError(f'{name}: missing evidence of playable completion.\n{recording}')
    if expected is not None and outcome != expected:
        raise RuntimeError(f'{name}: expected {expected}, got {outcome}')
    width_evidence = next(line for line in recording.splitlines() if 'P3 COMBAT ROSTER' in line)
    if name == 'double-width':
        party, enemy = width_evidence.split(' enemy=')
        if ':1:2' not in party or ':1:2' not in enemy:
            raise RuntimeError('Double-width case did not present both two-rank combatants')
    observed = {command['type'] for command in trace['commands']}
    if (not set(exercise).issubset(observed)
            or (policy == 'attack' and ('use_skill' not in observed or 'P3 COMBAT PREVIEW' not in recording))):
        raise RuntimeError(f'{name}: expected actual skill and exercised commands in the authority trace')
    java = package / 'runtime' / 'bin' / ('java.exe' if WINDOWS else 'java')
    replay = [str(java), '-XX:-UsePerfData', '-jar', str(package / 'rules.jar'),
              '--ranked-replay', str(package)]
    verified = run([*replay, str(trace_path)], package, env, 25)
    if verified.returncode or f'RANKED REPLAY MATCH {outcome} {trace["state_hash"]}' not in verified.stdout:
        raise RuntimeError(f'{name}: replay mismatch.\n{verified.stdout}')
    (directory / 'replay.log').write_text(verified.stdout, encoding='utf-8')
    if name == 'knight':
        altered = copy.deepcopy(trace)
        altered['events'].reverse()
        wrong = directory / 'reordered.json'
        wrong.write_text(json.dumps(altered), encoding='utf-8')
        rejected = run([*replay, str(wrong)], package, env, 25)
        if rejected.returncode == 0 or 'trace or state hash mismatch' not in rejected.stdout:
            raise RuntimeError('Ranked replay accepted reordered events')
    print(f'PASS {PLATFORM} {name}: {outcome}, {len(trace["commands"])} commands, '
          f'{len(trace["events"])} events, {trace["state_hash"]}', flush=True)
    return {'case': name, 'scenario': scenario, 'party_roles': roles, 'outcome': outcome,
            'commands': len(trace['commands']), 'events': len(trace['events']), 'state_hash': trace['state_hash']}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('package', type=Path)
    parser.add_argument('--output', required=True, type=Path)
    parser.add_argument('--render', action='store_true')
    parser.add_argument('--case', choices=[case[0] for case in CASES])
    parser.add_argument('--accessibility', action='store_true',
                        help='Compare authoritative state for each accessibility option independently.')
    args = parser.parse_args()
    root = (WORKSPACE / 'build').resolve()
    package, output = args.package.resolve(), args.output.resolve()
    if not package.is_relative_to(root) or not output.is_relative_to(root):
        parser.error('Package and outputs must stay under the workspace build directory.')
    if args.accessibility:
        if args.render or args.case not in (None, 'knight'):
            parser.error('--accessibility uses the headless knight fixture.')
        report = [play(package, output, CASES[0], False, option) for option in ACCESSIBILITY_OPTIONS]
        if len({case['state_hash'] for case in report}) != 1:
            raise RuntimeError('An accessibility option changed authoritative rules state.')
        print(f'PASS every accessibility option kept state hash {report[0]["state_hash"]}', flush=True)
    else:
        cases = [case for case in CASES if args.case is None or case[0] == args.case]
        report = [play(package, output, case, args.render) for case in cases]
    (output / 'summary.json').write_text(json.dumps(report, indent=2) + '\n', encoding='utf-8')
    print(f'PASS {len(report)} packaged ranked combats and authoritative replays')


if __name__ == '__main__':
    main()
