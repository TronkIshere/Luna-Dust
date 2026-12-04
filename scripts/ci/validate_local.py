"""Local validation: the repository's required checks (GITHUB_WORKFLOW §5.2).

Runs every step, never skips one, and exits 1 if any step fails:
  1. issue-context check (offline)
  2. link-checker unit tests
  3. docs link check
  3b. art assets: validate the inventory and shared palette exports (#292, #327)
  3b2. art specs: scripts/ci/check_art_specs.py, one complete spec entry per mapped content ID (#294)
  3c. string tables: scripts/ci/validate_strings.py (#287)
  3d. content pack manifests and IDs (scripts/ci/validate_packs.py)
  3e. narrative references, EN/VI strings and planned beats (scripts/ci/validate_narrative.py, #109)
  4. Java rules build and golden replay
  5. Backend service build and tests (server/mvnw), local staging up, /actuator/health UP and the Godot
     remote session test against it (Docker, Godot)
  6. Godot foundation tests and release exports (Windows and Linux)
  7. Online end-to-end loop: the export plays three expeditions against staging; the database must match

Godot: set GODOT to the Godot 4.7.2 console binary, or put it on PATH. The Godot export
templates for 4.7.2 must be installed. Paste the full output into the PR as evidence.

--defer-godot (GITHUB_WORKFLOW §5.2 "Godot export deferral"): if Godot 4.7.2 is not installed,
the Godot step is reported BLOCKED instead of FAIL. It is never reported PASS, and a Godot that
is installed but fails still FAILs. Without the flag, a missing Godot is a FAIL.

Usage: python scripts/ci/validate_local.py [--defer-godot] [--godot-only | --java-only | --web-only]
"""
import base64
from hashlib import sha256
import os
from pathlib import Path
import secrets
import shutil
import subprocess
import sys
import tempfile
import time
import urllib.error
import urllib.request

from contract_fixtures import SCHEMA, make_contract_cases
from validate_content import CONTENT, make_validation_cases

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
GODOT_VERSION = '4.7.2'
GODOT_NAMES = (f'Godot_v{GODOT_VERSION}-stable_win64_console.exe', f'Godot_v{GODOT_VERSION}-stable_linux.x86_64', 'godot')
BLOCKED = 'BLOCKED'  # step could not run: a deferred environment dependency is missing
PROJECT = 'game'
EXPORT_DIR = os.path.join(ROOT, 'build', 'godot')
STAGING_HEALTH = 'http://127.0.0.1:18080/actuator/health'  # server/compose.staging.yml


def sh(cmd):
    print('$ ' + ' '.join(cmd), flush=True)
    return subprocess.run(cmd, cwd=ROOT).returncode == 0


def godot_command(cmd, *, retry_import_theme=False):
    print('$ ' + ' '.join(cmd), flush=True)
    result = subprocess.run(cmd, cwd=ROOT, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                            encoding='utf-8', errors='replace', timeout=120)
    print(result.stdout, end='')
    # Godot loads the project theme before importing its textures and fonts on a clean checkout.
    if retry_import_theme and 'ERROR: Error loading custom project theme' in result.stdout:
        return godot_command(cmd)
    return result.returncode == 0 and not any(
        line.startswith(('ERROR:', 'SCRIPT ERROR:')) for line in result.stdout.splitlines())


def find_godot():
    env = os.environ.get('GODOT')
    if env:
        return env if os.path.isfile(env) or shutil.which(env) else None
    return next((p for p in map(shutil.which, GODOT_NAMES) if p), None)


CANTO1_CLASSES = Path(ROOT) / 'content' / 'cantos' / 'canto_01' / 'classes.json'


