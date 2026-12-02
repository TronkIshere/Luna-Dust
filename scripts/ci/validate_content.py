"""Validate the P2 data pack's schema and references without a runtime dependency."""

import argparse
from collections import deque
from copy import deepcopy
import json
from pathlib import Path
import re
import sys

ROOT = Path(__file__).resolve().parents[2]
SCHEMA = ROOT / 'content' / 'schemas' / 'catalog.schema.json'
CONTENT = ROOT / 'content' / 'core' / 'catalog.json'


def unique_object(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise ValueError(f'duplicate key {key}')
        result[key] = value
    return result


def shape(value, rule, definitions, path):
    if '$ref' in rule:
        shape(value, definitions[rule['$ref'].rsplit('/', 1)[1]], definitions, path)
        return
    types = {'object': dict, 'array': list, 'integer': int, 'string': str}
    kind = rule.get('type')
    if kind and type(value) is not types[kind]:
        raise ValueError(f'{path}: expected {kind}')
    if ('const' in rule and value != rule['const']) or ('enum' in rule and value not in rule['enum']):
        raise ValueError(f'{path}: invalid value {value!r}')
    if 'pattern' in rule and re.fullmatch(rule['pattern'], value) is None:
        raise ValueError(f'{path}: invalid ID {value!r}')
    if 'minimum' in rule and not rule['minimum'] <= value <= rule['maximum']:
        raise ValueError(f'{path}: outside allowed integer range')
    if kind == 'object':
        properties = rule.get('properties', {})
        for required in rule.get('required', []):
            if required not in value:
                raise ValueError(f'{path}: missing field {required}')
        for key, child in value.items():
            if 'propertyNames' in rule:
                shape(key, rule['propertyNames'], definitions, f'{path} key')
            child_rule = properties.get(key, rule['additionalProperties'])
            if child_rule is False:
                raise ValueError(f'{path}: unexpected field {key}')
            shape(child, child_rule, definitions, f'{path}.{key}')
    if kind == 'array':
        for index, child in enumerate(value):
            shape(child, rule['items'], definitions, f'{path}[{index}]')
        if rule.get('uniqueItems') and len(value) != len(set(value)):
            raise ValueError(f'{path}: repeated ID')


def validate(content, schema):
    shape(content, schema, schema['$defs'], 'slice')
    used = {key: set() for key in ('characters', 'enemies', 'skills', 'statuses', 'rooms')}

    def resolve(category, reference, source):
        if reference not in content[category]:
            raise ValueError(f'{source}: missing {category} ID {reference!r}')
        used[category].add(reference)

    resolve('characters', content['party_member'], 'party_member')
    resolve('rooms', content['entry_room'], 'entry_room')
    pending = deque([content['entry_room']])
    while pending:
        room_id = pending.popleft()
        room = content['rooms'][room_id]
        for enemy in room['enemy_ids']:
            resolve('enemies', enemy, room_id)
        for destination in room['exits'].values():
            if destination not in used['rooms']:
                resolve('rooms', destination, room_id)
                pending.append(destination)
    for kind in ('characters', 'enemies'):
        for ident, unit in content[kind].items():
            if unit['damage_min'] > unit['damage_max']:
                raise ValueError(f'{ident}: damage_min exceeds damage_max')
            if not unit['skill_ids']:
                raise ValueError(f'{ident}: unit has no skills')
            for skill in unit['skill_ids']:
                resolve('skills', skill, ident)
    for ident, skill in content['skills'].items():
        for status in skill['status_ids']:
            resolve('statuses', status, ident)
    for category, ids in used.items():
        orphaned = sorted(content[category].keys() - ids)
        if orphaned:
            raise ValueError(f'{category}: orphan IDs {", ".join(orphaned)}')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('path', type=Path, nargs='?', default=CONTENT)
    args = parser.parse_args()
    try:
        schema = json.loads(SCHEMA.read_text(encoding='utf-8'))
        content = json.loads(args.path.read_text(encoding='utf-8'), object_pairs_hook=unique_object)
        validate(content, schema)
    except (OSError, ValueError) as error:
        print(f'Invalid content: {error}', file=sys.stderr)
        return 1
    print(f'PASS content schema and references ({args.path.name})')
    return 0


def make_validation_cases(directory):
    directory.mkdir(parents=True, exist_ok=True)
    base = json.loads(CONTENT.read_text(encoding='utf-8'), object_pairs_hook=unique_object)
    extension = deepcopy(base)
    extension['skills']['data_strike'] = deepcopy(base['skills']['claw'])
    extension['skills']['data_strike']['damage_percent'] = 85
    extension['enemies']['data_foe'] = deepcopy(base['enemies']['foe'])
    extension['enemies']['data_foe']['skill_ids'] = ['data_strike']
    extension['rooms']['crypt']['enemy_ids'].append('data_foe')
    missing = deepcopy(extension)
    missing['enemies']['data_foe']['skill_ids'] = ['unknown_skill']
    orphan = deepcopy(extension)
    orphan['rooms']['crypt']['enemy_ids'].remove('data_foe')
    paths = []
    for name, content in [('extended', extension), ('missing', missing), ('orphan', orphan)]:
        path = directory / f'{name}.json'
        path.write_text(json.dumps(content, indent=2) + '\n', encoding='utf-8', newline='\n')
        paths.append(path)
    return paths


if __name__ == '__main__':
    sys.exit(main())
