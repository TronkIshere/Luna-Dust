"""IP-2: play three consecutive expeditions from the packaged Sanctuary and verify hub, log and replays.

With --session-minutes it runs one paced machine session of consecutive expeditions (#71) instead.
"""

import argparse
import json
import os
from pathlib import Path

from package_local import BINARY, PLATFORM, WINDOWS, WORKSPACE
from validate_ranked_combat import run

LOG_SCHEMA = WORKSPACE / 'docs' / 'planning' / 'phases' / 'evidence' / 'P3_PLAYTEST_LOG_SCHEMA.json'


def check_log(directory):
    """Checks every local playtest row against the G1 field shapes in P3_PLAYTEST_LOG_SCHEMA.json."""
    schema = json.loads(LOG_SCHEMA.read_text(encoding='utf-8'))
    shapes = {rule['if']['properties']['event']['const']: rule['then']['properties']['data']
              for rule in schema['allOf']}
    files = sorted(directory.glob('*.jsonl'))
    if len(files) != 1:
        raise RuntimeError(f'Expected one local playtest log, found {len(files)}')
    rows = [json.loads(line) for line in files[0].read_text(encoding='utf-8').splitlines()]
    for row in rows:
        if set(row) != set(schema['required']) or row['version'] != 1 or row['event'] not in shapes:
            raise RuntimeError(f'Log row breaks the G1 envelope: {row}')
        shape = shapes[row['event']]
        if set(row['data']) != set(shape['required']):
            raise RuntimeError(f'Log row breaks the {row["event"]} fields: {row}')
        for field, value in row['data'].items():
            expected = shape['properties'][field]
            if expected.get('type') == 'integer' or expected.get('$ref') == '#/$defs/elapsed':
                if not isinstance(value, int) or value < 0:
                    raise RuntimeError(f'Bad elapsed field: {row}')
            elif not isinstance(value, str) or not value:
                raise RuntimeError(f'Bad identifier field: {row}')
    return rows


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('package', type=Path)
    parser.add_argument('--output', required=True, type=Path)
    parser.add_argument('--seed', type=int, default=11)
    parser.add_argument('--render', action='store_true')
    parser.add_argument('--session-minutes', type=float, default=0)
    parser.add_argument('--tester', type=int, default=0)
    parser.add_argument('--pace-ms', type=int, default=400)
    args = parser.parse_args()
    session = args.session_minutes > 0
    root = (WORKSPACE / 'build').resolve()
    package, output = args.package.resolve(), args.output.resolve()
    if not package.is_relative_to(root) or not output.is_relative_to(root):
        parser.error('Package and evidence must stay under the workspace build directory.')
    output.mkdir(parents=True, exist_ok=True)
    traces, log, logs = output / 'traces.jsonl', output / 'game.log', output / 'playtest'
    for path in (traces, log):
        path.unlink(missing_ok=True)
    for stale in logs.glob('*.jsonl') if logs.exists() else []:
        stale.unlink()
    fixture = output / 'loop.json'
    fixture.write_text(json.dumps({'record': str(output) if args.render else '', 'minutes': args.session_minutes,
                                   'tester': args.tester, 'pace_ms': args.pace_ms}), encoding='utf-8')

    env = {key: value for key, value in os.environ.items() if key not in {'GODOT', 'JAVA_HOME', 'JDK_HOME'}}
    env.update(PATH=str(package), LUNADUST_TEST_TRACE=str(traces))
    if not session:
        env['LUNADUST_TEST_SEED'] = str(args.seed)  # sessions draw fresh authority seeds; traces still replay
    env.update({key: str(output) for key in ('TEMP', 'TMP', 'TMPDIR')})
    if not WINDOWS:
        env.update({f'XDG_{kind}_HOME': str(output / kind.lower()) for kind in ('DATA', 'CACHE', 'CONFIG')})
    binary = [str(package / BINARY)] + ([] if args.render else ['--headless'])
    game = run([*binary, '--log-file', str(log), '--', f'--p3-loop-test={fixture}',
                f'--p3-playtest-log={logs}'], package, env, 600 + int(args.session_minutes * 90))
    recording = log.read_text(encoding='utf-8') if log.exists() else game.stdout
    done = 'P3 LOOP SESSION PASS' if session else 'P3 LOOP PASS'
    if game.returncode or 'SCRIPT ERROR' in recording or 'P3 LOOP FAIL' in recording or done not in recording:
        raise RuntimeError(f'Packaged core loop failed ({game.returncode}).\n{recording}\n{game.stdout}')
    marker = 'P3 LOOP SESSION EXPEDITION ' if session else 'P3 LOOP EXPEDITION '
    expeditions = [json.loads(line[len(marker):] if session else line.split(' ', 4)[4])
                   for line in recording.splitlines() if line.startswith(marker)]

    rows = check_log(logs)
    started = [row['data']['run'] for row in rows if row['event'] == 'expedition_started']
    outcomes = [row['data']['outcome'] for row in rows if row['event'] == 'expedition_outcome']
    deaths = [row['data']['character'] for row in rows if row['event'] == 'death']
    if len(started) != len(expeditions) or (not session and len(started) != 3) or outcomes != [row['ending'] for row in expeditions]:
        raise RuntimeError('The playtest log does not match the three expeditions')
    if len(deaths) != sum(row['deaths'] if session else len(row['deaths']) for row in expeditions):
        raise RuntimeError('Logged deaths differ from the settlement receipts')

    java = package / 'runtime' / 'bin' / ('java.exe' if WINDOWS else 'java')
    replays = []
    lines = traces.read_text(encoding='utf-8').splitlines()
    if len(lines) != len(expeditions):
        raise RuntimeError(f'Expected {len(expeditions)} expedition traces, found {len(lines)}')
    for index, line in enumerate(lines):
        trace = json.loads(line)
        if 'embarked' not in trace or trace['ending'] != expeditions[index]['ending']:
            raise RuntimeError(f'Trace {index + 1} is not the roster expedition the client played')
        path = output / f'trace-{index + 1}.json'
        path.write_text(line + '\n', encoding='utf-8')
        verified = run([str(java), '-XX:-UsePerfData', '-jar', str(package / 'rules.jar'),
                        '--expedition-replay', str(package), str(path)], package, env, 60)
        if verified.returncode or trace['state_hash'] not in verified.stdout:
            raise RuntimeError(f'Replay {index + 1} mismatch.\n{verified.stdout}')
        replays.append({'expedition': index + 1, 'ending': trace['ending'], 'commands': len(trace['commands']),
                        'events': len(trace['events']), 'embarked': [row['id'] for row in trace['embarked']],
                        'state_hash': trace['state_hash']})
        print(f'PASS {PLATFORM} replay {index + 1}: {trace["ending"]} {trace["state_hash"]}', flush=True)

    summary = {'platform': PLATFORM, 'seed': None if session else args.seed, 'session_minutes': args.session_minutes,
               'tester': args.tester, 'pace_ms': args.pace_ms, 'expeditions': expeditions, 'replays': replays,
               'log_events': {kind: sum(row['event'] == kind for row in rows) for kind in sorted({r['event'] for r in rows})},
               'result': next(line for line in recording.splitlines() if line.startswith(done))}
    (output / 'summary.json').write_text(json.dumps(summary, indent=2) + '\n', encoding='utf-8')
    print(f'PASS {PLATFORM} core loop: {len(expeditions)} consecutive expeditions, Sanctuary checks, '
          f'{len(rows)} log rows, {len(replays)} replays. {summary["result"]}')


if __name__ == '__main__':
    main()
