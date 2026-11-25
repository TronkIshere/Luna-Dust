"""Validate every content pack manifest and every canto pack's IDs (ADR-04 part 2).

Checks, each reported as `<code> <file>: <detail>`:
  manifest_format     manifest is not a JSON object with format pack-manifest-v1
  manifest_field      pack/version/requires/deprecated missing or of the wrong type
  pack_name           pack is not [a-z][a-z0-9_]* or two manifests declare the same pack
  pack_version        version is not an integer >= 1
  requires_unknown    requires names a pack that no manifest declares
  requires_version    requires asks for a newer version than the required pack declares
  id_namespace        an "id" in a canto pack data file is not "<pack>:<snake_case>"
  id_duplicate        the same ID appears twice in one pack
  deprecated_id       a deprecated ID or its replacement is not defined in this pack (deprecate, never delete)
  json_invalid        a data file is not valid JSON (or has duplicate keys)

Usage: python scripts/ci/validate_packs.py [content_root]   (default: <repo>/content). Exit 1 on any error.
"""
import json
from pathlib import Path
import re
import sys

ROOT = Path(__file__).resolve().parents[2]
PACK_NAME = re.compile(r'[a-z][a-z0-9_]*')
SNAKE = r'[a-z][a-z0-9_]*'


def _load(path, errors):
    def unique(pairs):
        keys = [k for k, _ in pairs]
        dup = {k for k in keys if keys.count(k) > 1}
        if dup:
            raise ValueError(f'duplicate key {sorted(dup)[0]}')
        return dict(pairs)
    try:
        return json.loads(path.read_text(encoding='utf-8'), object_pairs_hook=unique)
    except (ValueError, UnicodeDecodeError) as e:
        errors.append(f'json_invalid {path}: {e}')
        return None


def _ids(value):
    """Every value of an "id" key, at any depth."""
    if isinstance(value, dict):
        if isinstance(value.get('id'), str):
            yield value['id']
        for v in value.values():
            yield from _ids(v)
    elif isinstance(value, list):
        for v in value:
            yield from _ids(v)


def validate(content_root):
    content_root = Path(content_root)
    errors, packs = [], {}
    manifests = [content_root / 'manifest.json'] + sorted((content_root / 'cantos').glob('*/manifest.json'))
    for path in manifests:
        if not path.is_file():
            errors.append(f'manifest_format {path}: missing')
            continue
        m = _load(path, errors)
        if m is None:
            continue
        if not isinstance(m, dict) or m.get('format') != 'pack-manifest-v1':
            errors.append(f'manifest_format {path}: format must be pack-manifest-v1')
            continue
        bad = [k for k, t in (('pack', str), ('requires', dict), ('deprecated', dict)) if not isinstance(m.get(k), t)]
        if 'version' not in m:
            bad.append('version')
        if bad:
            errors.append(f'manifest_field {path}: missing or wrong type: {", ".join(bad)}')
            continue
        name = m['pack']
        if not PACK_NAME.fullmatch(name) or name in packs:
            errors.append(f'pack_name {path}: {name!r} is invalid or declared twice')
            continue
        v = m['version']
        if type(v) is not int or v < 1:
            errors.append(f'pack_version {path}: {v!r} must be an integer >= 1')
            continue
        packs[name] = (path, m)
    for name, (path, m) in packs.items():
        for req, need in m['requires'].items():
            if req not in packs:
                errors.append(f'requires_unknown {path}: {req!r}')
            elif type(need) is not int or need > packs[req][1]['version']:
                errors.append(f'requires_version {path}: {req} {need!r} > declared {packs[req][1]["version"]}')
        if path.parent == content_root:
            continue  # the core pack predates namespaced IDs (bare prototype IDs stay valid)
        pattern = re.compile(re.escape(name) + ':' + SNAKE)
        seen = set()
        for data in sorted(path.parent.rglob('*.json')):
            if data == path:
                continue
            doc = _load(data, errors)
            for i in _ids(doc) if doc is not None else ():
                if not pattern.fullmatch(i):
                    errors.append(f'id_namespace {data}: {i!r} is not {name}:<snake_case>')
                elif i in seen:
                    errors.append(f'id_duplicate {data}: {i!r}')
                seen.add(i)
        for old, new in m['deprecated'].items():
            # ADR-04 part 2: a deprecated ID stays defined (owned items keep it) and points at a defined replacement.
            if old not in seen or not isinstance(new, str) or new not in seen or new == old:
                errors.append(f'deprecated_id {path}: {old!r} -> {new!r}')
    return packs, errors


def main(argv):
    root = Path(argv[1]) if len(argv) > 1 else ROOT / 'content'
    packs, errors = validate(root)
    for e in errors:
        print(e, file=sys.stderr)
    print(f'{len(packs)} packs ({", ".join(f"{n}={m[1]["version"]}" for n, m in packs.items())}), {len(errors)} errors')
    return 1 if errors else 0


if __name__ == '__main__':
    sys.exit(main(sys.argv))
