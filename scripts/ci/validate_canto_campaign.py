"""Play the local Canto I review from Z0 through the Tidewarden and epilogue."""
import argparse
import json
import os
from pathlib import Path

from package_local import BINARY, WINDOWS, WORKSPACE
from validate_ranked_combat import run


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('package', type=Path)
    parser.add_argument('--output', required=True, type=Path)
    parser.add_argument('--seed', type=int, default=11)
    parser.add_argument('--render', action='store_true')
    args = parser.parse_args()
    package, output = args.package.resolve(), args.output.resolve()
    if not all(path.is_relative_to(WORKSPACE / 'build') for path in (package, output)):
        parser.error('Package and evidence must stay under the workspace build directory.')
    output.mkdir(parents=True, exist_ok=True)
    log = output / 'game.log'
    trace = output / 'campaign.jsonl'
    log.unlink(missing_ok=True)
    trace.unlink(missing_ok=True)
    env = {key: value for key, value in os.environ.items()
           if key not in {'GODOT', 'JAVA_HOME', 'JDK_HOME', 'JDK_JAVA_OPTIONS'}}
    env.update(PATH=str(package), LUNADUST_TEST_SEED=str(args.seed), LUNADUST_TEST_TRACE=str(trace))
    env.update({key: str(output) for key in ('TEMP', 'TMP', 'TMPDIR')})
    if not WINDOWS:
        env.update({f'XDG_{kind}_HOME': str(output / kind.lower()) for kind in ('DATA', 'CACHE', 'CONFIG')})
    display = [] if args.render else ['--headless']
    captures = [f'--canto-captures={output}'] if args.render else []
    game = run([str(package / BINARY), *display, '--log-file', str(log), '--', '--canto-campaign',
                '--canto-campaign-test', *captures], package, env, 240)
    recording = log.read_text(encoding='utf-8') if log.exists() else game.stdout
    expected = 'CANTO CAMPAIGN PASS 15 triggers, 3 tutorial fights, 4 extracted boss contracts, Sanctuary epilogue'
    if game.returncode or 'SCRIPT ERROR:' in recording or expected not in recording:
        raise RuntimeError(recording)
    traces = [json.loads(line) for line in trace.read_text(encoding='utf-8').splitlines()]
    if len(traces) != 4 or any(row.get('layout_version') != 3 or len(row.get('layout_hash', '')) != 64
                               or row.get('ending') != 'full_extraction' for row in traces):
        raise RuntimeError('Expected four extracted contracts pinned to the v3 layout grammar.')
    print(expected)


if __name__ == '__main__':
    main()
