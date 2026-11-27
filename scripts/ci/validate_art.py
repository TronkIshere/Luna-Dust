"""Canto I art validator (#292 P6-ART-00, spec §5.6, Lore XIII-J §6).

Checks every asset listed in art/assets.json against the Luna Dust palette (art/palette.json):
  palette      an opaque pixel outside the palette, or #000000 / #FFFFFF
  colours      more colours than the asset kind allows (world 16, scene 24, detail 32)
  allowed      a colour outside the asset's own "allowed" list (e.g. the logo brief's palette, spec §7)
  alpha        a semi-transparent pixel (alpha other than 0 or 255)
  cell         image size that is not a whole number of cells of the declared size
  batch        a duplicate path or missing single batch ID in the v2 manifest
  density      a cell that cannot be mapped to integer world pixels at its density
  baseline     a frame whose lowest opaque row is not the bottom row of its cell (feet off the baseline)
  outline      a silhouette edge pixel that is not the 1 px #060707 outline (an outline gap)
  bbox_jump    the opaque bounding box moving more than max_bbox_jump px between adjacent frames

Usage: python scripts/ci/validate_art.py [repo_root]. Exit 1 on any error. Stdlib only (CI has no Pillow).
"""
import io
import json
import os
import struct
import sys
import zlib

KINDS = {'world_sprite': 16, 'tile': 16, 'scene': 24, 'detail': 32}
FORBIDDEN = {(0, 0, 0), (255, 255, 255)}
PALETTE_PATH = 'art/palette.json'
MATERIALS = {'stone', 'wood', 'cloth', 'skin', 'steel', 'water', 'crystal', 'emission'}
MATERIAL_ROLES = ('shadow', 'highlight', 'rim', 'glow')
REGIONS = {'ruins', 'tidecaves', 'sanctuary', 'cliff'}
UI_CONTRAST = (
    ('Body text on panel', '#D2D2C6', '#121212', 4.5),
    ('Dim text on pressed panel', '#96968A', '#1E1E1E', 4.5),
    ('Dust and info on fog', '#8FC7C4', '#1A1F1E', 4.5),
    ('Focus edge on frame', '#B8862B', '#34352F', 3.0),
    ('Rare glyph on panel', '#6F7FB8', '#121212', 3.0),
    ('Guard glyph on panel', '#8FC7C4', '#121212', 3.0),
    ('Violet status glyph on panel', '#9A6FB5', '#121212', 3.0),
    ('Orange status glyph on panel', '#B5651D', '#121212', 3.0),
    ('Fraying crescent on panel', '#B5483A', '#121212', 3.0),
)


def read_png(path):
    """Decode an 8-bit RGB, RGBA or indexed PNG into (w, h, [(r, g, b, a), ...]) row-major."""
    with open(path, 'rb') as f:
        data = f.read()
    if data[:8] != b'\x89PNG\r\n\x1a\n':
        raise ValueError('not a PNG')
    pos, idat, plte, trns = 8, b'', None, None
    while pos < len(data):
        n, kind = struct.unpack('>I4s', data[pos:pos + 8])
        body = data[pos + 8:pos + 8 + n]
        pos += 12 + n
        if kind == b'IHDR':
            w, h, depth, ctype, _, _, interlace = struct.unpack('>IIBBBBB', body)
        elif kind == b'PLTE':
            plte = [tuple(body[i:i + 3]) for i in range(0, len(body), 3)]
        elif kind == b'tRNS':
            trns = body
        elif kind == b'IDAT':
            idat += body
        elif kind == b'IEND':
            break
    if depth != 8 or interlace or ctype not in (2, 3, 6):
        raise ValueError('unsupported PNG (need 8-bit RGB, RGBA or indexed, not interlaced)')
    bpp = {2: 3, 3: 1, 6: 4}[ctype]
    raw, stride, prev, rows = zlib.decompress(idat), w * bpp, bytearray(w * bpp), []
    for y in range(h):
        f, line = raw[y * (stride + 1)], bytearray(raw[y * (stride + 1) + 1:(y + 1) * (stride + 1)])
        for i in range(stride):
            a = line[i - bpp] if i >= bpp else 0
            b, c = prev[i], prev[i - bpp] if i >= bpp else 0
            if f == 1:
                line[i] = (line[i] + a) & 255
            elif f == 2:
                line[i] = (line[i] + b) & 255
            elif f == 3:
                line[i] = (line[i] + (a + b) // 2) & 255
            elif f == 4:
                p = a + b - c
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                line[i] = (line[i] + (a if pa <= pb and pa <= pc else b if pb <= pc else c)) & 255
        rows.append(line)
        prev = line
    px = []
    for line in rows:
        for x in range(w):
            if ctype == 6:
                px.append(tuple(line[x * 4:x * 4 + 4]))
            elif ctype == 2:
                px.append(tuple(line[x * 3:x * 3 + 3]) + (255,))
            else:
                i = line[x]
                px.append(plte[i] + ((trns[i] if trns and i < len(trns) else 255),))
    return w, h, px


def write_png(path, w, h, px):
    """Write RGBA pixels (row-major list of 4-tuples) as an 8-bit RGBA PNG."""
    raw = b''.join(b'\x00' + bytes(v for p in px[y * w:(y + 1) * w] for v in p) for y in range(h))

    def chunk(kind, body):
        return struct.pack('>I', len(body)) + kind + body + struct.pack('>I', zlib.crc32(kind + body) & 0xFFFFFFFF)
    with open(path, 'wb') as f:
        f.write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0))
                + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b''))


