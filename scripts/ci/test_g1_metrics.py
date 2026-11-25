"""Unit tests for the P4 protocol §6 metric definitions in g1_metrics.py."""
import json
import tempfile
import unittest
from pathlib import Path

import g1_metrics as g1

MIN = 60_000


def row(event, at, **data):
    return {'version': 1, 'event': event, 'session': 'a' * 24, 'at_ms': at, 'data': data}


def expedition(run, start, end, outcome, *extra):
    return [row('expedition_started', start, run=run), *extra, row('expedition_outcome', end, run=run, outcome=outcome)]


def death(run, at, who, cause='watch_cut', telegraph='watch_cut', choice='pass_turn'):
    return row('death', at, run=run, character=who, cause=cause, telegraph=telegraph, choice=choice)


class Metrics(unittest.TestCase):
    def facts(self, rows, sheet=None):
        return g1.session_facts([row('session_started', 0), *rows], sheet or {})

    def test_continue_after_loss_needs_an_eligible_loss(self):
        rows = [*expedition('r1', 1, 10 * MIN, 'party_wipe'), *expedition('r2', 11 * MIN, 20 * MIN, 'full_extraction'),
                row('session_ended', 50 * MIN)]
        self.assertIs(self.facts(rows)['M3'], True)
        late = [*expedition('r1', 1, 48 * MIN, 'party_wipe'), row('session_ended', 50 * MIN)]
        self.assertIsNone(self.facts(late)['M3'], 'A loss under 5 minutes before the stop is not eligible')
        quit_after = [*expedition('r1', 1, 10 * MIN, 'full_extraction', death('r1', 5 * MIN, 'knight_1')),
                      row('session_ended', 50 * MIN)]
        self.assertIs(self.facts(quit_after)['M3'], False, 'A death is a loss even when the party extracts')

    def test_hesitation_is_five_seconds_or_pushing_on(self):
        def prompt(elapsed, choice):
            return [*expedition('r1', 1, 9 * MIN, 'full_extraction',
                                row('extraction_prompted', 2, run='r1', decision='room-7'),
                                row('extraction_decided', 3, run='r1', decision='room-7', elapsed_ms=elapsed, choice=choice))]
        self.assertIs(self.facts(prompt(4999, 'extract'))['M4'], False)
        self.assertIs(self.facts(prompt(5000, 'extract'))['M4'], True)
        self.assertIs(self.facts(prompt(100, 'move'))['M4'], True)
        self.assertIsNone(self.facts(expedition('r1', 1, 9, 'party_wipe'))['M4'], 'No prompt: excluded')

    def test_named_character_must_be_lost_or_nearly_lost(self):
        rows = [*expedition('r1', 1, 9 * MIN, 'full_extraction', row('last_breath', 5, run='r1', character='rogue_2'))]
        self.assertIs(self.facts(rows, {'wants_to_continue': True, 'recalled_character': 'rogue_2', 'unfair_death': False})['M2'], True)
        self.assertIs(self.facts(rows, {'wants_to_continue': True, 'recalled_character': 'none', 'unfair_death': False})['M2'], False)

    def test_free_choice_needs_stop_time_and_a_late_event(self):
        rows = [*expedition('r1', 1, 46 * MIN, 'full_extraction')]
        sheet = {'wants_to_continue': True, 'recalled_character': 'none', 'unfair_death': False}
        self.assertIs(self.facts(rows, {**sheet, 'stop_ms': 47 * MIN})['M1b'], True)
        self.assertIs(self.facts(rows, {**sheet, 'stop_ms': 41 * MIN})['M1b'], False)

    def test_unfair_complaints_trace_to_telegraph_choice_or_note(self):
        rows = [*expedition('r1', 1, 9 * MIN, 'party_wipe',
                            death('r1', 2, 'knight_1'),
                            death('r1', 3, 'rogue_2', cause='unreported', telegraph='unreported', choice='move'),
                            death('r1', 4, 'barber_surgeon_3', cause='hunger', telegraph='unreported', choice='move'))]
        sheet = {'wants_to_continue': False, 'recalled_character': 'knight_1', 'unfair_death': True}
        traced = self.facts(rows, {**sheet, 'complaints': [{'character': 'knight_1'}, {'character': 'barber_surgeon_3'}]})
        self.assertEqual(traced['M5'], 0)
        self.assertEqual(self.facts(rows, {**sheet, 'complaints': [{'character': 'rogue_2'}]})['M5'], 1)
        self.assertEqual(self.facts(rows, {**sheet, 'complaints': [{'character': 'rogue_2', 'traced_by_note': True}]})['M5'], 0)
        self.assertEqual((traced['deaths'], traced['traced_deaths']), (3, 2))

    def test_obscured_intent_and_chosen_trap_are_traced(self):
        rows = [*expedition('r1', 1, 9 * MIN, 'party_wipe',
                            death('r1', 2, 'knight_1', telegraph='obscured', choice='use_skill'),
                            death('r1', 3, 'rogue_2', cause='trap', telegraph='unreported', choice='interact'),
                            death('r1', 4, 'barber_surgeon_3', cause='trap', telegraph='unreported', choice='move'))]
        facts = self.facts(rows)
        self.assertEqual((facts['deaths'], facts['traced_deaths']), (3, 2), 'A trap is a choice only after interact')

    def test_machine_sessions_leave_human_metrics_pending(self):
        facts = self.facts([*expedition('r1', 1, 10 * MIN, 'party_wipe'), *expedition('r2', 11 * MIN, 20 * MIN, 'full_extraction'),
                            row('session_ended', 50 * MIN)])
        result = g1.report([('machine', facts)])['machine']['metrics']
        for name in ('M1a', 'M1b', 'M2', 'M5'):
            self.assertEqual(result[name]['status'], 'pending')
        self.assertEqual(result['M3']['status'], 'pass')
        self.assertEqual(result['M4']['status'], 'pending', 'No prompt in any session')

    def test_decision_inputs_and_markdown(self):
        rows = [*expedition('r1', 1, 9 * MIN, 'full_extraction', row('last_breath', 3, run='r1', character='knight_1'),
                            row('retreat', 4, run='r1', kind='desperate')), *expedition('r2', 10 * MIN, 19 * MIN, 'party_wipe')]
        facts = self.facts(rows, {'wants_to_continue': True, 'recalled_character': 'knight_1', 'unfair_death': False,
                                  'notes': {'Q8_least_liked_role': 'rogue'}})
        self.assertEqual((facts['last_breaths'], facts['desperate_retreats']), (1, 1))
        self.assertEqual(facts['outcomes'], {'full_extraction': 1, 'party_wipe': 1})
        self.assertEqual(facts['notes']['Q8_least_liked_role'], 'rogue')
        table = g1.markdown(g1.report([('developer', facts), ('machine', facts)]))
        self.assertIn('| developer | M1a | pass | 1 |', table)
        self.assertIn('| machine | M1a | pending |', table)
        self.assertIn('| developer | M5 | pass | 0 |', table)

    def test_thresholds_and_interval(self):
        self.assertEqual(g1.proportion('M3', [True] * 7 + [False] * 3)['status'], 'pass')
        self.assertEqual(g1.proportion('M1a', [True, False])['status'], 'fail', 'Most means more than half')
        self.assertEqual(g1.wilson(0, 0), None)
        low, high = g1.wilson(5, 10)
        self.assertTrue(0.2 < low < 0.5 < high < 0.8)

    def test_rejects_incomplete_logs(self):
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / 'log.jsonl'
            path.write_text(json.dumps(row('expedition_started', 1, run='r1')) + '\n', encoding='utf-8')
            with self.assertRaises(ValueError):
                g1.load_log(path)


if __name__ == '__main__':
    unittest.main()
