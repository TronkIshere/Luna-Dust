"""EN/VI string tables and hard-coded text scan (#287 P6-LOC-01, D-42). Stdlib only.

Checks game/i18n/<pack>.<locale>.json (format luna-strings-v1) and the client source:
  format        wrong format, pack or locale field
  id            an ID outside the conventions: client `ui.<screen>.<name>`, content `<pack>:<area>.<name>`
  parity        an ID present in one language and missing from the other
  empty         an empty string
  placeholder   EN and VI use different %s/%d placeholders
  title         a string whose English contains "Luna Dust" without it verbatim in Vietnamese (the title is never translated)
  box           a client string without an overflow box in game/i18n/<pack>.boxes.json
  hardcoded     a player-facing literal assigned to text, tooltip_text or placeholder_text in game/src or game/scenes
                (QA drivers excluded) instead of a string ID

Usage: python scripts/ci/validate_strings.py [repo_root]. Exit 1 on any error.
"""
import glob
import io
import json
import os
import re
import sys

FORMAT = 'luna-strings-v1'
LOCALES = ('en', 'vi')
TITLE = 'Luna Dust'
ID = re.compile(r'^(ui\.[a-z0-9_]+(\.[a-z0-9_]+)+|[a-z][a-z0-9_]*:[a-z0-9_]+(\.[a-z0-9_]+)*)$')
PLACEHOLDER = re.compile(r'%[-0-9.]*[sdif%]')
ASSIGN = re.compile(r'\b(text|tooltip_text|placeholder_text)\s*=\s*"((?:[^"\\]|\\.)*)"')
ALLOWED = {TITLE, 'English', 'Tiếng Việt'}


def load_tables(root):
    """Return ({pack: {locale: {id: text}}}, errors)."""
    tables, errors = {}, []
    for path in sorted(glob.glob(os.path.join(root, 'game', 'i18n', '*.*.json'))):
        name = os.path.basename(path)
        if name.endswith('.boxes.json'):
            continue
        pack, locale = name[:-5].split('.', 1)
        try:
            data = json.load(io.open(path, encoding='utf-8'))
        except ValueError as e:
            errors.append((name, 'format', 'invalid JSON: %s' % e))
            continue
        if data.get('format') != FORMAT or data.get('pack') != pack or data.get('locale') != locale \
                or locale not in LOCALES or not isinstance(data.get('strings'), dict):
            errors.append((name, 'format', 'need format %s, pack %r, locale %r (one of %s) and a strings object'
                           % (FORMAT, pack, locale, '/'.join(LOCALES))))
            continue
        tables.setdefault(pack, {})[locale] = data['strings']
    return tables, errors


def check_tables(tables, boxes):
    errors = []
    for pack, by_locale in sorted(tables.items()):
        for locale in LOCALES:
            if locale not in by_locale:
                errors.append((pack, 'parity', 'no %s table' % locale))
        en, vi = by_locale.get('en', {}), by_locale.get('vi', {})
        for i in sorted(set(en) | set(vi)):
            where = '%s %s' % (pack, i)
            if not ID.match(i) or (pack == 'ui') != i.startswith('ui.') or (pack != 'ui' and not i.startswith(pack + ':')):
                errors.append((where, 'id', 'not a %s ID' % ('ui.<screen>.<name>' if pack == 'ui' else pack + ':<area>.<name>')))
            if (i in en) != (i in vi):
                errors.append((where, 'parity', 'missing in %s' % ('vi' if i in en else 'en')))
                continue
            if not str(en[i]).strip() or not str(vi[i]).strip():
                errors.append((where, 'empty', 'empty string'))
            if sorted(PLACEHOLDER.findall(str(en[i]))) != sorted(PLACEHOLDER.findall(str(vi[i]))):
                errors.append((where, 'placeholder', 'EN %s vs VI %s' % (PLACEHOLDER.findall(str(en[i])), PLACEHOLDER.findall(str(vi[i])))))
            if TITLE in str(en[i]) and TITLE not in str(vi[i]):
                errors.append((where, 'title', '"Luna Dust" must stay untranslated'))
            if pack == 'ui' and i not in boxes:
                errors.append((where, 'box', 'no overflow box in ui.boxes.json'))
    return errors


def scan_source(root):
    """Player-facing literals that are not string IDs."""
    errors = []
    files = glob.glob(os.path.join(root, 'game', 'src', '**', '*.gd'), recursive=True) \
        + glob.glob(os.path.join(root, 'game', 'scenes', '**', '*.tscn'), recursive=True)
    for path in sorted(files):
        rel = os.path.relpath(path, root).replace(os.sep, '/')
        if rel.startswith('game/src/qa/'):
            continue
        for n, line in enumerate(io.open(path, encoding='utf-8'), 1):
            if line.lstrip().startswith('#'):
                continue
            for field, value in ASSIGN.findall(line):
                if value in ALLOWED or ID.match(value) or not re.search(r'[A-Za-z]{2,}', value):
                    continue
                errors.append(('%s:%d' % (rel, n), 'hardcoded', '%s = "%s"' % (field, value)))
    return errors


def validate(root):
    tables, errors = load_tables(root)
    boxes_path = os.path.join(root, 'game', 'i18n', 'ui.boxes.json')
    boxes = json.load(io.open(boxes_path, encoding='utf-8')).get('boxes', {}) if os.path.exists(boxes_path) else {}
    if 'ui' not in tables:
        errors.append(('game/i18n', 'format', 'no ui.en.json / ui.vi.json'))
    return tables, errors + check_tables(tables, boxes) + scan_source(root)


def main(argv):
    root = argv[1] if len(argv) > 1 else os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
    tables, errors = validate(root)
    for where, code, msg in errors:
        print('ERROR %s [%s] %s' % (where, code, msg))
    count = sum(len(t.get('en', {})) for t in tables.values())
    print('strings: %d IDs in %d packs, %d errors' % (count, len(tables), len(errors)))
    return 1 if errors else 0


if __name__ == '__main__':
    sys.exit(main(sys.argv))
