"""Play and replay five seeded expeditions and one Desperate Retreat in the exported game."""

import argparse
import json
import os
from pathlib import Path

from package_local import BINARY, PLATFORM, WINDOWS, WORKSPACE
from validate_ranked_combat import run


CASES = tuple((f'seed-{seed}', seed, 'full_extraction') for seed in (11, 29, 47, 65, 83)) + (
    ('desperate-retreat', 11, 'desperate_retreat'),
)


def play(package, output, case, render, plain_warning, scene_lighting=True):
    name, seed, ending = case
    directory = output / name
    directory.mkdir(parents=True, exist_ok=True)
    capture = render and name == 'seed-11'
    fixture = directory / 'case.json'
    fixture.write_text(json.dumps({'ending': ending, 'record': str(directory) if capture else '',
                                   'plain_warning': plain_warning}),
                       encoding='utf-8')
    log = directory / 'game.log'
    trace_path = directory / 'trace.json'
    for path in (log, trace_path):
        path.unlink(missing_ok=True)

    env = {key: value for key, value in os.environ.items() if key not in {'GODOT', 'JAVA_HOME', 'JDK_HOME'}}
    env.update(PATH=str(package), LUNADUST_TEST_SEED=str(seed), LUNADUST_TEST_TRACE=str(trace_path))
    env.update({key: str(directory) for key in ('TEMP', 'TMP', 'TMPDIR')})
    if not WINDOWS:
        env.update({f'XDG_{kind}_HOME': str(directory / kind.lower()) for kind in ('DATA', 'CACHE', 'CONFIG')})
    binary = [str(package / BINARY)]
    if not capture:
        binary.append('--headless')
    flags = [] if scene_lighting else ['--no-scene-lighting']
    game = run([*binary, '--log-file', str(log), '--', f'--p3-expedition-test={fixture}', *flags], package, env, 120)
    recording = log.read_text(encoding='utf-8') if log.exists() else game.stdout
    if (game.returncode or 'ERROR:' in recording or 'P3 EXPEDITION FAIL' in recording
            or f'P3 EXPEDITION PASS {ending}' not in recording or not trace_path.is_file()):
        raise RuntimeError(f'{name}: packaged expedition failed ({game.returncode}).\n{recording}\n{game.stdout}')

    trace = json.loads(trace_path.read_text(encoding='utf-8'))
    events = [event['type'] for event in trace['events']]
    command_types = {command['type'] for command in trace['commands']}
    route = [command['exit_id'] for command in trace['commands'] if command['type'] == 'move']
    fights = events.count('battle_ended')
    if trace['ending'] != ending:
        raise RuntimeError(f'{name}: trace ending differs from the packaged client')
    if ending == 'full_extraction' and (
            fights < 2 or events.count('battle_started') != fights or 'objective_completed' not in events
            or 'P3 EXPEDITION PACK_FULL' not in recording or not {'use_skill', 'extract', 'discard'} <= command_types):
        raise RuntimeError(f'{name}: missing fights, objective, live full-pack retry or extraction')
    if ending == 'full_extraction' and plain_warning and 'P3 EXPEDITION PLAIN WARNING' not in recording:
        raise RuntimeError(f'{name}: accessibility control was not exercised')
    if ending == 'desperate_retreat' and 'desperate_retreat' not in command_types:
        raise RuntimeError(f'{name}: missing Desperate Retreat command')

    java = package / 'runtime' / 'bin' / ('java.exe' if WINDOWS else 'java')
    replay = [str(java), '-XX:-UsePerfData', '-jar', str(package / 'rules.jar'),
              '--expedition-replay', str(package)]
    verified = run([*replay, str(trace_path)], package, env, 25)
    if (verified.returncode or 'EXPEDITION REPLAY MATCH' not in verified.stdout
            or trace['state_hash'] not in verified.stdout):
        raise RuntimeError(f'{name}: replay mismatch.\n{verified.stdout}')
    (directory / 'replay.log').write_text(verified.stdout, encoding='utf-8')
    if name == 'seed-11':
        altered = {**trace, 'events': list(reversed(trace['events']))}
        tampered = directory / 'reordered.json'
        tampered.write_text(json.dumps(altered), encoding='utf-8')
        wrong = run([*replay, str(tampered)], package, env, 25)
        if wrong.returncode == 0:
            raise RuntimeError('Expedition replay accepted reordered events')
    print(f'PASS {PLATFORM} {name}: {ending}, {fights} fights, {len(route)} moves, {trace["state_hash"]}', flush=True)
    return {'case': name, 'seed': seed, 'ending': ending, 'fights': fights, 'route': route,
            'commands': len(trace['commands']), 'events': len(events), 'state_hash': trace['state_hash']}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('package', type=Path)
    parser.add_argument('--output', required=True, type=Path)
    parser.add_argument('--render', action='store_true')
    parser.add_argument('--plain-warning', action='store_true')
    parser.add_argument('--compare-lighting', action='store_true', help='replay the selected seed with scene lighting off')
    parser.add_argument('--case', choices=[case[0] for case in CASES])
    args = parser.parse_args()
    root = (WORKSPACE / 'build').resolve()
    package, output = args.package.resolve(), args.output.resolve()
    if not package.is_relative_to(root) or not output.is_relative_to(root):
        parser.error('Package and evidence must stay under the workspace build directory.')
    cases = [case for case in CASES if args.case is None or case[0] == args.case]
    report = [play(package, output, case, args.render, args.plain_warning) for case in cases]
    if args.compare_lighting:
        unlit = play(package, output / 'lighting-off', cases[0], False, args.plain_warning, scene_lighting=False)
        if unlit['state_hash'] != report[0]['state_hash']:
            raise RuntimeError('Scene lighting changed the authoritative expedition state hash')
        print('PASS lighting on/off state hash ' + unlit['state_hash'], flush=True)
    routes = [tuple(row['route']) for row in report if row['ending'] == 'full_extraction']
    if len(set(routes)) != len(routes):
        raise RuntimeError('Expected different generated main routes')
    (output / 'summary.json').write_text(json.dumps(report, indent=2) + '\n', encoding='utf-8')
    print(f'PASS {len(report)} packaged expeditions and authoritative replays')


if __name__ == '__main__':
    main()
