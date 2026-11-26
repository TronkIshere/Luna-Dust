"""#307 machine run: two exported Godot clients share the Sanctuary town through local staging. Each sees the other
avatar move, the host invites, the guest accepts and the party embarks together; both start a campaign expedition.
Writes trace.jsonl (both clients' ordered trace), summary.json (trace + database checks) and, with --render, PNG
captures per client. This is a machine run, not a human playtest.

Usage: python scripts/ci/validate_shared_sanctuary.py <exported-client-dir> --output <dir> [--render] [--port 18081]
Needs Docker, a built service jar (server/mvnw verify) and a Godot export (validate_local.py --godot-only).
"""
import argparse
import base64
import json
import os
from pathlib import Path
import secrets
import subprocess
import time
import urllib.request

ROOT = Path(__file__).resolve().parents[2]
BINARY = 'luna-dust.exe' if os.name == 'nt' else 'luna-dust.x86_64'
STEPS = ['entered', 'sees_partner', 'walked', 'saw_partner_move', 'party_formed', 'expedition_started']


def check(package, output, url, compose, render):
    def sql(query):
        return subprocess.run(compose + ['exec', '-T', 'postgres', 'psql', '-U', 'luna', '-d', 'luna', '-tAc', query],
                              capture_output=True, text=True, check=True).stdout.strip()

    def post(path, body):
        request = urllib.request.Request(url + path, json.dumps(body).encode(), {'Content-Type': 'application/json'})
        with urllib.request.urlopen(request, timeout=10) as response:
            return json.loads(response.read())

    output.mkdir(parents=True, exist_ok=True)
    password, games, accounts = 'correct horse battery', {}, {}
    for role in ('host', 'guest'):
        email = f'p307-{role}-{secrets.token_hex(4)}@example.test'
        accounts[role] = int(post('/auth/register', {'email': email, 'password': password})['accountId'])
        record = output / role
        record.mkdir(exist_ok=True)
        fixture, log = output / f'{role}.json', output / f'{role}.log'
        fixture.write_text(json.dumps({'role': role, 'record': str(record) if render else ''}), encoding='utf-8')
        log.unlink(missing_ok=True)
        env = dict(os.environ, TEMP=str(record), TMP=str(record))
        command = [str(package / BINARY)] + ([] if render else ['--headless']) + [
            '--log-file', str(log), '--', f'--sanctuary-pair-test={fixture}', f'--online={url}',
            f'--online-email={email}', f'--online-password={password}']
        games[role] = (subprocess.Popen(command, cwd=package, env=env, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL), log)
    ok, trace = True, []
    for role, (game, log) in games.items():
        try:
            code = game.wait(timeout=300)
        except subprocess.TimeoutExpired:
            game.kill()
            code = -1
        text = log.read_text(encoding='utf-8', errors='replace') if log.exists() else ''
        rows = [json.loads(line.split(' ', 2)[2]) for line in text.splitlines() if line.startswith('SANCTUARY TRACE ')]
        steps = [row['step'] for row in rows]
        passed = code == 0 and f'SANCTUARY PAIR PASS {role}' in text and 'SCRIPT ERROR' not in text \
            and [step for step in steps if step in STEPS] == STEPS
        if not passed:
            print(f'{role} client failed ({code}):\n{text[-3000:]}')
        ok = ok and passed
        trace += rows
    trace.sort(key=lambda row: row['t'])
    host, guest = accounts['host'], accounts['guest']
    database = {
        'party': sql(f"""SELECT p.status || ':' || p.leader_account_id || ':' || string_agg(m.account_id::text, ',' ORDER BY m.account_id)
            FROM parties p JOIN party_members m ON m.party_id = p.id WHERE m.account_id IN ({host}, {guest}) GROUP BY p.id"""),
        'accepted_invitations': int(sql(f"SELECT count(*) FROM party_invitations WHERE from_account_id = {host} "
                                        f"AND to_account_id = {guest} AND status = 'accepted'")),
        'presence_rows': int(sql(f'SELECT count(*) FROM sanctuary_presence WHERE account_id IN ({host}, {guest})')),
        'expeditions_started': int(sql(f"SELECT count(DISTINCT resource_id) FROM command_log WHERE resource_type = 'expedition' "
                                       f"AND resource_id IN ('{host}', '{guest}') AND command::text LIKE '%start_run%'")),
    }
    ok = ok and database == {'party': f'embarked:{host}:{min(host, guest)},{max(host, guest)}', 'accepted_invitations': 1,
                             'presence_rows': 2, 'expeditions_started': 2}
    print('DATABASE', json.dumps(database))
    (output / 'trace.jsonl').write_text(''.join(json.dumps(row) + '\n' for row in trace), encoding='utf-8')
    (output / 'summary.json').write_text(json.dumps({'kind': 'machine run (#307)', 'accounts': accounts, 'database': database,
                                                     'passed': ok}, indent=2) + '\n', encoding='utf-8')
    print('PASS shared Sanctuary: two clients saw each other move, formed a party and embarked together' if ok
          else 'FAIL shared Sanctuary')
    return ok


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('package', type=Path)
    parser.add_argument('--output', required=True, type=Path)
    parser.add_argument('--render', action='store_true', help='windowed clients that save PNG captures')
    parser.add_argument('--port', type=int, default=18081, help='staging port (18080 is the default local staging)')
    args = parser.parse_args()
    os.environ.setdefault('LUNA_DB_PASSWORD', secrets.token_urlsafe(24))
    os.environ.setdefault('LUNA_JWT_SECRET', base64.b64encode(secrets.token_bytes(32)).decode())
    os.environ['LUNA_STAGING_PORT'] = str(args.port)
    compose = ['docker', 'compose', '-p', f'luna-dust-sanctuary-{args.port}', '-f', str(ROOT / 'server' / 'compose.staging.yml')]
    url = f'http://127.0.0.1:{args.port}'
    try:
        subprocess.run(compose + ['up', '-d', '--build'], check=True)
        for _ in range(90):
            try:
                urllib.request.urlopen(url + '/actuator/health', timeout=2)
                break
            except OSError:
                time.sleep(1)
        ok = check(args.package.resolve(), args.output.resolve(), url, compose, args.render)
    finally:
        subprocess.run(compose + ['down', '-v'])
    raise SystemExit(0 if ok else 1)


if __name__ == '__main__':
    main()
