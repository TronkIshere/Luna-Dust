// Player-readable cues for the expedition and combat views (#445), ported from the Godot combat journal
// (combat_journal.gd), the exploration log (exploration_hud.gd `_event_text`), the stress tiers
// (stress_presentation.gd) and the result message (ranked_combat.gd `_result_message`). Text only: no rule here.
import { display, t } from '../shared/i18n';
import type { WireEvent } from './timeline';

export const STRESS_TIERS = [
  'ui.stress.calm',
  'ui.stress.uneasy',
  'ui.stress.distressed',
  'ui.stress.fraying',
  'ui.stress.breaking',
] as const;

/** Godot `StressPresentation.tier_index`: 25 points a tier, 100 is breaking. */
export function stressTier(stress: number): number {
  return stress >= 100 ? 4 : Math.min(Math.floor(stress / 25), 3);
}

export function tierName(stress: number): string {
  return t(STRESS_TIERS[stressTier(stress)] ?? 'ui.stress.calm');
}

export function statusName(id: string): string {
  const key = `ui.status.${id}`;
  const title = t(key);
  return title === key ? display(id) : title;
}

const str = (value: unknown): string => (typeof value === 'string' ? value : '');
const num = (value: unknown): number => (typeof value === 'number' ? value : 0);

export interface Intent {
  readonly enemy_id: string;
  readonly intent_type: string;
  readonly skill_id?: string;
  readonly target_id?: string;
}

/** "⚔ Watchman: Attack → Dustreader", as the Godot combat HUD intent row. */
export function intentText(intent: Intent): string {
  const marker = intent.intent_type === 'attack' ? '⚔ ' : intent.intent_type === 'debuff' ? '↓ ' : '';
  const line = `${marker}${display(intent.enemy_id)}: ${display(intent.intent_type)}`;
  return intent.target_id ? `${line} → ${display(intent.target_id)}` : line;
}

