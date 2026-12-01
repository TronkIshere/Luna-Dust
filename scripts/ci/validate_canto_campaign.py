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
    env['JDK_JAVA_OPTIONS'] = '-Dlunadust.review.cantoLayout=4'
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
    expected = 'CANTO CAMPAIGN PASS 15 triggers, safe overworld, Ruins survey settled, 4 extracted boss contracts, Sanctuary epilogue'
    if game.returncode or 'SCRIPT ERROR:' in recording or expected not in recording:
        raise RuntimeError(recording)
    endings = [line.removeprefix('CANTO STORY ') for line in recording.splitlines()
               if line.startswith('CANTO STORY canto1:dlg_')]
    if endings[-3:] != ['canto1:dlg_ending', 'canto1:dlg_epilogue', 'canto1:dlg_hook']:
        raise RuntimeError('Expected the grotto aftermath, Sanctuary epilogue and ending hook in that order.')
    traces = [json.loads(line) for line in trace.read_text(encoding='utf-8').splitlines()]
    routes = ['canto1:quest_ruins', 'canto1:quest_ruins_well', 'canto1:moonwatch_beast',
              'canto1:tide_eye_matriarch', 'canto1:tidewarden']
    if [row['commands'][0]['scenario_id'] for row in traces] != routes or any(
            row.get('layout_version') != 4 or len(row.get('layout_hash', '')) != 64
            or row.get('ending') != 'full_extraction' for row in traces):
        raise RuntimeError('Expected the surveyed Ruins and four boss contracts to settle on V4, in order.')
    ruins_order = ['CANTO STORY canto1:dlg_ruins_entry',
                   'CANTO STORY canto1:dlg_first_camp',
                   'CANTO CAMPAIGN SETTLED canto1:quest_ruins',
                 'CANTO STORY canto1:dlg_merchant_settle',
                 'CANTO STORY canto1:dlg_lamp_keepers',
                   'CANTO STORY canto1:dlg_ossuary_well',
                   'CANTO CAMPAIGN SETTLED canto1:quest_ruins_well',
                 'CANTO STORY canto1:dlg_moonwatch_temple',
                 'CANTO STORY canto1:dlg_moonwatch_after']
    lines = recording.splitlines()
    positions = [lines.index(line) for line in ruins_order]
    if positions != sorted(positions):
        raise RuntimeError('Ruins survey settlement, Lamp-Keeper, Root-Mother and Moonwatch are out of order.')
    if any(event['type'] == 'encounter_resolved' for event in traces[0]['events']):
        raise RuntimeError('The pre-Ossuary survey opened combat.')
    fights = [event['encounter_id'] for event in traces[1]['events'] if event['type'] == 'encounter_resolved']
    if fights != ['canto1:patrol', 'canto1:root_mother']:
        raise RuntimeError('The Ossuary contract must resolve the Lamp-Keeper before Root-Mother.')
    print(expected)


if __name__ == '__main__':
    main()
