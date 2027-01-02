"""Load test (#521): simulated players against the packaged service, with real network emulation and data checks.

Everything runs in its own containers and networks named luna-load-*, which are removed at the end. Build the jar
first (server/mvnw -q -DskipTests package) and start Docker.

Usage: python tools/load/run.py pairs|mixed|raid|drill|try [--seconds N] [--levels 0,50,150,300] [--output build/load]
"""
import argparse
import base64
import hashlib
import hmac
import json
from pathlib import Path
import secrets
import statistics
import subprocess
import threading
import time
import urllib.error
import urllib.request

ROOT = Path(__file__).resolve().parents[2]
PORT = 18621
ROUTES = ['canto1:root_mother', 'canto1:moonwatch_beast', 'canto1:tide_eye_matriarch', 'canto1:tidewarden']
# The two scenarios approved in #521 have 100 players each. raid adds both fronts with seven and eight players (#527).
SCENARIOS = {
    'pairs': {'crews': [2] * 50},
    'mixed': {'crews': [2] * 30, 'solo': 20, 'street': 20},
    'raid': {'crews': [7, 8] * 6 + [2] * 5},
    'drill': {'crews': [2] * 24},  # the Ossuary Well is switched off while all four dungeons are played
    'try': {'crews': [2, 2, 8], 'solo': 2, 'street': 2},
}
LOSS = 2  # percent, in each direction, whenever a delay is emulated
OUTBREAK_SECONDS = 20
# Each query must return nothing: it lists what a lost, doubled or half-written result would leave behind.
CHECKS = {
    'ledger balances that differ from their entries': """SELECT a.id FROM ledger_accounts a LEFT JOIN ledger_entries e
        ON e.account_id = a.id GROUP BY a.id HAVING a.balance <> coalesce(sum(e.amount), 0)""",
    'ledger transactions that do not sum to zero': """SELECT transaction_id FROM ledger_entries
        GROUP BY transaction_id HAVING sum(amount) <> 0""",
    'negative player balances': "SELECT id FROM ledger_accounts WHERE code LIKE 'player:%' AND balance < 0",
    'expeditions settled twice for one account': """SELECT account_id, expedition_id FROM settlements
        GROUP BY 1, 2 HAVING count(*) > 1""",
    'gold paid twice for one expedition': """SELECT account_id, expedition_id FROM gold_expedition_awards
        GROUP BY 1, 2 HAVING count(*) > 1""",
    'co-op members released without a settlement': """SELECT m.account_id, m.expedition_id FROM coop_expedition_members m
        LEFT JOIN coop_company_settlements s USING (account_id, expedition_id)
        WHERE m.released_at IS NOT NULL AND s.account_id IS NULL""",
    'finished co-op expeditions still open': """SELECT e.id FROM coop_expeditions e WHERE e.phase = 'exploring'
        AND NOT EXISTS (SELECT 1 FROM coop_expedition_members m WHERE m.expedition_id = e.id AND m.released_at IS NULL)""",
    'accounts in two co-op expeditions': """SELECT account_id FROM coop_expedition_members WHERE released_at IS NULL
        GROUP BY 1 HAVING count(*) > 1""",
    'gaps in a co-op event log': """SELECT expedition_id FROM coop_events GROUP BY 1
        HAVING max(revision) - min(revision) + 1 <> count(*)""",
}


def docker(*args, **options):
    result = subprocess.run(['docker', *args], capture_output=True, text=True, encoding='utf-8', errors='replace', **options)
    if result.returncode:
        raise RuntimeError(f'docker {args[0]} {args[1]}: {result.stderr.strip()[-800:]}')
    return result.stdout.strip()


def sql(query):
    return docker('exec', 'luna-load-pg', 'psql', '-U', 'luna', '-d', 'luna', '-v', 'ON_ERROR_STOP=1', '-qtAc', query)


def remove():
    subprocess.run(['docker', 'rm', '-fv', 'luna-load-players', 'luna-load-svc', 'luna-load-pg'], capture_output=True)
    subprocess.run(['docker', 'network', 'rm', 'luna-load-db', 'luna-load-play'], capture_output=True)


