"""Subset the licensed pixel fonts to the characters Luna Dust needs (#287 P6-LOC-01, spec §4.1).

    pip install fonttools
    python tools/fonts/subset_fonts.py <ark-pixel-12px-proportional-latin.ttf> <unifont-18.0.01.otf>

Sources (both SIL Open Font License 1.1; records in game/assets/fonts/LICENSES.md):
  Ark Pixel Font 12px proportional, latin variant, release 2026.11.10 (github.com/TakWolf/ark-pixel-font): body 12 px, titles 24 px (x2)
  GNU Unifont 18.0.01 (ftp.gnu.org/gnu/unifont): headings 16 px (Ark's 16 px build has no Vietnamese)
Keeps Basic Latin, Latin-1, Latin Extended-A/B, Latin Extended Additional (all Vietnamese), combining marks,
general punctuation, arrows and the UI symbols the spec uses (rarity glyphs, status shapes).
"""
import os
import sys

from fontTools import subset

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, 'game', 'assets', 'fonts')
RANGES = [(0x20, 0x7E), (0xA0, 0x24F), (0x300, 0x36F), (0x1E00, 0x1EFF), (0x2000, 0x206F), (0x20A0, 0x20BF),
          (0x2190, 0x21FF), (0x2500, 0x25FF), (0x2600, 0x26FF), (0x2700, 0x27BF)]


def run(src, dest):
    options = subset.Options()
    options.layout_features = ['*']
    options.name_IDs = ['*']           # keep copyright and licence names
    options.notdef_outline = True
    font = subset.load_font(src, options)
    sub = subset.Subsetter(options)
    sub.populate(unicodes=[c for a, b in RANGES for c in range(a, b + 1)])
    sub.subset(font)
    subset.save_font(font, dest, options)
    print('%s -> %s (%d bytes)' % (os.path.basename(src), os.path.relpath(dest, ROOT), os.path.getsize(dest)))


if __name__ == '__main__':
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    os.makedirs(OUT, exist_ok=True)
    run(sys.argv[1], os.path.join(OUT, 'ark_pixel_12.ttf'))
    run(sys.argv[2], os.path.join(OUT, 'unifont_16.otf'))