def java_step():
    server = Path(ROOT) / 'server'
    output = Path(ROOT) / 'build' / 'rules-classes'
    sources = sorted(str(path) for module in ('rules', 'runtime')
                     for path in (server / module / 'src').rglob('*.java'))
    if not sources:
        print(f'No Java rules sources in {server}.')
        return False
    output.mkdir(parents=True, exist_ok=True)
    extended, missing, orphan = make_validation_cases(Path(ROOT) / 'build' / 'content-check')
    validator = [sys.executable, os.path.join('scripts', 'ci', 'validate_content.py')]
    if not sh(validator) or not sh(validator + [str(extended)]):
        return False
    for invalid, expected in [(missing, 'missing skills ID'), (orphan, 'orphan IDs')]:
        result = subprocess.run(validator + [str(invalid)], text=True, capture_output=True, cwd=ROOT)
        if result.returncode != 1 or expected not in result.stderr:
            print(f'Invalid fixture {invalid.name} did not fail with {expected!r}.', result.stderr)
            return False
        print('PASS expected validator rejection:', result.stderr.strip())
    content_tests = [str(path) for path in (CONTENT, extended, missing, orphan)]
    hashes = [sha256(path.read_bytes()).hexdigest() for path in (CONTENT, extended)]
    wire_tests = make_contract_cases(Path(ROOT) / 'build' / 'contract-check')
    simulations = '5000' if '--sim-full' in sys.argv[1:] else '8'
    return (sh(['java', '--version'])
            and sh(['javac', '--add-modules', 'jdk.httpserver', '-d', str(output), *sources])
            and sh(['java', '-cp', str(output), 'lunadust.rules.GoldenReplayTest'])
            and sh(['java', '-cp', str(output), 'lunadust.rules.CombatRulesTest', str(CONTENT)])
            and sh(['java', '-cp', str(output), 'lunadust.rules.RankedBattleTest',
                    str(server / 'rules' / 'src' / 'test' / 'fixtures' / 'ranked-combat-golden.tsv'),
                    str(SCHEMA)])
            and sh(['java', '-cp', str(output), 'lunadust.rules.EnemyAiTest',
                    str(Path(ROOT) / 'content' / 'core' / 'enemy_ai.json')])
            and sh(['java', '-cp', str(output), 'lunadust.rules.CharacterRulesTest',
                    str(Path(ROOT) / 'content' / 'core' / 'characters.json')])
            and sh(['java', '-cp', str(output), 'lunadust.rules.CantoItemsTest', ROOT])
            and sh(['java', '-cp', str(output), 'lunadust.rules.RecruitBalanceTest',
                    str(Path(ROOT) / 'content' / 'core' / 'characters.json')])
            and sh(['java', '-cp', str(output), 'lunadust.rules.RecruitBalanceTest',
                    str(Path(ROOT) / 'content' / 'core' / 'characters.json'), str(CANTO1_CLASSES)])
            and sh(['java', '-cp', str(output), 'lunadust.rules.CantoClassesTest',
                    str(Path(ROOT) / 'content' / 'core' / 'characters.json'), str(CANTO1_CLASSES),
                    str(Path(ROOT) / 'game' / 'assets' / 'art' / 'skills' / 'skill_art.json')])
            and sh(['java', '-cp', str(output), 'lunadust.rules.DungeonGeneratorTest',
                    str(Path(ROOT) / 'content' / 'core' / 'dungeon_chunks.json')])
            and sh(['java', '-cp', str(output), 'lunadust.rules.ExplorationTest',
                    str(server / 'rules' / 'src' / 'test' / 'fixtures' / 'exploration-golden.tsv')])
            and sh(['java', '-cp', str(output), 'lunadust.rules.StressMindTest'])
            and sh(['java', '-cp', str(output), 'lunadust.rules.ExpeditionConsequencesTest'])
            and sh(['java', '-cp', str(output), 'lunadust.content.ContentCatalogTest', *content_tests, *hashes])
            and sh(['java', '-cp', str(output), 'lunadust.wire.WireContractTest', *wire_tests])
            and sh(['java', '-cp', str(output), 'lunadust.runtime.RankedSessionsTest', ROOT])
            and sh(['java', '-cp', str(output), 'lunadust.runtime.ExpeditionSessionsTest', ROOT])
            and sh(['java', '-cp', str(output), 'lunadust.runtime.HostedCoopExpeditionTest', ROOT])
            and sh(['java', '-cp', str(output), 'lunadust.runtime.HostedBountyDuelTest', ROOT])
            and sh(['java', '-cp', str(output), 'lunadust.runtime.SettlementRuntimeTest', ROOT])
            and sh(['java', '-cp', str(output), 'lunadust.runtime.CoreLoopTest', ROOT])
            and sh(['java', '-cp', str(output), 'lunadust.runtime.TierTest', ROOT])
            and sh(['java', '-cp', str(output), 'lunadust.runtime.CantoExpeditionGrammarTest', ROOT])
            and sh(['java', '-cp', str(output), 'lunadust.runtime.DungeonRotationTest', ROOT])
            and sh(['java', '-cp', str(output), 'lunadust.runtime.ProceduralDungeonTest', ROOT])
            and sh(['java', '-cp', str(output), 'lunadust.runtime.MineralDepositsTest', ROOT])
            and sh(['java', '-cp', str(output), 'lunadust.runtime.OssuaryDungeonTest', ROOT])
            and sh(['java', '-cp', str(output), 'lunadust.runtime.CantoEnemiesTest', ROOT,
                    str(Path(ROOT) / 'build' / 'canto-boss-art-wire.json')])
            and sh(['java', '-cp', str(output), 'lunadust.runtime.BossSkillCapture', ROOT,
                    str(Path(ROOT) / 'build' / 'canto-boss-skill-evidence')])
            and sh(['java', '-XX:-UsePerfData', '-Xmx640m', '-cp', str(output),
                    'lunadust.runtime.ExpeditionSimulator', ROOT, simulations, '1']))


