"""Canto narrative data: references resolve, every string exists in EN and VI, every planned beat is covered (#109).

Reads each canto pack's data files (content/cantos/<dir>/**/*.json) and its string tables (game/i18n/<pack>.<locale>.json,
which validate_strings.py also checks, and any `strings/<locale>.json` below the pack folder). Errors, as `<code> <where>: <detail>`:
  format    a narrative file (<pack dir>/narrative/*.json) lacks "format": "luna-narrative-v1"
  ref       a reference to a record ID (`<pack>:<snake_case>`) that no pack file and no art roster
            (game/assets/art/*/*_art.json) defines. Narrative files: every reference. Other pack files: the values of
            dialogue, scene, readable, quest, journal and tip (for example triggers.json)
  flag      a FLAG_* named in requires, emits, done_when or sets that no "flags" object of a pack file defines
  string    a string ID (`<pack>:<area>.<name>`) used in pack data is missing from the EN or the VI table
  table     a string table below the pack folder breaks the validate_strings rules or defines an ID twice
  orphan    a narrative string (areas dlg, keeper, bark, read, journal, boss, tip, quest, event, curio, speaker)
            that no pack data file uses
  enum      an unknown expression, temperament or stress tier
  beat      a beat of the planning page (docs/canon/CANTO_<N>_PLAN.md, rows `| Bnn |`) that no narrative record
            covers, or a record naming a beat the page does not have

Usage: python scripts/ci/validate_narrative.py [repo_root]. Exit 1 on any error.
"""
import json
from pathlib import Path
import re
import sys

sys.path.insert(0, str(Path(__file__).resolve().parent))
import validate_strings  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
FORMAT = 'luna-narrative-v1'
AREAS = ('dlg', 'keeper', 'bark', 'read', 'journal', 'boss', 'tip', 'quest', 'event', 'curio', 'speaker')
REF_KEYS = ('dialogue', 'scene', 'readable', 'quest', 'journal', 'tip')
FLAG = re.compile(r'FLAG_[A-Z0-9_]+')
FLAG_KEYS = ('requires', 'emits', 'done_when', 'sets')
STRING = re.compile(r'^[a-z][a-z0-9_]*:[a-z0-9_]+(\.[a-z0-9_]+)+$')
ENUMS = {
    'expression': {'steady', 'strained', 'afraid', 'dying', 'surprised', 'doubtful'},  # D-47
    'temperament': {'fight', 'flight', 'freeze', 'fawn'},  # GDD §7.2
    'tier': {'calm', 'uneasy', 'distressed', 'fraying', 'breaking'},  # GDD §8.2
}
PLANS = {'canto1': 'docs/canon/CANTO_I_PLAN.md'}
BEAT_ROW = re.compile(r'^\| (B\d\d) \|', re.M)


def _walk(value, key=None):
    """(key, value) for every string value at any depth."""
    if isinstance(value, dict):
        for k, v in value.items():
            yield from _walk(v, k)
    elif isinstance(value, list):
        for v in value:
            yield from _walk(v, key)
    elif isinstance(value, str):
        yield key, value


def _keys(value):
    if isinstance(value, dict):
        for k, v in value.items():
            yield k
            yield from _keys(v)
    elif isinstance(value, list):
        for v in value:
            yield from _keys(v)


def _load(path, errors):
    try:
        return json.loads(path.read_text(encoding='utf-8'))
    except (ValueError, UnicodeDecodeError) as e:
        errors.append(f'format {path}: invalid JSON: {e}')
        return None


