"""IP-3 (#93): the exported Godot client plays three expeditions online against local staging; the database must
match what the client reports (settlements, Chronicle deaths, burns, Luna Dust, ledger reconciliation).

Usage: python scripts/ci/validate_online_loop.py <exported-client-dir> --output <dir under build/>
Needs Docker, a built service jar (server/mvnw verify) and a Godot export (validate_local.py Godot step).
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
PORT = os.environ.get('LUNA_STAGING_PORT', '18080')  # another port runs a separate staging project beside the default
COMPOSE = ['docker', 'compose'] + (['-p', f'luna-dust-staging-{PORT}'] if PORT != '18080' else []) + [
    '-f', str(ROOT / 'server' / 'compose.staging.yml')]
URL = f'http://127.0.0.1:{PORT}'
BINARY = 'luna-dust.exe' if os.name == 'nt' else 'luna-dust.x86_64'


def post(path, body):
    request = urllib.request.Request(URL + path, json.dumps(body).encode(), {'Content-Type': 'application/json'})
    with urllib.request.urlopen(request, timeout=10) as response:
        return json.loads(response.read())


def sql(query):
    result = subprocess.run(COMPOSE + ['exec', '-T', 'postgres', 'psql', '-U', 'luna', '-d', 'luna', '-tAc', query],
                            capture_output=True, text=True, check=True)
    return result.stdout.strip()


def check(package, output):
    email, password = f'ip3-{secrets.token_hex(6)}@example.test', 'correct horse battery'
    account = post('/auth/register', {'email': email, 'password': password})['accountId']
    output.mkdir(parents=True, exist_ok=True)
    fixture, log = output / 'loop.json', output / 'game.log'
    fixture.write_text(json.dumps({'record': '', 'minutes': 0}), encoding='utf-8')
    log.unlink(missing_ok=True)
    env = dict(os.environ, TEMP=str(output), TMP=str(output))
    game = subprocess.run([str(package / BINARY), '--headless', '--log-file', str(log), '--', f'--p3-loop-test={fixture}',
                           f'--online={URL}', f'--online-email={email}', f'--online-password={password}'],
                          cwd=package, env=env, capture_output=True, text=True, encoding='utf-8', errors='replace', timeout=900)
    recording = log.read_text(encoding='utf-8') if log.exists() else game.stdout
    if game.returncode or 'SCRIPT ERROR' in recording or 'P3 LOOP FAIL' in recording or 'P3 LOOP PASS' not in recording:
        print(recording[-4000:])
        return False
    expeditions = [json.loads(line.split(' ', 4)[4]) for line in recording.splitlines() if line.startswith('P3 LOOP EXPEDITION ')]
    client = {'endings': [row['ending'] for row in expeditions], 'deaths': sum(len(row['deaths']) for row in expeditions),
              'dust': int(expeditions[-1]['dust']), 'gold': int(expeditions[-1]['gold'])}
    database = {
        'endings': sql(f"SELECT string_agg(ending, ',' ORDER BY settled_at) FROM settlements WHERE account_id = {int(account)}").split(','),
        'deaths': int(sql(f'SELECT count(*) FROM chronicle_entries WHERE account_id = {int(account)}')),
        'burns': int(sql(f'SELECT count(*) FROM item_burns WHERE account_id = {int(account)}')),
        'recoverable_after_wipe': int(sql(f"""SELECT count(*) FROM fallen_recovery_items i
            JOIN fallen_recovery_contracts c ON c.id = i.contract_id
            JOIN settlements s ON s.account_id = c.account_id AND s.expedition_id = c.expedition_id
            WHERE c.account_id = {int(account)} AND s.ending = 'party_wipe' AND i.state = 'fallen'
                AND c.expires_at > clock_timestamp() AND NOT EXISTS (
                    SELECT 1 FROM item_burns b WHERE b.account_id = c.account_id
                    AND b.expedition_id = c.expedition_id AND b.item_id = i.item_id)""")),
        'dust': int(sql(f"SELECT coalesce((SELECT balance FROM ledger_accounts WHERE code = 'player:{int(account)}'), 0)")),
        'gold': int(sql(f"SELECT coalesce((SELECT balance FROM ledger_accounts WHERE code = 'player:gold:{int(account)}'), 0)")),
        # #307 solo path: the client entered the shared Sanctuary alone (one presence row) and never needed a party.
        'presence': int(sql(f'SELECT count(*) FROM sanctuary_presence WHERE account_id = {int(account)}')),
        'parties': int(sql(f'SELECT count(*) FROM party_members WHERE account_id = {int(account)}')),
        'discrepancies': int(sql("""SELECT count(*) FROM (
            SELECT a.id FROM ledger_accounts a LEFT JOIN ledger_entries e ON e.account_id = a.id
            GROUP BY a.id HAVING a.balance <> coalesce(sum(e.amount), 0)
            UNION ALL SELECT transaction_id FROM ledger_entries GROUP BY transaction_id HAVING sum(amount) <> 0) d""")),
    }
    # #112 AC 1: every telemetry metric (LIVE_OPERATIONS §6) computed on this staging data.
    queries = (ROOT / 'server/service/src/main/resources/telemetry/metrics.sql').read_text(encoding='utf-8').split('-- name: ')[1:]
    metrics = {name.strip(): sql(body.replace(':since', "'-infinity'").replace(':until', "'infinity'"))
               for name, body in (q.split('\n', 1) for q in queries)}
    database['telemetry'] = metrics
    print('CLIENT  ', json.dumps(client))
    print('DATABASE', json.dumps(database))
    ok = (len(expeditions) == 3 and database['endings'] == client['endings'] and database['deaths'] == client['deaths']
          and database['dust'] == client['dust'] and database['gold'] == client['gold']
          and database['discrepancies'] == 0 and client['deaths'] > 0
          and database['presence'] == 1 and database['parties'] == 0 and database['burns'] > 0
          and database['recoverable_after_wipe'] > 0 and metrics.get('expeditions') == '3'
          and any(ending.endswith('_extraction') for ending in client['endings']))
    (output / 'summary.json').write_text(json.dumps({'client': client, 'database': database, 'expeditions': expeditions},
                                                    indent=2) + '\n', encoding='utf-8')
    print('PASS online loop: 3 expeditions, database matches the client' if ok else 'FAIL online loop: mismatch')
    return ok


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('package', type=Path)
    parser.add_argument('--output', required=True, type=Path)
    args = parser.parse_args()
    os.environ.setdefault('LUNA_DB_PASSWORD', secrets.token_urlsafe(24))
    os.environ.setdefault('LUNA_JWT_SECRET', base64.b64encode(secrets.token_bytes(32)).decode())
    try:
        subprocess.run(COMPOSE + ['up', '-d', '--build'], check=True)
        for _ in range(60):
            try:
                urllib.request.urlopen(URL + '/actuator/health', timeout=2)
                break
            except OSError:
                time.sleep(1)
        ok = check(args.package.resolve(), args.output.resolve())
    finally:
        subprocess.run(COMPOSE + ['down', '-v'])
    raise SystemExit(0 if ok else 1)


if __name__ == '__main__':
    main()