def godot_step():
    godot = find_godot()
    if not godot:
        print(f'Godot {GODOT_VERSION} not found: set GODOT or put the Godot console binary on PATH (docs/DEVELOPMENT_ENVIRONMENT.md).')
        return BLOCKED if '--defer-godot' in sys.argv[1:] else False
    out = subprocess.run([godot, '--version'], capture_output=True, text=True).stdout.strip()
    print(f'godot --version: {out}')
    if not out.startswith(f'{GODOT_VERSION}.stable'):
        print(f'Expected Godot {GODOT_VERSION}.stable')
        return False
    if not os.path.isfile(os.path.join(ROOT, PROJECT, 'project.godot')):
        print(f'{PROJECT}/project.godot is missing.')
        return False
    command = [godot, '--headless', '--path', PROJECT]
    if not godot_command(command + ['--import'], retry_import_theme=True):
        return False
    for test in ('foundation_test.gd', 'sprite_frames_test.gd', 'presentation_queue_test.gd',
                 'combat_hud_test.gd', 'exploration_room_test.gd', 'sanctuary_screen_test.gd', 'sanctuary_forge_test.gd', 'quest_board_test.gd', 'quest_board_actions_test.gd', 'guild_profile_form_test.gd', 'onboarding_panel_test.gd', 'i18n_test.gd', 'ui_kit_test.gd', 'environment_test.gd', 'canto_maps_test.gd', 'frontend_test.gd', 'characters_test.gd', 'placeholder_art_test.gd',
                 'ranked_combat_test.gd', 'canto_guest_art_test.gd', 'recruit_combat_art_test.gd', 'combat_status_fx_test.gd', 'shared_sanctuary_test.gd', 'sanctuary_trade_test.gd',
                 'audio_mix_test.gd', 'art_palette_test.gd'):
        if not godot_command(command + ['--script', f'res://tests/{test}']):
            return False
    if not godot_command(command + ['--fixed-fps', '60', '--script', 'res://tests/enemy_combat_actions_test.gd']):
        return False
    extended, _, _ = make_validation_cases(Path(ROOT) / 'build' / 'content-check')
    paths = [CONTENT, extended]
    args = [str(path) for path in paths] + [sha256(path.read_bytes()).hexdigest() for path in paths]
    if not godot_command(command + ['--script', 'res://tests/content_presentation_test.gd', '--', *args]):
        return False
    wire_tests = make_contract_cases(Path(ROOT) / 'build' / 'contract-check')
    if not godot_command(command + ['--script', 'res://tests/wire_contract_test.gd', '--', *wire_tests]):
        return False
    if not godot_command(command + ['--script', 'res://tests/expedition_presentation_test.gd', '--',
                                    wire_tests[0], wire_tests[-1]]):
        return False
    if not godot_command(command + ['--script', 'res://tests/scene_lighting_test.gd', '--', wire_tests[0]]):
        return False
    if '--godot-only' not in sys.argv[1:]:
        cases = str(Path(ROOT) / 'build' / 'canto-boss-art-wire.json')
        if not godot_command(command + ['--script', 'res://tests/canto_boss_art_wire_test.gd', '--', cases, str(SCHEMA)]):
            return False
    if not godot_command(command + ['--script', 'res://tests/stress_presentation_test.gd']):
        return False
    with tempfile.TemporaryDirectory(dir=Path(ROOT) / 'build', prefix='playtest-log-') as temporary:
        if not godot_command(command + ['--script', 'res://tests/playtest_log_test.gd', '--', temporary]):
            return False
    for preset, extension in (('Windows', '.exe'), ('Linux', '.x86_64')):
        directory = os.path.join(EXPORT_DIR, preset.lower())
        os.makedirs(directory, exist_ok=True)
        binary = os.path.join(directory, 'luna-dust' + extension)
        pack = os.path.join(directory, 'luna-dust.pck')
        for artifact in (binary, pack):
            if os.path.isfile(artifact):
                os.remove(artifact)
        if not godot_command(command + ['--export-release', preset, binary]):
            return False
        for artifact in (binary, pack):
            if not (os.path.isfile(artifact) and os.path.getsize(artifact) > 0):
                print(f'Godot did not produce {artifact}. Check the {GODOT_VERSION} export templates.')
                return False
        # Start from empty data folders so files from an earlier layout never ship beside the build.
        for stale in ('content', 'contracts'):
            shutil.rmtree(Path(directory) / stale, ignore_errors=True)
        content_directory = Path(directory) / 'content'
        content_directory.mkdir()
        shutil.copyfile(Path(ROOT) / 'content' / 'manifest.json', content_directory / 'manifest.json')
        shutil.copytree(Path(ROOT) / 'content' / 'core', content_directory / 'core', dirs_exist_ok=True)
        shutil.copytree(Path(ROOT) / 'content' / 'cantos', content_directory / 'cantos', dirs_exist_ok=True)
        schema_directory = Path(directory) / 'contracts' / SCHEMA.parent.name
        schema_directory.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(SCHEMA, schema_directory / 'schema.json')
    return True


