"""Tests for validate_art.py: a clean sprite passes and one seeded bad asset of each kind is rejected (#292 AC 1)."""
import json
import os
import shutil
import sys
import tempfile
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import validate_art  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
K = (6, 7, 7, 255)        # #060707 outline
G = (66, 66, 66, 255)     # #424242
T = (0, 0, 0, 0)


def sprite(w=8, h=12, frames=2, shift=0):
    """A clean outlined block per frame, feet on the bottom row; `shift` moves frame 1 right."""
    px = [T] * (w * frames * h)
    for f in range(frames):
        dx = shift if f == 1 else 0
        for y in range(4, h):
            for x in range(1 + dx, 6 + dx):
                edge = y in (4, h - 1) or x in (1 + dx, 5 + dx)
                px[y * w * frames + f * w + x] = K if edge else G
    return px


class ValidateArtTest(unittest.TestCase):
    def setUp(self):
        self.dir = tempfile.mkdtemp()
        os.makedirs(os.path.join(self.dir, 'art'))
        shutil.copy(os.path.join(ROOT, 'art', 'palette.json'), os.path.join(self.dir, 'art'))
        self.assets = []

    def tearDown(self):
        shutil.rmtree(self.dir)

    def add(self, name, px, w=16, h=12, **meta):
        validate_art.write_png(os.path.join(self.dir, name), w, h, px)
        self.assets.append(dict({'path': name, 'kind': 'world_sprite', 'cell': [8, 12], 'frames': 2,
                                 'baseline': True, 'outline': True, 'max_bbox_jump': 2}, **meta))

    def run_validator(self):
        with open(os.path.join(self.dir, 'art', 'assets.json'), 'w') as f:
            json.dump({'format': 'art-manifest-v1', 'assets': self.assets}, f)
        return validate_art.validate(self.dir)[1]

    def codes(self):
        return sorted({(p, c) for p, c, _ in self.run_validator()})

    def test_png_round_trip(self):
        path = os.path.join(self.dir, 'rt.png')
        validate_art.write_png(path, 16, 12, sprite())
        self.assertEqual(validate_art.read_png(path), (16, 12, sprite()))

    def test_clean_sprite_passes(self):
        self.add('ok.png', sprite())
        self.assertEqual(self.run_validator(), [])

    def test_each_seeded_bad_asset_is_rejected(self):
        bad = {}
        px = sprite(); px[6 * 16 + 3] = (255, 0, 255, 255); bad['palette'] = px
        px = sprite(); px[6 * 16 + 3] = (66, 66, 66, 128); bad['alpha'] = px
        px = sprite(); px[11 * 16 + 3] = G; bad['outline'] = px                      # outline gap on the bottom edge
        bad['baseline'] = sprite()[16:] + [T] * 16                                    # feet one row above the baseline
        for code, px in bad.items():
            self.add(code + '.png', px)
        self.add('bbox_jump.png', sprite(w=10, shift=4), w=20, cell=[10, 12])        # frame 1 jumps 4 px, limit 2
        self.add('cell.png', sprite(), cell=[7, 12])                                   # 16 px is not a whole number of 7 px cells
        many = [T] * (16 * 12)
        reds = [h for h in ('#4E4E42', '#5A5A4E', '#727266', '#7E7E72', '#584838', '#685848', '#96968A', '#AEAEA2', '#C6C6BA',
                            '#D2D2C6', '#121212', '#1E1E1E', '#232624', '#363636', '#424242', '#34352F', '#182828')]
        for i, h in enumerate(reds):
            many[i] = validate_art.hex_rgb(h) + (255,)
        self.add('colours.png', many, cell=[16, 12], frames=1, baseline=False, outline=False)  # 17 colours > 16
        self.add('black.png', [p if p != G else (0, 0, 0, 255) for p in sprite()])            # pure black is forbidden
        found = self.codes()
        for code in ('palette', 'alpha', 'outline', 'baseline', 'bbox_jump', 'cell', 'colours'):
            self.assertIn((code + '.png', code), found, found)
        self.assertIn(('black.png', 'palette'), found)
        # Each seeded asset fails only for its own reason.
        for path, code in found:
            self.assertTrue(path.startswith(code) or path == 'black.png', (path, code))

    def test_allowed_list_rejects_other_palette_colours(self):
        self.add('ok.png', sprite(), allowed=['#060707', '#424242'])
        self.add('allowed.png', sprite(), allowed=['#060707'])                       # #424242 is in the palette, not the list
        self.assertEqual(self.codes(), [('allowed.png', 'allowed')])

    def test_bad_sequence_is_reported_not_raised(self):
        self.add('seq.png', sprite(), sequences=[[1, 5]])
        self.assertEqual(self.codes(), [('seq.png', 'manifest')])

    def test_v2_inventory_rejects_missing_batch_duplicate_path_and_fractional_world_cell(self):
        self.add('ok.png', sprite(), batch='sheet_knight', density=2)
        self.add('no_batch.png', sprite(), batch=['sheet_knight', 'slice_reference'])
        self.add('bad_density.png', sprite(), batch='sheet_rogue', density=3)
        manifest = {'format': 'art-manifest-v2', 'assets': self.assets + [self.assets[0]]}
        _, errors = validate_art.validate(self.dir, manifest)
        self.assertEqual([(path, code) for path, code, _ in errors],
                         [('no_batch.png', 'batch'), ('bad_density.png', 'density'), ('ok.png', 'batch')])

    def test_v2_palette_checks_shade_order_roles_tints_and_ui_swatches(self):
        definition = validate_art.read_palette(self.dir)
        self.assertEqual(validate_art.palette_v2_errors(definition), [])
        definition['material_ramps']['stone']['shades'].reverse()
        definition['material_ramps']['water']['glow'] = '#000001'
        definition['scene_tints'].pop('cliff')
        definition['colours'] = [colour for colour in definition['colours'] if colour['hex'] != '#6F7FB8']
        _, errors = validate_art.validate(self.dir, {'assets': []}, definition)
        self.assertCountEqual([code for _, code, _ in errors], ['ramps', 'ramps', 'tints', 'contrast'])

    def test_repository_art_is_valid(self):
        checked, errors = validate_art.validate(ROOT)
        self.assertGreater(checked, 0)
        self.assertEqual(errors, [])


if __name__ == '__main__':
    unittest.main()
