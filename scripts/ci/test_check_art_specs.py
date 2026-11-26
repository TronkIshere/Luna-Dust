"""Tests for check_art_specs.py: a complete spec passes, each seeded defect is reported, and the repository passes."""
import json
import os
import shutil
import sys
import tempfile
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import check_art_specs  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ENTRY = '### `canto1:%s`\n\n| Field | Value |\n|---|---|\n| A | %s |\n| B | b |\n\n'


class CheckArtSpecsTest(unittest.TestCase):
    def setUp(self):
        self.dir = tempfile.mkdtemp()

    def tearDown(self):
        shutil.rmtree(self.dir)

    def run_check(self, ids, spec):
        with open(os.path.join(self.dir, 'map.json'), 'w', encoding='utf-8') as f:
            json.dump({'items': {'canto1:' + i: {} for i in ids}}, f)
        with open(os.path.join(self.dir, 'spec.md'), 'w', encoding='utf-8') as f:
            f.write('# Spec\n\n' + spec)
        return check_art_specs.check(self.dir, 'spec.md', 'map.json', 'items', ['A', 'B'])[1]

    def test_complete_spec_passes(self):
        self.assertEqual(self.run_check(['x', 'y'], ENTRY % ('x', 'a') + ENTRY % ('y', 'a')), [])

    def test_defects_are_reported(self):
        errors = self.run_check(['x', 'y'], ENTRY % ('x', '—') + ENTRY % ('z', 'a') + ENTRY % ('z', 'a'))
        text = '\n'.join(errors)
        self.assertIn('canto1:y is in map.json but has no entry', text)
        self.assertIn('canto1:z has an entry but is not in', text)
        self.assertIn('canto1:z has more than one entry', text)
        self.assertIn('canto1:x field "A" is missing or empty', text)

    def test_repository_specs_pass(self):
        self.assertEqual(check_art_specs.main(['', ROOT]), 0)


if __name__ == '__main__':
    unittest.main()
