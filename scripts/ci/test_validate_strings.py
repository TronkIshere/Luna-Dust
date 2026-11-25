"""Tests for validate_strings.py: good tables pass, each seeded defect is reported, and the repository passes (#287)."""
import json
import os
import shutil
import sys
import tempfile
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import validate_strings  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))


class ValidateStringsTest(unittest.TestCase):
    def setUp(self):
        self.dir = tempfile.mkdtemp()
        for d in ('game/i18n', 'game/src', 'game/scenes'):
            os.makedirs(os.path.join(self.dir, d))

    def tearDown(self):
        shutil.rmtree(self.dir)

    def write(self, rel, data):
        with open(os.path.join(self.dir, rel), 'w', encoding='utf-8') as f:
            f.write(data if isinstance(data, str) else json.dumps(data, ensure_ascii=False))

    def tables(self, en, vi, boxes=None):
        for locale, strings in (('en', en), ('vi', vi)):
            self.write('game/i18n/ui.%s.json' % locale, {'format': 'luna-strings-v1', 'pack': 'ui', 'locale': locale, 'strings': strings})
        self.write('game/i18n/ui.boxes.json', {'format': 'luna-string-boxes-v1',
                                                'boxes': boxes if boxes is not None else {i: {'w': 100, 'lines': 1} for i in en}})

    def codes(self):
        return sorted({c for _, c, _ in validate_strings.validate(self.dir)[1]})

    def test_good_tables_and_source_pass(self):
        self.tables({'ui.title.start': 'Start', 'ui.title.name': 'Luna Dust: %s'}, {'ui.title.start': 'Bắt đầu', 'ui.title.name': 'Luna Dust: %s'})
        self.write('game/src/a.gd', 'func f():\n\tlabel.text = "ui.title.start"\n\ttitle.text = "Luna Dust"\n\tn.text = "%d" % 3\n')
        self.write('game/scenes/a.tscn', 'text = "ui.title.start"\n')
        self.assertEqual(self.codes(), [])

    def test_each_seeded_defect_is_reported(self):
        cases = {
            'parity': ({'ui.a.b': 'A', 'ui.a.c': 'C'}, {'ui.a.b': 'Á'}),
            'placeholder': ({'ui.a.b': '%d HP'}, {'ui.a.b': 'HP'}),
            'title': ({'ui.a.b': 'Welcome to Luna Dust'}, {'ui.a.b': 'Chào mừng đến Bụi Trăng'}),
            'id': ({'UI.Bad': 'A'}, {'UI.Bad': 'Á'}),
            'empty': ({'ui.a.b': ' '}, {'ui.a.b': 'Á'}),
        }
        for code, (en, vi) in cases.items():
            self.tables(en, vi)
            self.assertIn(code, self.codes(), code)
        self.tables({'ui.a.b': 'A'}, {'ui.a.b': 'Á'}, boxes={})
        self.assertEqual(self.codes(), ['box'])
        self.tables({'ui.a.b': 'A'}, {'ui.a.b': 'Á'})
        self.write('game/src/b.gd', 'func f():\n\tbutton.text = "Embark"\n')
        self.write('game/scenes/b.tscn', 'tooltip_text = "Show both fighters"\n')
        found = validate_strings.validate(self.dir)[1]
        self.assertEqual(sorted(w for w, c, _ in found if c == 'hardcoded'), ['game/scenes/b.tscn:1', 'game/src/b.gd:2'])
        self.write('game/i18n/ui.en.json', '{not json')
        self.assertIn('format', self.codes())

    def test_qa_drivers_are_not_scanned(self):
        self.tables({'ui.a.b': 'A'}, {'ui.a.b': 'Á'})
        os.makedirs(os.path.join(self.dir, 'game/src/qa'))
        self.write('game/src/qa/driver.gd', 'label.text = "Embark"\n')
        self.assertEqual(self.codes(), [])

    def test_repository_strings_are_valid(self):
        tables, errors = validate_strings.validate(ROOT)
        self.assertIn('ui', tables)
        self.assertEqual(errors, [])


if __name__ == '__main__':
    unittest.main()