def hex_rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def read_palette(root):
    with io.open(os.path.join(root, PALETTE_PATH), encoding='utf-8') as f:
        return json.load(f)


def luminance(token):
    rgb = [channel / 255 for channel in hex_rgb(token)]
    linear = [channel / 12.92 if channel <= 0.04045 else ((channel + 0.055) / 1.055) ** 2.4
              for channel in rgb]
    return sum(channel * weight for channel, weight in zip(linear, (0.2126, 0.7152, 0.0722)))


def contrast(foreground, background):
    low, high = sorted((luminance(foreground), luminance(background)))
    return (high + 0.05) / (low + 0.05)


def palette_v2_errors(definition):
    """Check material values, runtime tints and the existing UI contrast thresholds."""
    ramps = definition.get('material_ramps', {})
    if not isinstance(ramps, dict) or ramps.keys() != MATERIALS:
        return [(PALETTE_PATH, 'ramps', 'material ramp names must match the Art Bible')]
    swatches = {colour['hex'] for colour in definition['colours']}
    errors = []
    for name, ramp in ramps.items():
        if not isinstance(ramp, dict):
            errors.append((PALETTE_PATH, 'ramps', f'{name} needs a material ramp object'))
            continue
        shades = ramp.get('shades', [])
        if not isinstance(shades, list) or not 3 <= len(shades) <= 6:
            errors.append((PALETTE_PATH, 'ramps', f'{name} needs three to six shades'))
        elif not all(isinstance(token, str) and token in swatches for token in shades):
            errors.append((PALETTE_PATH, 'ramps', f'{name} shades must use palette swatches'))
        elif any(luminance(a) >= luminance(b) for a, b in zip(shades, shades[1:])):
            errors.append((PALETTE_PATH, 'ramps', f'{name} shades must increase in luminance'))
        for role in MATERIAL_ROLES:
            token = ramp.get(role)
            if not isinstance(token, str) or token not in swatches:
                errors.append((PALETTE_PATH, 'ramps', f'{name} {role} must use a palette swatch'))

    tints = definition.get('scene_tints', {})
    if (not isinstance(tints, dict) or tints.keys() != REGIONS
            or not all(isinstance(token, str) and token in swatches for token in tints.values())):
        errors.append((PALETTE_PATH, 'tints', 'every Canto I region needs one tint from the palette'))
    for label, foreground, background, minimum in UI_CONTRAST:
        ratio = contrast(foreground, background)
        if foreground not in swatches or background not in swatches or ratio < minimum:
            errors.append((PALETTE_PATH, 'contrast', f'{label} must use palette colours and meet {minimum:.1f}:1'))
    return errors