def wait_healthy():
    for _ in range(90):
        try:
            with urllib.request.urlopen(f'http://127.0.0.1:{PORT}/actuator/health', timeout=2) as reply:
                if reply.status == 200:
                    return
        except OSError:
            pass
        time.sleep(1)
    raise RuntimeError('the service did not start: ' + docker('logs', '--tail', '20', 'luna-load-svc'))


def start(jwt, extra):
    password = secrets.token_hex(16)
    docker('build', '-q', '-t', 'luna-load-service', '-f', str(ROOT / 'server/service/Dockerfile'), str(ROOT))
    docker('build', '-q', '-t', 'luna-load-players', str(ROOT / 'tools/load'))
    docker('network', 'create', 'luna-load-db')
    docker('network', 'create', 'luna-load-play')
    docker('run', '-d', '--name', 'luna-load-pg', '--network', 'luna-load-db', '-e', 'POSTGRES_USER=luna',
           '-e', f'POSTGRES_PASSWORD={password}', '-e', 'POSTGRES_DB=luna', 'postgres:18.7',
           '-c', 'shared_preload_libraries=pg_stat_statements')
    for _ in range(60):
        try:
            sql('CREATE EXTENSION IF NOT EXISTS pg_stat_statements')
            break
        except RuntimeError:
            time.sleep(1)
    # Release settings: no test endpoints. The Director clock never fires here; outbreaks() moves the regions instead.
    docker('create', '--name', 'luna-load-svc', '--network', 'luna-load-db', '-p', f'127.0.0.1:{PORT}:8080',
           '-e', 'LUNA_DB_URL=jdbc:postgresql://luna-load-pg:5432/luna', '-e', 'LUNA_DB_USER=luna',
           '-e', f'LUNA_DB_PASSWORD={password}', '-e', f'LUNA_JWT_SECRET={base64.b64encode(jwt).decode()}',
           '-e', 'LUNA_DIRECTOR_CRON=0 0 0 1 1 *', '-e', 'LUNA_DIRECTOR_EFFECTS=' + ','.join(ROUTES),
           *[part for setting in extra for part in ('-e', setting)], 'luna-load-service')
    docker('network', 'connect', 'luna-load-play', 'luna-load-svc')
    docker('start', 'luna-load-svc')
    wait_healthy()


def network(delay, loss):
    """Half the round trip and the full loss in each direction, on the players' network only (never the database)."""
    for name in ('luna-load-svc', 'luna-load-players'):
        address = docker('inspect', '-f', '{{(index .NetworkSettings.Networks "luna-load-play").IPAddress}}', name)
        rule = f'netem delay {delay / 2}ms loss {loss}% limit 20000' if delay else 'pfifo_fast'
        docker('run', '--rm', '--network', f'container:{name}', '--cap-add', 'NET_ADMIN', 'luna-load-players', 'sh', '-c',
               f"dev=$(ip -o -4 addr show | awk '/ {address}\\//{{print $2}}'); tc qdisc replace dev $dev root {rule}")


def outbreaks(stop, changes):
    """One region after another breaks out, which every player on a run there must learn while playing."""
    turn = 0
    while not stop.wait(OUTBREAK_SECONDS):
        changes.update(break_out(ROUTES[turn % 4]))
        turn += 1


def break_out(route):
    """Ends the running outbreak and starts one on this route. Returns when each region changed."""
    changes = {}
    for on, target in ((False, "route <> '" + route + "' AND outbreak_at IS NOT NULL"), (True, "route = '" + route + "'")):
        rows = sql(f"""UPDATE world_cycles SET revision = revision + 1, stage = {3 if on else 1},
            outbreak_at = {'now()' if on else 'NULL'}, outbreak_scale = {1 if on else 'NULL'},
            deadline = {"now() + interval '1 hour'" if on else 'NULL'} WHERE closed_at IS NULL AND {target}
            RETURNING route || '|' || revision || ' ' || (extract(epoch FROM clock_timestamp()) * 1000)::bigint""")
        changes.update((row.split(' ')[0], int(row.split(' ')[1])) for row in rows.splitlines())
    return changes


