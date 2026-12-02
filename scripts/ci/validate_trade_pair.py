"""Run #308 barter and LD sale on two release clients against isolated local staging.

Usage: python scripts/ci/validate_trade_pair.py <exported-client-dir> --output <new evidence directory>
Add --record to save both actual rendered frame sequences at 5 frames per second.
"""

import argparse
import base64
import json
import os
from pathlib import Path
import secrets
import socket
import subprocess
import time
import urllib.request


def fixture_funds(sql, player, issuer):
    # Synthetic funds live only in this disposable database. Match the fixture ledger and replay effect.
    return sql(f"""BEGIN;
        WITH trade AS (
            INSERT INTO sanctuary_trades (sender_id, recipient_id, phase, sender_confirmed, recipient_confirmed)
            VALUES ({issuer}, {player}, 'committed', true, true) RETURNING id
        ), accounts AS (
            INSERT INTO ledger_accounts (code, kind, owner_account_id, balance)
            VALUES ('system:trade-fixture', 'system', null, -5), ('player:{player}', 'player', {player}, 5)
            RETURNING id, balance
        ), tx AS (
            INSERT INTO ledger_transactions (idempotency_key, memo)
            VALUES ('trade-fixture-credit', 'Synthetic staged trade funds') RETURNING id
        ), legs AS (
            INSERT INTO ledger_entries (transaction_id, account_id, amount)
            SELECT tx.id, accounts.id, accounts.balance FROM tx CROSS JOIN accounts
        )
        INSERT INTO sanctuary_trade_events (account_id, trade_id, after_seq, effect)
        SELECT {player}, id, 0, '{{"inventory":{{"gear":{{}},"supplies":{{}},"issued_roster":[],"settlements":0}},"dust_delta":5}}'
        FROM trade;
        COMMIT;""")


def play(loop, package, output, recording, mode='trade', prepare=None, scenario='', production=False,
         warning=False, players=None, risk_light=None):
    if players is None:
        players = {}
        roles = ('host', 'guest', 'issuer') if mode == 'trade' or prepare else ('host', 'guest')
        for role in roles:
            email, password = f'{mode}-{secrets.token_hex(6)}@example.test', secrets.token_urlsafe(20)
            players[role] = email, password, int(loop.post('/auth/register', {'email': email, 'password': password})['accountId'])
    if mode == 'trade':
        fixture_funds(loop.sql, players['guest'][2], players['issuer'][2])
    if prepare:
        prepare(loop.sql, players['guest'][2], players['issuer'][2])
    processes = {}
    try:
        for role in (('host',) if mode == 'quest-solo' else ('host', 'guest')):
            email, password, _ = players[role]
            folder = output / role
            folder.mkdir()
            frames = folder / 'frames'
            if recording:
                frames.mkdir()
            fixture = folder / f'{mode}.json'
            fixture.write_text(json.dumps({'role': role, 'mode': mode, 'record': str(frames) if recording else '', 'sync': str(output), 'scenario': scenario, 'production': production, 'warning': warning, 'risk_light': risk_light}),
                               encoding='utf-8')
            env = dict(os.environ, TEMP=str(folder), TMP=str(folder), APPDATA=str(folder), XDG_DATA_HOME=str(folder))
            options = ['--resolution', '768x432'] if recording else ['--headless']
            with (folder / 'stdout.log').open('w', encoding='utf-8') as stdout:
                processes[role] = subprocess.Popen([str(package / loop.BINARY), *options, '--log-file', str(folder / 'game.log'),
                                                    '--', f'--sanctuary-pair-test={fixture}', f'--online={loop.URL}',
                                                    f'--online-email={email}', f'--online-password={password}'],
                                                   cwd=package, env=env, stdout=stdout, stderr=subprocess.STDOUT)
        traces = {}
        for role, process in processes.items():
            exit_code = process.wait(timeout=135 if mode == 'trade' else 240)
            log = output / role / 'game.log'
            text = log.read_text(encoding='utf-8', errors='replace') if log.exists() else ''
            if exit_code or f'SANCTUARY {mode.upper()} PASS {role}' not in text or any(
                    line.startswith(('ERROR:', 'SCRIPT ERROR:', 'SANCTUARY PAIR FAIL')) for line in text.splitlines()):
                raise RuntimeError(f'{role} failed (exit {exit_code}); see {log}')
            prefix = f'{mode.upper()} TRACE '
            traces[role] = [json.loads(line.removeprefix(prefix)) for line in text.splitlines() if line.startswith(prefix)]
            if recording and not any((output / role / 'frames').glob('frame-*.png')):
                raise RuntimeError(f'{role} did not record any frames')
        return traces
    finally:
        for process in processes.values():
            if process.poll() is None:
                process.kill()
                process.wait()


