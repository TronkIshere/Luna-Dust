import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import check_layout  # noqa: E402


class CheckLayoutTest(unittest.TestCase):
    def rules(self, *paths):
        return [rule for rule, _ in check_layout.errors(paths)]

    def test_phase_and_version_folders_are_rejected(self):
        self.assertEqual(self.rules('game/assets/art/phase65/ui/a.png'), ['marker'])
        self.assertEqual(self.rules('content/p3/characters.json'), ['marker'])
        self.assertEqual(self.rules('content/schemas/slice-v1.schema.json'), ['marker'])
        self.assertEqual(self.rules('contracts/v2/schema.json'), ['marker'])
        self.assertEqual(self.rules('tools/art/pack_cinematic_v4.py'), ['marker'])
        self.assertEqual(self.rules('game/assets/art/characters/d54/a.png'), ['marker'])

    def test_allowed_versions_pass(self):
        self.assertEqual(self.rules(
            'server/service/src/main/resources/db/migration/V31__crafting_orders.sql',
            'contracts/ecosystem/v1/schema.json',
            'contracts/recovery/v1.md',
            'content/cantos/canto_01/expedition_grammar_v3.json',
            'game/assets/art/items/forge/v06.png',
            'content/cantos/canto_01/classes.json',
        ), [])

    def test_other_rules(self):
        self.assertEqual(self.rules('stuff/a.py'), ['top-level'])
        self.assertEqual(self.rules('game/src/ui/RankedHud.gd'), ['snake_case'])
        self.assertEqual(self.rules('game/assets/art/ui/Button.png'), ['asset-case'])
        self.assertEqual(self.rules('game/assets/fonts/OFL-unifont.txt', 'README.md'), [])

    def test_repository_follows_the_layout(self):
        root = Path(__file__).resolve().parents[2]
        self.assertEqual(check_layout.errors(check_layout.tracked(root)), [])


if __name__ == '__main__':
    unittest.main()