def outbreak_commands(route, since, until):
    """Co-op commands on a route between two moments: all of them, and those that ran under outbreak rules."""
    return [int(n) for n in sql(f"""SELECT count(*) || ' ' || count(*) FILTER (WHERE e.event ? 'outbreak') FROM coop_events e
        JOIN (SELECT DISTINCT run_key, route FROM world_departures) d ON d.run_key = 'party:' || e.expedition_id
        WHERE d.route = '{route}' AND e.committed_at BETWEEN to_timestamp({since}) AND to_timestamp({until})""").split()]


def drill(jwt, found):
    """Switches the Well's events off during its own outbreak, then lets the other three regions break out."""
    clock = lambda: float(sql('SELECT extract(epoch FROM clock_timestamp())'))
    well, others = ROUTES[0], ROUTES[1:]
    window = lambda route, since: dict(zip(('commands', 'under outbreak rules'), outbreak_commands(route, since, clock())))
    time.sleep(20)
    break_out(well)
    since = clock()
    time.sleep(20)
    found['Well before the switch'] = window(well, since)
    body = json.dumps({'stopped': True}).encode()
    admin = token(jwt, sql('SELECT min(id) FROM accounts'), 'ADMIN')
    request = urllib.request.Request(f'http://127.0.0.1:{PORT}/admin/world/events/{well}', body, method='POST',
                                     headers={'Authorization': 'Bearer ' + admin, 'Content-Type': 'application/json'})
    with urllib.request.urlopen(request, timeout=30) as reply:
        found['reply'] = json.load(reply)['stopped_events']
    off = clock()
    time.sleep(20)
    found['Well after the switch, its outbreak still open'] = window(well, off)
    for route in others:
        break_out(route)
        since = clock()
        time.sleep(12)
        found[route + ' afterwards'] = window(route, since)
    for _ in range(30):  # let the expeditions that were under way finish
        found['Well expeditions begun before the switch'] = old = json.loads(sql(f"""SELECT json_build_object('all', count(*),
            'ended after it', count(*) FILTER (WHERE s.settled_at > to_timestamp({off})),
            'under way', count(*) FILTER (WHERE s.account_id IS NULL)) FROM world_departures d
            LEFT JOIN settlements s USING (account_id, expedition_id)
            WHERE d.route = '{well}' AND d.departed_at < to_timestamp({off})"""))
        if not old['under way']:
            break
        time.sleep(5)
    found['passed'] = (found['Well before the switch']['under outbreak rules'] > 0
                       and found['Well after the switch, its outbreak still open']['commands'] > 0
                       and found['Well after the switch, its outbreak still open']['under outbreak rules'] == 0
                       and all(found[route + ' afterwards']['under outbreak rules'] > 0 for route in others)
                       and found['Well expeditions begun before the switch']['ended after it'] > 0
                       and found['Well expeditions begun before the switch']['under way'] == 0)


def watch_machine(stop, samples):
    while not stop.wait(15):
        rows = docker('stats', '--no-stream', '--format', '{{.Name}} {{.CPUPerc}} {{.MemUsage}}', 'luna-load-svc',
                      'luna-load-pg', 'luna-load-players')
        samples.extend({'at': time.time(), 'name': r.split()[0], 'cpu': float(r.split()[1].rstrip('%')), 'memory': r.split()[2]}
                       for r in rows.splitlines())


def token(jwt, account, role='PLAYER'):
    encode = lambda data: base64.urlsafe_b64encode(data).rstrip(b'=')
    now = int(time.time())
    head = encode(json.dumps({'alg': 'HS256', 'kid': 'k1'}).encode()) + b'.' + encode(json.dumps(
        {'iss': 'luna-dust', 'sub': str(account), 'iat': now, 'exp': now + 600, 'roles': [role]}).encode())
    return (head + b'.' + encode(hmac.new(jwt, head, hashlib.sha256).digest())).decode()


def view(jwt, run, account):
    request = urllib.request.Request(f'http://127.0.0.1:{PORT}/coop/v1/expeditions/{run}',
                                     headers={'Authorization': 'Bearer ' + token(jwt, account)})
    with urllib.request.urlopen(request, timeout=30) as reply:
        body = json.load(reply)
    return {key: body.get(key) for key in ('revision', 'view', 'encounter_id', 'decision_id', 'turn_owner')}


