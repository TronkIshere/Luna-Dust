import json
import os
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import validate_packs  # noqa: E402

CORE = {'format': 'pack-manifest-v1', 'pack': 'core', 'version': 1, 'requires': {}, 'deprecated': {}}
CANTO = {'format': 'pack-manifest-v1', 'pack': 'canto1', 'version': 1, 'requires': {'core': 1}, 'deprecated': {}}


class ValidatePacksTest(unittest.TestCase):
    def run_on(self, canto=CANTO, data=None, core=CORE, raw=None):
        with tempfile.TemporaryDirectory() as root:
            root = Path(root)
            (root / 'cantos' / 'canto_01').mkdir(parents=True)
            (root / 'manifest.json').write_text(json.dumps(core), encoding='utf-8')
            (root / 'cantos' / 'canto_01' / 'manifest.json').write_text(json.dumps(canto), encoding='utf-8')
            for name, doc in (data or {}).items():
                (root / 'cantos' / 'canto_01' / name).write_text(json.dumps(doc), encoding='utf-8')
            for name, text in (raw or {}).items():
                (root / 'cantos' / 'canto_01' / name).write_text(text, encoding='utf-8')
            return validate_packs.validate(root)[1]

    def assertOnly(self, code, errors):
        self.assertTrue(errors and all(e.startswith(code + ' ') for e in errors), errors)

    def test_repository_packs_are_valid(self):
        packs, errors = validate_packs.validate(validate_packs.ROOT / 'content')
        self.assertEqual(errors, [])
        self.assertEqual(sorted(packs), ['canto1', 'core'])

    def test_namespaced_ids_and_deprecation_pass(self):
        data = {'enemies.json': {'enemies': [{'id': 'canto1:dust_root'}, {'id': 'canto1:dust_root_v2'}]}}
        canto = dict(CANTO, deprecated={'canto1:dust_root': 'canto1:dust_root_v2'})
        self.assertEqual(self.run_on(canto=canto, data=data), [])

    def test_each_seeded_bad_case_fails_with_its_code(self):
        cases = [
            ('manifest_format', dict(canto=dict(CANTO, format='other'))),
            ('manifest_field', dict(canto={k: v for k, v in CANTO.items() if k != 'requires'})),
            ('pack_name', dict(canto=dict(CANTO, pack='Canto-1'))),
            ('pack_name', dict(canto=dict(CANTO, pack='core'))),
            ('pack_version', dict(canto=dict(CANTO, version=0))),
            ('pack_version', dict(canto=dict(CANTO, version='1'))),
            ('requires_unknown', dict(canto=dict(CANTO, requires={'canto0': 1}))),
            ('requires_version', dict(canto=dict(CANTO, requires={'core': 2}))),
            ('id_namespace', dict(data={'a.json': [{'id': 'dust_root'}]})),
            ('id_namespace', dict(data={'a.json': [{'id': 'core:dust_root'}]})),
            ('id_namespace', dict(data={'a.json': {'x': {'id': 'canto1:Dust Root'}}})),
            ('id_duplicate', dict(data={'a.json': [{'id': 'canto1:x'}], 'b.json': [{'id': 'canto1:x'}]})),
            ('deprecated_id', dict(canto=dict(CANTO, deprecated={'canto1:gone': 'canto1:x'}), data={'a.json': [{'id': 'canto1:x'}]})),
            ('deprecated_id', dict(canto=dict(CANTO, deprecated={'canto1:x': None}), data={'a.json': [{'id': 'canto1:x'}]})),
            ('json_invalid', dict(raw={'a.json': '{"id": "canto1:x", "id": "canto1:y"}'})),
            ('json_invalid', dict(raw={'a.json': '{not json'})),
        ]
        for code, kwargs in cases:
            with self.subTest(code=code, case=kwargs):
                self.assertOnly(code, self.run_on(**kwargs))

    def test_cli_exits_nonzero_on_error(self):
        with tempfile.TemporaryDirectory() as root:
            Path(root, 'manifest.json').write_text('{}', encoding='utf-8')
            self.assertEqual(validate_packs.main(['x', root]), 1)
        self.assertEqual(validate_packs.main(['x']), 0)


if __name__ == '__main__':
    unittest.main()
