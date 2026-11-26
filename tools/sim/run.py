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
    } | first_death(agent) | class_deaths(agent)


def class_deaths(agent):
    """#105: deaths per character-expedition for each class in the party (single runs only)."""
    if 'party' not in agent:
        return {}
    seats = {role: agent['party'].count(role) * agent['runs'] for role in agent['party']}
    return {'death_percent_by_class': {role: 100 * agent['deaths_by_role'].get(role, 0) / seats[role]
                                       for role in sorted(seats)}}


def first_death(agent):
    """GDD §11: a company's first permanent death usually falls in expedition 3-8 (campaign runs only)."""
    if 'first_death_expedition' not in agent:
        return {}
    histogram = agent['first_death_expedition']
    companies = sum(histogram.values())
    within = sum(count for index, count in histogram.items() if index != 'none' and 3 <= int(index) <= 8)
    return {'companies_without_a_death': histogram.get('none', 0),
            'first_death_in_3_to_8_percent': 100 * within / companies}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('package', type=Path)
    parser.add_argument('--runs-per-agent', type=int, default=5000)
    parser.add_argument('--first-seed', type=int, default=1)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--representative-trace', type=Path)
    parser.add_argument('--companies', type=int, help='campaign mode: persistent companies per agent')
    parser.add_argument('--expeditions-per-company', type=int, default=10)
    parser.add_argument('--party', help='comma-separated party roles in rank order (#105), e.g. '
                                        'knight,rogue,priestess,dustreader; single runs only')
    parser.add_argument('--classes', help='class content relative to the package, e.g. '
                                          'content/cantos/canto_01/classes.json (#105)')
    parser.add_argument('--tier', choices=['easy', 'medium', 'hard', 'hell'],
                        help='difficulty tier (#235). Single runs default to Easy; campaigns default to the lowest tier '
                             'no party member refuses')
    args = parser.parse_args()
    if not 1 <= args.runs_per_agent <= 100_000:
        parser.error('--runs-per-agent must be in 1..100000')

    package = args.package.resolve()
    jar = package / 'rules.jar'
    java = package / 'runtime' / 'bin' / ('java.exe' if os.name == 'nt' else 'java')
    args.output.parent.mkdir(parents=True, exist_ok=True)
    properties = [f'-Dlunadust.{name}={value}' for name, value in
                  (('tier', args.tier), ('party', args.party), ('classes', args.classes)) if value]
    launcher = [str(java), '-XX:-UsePerfData', '-Xmx640m', *properties, '-jar', str(jar)]
    command = launcher + ['--simulate', str(package), str(args.runs_per_agent), str(args.first_seed)]
    expected_runs = args.runs_per_agent
    if args.companies:
        expected_runs = args.companies * args.expeditions_per_company
        command = launcher + ['--campaign', str(package), str(args.companies), str(args.expeditions_per_company),
                              str(args.first_seed)]
    if args.representative_trace:
        args.representative_trace.parent.mkdir(parents=True, exist_ok=True)
        command.append(str(args.representative_trace.resolve()))
    output = subprocess.check_output(command, text=True, encoding='utf-8')
    report = json.loads(output)
    report['rules_jar_sha256'] = sha256(jar.read_bytes()).hexdigest()
    if len(report['agents']) != 2 or any(agent['runs'] != expected_runs for agent in report['agents']):
        raise ValueError('Simulator did not complete the requested paired batch')
    for agent in report['agents']:
        if not args.companies:
            agent['party'] = report['party']
        agent['gdd_11'] = compare_to_gdd(agent)
    if args.representative_trace:
        subprocess.run(launcher + ['--expedition-replay', str(package), str(args.representative_trace.resolve())],
                       check=True)
    args.output.write_text(json.dumps(report, indent=2, sort_keys=True) + '\n', encoding='utf-8')
    print(f"Saved {sum(row['runs'] for row in report['agents'])} terminal expeditions to {args.output}")


if __name__ == '__main__':
    main()
