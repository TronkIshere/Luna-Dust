"""Repository layout and naming check (docs/REPOSITORY_LAYOUT.md).

Checks every tracked path:
  top-level   a top-level folder that is not in TOP_LEVEL
  marker      a phase, issue or iteration marker (phase65, p3, v2, d54, _v4) in a code, content or contract name
  snake_case  a Godot script, scene, test or string table that is not snake_case
  asset-case  an asset name with upper case or spaces (licence and notes files excepted)

Usage: python scripts/ci/check_layout.py [repo_root]. Exit 1 on any error. Stdlib only.
"""

import re
import subprocess
import sys
from pathlib import Path

TOP_LEVEL = {'.claude', '.github', 'art', 'content', 'contracts', 'docs', 'game', 'landing-page', 'old_files', 'scripts', 'server', 'tools', 'web-game'}
MARKER_ROOTS = ('game/', 'server/', 'content/', 'contracts/', 'tools/', 'scripts/')
MARKER = re.compile(r'(?:^|[_\-.])(?:phase\d+|p\d{1,2}|v\d+|d\d{2})(?:[_\-.]|$)', re.IGNORECASE)
# The only places a version or ID with such a shape is the real name (docs/REPOSITORY_LAYOUT.md §3.2).
ALLOWED = [
    re.compile(r'^server/service/src/main/resources/db/migration/V\d+__[a-z0-9_]+\.sql$'),
    re.compile(r'^contracts/[a-z0-9-]+/v\d+(\.md$|/)'),
    re.compile(r'^content/cantos/canto_\d\d/expedition_grammar_v\d+\.json$'),
    re.compile(r'^game/assets/art/items/forge/v\d+\.png(\.import)?$'),
]
SNAKE_ROOTS = ('game/src/', 'game/scenes/', 'game/tests/', 'game/i18n/')
SNAKE = re.compile(r'[a-z0-9_]+(\.[a-z0-9_]+)*')
ASSET_EXEMPT = ('.md', '.txt')


def errors(paths):
    found = []
    for path in paths:
        top = path.split('/', 1)[0]
        if '/' in path and top not in TOP_LEVEL:
            found.append(('top-level', path))
        if path.startswith(MARKER_ROOTS) and not any(rule.search(path) for rule in ALLOWED):
            if any(MARKER.search(part) for part in path.split('/')):
                found.append(('marker', path))
        if path.startswith(SNAKE_ROOTS) and not all(SNAKE.fullmatch(part) for part in path.split('/')[1:]):
            found.append(('snake_case', path))
        if path.startswith('game/assets/') and not path.endswith(ASSET_EXEMPT) \
                and re.search(r'[A-Z ]', path):
            found.append(('asset-case', path))
    return found


def tracked(root):
    output = subprocess.run(['git', 'ls-files'], cwd=root, capture_output=True, text=True, check=True).stdout
    return output.splitlines()


def main(argv):
    root = Path(argv[1]) if len(argv) > 1 else Path(__file__).resolve().parents[2]
    paths = tracked(root)
    found = errors(paths)
    for rule, path in found:
        print(f'{rule:11} {path}')
    print(f'paths: {len(paths)} · errors: {len(found)} (rules: docs/REPOSITORY_LAYOUT.md)')
    return 1 if found else 0


if __name__ == '__main__':
    sys.exit(main(sys.argv))