def reconcile(sql, traces):
    results = []
    for host, guest in zip(traces['host'], traces['guest'], strict=True):
        assert host['offer'] == guest['offer'] and host['sale'] == guest['sale']
        trade = int(host['offer']['id'])
        event_count = int(sql(f'SELECT count(*) FROM sanctuary_trade_events WHERE trade_id = {trade}'))
        entries = sql(f"""SELECT coalesce(string_agg(a.code || ':' || e.amount, ',' ORDER BY e.amount), '')
            FROM ledger_transactions t JOIN ledger_entries e ON t.id = e.transaction_id
            JOIN ledger_accounts a ON a.id = e.account_id WHERE t.idempotency_key = 'trade:{trade}'""")
        expected = f"player:{guest['offer']['recipient']}:-4,player:{host['offer']['sender']}:4" if host['sale'] else ''
        assert event_count == 2 and entries == expected
        pack_after = (host['inventory']['occupied_slots'], guest['inventory']['occupied_slots'])
        assert pack_after == ((0, 2) if host['sale'] else (1, 1))
        results.append({'trade': trade, 'kind': 'sale' if host['sale'] else 'barter', 'inventory_events': event_count,
                        'ledger_legs': entries.split(',') if entries else []})
    discrepancies = int(sql("""SELECT count(*) FROM (
        SELECT a.id FROM ledger_accounts a LEFT JOIN ledger_entries e ON e.account_id = a.id
        GROUP BY a.id HAVING a.balance <> coalesce(sum(e.amount), 0)
        UNION ALL SELECT transaction_id FROM ledger_entries GROUP BY transaction_id HAVING sum(amount) <> 0) d"""))
    assert [result['kind'] for result in results] == ['barter', 'sale'] and discrepancies == 0
    return {'clients': traces, 'database': results, 'ledger_discrepancies': discrepancies}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('package', type=Path)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--record', action='store_true')
    args = parser.parse_args()
    output = args.output.resolve()
    output.mkdir(parents=True, exist_ok=False)
    # Give this run a distinct project and fresh credentials, even if the default staging project exists.
    with socket.socket() as port:
        port.bind(('127.0.0.1', 0))
        os.environ['LUNA_STAGING_PORT'] = str(port.getsockname()[1])
    os.environ['LUNA_DB_PASSWORD'] = secrets.token_urlsafe(24)
    os.environ['LUNA_JWT_SECRET'] = base64.b64encode(secrets.token_bytes(32)).decode()
    import validate_online_loop as loop

    package = args.package.resolve()
    for required in (loop.BINARY, 'luna-dust.pck', 'content/manifest.json', 'contracts/wire/schema.json'):
        if not (package / required).is_file():
            parser.error(f'Exported client package is missing {required}')
    loop.COMPOSE[loop.COMPOSE.index('-p') + 1] = 'luna-dust-trade-' + secrets.token_hex(6)
    try:
        subprocess.run(loop.COMPOSE + ['up', '-d', '--build'], check=True)
        for _ in range(60):
            try:
                with urllib.request.urlopen(loop.URL + '/actuator/health', timeout=2):
                    break
            except OSError:
                time.sleep(1)
        else:
            raise RuntimeError('Isolated trade staging did not start')
        report = reconcile(loop.sql, play(loop, package, output, args.record))
        (output / 'summary.json').write_text(json.dumps(report, indent=2) + '\n', encoding='utf-8')
        print('PASS two exported clients: barter, four-LD sale, matched inventories and zero ledger discrepancies')
    finally:
        subprocess.run(loop.COMPOSE + ['down', '-v'], check=True)


if __name__ == '__main__':
    main()
