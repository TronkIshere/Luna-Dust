"""Phase 6 art spec check (D-50; #294, #295, #297): every content ID in a placeholder mapping has exactly one
complete entry in its spec under docs/art/specs/, and the spec names no ID the mapping lacks.

A spec entry is a `### `canto1:<id>`` heading followed by a `| Field | Value |` table. Every required field
must be present and filled (not empty, "-", "—", "TBD" or "TODO").

Usage: python scripts/ci/check_art_specs.py [repo_root]. Exit 1 on any error. Stdlib only.
"""
import io
import json
import os
import re
import sys

# (spec, mapping, mapping key, required fields)
SPECS = [
    ('docs/art/specs/skills.md', 'game/assets/art/skills/skill_art.json', 'skills',
     ['Name (EN / VI)', 'Owner', 'Ranks', 'Effect', 'Type', 'Placeholder', 'Icon subject', 'Icon silhouette', 'Icon colours', 'Icon sheet cell',
      'Key frames', 'Timing', 'VFX shape', 'VFX motion', 'VFX colour', 'Runtime light', 'VFX library', 'Generation group', 'Sources']),
    ('docs/art/specs/enemies.md', 'game/assets/art/enemies/enemy_art.json', 'enemies',
     ['Name (EN / VI)', 'Kind', 'Region', 'Archetype', 'Ranks and size', 'Silhouette', 'Identity colours', 'Signature', 'Materials',
      'Poses', 'Motion', 'Phases', 'Map sprite', 'Placeholder', 'Reference', 'Generation group', 'Sources']),
    ('docs/art/specs/items.md', 'game/assets/art/items/item_art.json', 'items',
     ['Name (EN / VI)', 'Slot', 'Lore ID', 'Effect', 'Subject', 'Silhouette', 'Materials', 'Colours', 'Rarity treatment',
      'Inspect view (3×)', 'Sheet cell', 'Placeholder', 'Generation group', 'Sources']),
]
HEADING = re.compile(r'^### `(canto1:[a-z0-9_]+)`\s*$')
ROW = re.compile(r'^\|\s*([^|]+?)\s*\|\s*(.*?)\s*\|\s*$')
EMPTY = {'', '-', '—', 'tbd', 'todo'}


def parse(text):
    """Return ({id: {field: value}}, [duplicate ids]) from a spec's markdown."""
    entries, dupes, current = {}, [], None
    for line in text.splitlines():
        m = HEADING.match(line)
        if m:
            current = m.group(1)
            if current in entries:
                dupes.append(current)
            entries[current] = {}
        elif line.startswith('#'):
            current = None
        elif current:
            r = ROW.match(line)
            if r and r.group(1) not in ('Field', '---'):
                entries[current][r.group(1)] = r.group(2)
    return entries, dupes


def check(root, spec, mapping, key, fields):
    errors = []
    try:
        text = io.open(os.path.join(root, spec), encoding='utf-8').read()
        ids = set(json.load(io.open(os.path.join(root, mapping), encoding='utf-8'))[key])
    except (OSError, ValueError, KeyError) as e:
        return 0, ['%s: cannot read (%s)' % (spec, e)]
    entries, dupes = parse(text)
    errors += ['%s: %s has more than one entry' % (spec, i) for i in dupes]
    errors += ['%s: %s is in %s but has no entry' % (spec, i, mapping) for i in sorted(ids - set(entries))]
    errors += ['%s: %s has an entry but is not in %s' % (spec, i, mapping) for i in sorted(set(entries) - ids)]
    for i, row in sorted(entries.items()):
        for f in fields:
            if row.get(f, '').strip().lower() in EMPTY:
                errors.append('%s: %s field "%s" is missing or empty' % (spec, i, f))
    return len(entries), errors


def main(argv):
    root = argv[1] if len(argv) > 1 else os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
    failed = False
    for spec, mapping, key, fields in SPECS:
        count, errors = check(root, spec, mapping, key, fields)
        for e in errors:
            print('ERROR ' + e)
        failed |= bool(errors)
        print('%s: %d entries, %d fields each, %d errors' % (spec, count, len(fields), len(errors)))
    return 1 if failed else 0


if __name__ == '__main__':
    sys.exit(main(sys.argv))
