"""Play the local Canto I review from Z0 through the Tidewarden and epilogue."""
import argparse
import json
import os
from pathlib import Path
import secrets
import urllib.parse
import urllib.request

from package_local import BINARY, WINDOWS, WORKSPACE
from validate_ranked_combat import run


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('package', type=Path)
    parser.add_argument('--output', required=True, type=Path)
    parser.add_argument('--seed', type=int, default=11)
    parser.add_argument('--render', action='store_true')
    parser.add_argument('--guild-server', required=True, help='Loopback staging URL with V17 applied')
    args = parser.parse_args()
    guild_server = args.guild_server.rstrip('/')
    url = urllib.parse.urlparse(guild_server)
    if url.scheme != 'http' or url.hostname not in {'127.0.0.1', 'localhost', '::1'}:
        parser.error('Use a disposable local staging service for guild naming.')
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
    token = secrets.token_hex(4)
    email, password = f'canto-{token}@example.test', secrets.token_urlsafe(24)
    signup = urllib.request.Request(guild_server + '/auth/register',
                                    json.dumps({'email': email, 'password': password}).encode(),
                                    {'Content-Type': 'application/json'})
    with urllib.request.urlopen(signup, timeout=10) as response:
        if response.status != 201:
            raise RuntimeError('Could not register a disposable prologue account')
    display = [] if args.render else ['--headless']
    captures = [f'--canto-captures={output}'] if args.render else []
    game = run([str(package / BINARY), *display, '--log-file', str(log), '--', '--canto-campaign',
                '--canto-campaign-test', f'--guild-online={guild_server}', f'--online-email={email}',
                f'--online-password={password}', f'--qa-guild-name=World Review {token}', *captures], package, env, 240)
    recording = log.read_text(encoding='utf-8') if log.exists() else game.stdout
    expected = 'CANTO CAMPAIGN PASS 15 triggers, safe overworld, 4 extracted boss contracts, Sanctuary epilogue'
    if game.returncode or 'SCRIPT ERROR:' in recording or expected not in recording:
        raise RuntimeError(recording)
    traces = [json.loads(line) for line in trace.read_text(encoding='utf-8').splitlines()]
    if len(traces) != 4 or any(row.get('layout_version') != 4 or len(row.get('layout_hash', '')) != 64
                               or row.get('ending') != 'full_extraction' for row in traces):
        raise RuntimeError('Expected four extracted contracts pinned to the v4 layout grammar.')
    print(expected)


if __name__ == '__main__':
    main()
