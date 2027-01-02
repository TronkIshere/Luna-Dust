"""Shared request and response fixtures for the Java and Godot contract checks.

Each case records whether the current wire contract (v2) accepts it. Payloads tagged with the retired
v0 or v1 contract versions stay in the set as cases that v2 must reject.
"""

from copy import deepcopy
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SCHEMA = ROOT / 'contracts' / 'wire' / 'schema.json'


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

    def check(name, value, v0, v1, v2=False):
        cases.append({'name': name, 'value': value, 'v2': v2})

    def new_version(value):
        versioned = deepcopy(value)
        versioned['versions']['contract'] = 'v1'
        if versioned.get('view', {}).get('type') in ('exploration', 'combat'):
            versioned['view']['light'] = 92
        return versioned

    def v2_payload(value):
        versioned = new_version(value)
        versioned['versions']['contract'] = 'v2'
        return versioned

    def p3(name, payload, valid=True):
        check(name, v2_payload(payload), False, False, valid)

    def common(name, payload, *, accepts_v2=True):
        check(f'{name}/v0', payload, True, False)
        check(f'{name}/v1', new_version(payload), False, True)
        p3(f'{name}/v2', payload, valid=accepts_v2)

    commands = {
        'start_run': {'scenario_id': 'slice'},
        'move': {'exit_id': 'east'},
        'engage': {'encounter_id': 'crypt_foe'},
        'use_skill': {'skill_id': 'strike', 'target_id': 'foe'},
        'pass_turn': {},
    }
    command_frame = {**base, 'type': 'command_request', 'expected_revision': 0,
                     'idempotency_key': 'command-1'}
    for name, fields in commands.items():
        common(name, {**command_frame, 'command': {'type': name, **fields}})
    ranked_start = {'type': 'start_run', 'scenario_id': 'watch_post',
                    'party_roles': ['knight_heavy', 'dustreader', 'rogue']}
    p3('ranked start', {**command_frame, 'command': ranked_start})
    check('ranked start with old version tag',
          new_version({**command_frame, 'command': ranked_start}), False, False)
    p3('ranked start rejects private attributes',
       {**command_frame, 'command': {**ranked_start, 'attributes': [20, 20, 20, 20, 20, 20]}}, False)
    p3('ranked start rejects an unknown role',
       {**command_frame, 'command': {**ranked_start, 'party_roles': ['unknown']}}, False)
    for name, fields in {'move_rank': {'target_id': 'ally'}, 'retreat': {},
                         'use_item': {'item_id': 'bandage', 'target_id': 'scout'}}.items():
        command = {**command_frame, 'command': {'type': name, **fields}}
        p3(name, command)
        check(f'{name} with old version tag', new_version(command), False, False)
    p3('item lacks target', {**command_frame, 'command': {'type': 'use_item', 'item_id': 'bandage'}}, False)

    common('get_view', {**base, 'type': 'query_request', 'query': {'type': 'get_view'}})
    common('preview', {**base, 'type': 'query_request',
                     'query': {'type': 'preview', 'skill_id': 'strike', 'target_id': 'foe'}})
    common('preview_result', {**base, 'type': 'preview_result', 'revision': 1,
                            'preview': {'frame': 'normal', 'skill_id': 'strike', 'target_id': 'foe', 'hit_percent': 78}})
    common('hidden_preview', {**base, 'type': 'preview_result', 'revision': 1,
                            'preview': {'frame': 'fractured', 'skill_id': 'strike', 'target_id': 'foe'}})
    view_result = {**base, 'type': 'view_result', 'revision': 2, 'view': exploration}
    common('exploration_view', view_result)
    common('v1 combat projection', {**view_result, 'view': combat}, accepts_v2=False)
    common('complete_view', {**view_result, 'view': {'type': 'complete', 'outcome': 'victory'}})
    p3('complete retreat', {**view_result, 'view': {'type': 'complete', 'outcome': 'retreat'}})
    party = {**player, 'rank': 1, 'rank_size': 2}
    ranked = {
        **combat, 'combatants': [party], 'move_target_ids': ['ally'],
        'items': [{'item_id': 'bandage', 'target_ids': ['scout'], 'remaining': 1}],
        'retreat': {'available': True, 'chance_percent': 63},
    }
    p3('ranked combat view', {**view_result, 'view': ranked})
    # #288: an enemy combatant may carry its type (content ID) so the client looks its art up by type.
    foe = {**player, 'id': 'foe_canto1:tide_eye_2', 'side': 'enemy', 'rank': 1, 'rank_size': 1, 'type_id': 'canto1:tide_eye'}
    p3('ranked combat view with an enemy type_id', {**view_result, 'view': {**ranked, 'combatants': [party, foe]}})
    p3('combatant type_id must be an ID', {**view_result, 'view': {**ranked, 'combatants': [party, {**foe, 'type_id': ''}]}}, False)
    for label, overrides in (
        ('sealed room', {'retreat': {'available': False}}),
        ('hidden retreat preview', {'retreat': {'available': True}}),
    ):
        p3(label, {**view_result, 'view': {**ranked, **overrides}})
    for label, overrides in (
        ('retreat chance leaked in sealed room', {'retreat': {'available': False, 'chance_percent': 49}}),
        ('invalid retreat chance', {'retreat': {'available': True, 'chance_percent': 91}}),
        ('rank out of range', {'combatants': [{**party, 'rank': 0}]}),
        ('rank footprint out of range', {'combatants': [{**party, 'rank_size': 3}]}),
        ('negative item stock', {'items': [{**ranked['items'][0], 'remaining': -1}]}),
        ('hidden temperament', {'combatants': [{**party, 'temperament': 'flight'}]}),
        ('leaked AI weighting', {'intents': [{**combat['intents'][0], 'utility': 13}]}),
        ('leaked random stream', {'rng': 284}),
    ):
        p3(label, {**view_result, 'view': {**ranked, **overrides}}, False)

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
        'status_applied': {'unit_id': 'foe', 'status': {'status_id': 'bleed', 'remaining': 2}},
        'status_tick': {'unit_id': 'foe', 'status_id': 'bleed'},
        'status_expired': {'unit_id': 'foe', 'status_id': 'bleed'},
        'round_ended': {'round': 1},
        'battle_ended': {'outcome': 'victory'},
        'run_ended': {'outcome': 'victory'},
    }
    for name, fields in events.items():
        result = {**view_result, 'type': 'command_result', 'events': [{'type': name, **fields}]}
        common(name, result)
    for name, fields in (
        ('battle_started', {'encounter_id': 'crypt_foe', 'opening': 'surprised'}),
        ('battle_ended', {'outcome': 'retreat'}),
        ('retreat_resolved', {'actor_id': 'scout', 'result': 'escaped'}),
        ('retreat_resolved', {'actor_id': 'scout', 'result': 'failed'}),
        ('rank_changed', {'unit_id': 'scout', 'from_rank': 1, 'to_rank': 2}),
        ('last_breath_ended', {'unit_id': 'scout'}),
        ('item_used', {'actor_id': 'scout', 'target_id': 'scout', 'item_id': 'bandage', 'remaining': 0}),
        ('intent_changed', {'enemy_id': 'foe', 'skill_id': 'claw', 'target_id': 'scout'}),
    ):
        result = {**view_result, 'type': 'command_result', 'events': [{'type': name, **fields}]}
        p3(f'{name} expanded/v2', result)
        check(f'{name} expanded with old version tag', new_version(result), False, False)
    p3('intent change must exclude candidate scores', {**view_result, 'type': 'command_result',
       'events': [{'type': 'intent_changed', 'enemy_id': 'foe', 'skill_id': 'claw',
                   'target_id': 'scout', 'score': 100}]}, False)

    expedition = {
        'light_band': 'bright', 'room_template': 'gate', 'feature': 'curio',
        'actions': ['move', 'interact', 'discard', 'desperate_retreat'],
        'party': [{'id': 'scout', 'hp': 14, 'max_hp': 18, 'stress': 8}],
        'pack': [{'id': 'ration', 'kind': 'supply'}] * 16,
        'hunger': {'rooms_until_meal': 3, 'rations_required': 1},
        'map': [{'room_id': 'gate', 'x': -1, 'y': 0, 'visited': True}],
    }
    expedition_view = {**view_result, 'view': {**exploration, 'expedition': expedition}}
    p3('public expedition projection with sixteen pack slots', expedition_view)
    travel = {'rows': ['#############'] + ['#...........#'] * 7 + ['#############'],
              'doors': {'east': [11, 4]}, 'spawn': [2, 4], 'foe': [9, 4],
              'stations': [], 'relays': [], 'resonators': [], 'current': []}
    for name, plan, valid in [('direct travel without puzzles', travel, True),
                              ('partial station list', {**travel, 'stations': [[3, 4]]}, False)]:
        p3(name, {**view_result, 'view': {**exploration, 'expedition': {**expedition, 'room_plan': plan}}}, valid)
    p3('expedition room shows its foe by type', {**view_result, 'view': {**exploration, 'expedition': {
        **expedition, 'feature': 'encounter', 'foe_type_id': 'canto1:repeater'}}})
    p3('expedition foe_type_id must be an ID', {**view_result, 'view': {**exploration, 'expedition': {
        **expedition, 'feature': 'encounter', 'foe_type_id': 'not an id'}}}, False)
    check('new expedition projection with old version tag', new_version(expedition_view), False, False)
    for field, invalid in {
        'pack': [*expedition['pack'], {'id': 'oil', 'kind': 'supply'}],
        'party': [],
        'light_band': 'unknown',
        'hunger': {'rooms_until_meal': 0, 'rations_required': 1},
        'map': [{'room_id': 'crypt', 'x': 1, 'y': 0, 'visited': False, 'secret': True}],
        'rng_seed': 11,
    }.items():
        p3(f'expedition rejects invalid or private field {field}', {
            **expedition_view, 'view': {**exploration, 'expedition': {**expedition, field: invalid}},
        }, False)
    for name, fields in {
        'light_changed': {'light': 40, 'delta': -6, 'band': 'dark'},
        'stress_changed': {'member_id': 'scout', 'stress': 8, 'delta': 2, 'source': 'darkness'},
        'meal': {'required': 1, 'eaten': 0},
        'deathblow': {'member_id': 'scout', 'survived': True, 'source': 'trap'},
        'unit_died': {'unit_id': 'scout', 'source': 'hunger'},
        'hidden_exit_found': {'room_id': 'gate', 'destination': 'alcove'},
        'pack_changed': {'used_slots': 16, 'capacity': 16},
        'curio_resolved': {'room_id': 'gate', 'member_id': 'scout', 'success': True, 'used_supply': True},
        'trap_resolved': {'room_id': 'gate', 'member_id': 'scout', 'success': False},
        'encounter_avoided': {'encounter_id': 'watch', 'member_id': 'scout'},
        'encounter_resolved': {'encounter_id': 'watch', 'outcome': 'retreat'},
        'camped': {'room_id': 'gate', 'member_id': 'scout', 'skill': 'comfort'},
        'night_event': {'room_id': 'gate', 'event_id': 'restless_night'},
        'authored_event': {'room_id': 'gate', 'event_id': 'lost_echo'},
        'objective_completed': {'room_id': 'gate'},
        'expedition_ended': {'ending': 'partial_extraction', 'reward': 'partial', 'secures_loot': True},
    }.items():
        event = {'type': name, **fields}
        result = {**expedition_view, 'type': 'command_result', 'events': [event]}
        p3(f'expedition event {name}', result)
        p3(f'expedition event {name} rejects hidden rolls',
           {**result, 'events': [{**event, 'roll': 42}]}, False)

    for name, fields in {
        'interact': {'member_id': 'scout', 'supply_id': 'key'},
        'approach': {'member_id': 'scout'},
        'avoid': {'member_id': 'scout'},
        'camp': {'member_id': 'scout', 'skill': 'tend'},
        'discard': {'slot': 15},
        'use_oil': {}, 'extract': {}, 'desperate_retreat': {},
    }.items():
        command = {**command_frame, 'command': {'type': name, **fields}}
        p3(f'expedition command {name}', command)
        check(f'expedition command {name} with old version tag', new_version(command), False, False)
    p3('expedition command discard out of bounds',
       {**command_frame, 'command': {'type': 'discard', 'slot': 16}}, False)
    p3('expedition interaction without supply',
       {**command_frame, 'command': {'type': 'interact', 'member_id': 'scout'}})
    p3('expedition interaction rejects self-asserted win',
       {**command_frame, 'command': {'type': 'interact', 'member_id': 'scout', 'success': True}}, False)
    p3('expedition complete', {**view_result, 'view': {
        'type': 'complete', 'outcome': 'victory', 'ending': 'full_extraction', 'reward': 'full', 'pack': [],
    }})
    p3('expedition complete needs reward and pack', {**view_result, 'view': {
        'type': 'complete', 'outcome': 'victory', 'ending': 'full_extraction',
    }}, False)
    check('expedition rejection includes public reason', {
        'type': 'error', 'request_id': 'request-1',
        'error': {'code': 'invalid_command', 'reason': 'pack_full', 'retryable': True},
    }, False, False, True)

    fractured = {
        **ranked, 'frame': 'fractured',
        'intents': [{'enemy_id': 'foe', 'intent_type': 'debuff'}],
    }
    p3('fractured combat view contains only the projected intent', {**view_result, 'view': fractured})
    p3('fractured combat view rejects hidden intent fields', {**view_result, 'view': {
        **fractured, 'intents': [{**fractured['intents'][0], 'true_intent_type': 'attack', 'true_skill_id': 'claw'}],
    }}, False)
    p3('fractured combat view rejects hidden temperament and RNG', {**view_result, 'view': {
        **fractured, 'temperament': 'freeze', 'rng_state': 4147,
    }}, False)
    for event in (
        {'type': 'stress_break', 'member_id': 'scout', 'source': 'darkness', 'affliction': 'haunted'},
        {'type': 'stress_break', 'member_id': 'scout', 'source': 'ally_died', 'clarity': 'kindled'},
        {'type': 'stress_tic', 'member_id': 'scout', 'tic': 'seeks_reassurance'},
        {'type': 'stress_collapse', 'member_id': 'scout', 'source': 'taking_crit'},
    ):
        p3(f'public {event["type"]} {event.get("affliction", event.get("clarity", ""))}',
           {**view_result, 'view': fractured, 'type': 'command_result', 'events': [event]})
        p3(f'{event["type"]} rejects hidden raw stress roll',
           {**view_result, 'view': fractured, 'type': 'command_result', 'events': [{**event, 'roll': 79}]}, False)
    p3('a break cannot publish both outcomes', {**view_result, 'type': 'command_result', 'events': [{
        'type': 'stress_break', 'member_id': 'scout', 'source': 'hunger', 'affliction': 'paranoid', 'clarity': 'lucid',
    }]}, False)
    fallen = {'id': 'knight_1.weapon', 'template_id': 'iron_sword', 'member_id': 'knight_1'}
    recovery = {'type': 'recover_gear', 'member_id': 'scout', 'item_id': fallen['id']}
    p3('recover Fallen gear', {**command_frame, 'command': recovery})
    check('recovery is unavailable on v1', new_version({**command_frame, 'command': recovery}), False, False)
    p3('recovery requires an item ID', {**command_frame, 'command': {'type': 'recover_gear', 'member_id': 'scout'}}, False)
    p3('public Fallen gear is projected', {**view_result, 'view': {**exploration, 'expedition': {
        **expedition, 'actions': [*expedition['actions'], 'recover_gear'], 'fallen_gear': [fallen],
    }}})
    p3('public recovery event', {**expedition_view, 'type': 'command_result', 'events': [{
        'type': 'gear_recovered', 'member_id': 'scout', 'item_id': fallen['id'],
    }]})
    completed_settlement = {
        'ending': 'full_extraction', 'dust_awarded': 24,
        'deaths': [{'member_id': 'knight_1', 'character': 'Knight 1', 'portrait': 'knight',
                    'history': 'Former watchkeeper.', 'cause': 'combat', 'place': 'room-2', 'epitaph': 'Gone at dawn.'}],
        'burns': [{'item': 'iron_armor', 'item_id': 'knight_1.armor', 'member_id': 'knight_1', 'source': 'fallen',
                   'quantity': 1}],
        'secured_loot': ['watch_relic'], 'forfeited_loot': [], 'returned_pack': [],
        'recovered_gear': [{'id': fallen['id'], 'template_id': fallen['template_id']}],
        'equipped_gear': [{'id': 'scout.weapon', 'template_id': 'knife', 'member_id': 'scout'}],
        'survivors': ['scout'],
    }
    p3('settlement is attached to completion', {**view_result, 'view': {
        'type': 'complete', 'outcome': 'victory', 'ending': 'full_extraction',
        'reward': 'full', 'pack': [], 'settlement': completed_settlement,
    }})
    p3('get Sanctuary history', {**base, 'type': 'query_request', 'query': {'type': 'get_sanctuary'}})
    sanctuary = {'type': 'sanctuary', 'week': 2, 'dust': 24, 'settlements': [
        {'expedition_id': 'run-one', 'week': 2, **completed_settlement},
    ]}
    p3('public Sanctuary view', {**view_result, 'view': sanctuary})
    p3('Sanctuary view rejects negative Dust', {**view_result, 'view': {**sanctuary, 'dust': -1}}, False)
    novice = {'easy': 'willing', 'medium': 'afraid', 'hard': 'refuses', 'hell': 'refuses'}
    veteran = {'easy': 'refuses', 'medium': 'willing', 'hard': 'willing', 'hell': 'willing'}
    tiers = [{'id': 'easy', 'xp': 1}, {'id': 'medium', 'xp': 2}, {'id': 'hard', 'xp': 3}, {'id': 'hell', 'xp': 3}]
    company = {**sanctuary, 'rest_cost': 10, 'roster_limit': 8, 'tiers': tiers, 'recruits': [
        {'id': 'wayfarer-2-0', 'role': 'barber_surgeon'}, {'id': 'wayfarer-2-1', 'role': 'rogue'},
        {'id': 'wayfarer-2-2', 'role': 'knight'}, {'id': 'wayfarer-2-3', 'role': 'dustreader'}], 'roster': [
        {'id': 'scout', 'role': 'rogue', 'stress': 93, 'mind': 'wrathful', 'status': 'ready',
         'level': 1, 'xp': 1, 'xp_next': 2, 'willingness': novice},
        {'id': 'guard_2', 'role': 'knight', 'stress': 0, 'mind': 'steady', 'status': 'resting',
         'level': 7, 'xp': 3, 'xp_next': 14, 'willingness': veteran},
    ]}
    p3('Sanctuary company roster and free recruits', {**view_result, 'view': company})
    p3('Sanctuary roster rejects private recruit seeds', {**view_result, 'view': {
        **company, 'roster': [{**company['roster'][0], 'seed': 7}]}}, False)
    p3('Sanctuary roster rejects stress past Collapse', {**view_result, 'view': {
        **company, 'roster': [{**company['roster'][0], 'stress': 101}]}}, False)
    p3('Sanctuary service changes the company', {**view_result, 'type': 'command_result', 'view': company, 'events': []})
    online = {**company, 'recruits': company['recruits'] + [{'id': 'priestess-wayfarer-2', 'role': 'priestess'}]}
    p3('Online Sanctuary lists the Priestess recruit', {**view_result, 'view': online})
    p3('Sanctuary offers at most five recruits', {**view_result, 'view': {
        **online, 'recruits': online['recruits'] + [{'id': 'wayfarer-2-4', 'role': 'rogue'}]}}, False)
    p3('Sanctuary roster member needs a level', {**view_result, 'view': {
        **company, 'roster': [{k: v for k, v in company['roster'][0].items() if k != 'level'}]}}, False)
    p3('Sanctuary level is capped at ten', {**view_result, 'view': {
        **company, 'roster': [{**company['roster'][0], 'level': 11}]}}, False)
    p3('Sanctuary willingness covers every tier', {**view_result, 'view': {
        **company, 'roster': [{**company['roster'][0], 'willingness': {'easy': 'willing'}}]}}, False)
    p3('Sanctuary willingness rejects unknown answers', {**view_result, 'view': {
        **company, 'roster': [{**company['roster'][0], 'willingness': {**novice, 'hard': 'maybe'}}]}}, False)
    p3('Sanctuary tiers name a known tier', {**view_result, 'view': {
        **company, 'tiers': [{'id': 'nightmare', 'xp': 9}]}}, False)
    modifier = {'format': 'world-modifier-v1', 'id': 'ruins_dim', 'revision': 2, 'light_decay_per_move': 6}
    p3('Sanctuary risk preview shows the modifier Embark pins', {**view_result, 'view': {**company, 'modifier': modifier}})
    p3('Sanctuary modifier stays in the approved range', {**view_result, 'view': {
        **company, 'modifier': {**modifier, 'light_decay_per_move': 101}}}, False)
    p3('Sanctuary modifier has no unknown fields', {**view_result, 'view': {
        **company, 'modifier': {**modifier, 'enemy_weight': 2}}}, False)
    for tier in ('easy', 'medium', 'hard', 'hell'):
        p3(f'embark a roster party on {tier}', {**command_frame, 'command': {
            'type': 'start_run', 'scenario_id': 'expedition', 'party_ids': ['scout'], 'tier': tier}})
    p3('embark rejects an unknown tier', {**command_frame, 'command': {
        'type': 'start_run', 'scenario_id': 'expedition', 'party_ids': ['scout'], 'tier': 'nightmare'}}, False)
    p3('dismiss a recruit offer', {**command_frame, 'command': {'type': 'dismiss', 'recruit_id': 'wayfarer-2-0'}})
    p3('dismiss names an offer', {**command_frame, 'command': {'type': 'dismiss'}}, False)
    fear = {'type': 'fear_spoken', 'member_id': 'scout', 'line_id': 'fear_2'}
    p3('a frightened member speaks at Embark', {**expedition_view, 'type': 'command_result', 'events': [fear]})
    p3('a fear line carries no hidden roll', {**expedition_view, 'type': 'command_result',
                                              'events': [{**fear, 'roll': 3}]}, False)
    for reason in ('member_afraid', 'member_proud', 'roster_full'):
        check(f'expedition rejection reason {reason}', {'type': 'error', 'request_id': 'request-1',
              'error': {'code': 'invalid_command', 'reason': reason, 'retryable': False}}, False, False, True)
    p3('embark a roster party', {**command_frame, 'command': {'type': 'start_run', 'scenario_id': 'expedition',
                                                              'party_ids': ['scout', 'guard_2']}})
    p3('a roster party has at most four members', {**command_frame, 'command': {
        'type': 'start_run', 'scenario_id': 'expedition', 'party_ids': ['a', 'b', 'c', 'd', 'e']}}, False)
    p3('recruit a Wayfarer', {**command_frame, 'command': {'type': 'recruit', 'recruit_id': 'wayfarer-2-0'}})
    p3('rest a character', {**command_frame, 'command': {'type': 'rest', 'member_id': 'scout'}})
    p3('rest names a character', {**command_frame, 'command': {'type': 'rest'}}, False)
    check('Sanctuary services are unavailable on v1', new_version({**command_frame, 'command': {
        'type': 'rest', 'member_id': 'scout'}}), False, False)
    check('versionless_contract_error', {'type': 'error', 'request_id': 'request-1',
                                       'error': {'code': 'invalid_command', 'retryable': False}}, True, True, True)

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
    return [str(fixture), str(SCHEMA)]
