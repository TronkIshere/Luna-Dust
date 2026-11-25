"""Compute the G1 metrics of the P4 playtest protocol (docs/planning/phases/evidence/P4_PLAYTEST_PROTOCOL.md §6).

Usage:
  python scripts/ci/g1_metrics.py --session <source> <log.jsonl> [<sheet.json>] ... --output report.json

<source> is developer, machine or external (protocol §5.1). The optional tester sheet is a JSON object with the
`response` fields (wants_to_continue, recalled_character, unfair_death), plus `stop_ms` (facilitator stop time from
session start), `extraction_reason` (trade_off, automatic or never_saw) and `complaints`: a list of
{"character": id, "traced_by_note": bool} for each unfair-death complaint (§6.5).

Machines measure only M3, M4 timing and M5m (trace coverage). Every other metric is reported as pending for them.
Definitions and thresholds are frozen by the protocol; this script must not change them.
"""
import argparse
import json
import math
from pathlib import Path

SOURCES = ('developer', 'machine', 'external')
FREE_CHOICE_MS = 45 * 60 * 1000      # §6.1: 40 minutes of play plus 5 into the free-choice step
ELIGIBLE_LOSS_MS = 5 * 60 * 1000     # §6.3: a loss at least 5 minutes before the stop time
HESITATION_MS = 5000                 # §6.4
THRESHOLDS = {'M1a': ('>', 0.5), 'M1b': ('>', 0.5), 'M2': ('>', 0.5), 'M3': ('>=', 0.7), 'M4': ('>', 0.5)}
HUMAN_ONLY = ('M1a', 'M1b', 'M2', 'M5')
EXPLORATION_CAUSES = ('hunger',)     # §6.5: dying while pushing on hungry or in the dark is a visible choice


def wilson(successes, n, z=1.96):
    if n == 0:
        return None
    p = successes / n
    centre = p + z * z / (2 * n)
    margin = z * math.sqrt(p * (1 - p) / n + z * z / (4 * n * n))
    return [round((centre - margin) / (1 + z * z / n), 4), round((centre + margin) / (1 + z * z / n), 4)]


def load_log(path):
    rows = [json.loads(line) for line in Path(path).read_text(encoding='utf-8').splitlines() if line.strip()]
    if not rows or rows[0].get('event') != 'session_started' or rows[0].get('version') != 1:
        raise ValueError(f'{path}: a complete session log starts with session_started (protocol §1)')
    if len({row['session'] for row in rows}) != 1:
        raise ValueError(f'{path}: one log file holds one session')
    return rows


def session_facts(rows, sheet):
    """Per-session observations for every metric. A value of None means not measurable for this session."""
    stop = sheet.get('stop_ms', rows[-1]['at_ms'])
    outcomes = {row['data']['run']: row for row in rows if row['event'] == 'expedition_outcome'}
    starts = [row for row in rows if row['event'] == 'expedition_started']
    deaths = [row for row in rows if row['event'] == 'death']
    lost = {row['data']['character'] for row in deaths} | {row['data']['character'] for row in rows if row['event'] == 'last_breath'}
    facts = {'session': rows[0]['session'], 'expeditions': len(starts),
             'incomplete_runs': sorted(run['data']['run'] for run in starts if run['data']['run'] not in outcomes)}

    # M3: the first eligible loss, then any later Embark.
    loss_runs = {row['data']['run'] for row in deaths} | {run for run, row in outcomes.items()
                                                          if row['data']['outcome'] == 'party_wipe'}
    eligible = sorted(outcomes[run]['at_ms'] for run in loss_runs if run in outcomes
                      and outcomes[run]['at_ms'] <= stop - ELIGIBLE_LOSS_MS)
    facts['M3'] = None if not eligible else any(row['at_ms'] > eligible[0] for row in starts)

    # M4: hesitation at any extraction prompt.
    decided = [row['data'] for row in rows if row['event'] == 'extraction_decided' and row['data']['run'] in outcomes]
    facts['M4'] = None if not decided else any(d['elapsed_ms'] >= HESITATION_MS or d['choice'] != 'extract' for d in decided)
    facts['extraction_prompts'] = len(decided)

    # M5m: how many deaths a person could trace to a telegraph or a visible choice.
    declined = {row['data']['run'] for row in rows if row['event'] == 'extraction_decided' and row['data']['choice'] != 'extract'}
    # A telegraph includes `obscured`: the killer's intent was on screen, its detail hidden by stress (#240 owner ruling).
    traced = [d for d in (row['data'] for row in deaths) if d['telegraph'] != 'unreported'
              or d['cause'] in EXPLORATION_CAUSES or d['run'] in declined
              or (d['cause'] == 'trap' and d['choice'] == 'interact')]
    facts['deaths'] = len(deaths)
    facts['traced_deaths'] = len(traced)

    # §7 decision inputs from the log: no threshold, reported for #77.
    facts['last_breaths'] = sum(1 for row in rows if row['event'] == 'last_breath')
    facts['desperate_retreats'] = sum(1 for row in rows if row['event'] == 'retreat' and row['data']['kind'] == 'desperate')
    facts['outcomes'] = {}
    for row in outcomes.values():
        facts['outcomes'][row['data']['outcome']] = facts['outcomes'].get(row['data']['outcome'], 0) + 1
    facts['notes'] = sheet.get('notes', {})

    # Human metrics come from the tester sheet.
    if 'wants_to_continue' in sheet:
        facts['M1a'] = bool(sheet['wants_to_continue'])
        facts['M1b'] = sheet.get('stop_ms', 0) >= FREE_CHOICE_MS and any(row['at_ms'] >= FREE_CHOICE_MS for row in rows)
        facts['M2'] = sheet.get('recalled_character', 'none') in lost
        complaints = sheet.get('complaints', []) if sheet.get('unfair_death') else []
        untraced = 0
        for complaint in complaints:
            mine = [d for d in (row['data'] for row in deaths) if d['character'] == complaint['character']]
            if not any(d in traced for d in mine) and not complaint.get('traced_by_note'):
                untraced += 1
        facts['M5'] = untraced
        facts['complaints'] = len(complaints)
        facts['extraction_reason'] = sheet.get('extraction_reason')
    else:
        facts.update({'M1a': None, 'M1b': None, 'M2': None, 'M5': None})
    return facts


