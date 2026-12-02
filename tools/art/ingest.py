"""Ingest a generated sheet for Phase 6.5 (D-52, D-53): cut it into cells, snap every pixel to the palette and alpha to 0/255.

    python tools/art/ingest.py SHEET.png --cell W H --out DIR [--names id1,id2,...] [--palette art/palette.json]

Cells are read row-major (the "sheet cell" order of docs/art/specs/). Each non-empty cell is written to DIR/<name>.png
(name from --names, else r<row>c<col>). Opaque pixels snap to the nearest palette colour (RGB distance), alpha < 128
becomes transparent. Prints how many pixels changed per cell, so a reviewer sees how far the generator drifted.
After ingest, fix the outline and frames in pxl if needed, add the entry to art/assets.json and run python scripts/ci/validate_art.py.
Stdlib only (same PNG reader and writer as the validator).
"""
import argparse
import json
import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))), 'scripts', 'ci'))
from validate_art import hex_rgb, read_png, write_png  # noqa: E402


def snap(px, palette, cache):
    r, g, b, a = px
    if a < 128:
        return (0, 0, 0, 0), a != 0
    if (r, g, b) not in cache:
        cache[(r, g, b)] = min(palette, key=lambda c: (c[0] - r) ** 2 + (c[1] - g) ** 2 + (c[2] - b) ** 2)
    out = cache[(r, g, b)] + (255,)
    return out, out != px


def ingest(sheet, cell, out, names=None, palette_path=None):
    """Return [(name, changed_pixels)] for every non-empty cell written."""
    root = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
    pal = json.load(open(palette_path or os.path.join(root, 'art', 'palette.json'), encoding='utf-8'))
    palette = [hex_rgb(c['hex']) for c in pal['colours']]
    w, h, px = read_png(sheet)
    cw, ch = cell
    if w % cw or h % ch:
        raise ValueError('sheet %dx%d is not a whole number of %dx%d cells' % (w, h, cw, ch))
    if names and len(names) != (w // cw) * (h // ch):
        print('WARNING: %d names for %d cells: check the order against the spec sheet cells' % (len(names), (w // cw) * (h // ch)))
    os.makedirs(out, exist_ok=True)
    cache, done, index = {}, [], 0
    for row in range(h // ch):
        for col in range(w // cw):
            cells, changed = [], 0
            for y in range(row * ch, (row + 1) * ch):
                for x in range(col * cw, (col + 1) * cw):
                    p, moved = snap(px[y * w + x], palette, cache)
                    cells.append(p)
                    changed += moved
            name = names[index] if names and index < len(names) else 'r%dc%d' % (row, col)
            index += 1
            if any(p[3] for p in cells):
                write_png(os.path.join(out, name + '.png'), cw, ch, cells)
                done.append((name, changed))
    return done


def main(argv):
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument('sheet')
    ap.add_argument('--cell', nargs=2, type=int, required=True, metavar=('W', 'H'))
    ap.add_argument('--out', required=True)
    ap.add_argument('--names', help='comma-separated cell names, row-major')
    ap.add_argument('--palette')
    args = ap.parse_args(argv)
    done = ingest(args.sheet, args.cell, args.out, args.names.split(',') if args.names else None, args.palette)
    for name, changed in done:
        print('%s: %d pixels snapped' % (name, changed))
    print('%d cells written to %s' % (len(done), args.out))
    return 0


if __name__ == '__main__':
    sys.exit(main(sys.argv[1:]))
