"""Run and record the packaged P2 exit checks using local platform tools."""

import argparse
from contextlib import contextmanager
import json
from pathlib import Path
import subprocess
import sys

from package_local import PLATFORM, WINDOWS, WORKSPACE
from validate_content import make_validation_cases
from validate_slice import run_case


@contextmanager
def temporary_content(path, replacement):
    original = path.read_bytes()
    path.write_bytes(replacement)
    try:
        yield
    finally:
        path.write_bytes(original)


def qa(package, output):
    results = []
    for seed in range(1, 21):
        run = run_case(package, output, f'replay-{seed:02}', 'defeat', seed=seed, effects='off')
        results.append({'seed': seed, 'commands': len(run['commands']), 'events': len(run['events']),
                        'state_hash': run['state_hash']})
    require(len({row['state_hash'] for row in results}) == 20, 'Expected 20 distinct recorded states')

    modes = {mode: run_case(package, output, 'effects-' + mode, 'victory', effects=mode)
             for mode in ('normal', 'off', 'skip')}
    require(modes['normal'] == modes['off'] == modes['skip'], 'Presentation changed the authority trace')
    normal = modes['normal']
    require((normal['light'], normal['modifier']['light_decay_per_move']) == (92, 4),
            'Unexpected baseline light trace')

    extension, _, _ = make_validation_cases(output / 'authored')
    with temporary_content(package / 'content' / 'slice.json', extension.read_bytes()):
        new_content = run_case(package, output, 'new-enemy-skill', 'defeat', effects='off', enemy='data_foe')
        require(any(event.get('actor_id') == 'data_foe' and event.get('skill_id') == 'data_strike'
                    for event in new_content['events']), 'The data-only skill never appeared')
        require(new_content['content_hash'] != normal['content_hash'], 'Content was not loaded from the new pack')

    modifier = dict(normal['modifier'], revision=2, light_decay_per_move=11)
    replacement = (json.dumps(modifier, indent=2) + '\n').encode('utf-8')
    with temporary_content(package / 'content' / 'modifier.json', replacement):
        new_light = run_case(package, output, 'light-modifier', 'victory', effects='off')
        require((new_light['light'], new_light['modifier']) == (78, modifier), 'The authored modifier did not apply')
        require(new_light['commands'] == normal['commands'], 'Light test used different gameplay commands')
        require(new_light['state_hash'] != normal['state_hash'], 'The pinned modifier was omitted from state')

    tampered = dict(normal)
    tampered['events'] = normal['events'][1:]
    wrong = output / 'changed-trace.json'
    wrong.write_text(json.dumps(tampered) + '\n', encoding='utf-8')
    java = package / 'runtime' / 'bin' / ('java.exe' if WINDOWS else 'java')
    invalid = subprocess.run([str(java), '-XX:-UsePerfData', '-jar', str(package / 'rules.jar'),
                              '--replay', str(package), str(wrong)], capture_output=True, text=True, timeout=25)
    require(invalid.returncode != 0 and 'Replay differs' in invalid.stderr,
            'The verifier accepted a changed event trace')

    summary = {'platform': PLATFORM, 'replays': results,
               'effects': {mode: run['state_hash'] for mode, run in modes.items()},
               'extension': {'enemy': 'data_foe', 'skill': 'data_strike',
                             'hash': new_content['content_hash'], 'state_hash': new_content['state_hash']},
               'light': {'baseline': normal['light'], 'modified': new_light['light'],
                         'baseline_decay': normal['modifier']['light_decay_per_move'],
                         'modified_decay': new_light['modifier']['light_decay_per_move'],
                         'state_hash': new_light['state_hash']},
               'modified_event_trace_rejected': True}
    (output / 'summary.json').write_text(json.dumps(summary, indent=2) + '\n', encoding='utf-8')
    print('PASS 20 recorded packaged replays; matching effect modes; played content extension; modifier; replay negative control')


def require(condition, message):
    if not condition:
        raise RuntimeError(message)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('package', type=Path)
    parser.add_argument('--output', type=Path, default=WORKSPACE / 'build' / 'p2-qa' / PLATFORM)
    args = parser.parse_args()
    root = (WORKSPACE / 'build').resolve()
    package, output = args.package.resolve(), args.output.resolve()
    if not package.is_relative_to(root) or not output.is_relative_to(root):
        parser.error('Package and output must be inside the workspace build directory.')
    qa(package, output)


if __name__ == '__main__':
    sys.exit(main())
