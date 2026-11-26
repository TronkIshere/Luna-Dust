"""Tests for tools/art/ingest.py: cells are cut row-major, pixels snap to the palette, alpha becomes 0 or 255."""
import os
import shutil
import sys
import tempfile
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
sys.path.insert(0, os.path.join(ROOT, 'tools', 'art'))
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import ingest  # noqa: E402
from validate_art import read_png, write_png  # noqa: E402


class IngestTest(unittest.TestCase):
    def setUp(self):
        self.dir = tempfile.mkdtemp()

    def tearDown(self):
        shutil.rmtree(self.dir)

    def test_cells_snap_to_palette(self):
        # 3 cells of 2x1: off-palette near #8FC7C4 with half alpha, empty, near #880808
        px = [(140, 200, 190, 200), (0, 0, 0, 60), (0, 0, 0, 0), (0, 0, 0, 0), (130, 10, 10, 255), (136, 8, 8, 255)]
        sheet = os.path.join(self.dir, 'sheet.png')
        write_png(sheet, 6, 1, px)
        done = ingest.ingest(sheet, (2, 1), os.path.join(self.dir, 'out'), names=['glow', 'empty', 'blood'])
        self.assertEqual([n for n, _ in done], ['glow', 'blood'])  # the empty cell is skipped
        _, _, glow = read_png(os.path.join(self.dir, 'out', 'glow.png'))
        self.assertEqual(glow, [(0x8F, 0xC7, 0xC4, 255), (0, 0, 0, 0)])
        _, _, blood = read_png(os.path.join(self.dir, 'out', 'blood.png'))
        self.assertEqual(blood, [(0x88, 0x08, 0x08, 255)] * 2)
        self.assertEqual(dict(done)['blood'], 1)  # one pixel moved, one was already on the palette

    def test_rejects_partial_cells(self):
        sheet = os.path.join(self.dir, 'sheet.png')
        write_png(sheet, 3, 1, [(0, 0, 0, 0)] * 3)
        with self.assertRaises(ValueError):
            ingest.ingest(sheet, (2, 1), os.path.join(self.dir, 'out'))


if __name__ == '__main__':
    unittest.main()
