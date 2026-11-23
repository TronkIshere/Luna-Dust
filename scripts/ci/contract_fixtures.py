"""Shared request and response fixtures for the Java and Godot contract checks."""

from copy import deepcopy
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SCHEMAS = [ROOT / 'contracts' / version / 'schema.json' for version in ('v0', 'v1')]


def contract_cases():
    versions = {'contract': 'v0', 'rules': 'p2', 'content': 'p2'}
    base = {'request_id': 'request-1', 'session_id': 'expedition-1', 'versions': versions}
    exploration = {'type': 'exploration', 'room_id': 'gate', 'exits': ['east'], 'encounters': []}
    player = {'id': 'scout', 'side': 'party', 'hp': 18, 'max_hp': 18, 'stress': 0,
              'last_breath': False, 'dead': False, 'statuses': []}
    combat = {'type': 'combat', 'round': 1, 'frame': 'normal', 'active_actor_id': 'scout',
              'turn_order': ['scout', 'foe'], 'combatants': [player],
              'intents': [{'enemy_id': 'foe', 'intent_type': 'attack', 'skill_id': 'claw', 'target_id': 'scout'}],
              'actions': [{'skill_id': 'strike', 'target_ids': ['foe']}]}

    cases = []

    def check(name, value, v0, v1):
        cases.append({'name': name, 'value': value, 'v0': v0, 'v1': v1})

    def new_version(value):
        versioned = deepcopy(value)
        versioned['versions']['contract'] = 'v1'
        if versioned.get('view', {}).get('type') in ('exploration', 'combat'):
            versioned['view']['light'] = 92
        return versioned

    def both(name, payload):
        check(f'{name}/v0', payload, True, False)
        check(f'{name}/v1', new_version(payload), False, True)

    commands = {
        'start_run': {'scenario_id': 'slice'},
        'move': {'exit_id': 'east'},
        'engage': {'encounter_id': 'crypt_foe'},
        'use_skill': {'skill_id': 'strike', 'target_id': 'foe'},
        'pass_turn': {},
    }
    for name, fields in commands.items():
        both(name, {**base, 'type': 'command_request', 'expected_revision': 0,
                    'idempotency_key': 'move-1', 'command': {'type': name, **fields}})

    both('get_view', {**base, 'type': 'query_request', 'query': {'type': 'get_view'}})
    both('preview', {**base, 'type': 'query_request',
                     'query': {'type': 'preview', 'skill_id': 'strike', 'target_id': 'foe'}})
    both('preview_result', {**base, 'type': 'preview_result', 'revision': 1,
                            'preview': {'frame': 'normal', 'skill_id': 'strike', 'target_id': 'foe', 'hit_percent': 78}})
    both('hidden_preview', {**base, 'type': 'preview_result', 'revision': 1,
                            'preview': {'frame': 'fractured', 'skill_id': 'strike', 'target_id': 'foe'}})
    view_result = {**base, 'type': 'view_result', 'revision': 2, 'view': exploration}
    both('exploration_view', view_result)
    both('combat_view', {**view_result, 'view': combat})
    both('complete_view', {**view_result, 'view': {'type': 'complete', 'outcome': 'victory'}})

    events = {
        'run_started': {'room_id': 'gate'},
        'room_entered': {'room_id': 'hall'},
        'battle_started': {'encounter_id': 'crypt_foe'},
        'round_started': {'round': 1},
        'turn_started': {'actor_id': 'scout'},
        'turn_skipped': {'actor_id': 'scout'},
        'action_resolved': {'actor_id': 'scout', 'target_id': 'foe', 'skill_id': 'strike',
                            'result': 'critical', 'hp_delta': -7},
        'hp_changed': {'unit_id': 'foe', 'hp': 0},
        'last_breath': {'unit_id': 'foe'},
        'unit_died': {'unit_id': 'foe'},
        'round_ended': {'round': 1},
        'battle_ended': {'outcome': 'victory'},
        'run_ended': {'outcome': 'victory'},
    }
    for name, fields in events.items():
        result = {**view_result, 'type': 'command_result', 'events': [{'type': name, **fields}]}
        both(name, result)
    check('versionless_contract_error', {'type': 'error', 'request_id': 'request-1',
                                       'error': {'code': 'invalid_command', 'retryable': False}}, True, True)

    missing_light = new_version(view_result)
    del missing_light['view']['light']
    check('old producer with new version label', missing_light, False, False)
    extra_light = deepcopy(view_result)
    extra_light['view']['light'] = 92
    check('new producer with old version label', extra_light, False, False)
    bad_light = new_version(view_result)
    bad_light['view']['light'] = 101
    check('out-of-range projected light', bad_light, False, False)
    fractional_light = new_version(view_result)
    fractional_light['view']['light'] = '3.5'
    check('wrong type of projected light', fractional_light, False, False)
    hidden_seed = new_version(view_result)
    hidden_seed['view']['seed'] = 22
    check('unprojected authority seed', hidden_seed, False, False)
    check('bad request ID', {**view_result, 'request_id': 'bad id'}, False, False)
    check('wrong discriminator type', {**view_result, 'type': 10}, False, False)
    return cases


def make_contract_cases(directory):
    directory.mkdir(parents=True, exist_ok=True)
    fixture = directory / 'cases.json'
    fixture.write_text(json.dumps(contract_cases(), indent=2) + '\n', encoding='utf-8')
    return [str(fixture), *(str(schema) for schema in SCHEMAS)]