def differences(old, new, path=''):
    if isinstance(old, dict) and isinstance(new, dict):
        return [d for key in old.keys() | new.keys() for d in differences(old.get(key), new.get(key), f'{path}.{key}')]
    if isinstance(old, list) and isinstance(new, list) and len(old) == len(new):
        return [d for i, pair in enumerate(zip(old, new)) for d in differences(*pair, f'{path}[{i}]')]
    # The loot vote's countdown moves with the clock, not with the restart.
    return [] if old == new or path.endswith('.loot.seconds') else [f'{path}: {str(old)[:80]} -> {str(new)[:80]}']


def restart(jwt):
    """Every open co-op run must look the same after the process is gone and its state is rebuilt from the log."""
    rows = [row.split('|') for row in sql("""SELECT expedition_id, account_id FROM coop_expedition_members
        WHERE released_at IS NULL ORDER BY 1, 2""").splitlines()]
    before = {(run, account): view(jwt, run, account) for run, account in rows}
    docker('restart', 'luna-load-svc')
    wait_healthy()
    moved, different = 0, {}
    for key, old in before.items():
        new = view(jwt, *key)
        if new['revision'] != old['revision']:
            moved += 1  # a turn timed out between the two readings
        elif changed := differences(old, new):
            different['run {} account {}'.format(*key)] = changed[:5]
    return {'views': len(before), 'moved on by a timer': moved, 'different': different}


def share(histogram, limit):
    """Percent of calls answered within limit ms, median, p95, p99 and count (5 ms buckets)."""
    buckets = sorted((int(b) * 5 + 5, n) for b, n in histogram.items())
    total = sum(n for _, n in buckets)
    def quantile(q):
        left = q * total
        for upper, n in buckets:
            left -= n
            if left <= 0:
                return upper
    return {'count': total, 'within': round(100 * sum(n for upper, n in buckets if upper <= limit) / total, 2),
            'p50': quantile(.5), 'p95': quantile(.95), 'p99': quantile(.99)}


def merge(histograms):
    total = {}
    for histogram in histograms:
        for bucket, n in histogram.items():
            total[bucket] = total.get(bucket, 0) + n
    return total


