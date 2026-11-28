"""Detail-tier display check (#292 AC 4, spec §4.1): how a 2x-density piece looks at 720p, 1080p and 1440p.

The world grid is 640x360 at x2 (720p), x3 (1080p) and x4 (1440p), so a 2x-density art pixel is 1, 1.5 and 2 screen
pixels. Writes one capture (each scale side by side, plus a x4 zoom of the face) and prints the art-pixel widths:
    python tools/art/detail_check.py [piece.png] [capture.png]
"""
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
sys.path.insert(0, os.path.join(ROOT, 'scripts', 'ci'))
from validate_art import read_png, write_png  # noqa: E402

BG = (18, 18, 18, 255)  # #121212


def nearest(w, h, px, s):
    """Nearest-neighbour scale by s (may be fractional): what a 1.5x integer-less scale does to pixel art."""
    W, H = int(w * s), int(h * s)
    return W, H, [px[min(h - 1, int(y / s)) * w + min(w - 1, int(x / s))] for y in range(H) for x in range(W)]


def sharp_bilinear(w, h, px, s, pre=3):
    """Scale up by an integer `pre` with nearest, then down to s with a box filter (a common sharp-bilinear method)."""
    W0, H0, big = nearest(w, h, px, pre)
    f = pre / s                                   # e.g. 3 / 1.5 = 2: average 2x2 blocks
    k = int(round(f))
    W, H = W0 // k, H0 // k
    out = []
    for y in range(H):
        for x in range(W):
            acc = [0, 0, 0, 0]
            for dy in range(k):
                for dx in range(k):
                    p = big[(y * k + dy) * W0 + x * k + dx]
                    for i in range(4):
                        acc[i] += p[i]
            out.append(tuple(v // (k * k) for v in acc))
    return W, H, out


def widths(w, s):
    """Screen-pixel width of each art column under nearest scaling."""
    cols = [min(w - 1, int(x / s)) for x in range(int(w * s))]
    return sorted({cols.count(c) for c in range(w)})


def paste(canvas, cw, img, x0, y0):
    w, h, px = img
    for y in range(h):
        for x in range(w):
            p = px[y * w + x]
            if p[3]:
                canvas[(y0 + y) * cw + x0 + x] = p


def main(argv):
    src = argv[1] if len(argv) > 1 else os.path.join(ROOT, 'art', 'ref', 'phase6-retired', 'slice', 'portrait_knight_steady.png')
    dst = argv[2] if len(argv) > 2 else os.path.join(ROOT, 'docs', 'planning', 'phases', 'evidence', 'P6_ART00_detail_tier.png')
    w, h, px = read_png(src)
    shots = [('720p', nearest(w, h, px, 1)), ('1080p nearest', nearest(w, h, px, 1.5)),
             ('1080p sharp-bilinear', sharp_bilinear(w, h, px, 1.5)), ('1440p', nearest(w, h, px, 2))]
    # Zoom (x4 nearest) of the eyes and nose region, 24x16 art px, as it lands on screen at each scale.
    zooms = []
    for _, (sw, sh, spx) in shots:
        s = sw / w
        x0, y0, zw, zh = int(32 * s), int(32 * s), int(24 * s), int(16 * s)
        crop = [spx[(y0 + y) * sw + x0 + x] for y in range(zh) for x in range(zw)]
        zooms.append(nearest(zw, zh, crop, 4))
    gap = 8
    cw = sum(s[1][0] for s in shots) + gap * (len(shots) + 1)
    ch = max(s[1][1] for s in shots) + max(z[1] for z in zooms) + gap * 3
    canvas = [BG] * (cw * ch)
    x = gap
    for (_, img), z in zip(shots, zooms):
        paste(canvas, cw, img, x, gap)
        paste(canvas, cw, z, x, gap * 2 + max(s[1][1] for s in shots))
        x += img[0] + gap
    write_png(dst, cw, ch, canvas)
    for name, s in (('720p', 1), ('1080p', 1.5), ('1440p', 2)):
        ws = widths(w, s)
        print('%-6s art px -> screen px widths %s (%s)' % (name, ws, 'even' if len(ws) == 1 else 'UNEVEN'))
    print('capture: ' + os.path.relpath(dst, ROOT))
    return 0


if __name__ == '__main__':
    sys.exit(main(sys.argv))