def check_asset(asset, w, h, px, palette, outline):
    """Return a list of (code, message) for one decoded asset."""
    errs = []
    kind = asset.get('kind')
    if kind not in KINDS:
        return [('manifest', 'unknown kind %r' % kind)]
    opaque = {p[:3] for p in px if p[3] > 0}
    semi = sum(1 for p in px if 0 < p[3] < 255)
    if semi:
        errs.append(('alpha', '%d semi-transparent pixels' % semi))
    off = sorted(c for c in opaque if c not in palette or c in FORBIDDEN)
    if off:
        errs.append(('palette', 'colours outside the Luna Dust palette: ' + ', '.join('#%02X%02X%02X' % c for c in off[:6])))
    allowed = {hex_rgb(h) for h in asset.get('allowed', [])}
    extra = sorted(c for c in opaque if allowed and c not in allowed)
    if extra:
        errs.append(('allowed', 'colours outside the asset allowed list: ' + ', '.join('#%02X%02X%02X' % c for c in extra[:6])))
    cap = asset.get('max_colours', KINDS[kind])
    if len(opaque) > min(cap, KINDS[kind]):
        errs.append(('colours', '%d colours, limit %d for %s' % (len(opaque), min(cap, KINDS[kind]), kind)))
    cw, ch = asset.get('cell', [w, h])
    density = asset.get('density', 1)
    if type(density) is not int or density < 1 or cw % density or ch % density:
        errs.append(('density', 'cell dimensions must divide evenly by a positive integer density'))
    if w % cw or h % ch:
        errs.append(('cell', 'image %dx%d is not a grid of %dx%d cells' % (w, h, cw, ch)))
        return errs
    cols, frames = w // cw, (w // cw) * (h // ch)
    want = asset.get('frames')
    if want is not None and want != frames:
        errs.append(('cell', 'expected %d frames of %dx%d, found %d' % (want, cw, ch, frames)))
        return errs

    def at(x, y):
        return px[y * w + x]
    boxes = []
    for f in range(frames):
        ox, oy = (f % cols) * cw, (f // cols) * ch
        xs, ys, gaps = [], [], 0
        for y in range(ch):
            for x in range(cw):
                p = at(ox + x, oy + y)
                if p[3] == 0:
                    continue
                xs.append(x)
                ys.append(y)
                if asset.get('outline'):
                    edge = any(not (0 <= x + dx < cw and 0 <= y + dy < ch) or at(ox + x + dx, oy + y + dy)[3] == 0
                               for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                    if edge and p[:3] != outline:
                        gaps += 1
        if not xs:
            boxes.append(None)
            if asset.get('baseline'):
                errs.append(('baseline', 'frame %d is empty' % f))
            continue
        boxes.append((min(xs), min(ys), max(xs), max(ys)))
        if asset.get('baseline') and max(ys) != ch - 1:
            errs.append(('baseline', 'frame %d: feet on row %d, baseline is row %d' % (f, max(ys), ch - 1)))
        if gaps:
            errs.append(('outline', 'frame %d: %d edge pixels are not the #060707 outline' % (f, gaps)))
    limit = asset.get('max_bbox_jump')
    if limit is not None:
        for start, count in asset.get('sequences', [[0, frames]]):
            if start < 0 or start + count > frames:
                errs.append(('manifest', 'sequence [%d, %d] runs past %d frames' % (start, count, frames)))
                continue
            for f in range(start, start + count - 1):
                a, b = boxes[f], boxes[f + 1]
                if a and b and max(abs(i - j) for i, j in zip(a, b)) > limit:
                    errs.append(('bbox_jump', 'frames %d->%d: bounding box moves %d px (limit %d)'
                                 % (f, f + 1, max(abs(i - j) for i, j in zip(a, b)), limit)))
    return errs


def load_manifest(root):
    with io.open(os.path.join(root, 'art', 'assets.json'), encoding='utf-8') as f:
        return json.load(f)


def validate(root, manifest=None, palette_data=None):
    """Return (checked, [(path, code, message)]) for every asset in art/assets.json."""
    if palette_data is None:
        palette_data = read_palette(root)
    palette = {hex_rgb(colour['hex']) for colour in palette_data['colours']}
    outline = hex_rgb(palette_data['outline'])
    if manifest is None:
        manifest = load_manifest(root)
    out = palette_v2_errors(palette_data) if palette_data.get('format') == 'luna-dust-palette-v2' else []
    paths = set()
    for asset in manifest['assets']:
        name = asset['path']
        if name in paths:
            out.append((name, 'batch', 'duplicate manifest path'))
        paths.add(name)
        if manifest.get('format') == 'art-manifest-v2':
            batch = asset.get('batch')
            if not isinstance(batch, str) or not batch.strip():
                out.append((name, 'batch', 'expected one generation batch ID'))
        path = os.path.join(root, asset['path'])
        try:
            w, h, px = read_png(path)
        except (OSError, ValueError) as e:
            out.append((asset['path'], 'file', str(e)))
            continue
        out += [(asset['path'], c, m) for c, m in check_asset(asset, w, h, px, palette, outline)]
    return len(manifest['assets']), out


def main(argv):
    root = argv[1] if len(argv) > 1 else os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
    manifest = load_manifest(root)
    palette_data = read_palette(root)
    checked, errors = validate(root, manifest, palette_data)
    for path, code, msg in errors:
        print('ERROR %s [%s] %s' % (path, code, msg))
    print('art assets: %d checked, %d errors' % (checked, len(errors)))
    print('art placeholders: %d flagged' % sum(a.get('placeholder') is True for a in manifest['assets']))
    if palette_data.get('format') == 'luna-dust-palette-v2':
        for label, foreground, background, minimum in UI_CONTRAST:
            print(f'UI contrast {label}: {contrast(foreground, background):.2f}:1 (min {minimum:.1f}:1)')
    return 1 if errors else 0


if __name__ == '__main__':
    sys.exit(main(sys.argv))
