"""Exercise the four Canto I routes through the exported Godot client and bundled Java."""
import argparse
import json
import os
from pathlib import Path

from package_local import BINARY, WINDOWS, WORKSPACE
from validate_ranked_combat import run


BOSSES = {
    'root_mother': 'boss_ossuary_well',
    'moonwatch_beast': 'boss_moonwatch',
    'tide_eye_matriarch': 'boss_tide_matriarch',
    'tidewarden': 'boss_tidewarden_grotto',
}


def play(package, output, boss, render, layout_version):
    directory = output / boss
    directory.mkdir(parents=True, exist_ok=True)
    fixture = directory / 'case.json'
    fixture.write_text(json.dumps({'boss': f'canto1:{boss}', 'record': str(directory) if render else '',
                                   'layout_version': layout_version}),
                       encoding='utf-8')
    log = directory / 'game.log'
    log.unlink(missing_ok=True)
    env = {key: value for key, value in os.environ.items() if key not in {'GODOT', 'JAVA_HOME', 'JDK_HOME'}}
    env.update(PATH=str(package), LUNADUST_TEST_SEED='11', LUNADUST_TEST_TRACE=str(directory / 'trace.json'))
    if layout_version > 1:
        env['JDK_JAVA_OPTIONS'] = f'-Dlunadust.review.cantoLayout={layout_version}'
    env.update({key: str(directory) for key in ('TEMP', 'TMP', 'TMPDIR')})
    if not WINDOWS:
        env.update({f'XDG_{kind}_HOME': str(directory / kind.lower()) for kind in ('DATA', 'CACHE', 'CONFIG')})
    command = [str(package / BINARY)]
    if not render:
        command.append('--headless')
    game = run([*command, '--log-file', str(log), '--', f'--p3-expedition-test={fixture}'], package, env, 180)
    recording = log.read_text(encoding='utf-8') if log.exists() else game.stdout
    expected = f'CANTO BOSS PASS canto1:{boss} map=1.25x arena={BOSSES[boss]} combat=2x phase_frames=6'
    if game.returncode or 'ERROR:' in recording or 'P3 EXPEDITION FAIL' in recording or expected not in recording:
        raise RuntimeError(f'{boss}: packaged Canto I route failed ({game.returncode}).\n{recording}\n{game.stdout}')
    captures = ['map', 'combat', 'phase', 'phase-stage']
    if layout_version == 4:
        captures += ['approach', 'landmark', 'aftermath', 'extraction']
    if render and any(not (directory / f'{stage}.png').is_file() for stage in captures):
        raise RuntimeError(f'{boss}: missing one or more Godot captures')
    print(expected, flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('package', type=Path)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--boss', choices=BOSSES)
    parser.add_argument('--render', action='store_true')
    parser.add_argument('--world-review', action='store_true', help='Use the opt-in Canto I v2 layout grammar.')
    parser.add_argument('--layout-version', type=int, choices=(1, 3, 4), help='Choose the authority layout (hosted uses 4).')
    args = parser.parse_args()
    root = (WORKSPACE / 'build').resolve()
    package, output = args.package.resolve(), args.output.resolve()
    if not package.is_relative_to(root) or not output.is_relative_to(root):
        parser.error('Package and evidence must stay under the workspace build directory.')
    for boss in (args.boss,) if args.boss else BOSSES:
        play(package, output, boss, args.render, args.layout_version or (3 if args.world_review else 1))


if __name__ == '__main__':
    main()
