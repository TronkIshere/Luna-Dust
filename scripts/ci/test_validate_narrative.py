"""Tests for validate_narrative.py: a good pack passes, each seeded defect is reported, and the repository passes (#109)."""
import copy
import json
import os
from pathlib import Path
import sys
import tempfile
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import validate_narrative  # noqa: E402

FMT = 'luna-narrative-v1'
GOOD = {
    'narrative/speakers.json': {'format': FMT, 'speakers': [{'id': 'canto1:spk_a', 'name': 'canto1:speaker.a'}]},
    'narrative/flags.json': {'format': FMT, 'flags': {'FLAG_DONE': 'B02: done'}},
    'narrative/dialogue.json': {'format': FMT, 'dialogues': [{'id': 'canto1:dlg_one', 'beats': ['B01'], 'requires': ['FLAG_DONE'],
                                                              'lines': [{'speaker': 'canto1:spk_a', 'expression': 'steady', 'text': 'canto1:dlg.one.01'}]}]},
    'narrative/barks.json': {'format': FMT, 'bark_sets': [{'id': 'canto1:barks_fight_calm', 'beats': ['B02'], 'temperament': 'fight', 'tier': 'calm',
                                                           'enemy': 'canto1:tide_eye', 'lines': ['canto1:bark.fight.calm_1']}]},
    'triggers.json': {'triggers': [{'id': 'canto1:t05', 'dialogue': 'canto1:dlg_one', 'map': 'canto1:z1a', 'sets': ['FLAG_DONE']}]},
}
STRINGS = {'canto1:speaker.a': ('A', 'A'), 'canto1:dlg.one.01': ('Hello.', 'Chào.'), 'canto1:bark.fight.calm_1': ('Go.', 'Đi.')}


class ValidateNarrativeTest(unittest.TestCase):
    def run_on(self, data=GOOD, strings=STRINGS, beats=('B01', 'B02')):
        with tempfile.TemporaryDirectory() as root:
            root = Path(root)
            pack = root / 'content' / 'cantos' / 'canto_01'
            files = dict(data)
            files['manifest.json'] = {'format': 'pack-manifest-v1', 'pack': 'canto1', 'version': 1, 'requires': {}, 'deprecated': {}}
            for loc, i in (('en', 0), ('vi', 1)):
                files['narrative/strings/%s.json' % loc] = {'format': 'luna-strings-v1', 'pack': 'canto1', 'locale': loc,
                                                            'strings': {k: v[i] for k, v in strings.items() if v[i] is not None}}
            files[str(root / 'game/assets/art/enemies/enemy_art.json')] = {'canto1:tide_eye': {}}
            for name, doc in files.items():
                path = pack / name
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_text(json.dumps(doc, ensure_ascii=False), encoding='utf-8')
            (root / 'game' / 'i18n').mkdir(parents=True)
            (root / 'docs' / 'canon').mkdir(parents=True)
            (root / 'docs' / 'canon' / 'CANTO_I_PLAN.md').write_text(''.join('| %s | x |\n' % b for b in beats), encoding='utf-8')
            return validate_narrative.validate(root)[1]

    def codes(self, **kw):
        return sorted({e.split(' ', 1)[0] for e in self.run_on(**kw)})

    def test_good_pack_passes(self):
        self.assertEqual(self.run_on(), [])

    def test_each_seeded_defect_is_reported(self):
        def mutate(f):
            data = copy.deepcopy(GOOD)
            f(data)
            return data
        cases = [
            ('format', dict(data=mutate(lambda d: d['narrative/flags.json'].pop('format')))),
            ('ref', dict(data=mutate(lambda d: d['narrative/dialogue.json']['dialogues'][0]['lines'][0].update(speaker='canto1:spk_missing')))),
            ('flag', dict(data=mutate(lambda d: d['narrative/dialogue.json']['dialogues'][0].update(requires=['FLAG_MISSING'])))),
            ('flag', dict(data=mutate(lambda d: d['triggers.json']['triggers'][0].update(sets=['FLAG_OTHER'])))),
            ('ref', dict(data=mutate(lambda d: d['triggers.json']['triggers'][0].update(scene='canto1:prologue_missing')))),
            ('ref', dict(data=mutate(lambda d: d['triggers.json']['triggers'][0].update(dialogue='canto1:dlg_missing')))),
            ('string', dict(strings=dict(STRINGS, **{'canto1:dlg.one.01': ('Hello.', None)}))),
            ('table', dict(strings=dict(STRINGS, **{'canto1:speaker.a': ('A', ' ')}))),
            ('orphan', dict(strings=dict(STRINGS, **{'canto1:dlg.one.99': ('Unused.', 'Thừa.')}))),
            ('enum', dict(data=mutate(lambda d: d['narrative/barks.json']['bark_sets'][0].update(tier='panicky')))),
            ('beat', dict(beats=('B01', 'B02', 'B03'))),
            ('beat', dict(beats=('B01',))),
        ]
        for code, kw in cases:
            self.assertIn(code, self.codes(**kw), (code, kw))

    def test_other_files_may_reference_their_own_ids(self):
        # triggers.json references canto1:z1a (a map ID it does not define): only narrative references are checked there
        self.assertNotIn('ref', self.codes())

    def test_repository_narrative_is_valid(self):
        summary, errors = validate_narrative.validate(validate_narrative.ROOT)
        self.assertEqual(errors, [])
        self.assertTrue(summary)


if __name__ == '__main__':
    unittest.main()