/** One line for an event, or '' for an event the log does not show (turn starts are shown by the turn marker). */
export function eventText(event: WireEvent): string {
  const e = event as Record<string, unknown>;
  const unit = display(str(e['unit_id']));
  switch (event.type) {
    case 'battle_started':
      return t('ui.cue.encounter', display(str(e['encounter_id'])));
    case 'round_started':
      return t('ui.cue.round_begins', num(e['round']));
    case 'action_resolved': {
      // #519: one more Calm round ends the fight, so the log says that the heart has opened.
      if (e['skill_id'] === 'canto1:tidewarden_quiet_heart') return t('canto1:boss.tidewarden.calm');
      const delta = num(e['hp_delta']);
      let result = display(str(e['result']));
      if (delta !== 0)
        result += `, ${t(delta < 0 ? 'ui.combat.journal_damage' : 'ui.combat.journal_heal', Math.abs(delta))}`;
      return t(
        'ui.combat.journal_action',
        display(str(e['actor_id'])),
        display(str(e['skill_id'])),
        display(str(e['target_id'])),
        result,
      ).replace('\n', ' ');
    }
    case 'turn_skipped':
      return t('ui.cue.passes', display(str(e['actor_id'])));
    case 'last_breath':
    case 'last_breath_ended':
      return t(`ui.cue.${event.type}`, unit);
    case 'unit_died':
      return e['source'] === 'stilled' ? t('canto1:boss.tidewarden.stilled') : t('ui.cue.fallen', unit);
    case 'status_applied': {
      const status = e['status'] as { status_id?: unknown } | string | undefined;
      return t('ui.cue.status_gained', unit, statusName(typeof status === 'string' ? status : str(status?.status_id)));
    }
    case 'status_tick':
      return t('ui.cue.status_tick', unit, statusName(str(e['status_id'])));
    case 'status_expired':
      return t('ui.cue.status_expired', statusName(str(e['status_id'])), unit);
    case 'rank_changed':
      return t('ui.cue.rank_changed', unit, num(e['to_rank']));
    case 'item_used':
      return t('ui.cue.item_used', display(str(e['actor_id'])), display(str(e['item_id'])));
    case 'intent_changed':
      return t('ui.cue.target_changed', display(str(e['enemy_id'])), display(str(e['target_id'])));
    case 'retreat_resolved':
      return t(e['result'] === 'escaped' ? 'ui.cue.retreat_succeeded' : 'ui.cue.retreat_failed');
    case 'battle_ended':
      return display(str(e['outcome']));
    case 'room_entered':
      return t('ui.event.room_entered', display(str(e['room_id'])));
    case 'light_changed':
      return t('ui.event.light_changed', num(e['light']), t(`ui.combat.light.${str(e['band'])}`));
    case 'stress_changed':
      return t('ui.event.stress_changed', display(str(e['member_id'])), num(e['stress']), display(str(e['source'])));
    case 'meal':
      return t('ui.event.meal', num(e['eaten']), num(e['required']));
    case 'hp_changed':
      return t('ui.event.hp_changed', unit, num(e['hp']));
    case 'deathblow':
      return t(
        e['survived'] ? 'ui.event.deathblow_survived' : 'ui.event.deathblow_suffered',
        display(str(e['member_id'])),
      );
    case 'hidden_exit_found':
      return t('ui.event.hidden_exit');
    case 'pack_changed':
      return t('ui.event.pack_changed', num(e['used_slots']), num(e['capacity']));
    case 'curio_resolved':
      return t(e['success'] ? 'ui.event.curio_success' : 'ui.event.curio_failure');
    case 'trap_resolved':
      return e['success'] ? t('ui.event.trap_disarmed') : t('ui.event.trap_struck', display(str(e['member_id'])));
    case 'encounter_avoided':
      return t('ui.event.encounter_avoided', display(str(e['encounter_id'])));
    case 'encounter_resolved':
      return t('ui.event.encounter_resolved', display(str(e['outcome'])));
    case 'camped':
      return t('ui.event.camped', display(str(e['member_id'])), display(str(e['skill'])));
    case 'gear_recovered':
      return t('ui.event.gear_recovered', display(str(e['member_id'])), display(str(e['item_id'])));
    case 'night_event':
    case 'authored_event':
      return `${display(str(e['event_id']))}.`;
    case 'objective_completed':
      return t('ui.event.objective_completed');
    case 'expedition_ended':
      return t('ui.event.expedition_ended', endingText(str(e['ending'])), display(str(e['reward'])));
    default:
      return '';
  }
}

const ENDINGS: Record<string, string> = {
  full_extraction: 'ui.ending.full_extraction',
  partial_extraction: 'ui.ending.partial_extraction',
  desperate_retreat: 'ui.ending.desperate_retreat',
  party_wipe: 'ui.ending.party_wipe',
};

export function endingText(ending: string): string {
  return t(ENDINGS[ending] ?? 'ui.outcome.ended');
}

export interface Settlement {
  readonly gold_awarded?: number;
  readonly dust_awarded?: number;
  readonly deaths?: readonly unknown[];
  readonly burns?: readonly unknown[];
}

/** The result lines of an ended expedition, as Godot `_result_message` in expedition mode. */
export function resultLines(ending: string, settlement: Settlement | undefined): string[] {
  const lines = [endingText(ending)];
  if (!settlement) return lines;
  if ((settlement.gold_awarded ?? 0) > 0) lines.push(t('ui.shop.gold', settlement.gold_awarded ?? 0));
  if ((settlement.dust_awarded ?? 0) > 0) lines.push(t('ui.ranked.dust_awarded', settlement.dust_awarded ?? 0));
  const deaths = settlement.deaths?.length ?? 0;
  const burns = settlement.burns?.length ?? 0;
  if (deaths > 0 || burns > 0) lines.push(t('ui.ranked.memorials_burns', deaths, burns));
  return lines;
}