def report(result, phases, changes, samples):
    rows = {}
    for level in phases:
        name = level['name']
        of = {key.split('|')[1]: value for key, value in result['histograms'].items() if key.startswith(name + '|')}
        commands = merge(v for k, v in of.items() if k.startswith('command'))
        reads = merge(v for k, v in of.items() if k in ('poll', 'street', 'region', 'position', 'presentation'))
        row = {'commands within 500 ms': share(commands, 500), 'reads within 500 ms': share(reads, 500)}
        if 'peer update' in of:
            row['peer updates within 2 s'] = share(of['peer update'], 2000)
        late = [at - changes[key] for key, times in result['seen'].items() if key in changes
                and level['from'] <= changes[key] < level['to'] for at in times]
        if late:
            row['region updates within 2 s'] = share(merge({str(max(0, ms) // 5): 1} for ms in late), 2000)
        row['calls per second'] = round(sum(sum(v.values()) for k, v in of.items() if k != 'peer update') / level['seconds'])
        row['events'] = {k.split('|')[1]: n for k, n in sorted(result['counters'].items()) if k.startswith(name + '|')}
        for box in ('luna-load-svc', 'luna-load-pg', 'luna-load-players'):
            cpu = [s['cpu'] for s in samples if s['name'] == box and level['from'] <= s['at'] * 1000 < level['to']]
            if cpu:
                row[f'cpu {box[10:]}'] = f'mean {statistics.mean(cpu):.0f}% max {max(cpu):.0f}%'
        rows[name] = row
    return rows


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('scenario', choices=SCENARIOS)
    parser.add_argument('--seconds', type=int, default=3600, help='total, shared equally by the network levels')
    parser.add_argument('--levels', default='0,50,150,300', help='round-trip delays in ms; 0 means no delay or loss')
    parser.add_argument('--quick', type=float, default=1, help='below 1 speeds the players up; not a valid measurement')
    parser.add_argument('--env', action='append', default=[], help='a service setting to compare, NAME=value')
    parser.add_argument('--output', type=Path, default=ROOT / 'build/load')
    args = parser.parse_args()
    levels = [int(ms) for ms in args.levels.split(',')]
    phases = [{'name': f'{ms} ms', 'ms': ms, 'loss': LOSS if ms else 0, 'seconds': args.seconds // len(levels)} for ms in levels]
    config = {**SCENARIOS[args.scenario], 'phases': phases, 'quick': args.quick, 'rampSeconds': 5 if args.scenario == 'try' else 30}
    jwt, stop, changes, samples, drilled, result = secrets.token_bytes(32), threading.Event(), {}, [], {}, None
    args.output.mkdir(parents=True, exist_ok=True)
    remove()
    try:
        start(jwt, args.env)
        docker('create', '--name', 'luna-load-players', '--network', 'luna-load-play', 'luna-load-players',
               'node', '/players.mjs', 'http://luna-load-svc:8080', json.dumps(config))
        world = (drill, (jwt, drilled)) if args.scenario == 'drill' else (outbreaks, (stop, changes))
        threads = [threading.Thread(target=target, args=data, daemon=True) for target, data in (world, (watch_machine, (stop, samples)))]
        for thread in threads:
            thread.start()
        players = subprocess.Popen(['docker', 'start', '-a', 'luna-load-players'], stdout=subprocess.PIPE, text=True, encoding='utf-8')
        at = -1
        for line in players.stdout:
            event = json.loads(line)
            if event['type'] == 'network':
                network(event['ms'], event['loss'])
            elif event['type'] == 'phase':
                at += 1
                phases[at].update({'from': event['at'], 'to': event['at'] + phases[at]['seconds'] * 1000})
                print('PHASE', event['name'], flush=True)
            elif event['type'] == 'progress':
                print(f"  {event['phase']}: errors {event['errors']}, players' memory {event['rss'] >> 20} MiB", flush=True)
            elif event['type'] == 'stopped':
                stop.set()
                network(0, 0)
        if players.wait():
            raise RuntimeError('the players stopped early: ' + docker('logs', '--tail', '5', 'luna-load-players'))
        raw = args.output / f'{args.scenario}-players.json'
        docker('cp', 'luna-load-players:/result.json', str(raw))
        result = json.loads(raw.read_text(encoding='utf-8'))
        if args.scenario == 'drill':
            threads[0].join(60)
        summary = {'scenario': args.scenario, 'quick': args.quick, 'levels': report(result, phases, changes, samples),
                   'trips': result['trips'], 'errors': result['errors'],
                   'checks': {name: sql(f'SELECT count(*) FROM ({query}) bad') for name, query in CHECKS.items()},
                   'expeditions': json.loads(sql("""SELECT json_build_object('settlements', (SELECT count(*) FROM settlements),
                       'co-op runs', (SELECT count(*) FROM coop_expeditions), 'longest log', (SELECT max(revision) FROM coop_events),
                       'outbreak commands', (SELECT count(*) FROM coop_events WHERE event ? 'outbreak'))""")),
                   'slowest queries': sql("""SELECT round(total_exec_time)::text || ' ms total, ' || calls || ' calls, mean '
                       || round(mean_exec_time::numeric, 2) || ' ms: ' || left(regexp_replace(query, '\\s+', ' ', 'g'), 110)
                       FROM pg_stat_statements ORDER BY total_exec_time DESC LIMIT 8""").splitlines(),
                   'service log': [line[:600] for line in docker('logs', 'luna-load-svc').splitlines()
                                   if '"level":"ERROR"' in line or ('"level":"WARN"' in line and 'attestation' not in line)][:20],
                   'restart': restart(jwt), **({'drill': drilled} if args.scenario == 'drill' else {})}
        (args.output / f'{args.scenario}.json').write_text(json.dumps(summary, indent=2) + '\n', encoding='utf-8')
        print(json.dumps(summary, indent=1))
        clean = not result['errors'] and not any(int(n) for n in summary['checks'].values()) and not summary['restart']['different'] \
            and summary.get('drill', {'passed': True}).get('passed', False)
        print('PASS' if clean else 'FAIL', 'data and errors; compare the latency shares with the targets above')
    finally:
        stop.set()
        remove()
    raise SystemExit(0 if clean else 1)


if __name__ == '__main__':
    main()