def validate_pack(root, pack_dir, pack):
    errors = []
    tables, table_files, data = {pack: {}}, set(), {}
    for path in sorted(pack_dir.rglob('strings/*.json')):
        doc, locale = _load(path, errors), path.stem
        table_files.add(path)
        if not isinstance(doc, dict) or doc.get('format') != validate_strings.FORMAT or doc.get('pack') != pack \
                or doc.get('locale') != locale or not isinstance(doc.get('strings'), dict):
            errors.append(f'table {path}: need format {validate_strings.FORMAT}, pack {pack!r}, locale {locale!r}')
            continue
        merged = tables[pack].setdefault(locale, {})
        for i in sorted(set(doc['strings']) & set(merged)):
            errors.append(f'table {path}: {i} defined twice')
        merged.update(doc['strings'])
    if tables[pack]:  # tables in game/i18n are validate_strings.py's
        errors += [f'table {w}: [{c}] {m}' for w, c, m in validate_strings.check_tables(tables, {})]
    client, _ = validate_strings.load_tables(str(root))
    known = {loc: set(tables[pack].get(loc, {})) | {i for t in client.values() for i in t.get(loc, {})}
             for loc in validate_strings.LOCALES}

    for path in sorted(pack_dir.rglob('*.json')):
        if path.name != 'manifest.json' and path not in table_files:
            doc = _load(path, errors)
            if doc is not None:
                data[path] = doc
    defined = {v for doc in data.values() for k, v in _walk(doc) if k == 'id'}
    for art in sorted((root / 'game' / 'assets' / 'art').glob('*/*_art.json')):
        defined |= {k for k in _keys(_load(art, errors) or {}) if k.startswith(pack + ':')}

    narrative_dir = pack_dir / 'narrative'
    record = re.compile(re.escape(pack) + r':[a-z][a-z0-9_]*')
    flags = {f for doc in data.values() if isinstance(doc, dict) and isinstance(doc.get('flags'), dict) for f in doc['flags']}
    used, beats = set(), {}
    for path, doc in data.items():
        is_narrative = narrative_dir in path.parents
        if is_narrative and (not isinstance(doc, dict) or doc.get('format') != FORMAT):
            errors.append(f'format {path}: need "format": "{FORMAT}"')
        for key, value in _walk(doc):
            if STRING.match(value):
                used.add(value)
                for loc in validate_strings.LOCALES:
                    if value not in known[loc]:
                        errors.append(f'string {path}: {value} missing in {loc}')
            elif key != 'id' and (is_narrative or key in REF_KEYS) and record.fullmatch(value) and value not in defined:
                errors.append(f'ref {path}: {key} {value} is not defined')
            elif key in FLAG_KEYS and FLAG.fullmatch(value) and value not in flags:
                errors.append(f'flag {path}: {key} {value} is not defined')
            if key in ENUMS and value not in ENUMS[key]:
                errors.append(f'enum {path}: {key} {value!r} not one of {sorted(ENUMS[key])}')
            if is_narrative and key in ('beat', 'beats'):
                beats.setdefault(value, path)
    pack_strings = set(tables[pack].get('en', {})) | set(client.get(pack, {}).get('en', {}))
    for i in sorted(pack_strings - used):
        if i.split(':', 1)[1].split('.', 1)[0] in AREAS:
            errors.append(f'orphan {pack}: {i} is used by no pack data file')

    plan = PLANS.get(pack)
    if plan and narrative_dir.is_dir():
        planned = set(BEAT_ROW.findall((root / plan).read_text(encoding='utf-8')))
        errors += [f'beat {plan}: {b} has no narrative record' for b in sorted(planned - set(beats))]
        errors += [f'beat {p}: {b} is not a beat of {plan}' for b, p in sorted(beats.items()) if b not in planned]
    return errors, len(pack_strings), len(defined)


def validate(root):
    root, errors, summary = Path(root), [], []
    for manifest in sorted((root / 'content' / 'cantos').glob('*/manifest.json')):
        pack = json.loads(manifest.read_text(encoding='utf-8')).get('pack', '')
        e, strings, ids = validate_pack(root, manifest.parent, pack)
        errors += e
        summary.append(f'{pack}: {ids} IDs, {strings} strings')
    return summary, errors


def main(argv):
    summary, errors = validate(argv[1] if len(argv) > 1 else ROOT)
    for e in errors:
        print('ERROR ' + e)
    print(f'narrative: {"; ".join(summary) or "no canto packs"}; {len(errors)} errors')
    return 1 if errors else 0


if __name__ == '__main__':
    sys.exit(main(sys.argv))