def backend_step():
    """Builds and tests the Spring Boot service, then runs local staging and probes its health endpoint."""
    server = os.path.join(ROOT, 'server')
    mvnw = os.path.join(server, 'mvnw.cmd' if os.name == 'nt' else 'mvnw')
    compose = ['docker', 'compose', '-f', os.path.join(server, 'compose.staging.yml')]
    # Throwaway per-run secrets for local staging; never written to disk.
    os.environ.setdefault('LUNA_DB_PASSWORD', secrets.token_urlsafe(24))
    os.environ.setdefault('LUNA_JWT_SECRET', base64.b64encode(secrets.token_bytes(32)).decode())
    os.environ.setdefault('REDGATE_DISABLE_TELEMETRY', 'true')
    if not sh([mvnw, '-B', '-ntp', '-f', os.path.join(server, 'pom.xml'), 'verify']):
        return False
    try:
        if not sh(compose + ['up', '-d', '--build']):
            return False
        deadline = time.monotonic() + 60
        while time.monotonic() < deadline:
            try:
                with urllib.request.urlopen(STAGING_HEALTH, timeout=2) as response:
                    body = response.read().decode('utf-8')
                print(f'GET {STAGING_HEALTH} -> {response.status} {body}')
                return response.status == 200 and '"status":"UP"' in body and remote_session_test()
            except urllib.error.HTTPError as e:  # the service answered, but not healthy (e.g. 503 DOWN)
                print(f'GET {STAGING_HEALTH} -> {e.code} {e.read().decode("utf-8", "replace")}')
                return False
            except OSError:  # not listening yet
                time.sleep(1)
        print(f'Staging health endpoint did not respond within 60 s: {STAGING_HEALTH}')
        return False
    finally:
        sh(compose + ['down', '-v'])



def remote_session_test():
    """The Godot RemoteSession against the running staging service (#92)."""
    godot = find_godot()
    if not godot:
        print(f'Godot {GODOT_VERSION} not found: the remote session test cannot run.')
        return BLOCKED if '--defer-godot' in sys.argv[1:] else False
    os.environ['LUNA_BACKEND_URL'] = STAGING_HEALTH.rsplit('/actuator', 1)[0]
    command = [godot, '--headless', '--path', PROJECT]
    return (godot_command(command + ['--import'], retry_import_theme=True)
            and godot_command(command + ['--script', 'res://tests/remote_session_test.gd']))


def art_step():
    return (sh([sys.executable, os.path.join('scripts', 'ci', 'validate_art.py')])
            and sh([sys.executable, os.path.join('tools', 'art', 'export_palette.py'), '--check']))


