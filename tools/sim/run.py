"""Run the simulator in an existing game package and save the authoritative counts."""

import argparse
from hashlib import sha256
import json
import os
from pathlib import Path
from statistics import median
import subprocess


def compare_to_gdd(agent):
    runs = agent['runs']
    endings = agent['endings']
    extracted = endings['full_extraction'] + endings['partial_extraction']
    if sum(endings.values()) != runs or sum(agent['round_histogram'].values()) != agent['fights']:
        raise ValueError(f"Inconsistent authoritative counts for {agent['agent']}")
    extraction = 100 * extracted / runs
    wipe = 100 * endings['party_wipe'] / runs
    deaths = 100 * agent['character_deaths'] / agent['deployed']
    rounds = median(int(rounds) for rounds, fights in agent['round_histogram'].items()
                    for _ in range(fights)) if agent['fights'] else None
    return {
        'extraction_percent': extraction, 'extraction_meets_min_75': extraction >= 75,
        'wipe_percent': wipe, 'wipe_meets_max_3': wipe <= 3,
        'death_percent_per_character_expedition': deaths, 'death_delta_from_3_percentage_points': deaths - 3,
        'median_rounds': rounds, 'median_rounds_in_3_to_4': None if rounds is None else 3 <= rounds <= 4,
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('package', type=Path)
    parser.add_argument('--runs-per-agent', type=int, default=5000)
    parser.add_argument('--first-seed', type=int, default=1)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--representative-trace', type=Path)
    args = parser.parse_args()
    if not 1 <= args.runs_per_agent <= 100_000:
        parser.error('--runs-per-agent must be in 1..100000')

    package = args.package.resolve()
    jar = package / 'rules.jar'
    java = package / 'runtime' / 'bin' / ('java.exe' if os.name == 'nt' else 'java')
    args.output.parent.mkdir(parents=True, exist_ok=True)
    launcher = [str(java), '-XX:-UsePerfData', '-Xmx640m', '-jar', str(jar)]
    command = launcher + ['--simulate', str(package), str(args.runs_per_agent), str(args.first_seed)]
    if args.representative_trace:
        args.representative_trace.parent.mkdir(parents=True, exist_ok=True)
        command.append(str(args.representative_trace.resolve()))
    output = subprocess.check_output(command, text=True, encoding='utf-8')
    report = json.loads(output)
    report['rules_jar_sha256'] = sha256(jar.read_bytes()).hexdigest()
    if len(report['agents']) != 2 or any(agent['runs'] != args.runs_per_agent for agent in report['agents']):
        raise ValueError('Simulator did not complete the requested paired batch')
    for agent in report['agents']:
        agent['gdd_11'] = compare_to_gdd(agent)
    if args.representative_trace:
        subprocess.run(launcher + ['--expedition-replay', str(package), str(args.representative_trace.resolve())],
                       check=True)
    args.output.write_text(json.dumps(report, indent=2, sort_keys=True) + '\n', encoding='utf-8')
    print(f"Saved {sum(row['runs'] for row in report['agents'])} terminal expeditions to {args.output}")


if __name__ == '__main__':
    main()
