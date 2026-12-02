"""Build all Canto I art from source with one command (#292 P6-ART-00, spec §5.6).

    python tools/art/build.py

1. Renders every art/src/**/*.px.js with the vendored pxl (tools/art/pxl, Node >= 22.18) into art/build/ (not committed).
2. Copies each output that art/assets.json lists (its "source") to its committed game or evidence path.
3. Runs the art validator (scripts/ci/validate_art.py) on the result. Exit 1 if any step fails.
4. Writes the UI kit's Godot theme (tools/art/ui_theme.py -> game/assets/ui/ui_kit_theme.tres).
"""
import glob
import json
import os
import shutil
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
PXL = os.path.join(ROOT, 'tools', 'art', 'pxl', 'bin', 'pxl.js')
sys.path.insert(0, os.path.join(ROOT, 'scripts', 'ci'))
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import validate_art  # noqa: E402
import ui_theme  # noqa: E402


def main():
    sources = sorted(glob.glob(os.path.join(ROOT, 'art', 'src', '**', '*.px.js'), recursive=True))
    for src in sources:
        rel = os.path.relpath(os.path.dirname(src), os.path.join(ROOT, 'art', 'src'))
        out = os.path.join(ROOT, 'art', 'build', rel)
        r = subprocess.run(['node', PXL, 'build', src, '--out', out, '--no-preview'], capture_output=True, text=True)
        if r.returncode or 'error:' in r.stdout + r.stderr:
            print(r.stdout + r.stderr)
            print('FAIL pxl build ' + os.path.relpath(src, ROOT))
            return 1
        print('built ' + os.path.relpath(src, ROOT))
    manifest = json.load(open(os.path.join(ROOT, 'art', 'assets.json'), encoding='utf-8'))
    for asset in manifest['assets']:
        for key, dest in (('source', asset['path']), ('source_json', asset.get('json'))):
            if asset.get(key):
                os.makedirs(os.path.dirname(os.path.join(ROOT, dest)), exist_ok=True)
                shutil.copyfile(os.path.join(ROOT, asset[key]), os.path.join(ROOT, dest))
    checked, errors = validate_art.validate(ROOT)
    for path, code, msg in errors:
        print('ERROR %s [%s] %s' % (path, code, msg))
    print('art: %d sources built, %d assets checked, %d errors' % (len(sources), checked, len(errors)))
    if errors:
        return 1
    ui_theme.main()
    return 0


if __name__ == '__main__':
    sys.exit(main())