def web_step():
    """Browser client (#442, #444): locked install, typecheck, lint, format, unit tests, TeaVM rules build, asset
    export, build, and the golden replays through the compiled rules."""
    npm = shutil.which('npm')
    if not npm:
        print('npm is not installed: the browser client cannot be built.')
        return False
    web = os.path.join(ROOT, 'web-game')
    for cmd in ([npm, 'ci', '--no-audit', '--no-fund'], [npm, 'run', 'check']):
        print('$ ' + ' '.join(cmd[1:] if cmd[0] == npm else cmd), flush=True)
        if subprocess.run(cmd, cwd=web).returncode != 0:
            return False
    return True


def online_step():
    """IP-3 (#93): the Windows or Linux export plays three expeditions online; the database must match the client."""
    if not find_godot():
        print('Godot export is not available: the online loop cannot run.')
        return BLOCKED if '--defer-godot' in sys.argv[1:] else False
    platform = 'windows' if os.name == 'nt' else 'linux'
    return sh([sys.executable, os.path.join('scripts', 'ci', 'validate_online_loop.py'), os.path.join(EXPORT_DIR, platform),
               '--output', os.path.join(ROOT, 'build', 'online-loop')])

STEPS = [
    ('issue-context check (offline)', lambda: sh([sys.executable, os.path.join('scripts', 'planning', 'issue_context.py'), 'check', '--offline'])),
    ('link-checker unit tests', lambda: sh([sys.executable, '-m', 'unittest', 'discover', '-s', os.path.join('scripts', 'ci'), '-p', 'test_*.py'])),
    ('docs link check', lambda: sh([sys.executable, os.path.join('scripts', 'ci', 'check_links.py')])),
    ('art assets and palette exports', art_step),
    ('art specs: one complete entry per content ID (D-50)', lambda: sh([sys.executable, os.path.join('scripts', 'ci', 'check_art_specs.py')])),
    ('EN/VI string tables and hard-coded text scan', lambda: sh([sys.executable, os.path.join('scripts', 'ci', 'validate_strings.py')])),
    ('content pack manifests and IDs', lambda: sh([sys.executable, os.path.join('scripts', 'ci', 'validate_packs.py')])),
    ('narrative references, EN/VI strings and beats', lambda: sh([sys.executable, os.path.join('scripts', 'ci', 'validate_narrative.py')])),
    ('Browser client: npm ci, typecheck, lint, format, tests, rules, build, golden replays', web_step),
    ('Java rules build and golden replay', java_step),
    ('Backend service build, tests and staging health', backend_step),
    ('Godot foundation tests and exports', godot_step),
    ('Online end-to-end loop (exported client + staging)', lambda: online_step()),
]


def run(steps):
    commit = subprocess.run(['git', 'rev-parse', '--short', 'HEAD'], cwd=ROOT, capture_output=True, text=True).stdout.strip()
    print(f'Local validation at commit {commit or "?"} on {time.strftime("%Y-%m-%d %H:%M:%S %z")}')
    results, start = [], time.monotonic()
    for name, step in steps:
        print(f'\n== {name}', flush=True)
        t = time.monotonic()
        try:
            ok = step()
            ok = BLOCKED if ok == BLOCKED else bool(ok)
        except (OSError, subprocess.TimeoutExpired) as e:
            print(f'Could not run: {e}')
            ok = False
        results.append((name, ok, time.monotonic() - t))
    print('\n== Summary')
    for name, ok, secs in results:
        print(f'{ok if ok == BLOCKED else "PASS" if ok else "FAIL"}  {name}  ({secs:.1f} s)')
    print(f'Total: {time.monotonic() - start:.1f} s')
    if any(ok is False for _, ok, _ in results):
        return 1
    if any(ok == BLOCKED for _, ok, _ in results):
        print('Not fully validated: a deferred step is BLOCKED (GITHUB_WORKFLOW §5.2). Record it as BLOCKED, never PASS.')
    return 0


if __name__ == '__main__':
    selected_steps = STEPS
    if '--godot-only' in sys.argv[1:]:
        selected_steps = STEPS[-2:-1]
    elif '--java-only' in sys.argv[1:]:
        selected_steps = STEPS[-4:-3]
    elif '--web-only' in sys.argv[1:]:
        selected_steps = STEPS[-5:-4]
    sys.exit(run(selected_steps))