def proportion(name, values):
    measured = [value for value in values if value is not None]
    if not measured:
        return {'status': 'pending', 'n': 0}
    hits = sum(1 for value in measured if value)
    op, threshold = THRESHOLDS[name]
    share = hits / len(measured)
    passed = share > threshold if op == '>' else share >= threshold
    return {'status': 'pass' if passed else 'fail', 'n': len(measured), 'excluded': len(values) - len(measured),
            'successes': hits, 'share': round(share, 4), 'threshold': f'{op} {threshold:.0%}',
            'wilson_95': wilson(hits, len(measured))}


def report(sessions):
    by_source = {}
    for source in SOURCES:
        facts = [facts for label, facts in sessions if label == source]
        if not facts:
            continue
        metrics = {}
        for name in ('M1a', 'M1b', 'M2', 'M3', 'M4'):
            if source == 'machine' and name in HUMAN_ONLY:
                metrics[name] = {'status': 'pending', 'reason': 'not measured by machine sessions (protocol §5.1)'}
            else:
                metrics[name] = proportion(name, [f[name] for f in facts])
        if source == 'machine' or all(f['M5'] is None for f in facts):
            metrics['M5'] = {'status': 'pending', 'reason': 'needs interview complaints (protocol §6.5)'}
        else:
            untraced = sum(f['M5'] for f in facts if f['M5'] is not None)
            metrics['M5'] = {'status': 'pass' if untraced == 0 else 'fail', 'untraced_complaints': untraced,
                             'complaints': sum(f.get('complaints', 0) for f in facts), 'threshold': '= 0'}
        deaths = sum(f['deaths'] for f in facts)
        metrics['M5m'] = {'deaths': deaths, 'traced': sum(f['traced_deaths'] for f in facts),
                          'share': None if deaths == 0 else round(sum(f['traced_deaths'] for f in facts) / deaths, 4)}
        by_source[source] = {'sessions': len(facts), 'metrics': metrics, 'per_session': facts}
    return by_source


def markdown(result):
    """Report tables for #76 (protocol §8): one block per source, never pooled."""
    lines = ['| Source | Metric | Status | n | Share | Threshold | Wilson 95 % |', '|---|---|---|---:|---:|---|---|']
    for source, block in result.items():
        for name, m in block['metrics'].items():
            if name == 'M5m':
                lines.append(f"| {source} | M5m | {m['traced']} of {m['deaths']} traced | | {m['share']} | | |")
            elif 'untraced_complaints' in m:
                lines.append(f"| {source} | M5 | {m['status']} | {m['complaints']} | | {m['threshold']} | |")
            else:
                lines.append(f"| {source} | {name} | {m['status']} | {m.get('n', '')} | {m.get('share', '')} | "
                             f"{m.get('threshold', '')} | {m.get('wilson_95') or ''} |")
    lines += ['', '| Source | Session | Expeditions | Outcomes | Deaths | Last Breaths | Desperate retreats |',
              '|---|---|---:|---|---:|---:|---:|']
    for source, block in result.items():
        for f in block['per_session']:
            outcomes = ', '.join(f'{k} {v}' for k, v in sorted(f['outcomes'].items()))
            lines.append(f"| {source} | {f['session'][:8]} | {f['expeditions']} | {outcomes} | {f['deaths']} | "
                         f"{f['last_breaths']} | {f['desperate_retreats']} |")
    return '\n'.join(lines) + '\n'


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--session', action='append', nargs='+', required=True, metavar='ARG',
                        help='<source> <log.jsonl> [<sheet.json>]')
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--markdown', type=Path, help='also write the #76 report tables')
    args = parser.parse_args()
    sessions = []
    for spec in args.session:
        if len(spec) not in (2, 3) or spec[0] not in SOURCES:
            parser.error(f'--session takes <source> <log> [<sheet>], with source in {SOURCES}: {spec}')
        source, log = spec[0], spec[1]
        data = json.loads(Path(spec[2]).read_text(encoding='utf-8')) if len(spec) == 3 else {}
        sessions.append((source, session_facts(load_log(log), data)))
    result = report(sessions)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(result, indent=2) + '\n', encoding='utf-8')
    if args.markdown:
        args.markdown.write_text(markdown(result), encoding='utf-8')
    for source, block in result.items():
        print(source, block['sessions'], {name: m['status'] if 'status' in m else m for name, m in block['metrics'].items()})


if __name__ == '__main__':
    main()
