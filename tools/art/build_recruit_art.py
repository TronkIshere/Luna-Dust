"""Pack the #329 recruit masters and reviewed D-47 portrait strips from ImageGen sources."""

import argparse
import io
import json
from pathlib import Path

import numpy as np
from PIL import Image
from scipy.ndimage import find_objects, label


ROOT = Path(__file__).resolve().parents[2]
REF = ROOT / 'art/ref/characters/recruits'
PORTRAITS = ROOT / 'game/assets/art/portraits'
ROLES = ('knight', 'rogue', 'barber', 'dustreader', 'priestess')
MOODS = ('steady', 'strained', 'afraid', 'dying')
CONNECTIVITY = np.ones((3, 3), dtype=int)


def palette():
    definition = json.loads((ROOT / 'art/palette.json').read_text(encoding='utf-8'))
    return np.array([tuple(bytes.fromhex(row['hex'][1:])) for row in definition['colours']], dtype=np.int32)


def connected_subjects(path, count, minimum_fraction=0.011):
    rgba = np.array(Image.open(path).convert('RGBA'))
    components, _ = label(rgba[:, :, 3] >= 128, structure=CONNECTIVITY)
    areas = np.bincount(components.ravel())[1:]
    ids = np.argsort(areas)[-count:][::-1] + 1
    bounds = find_objects(components)
    if len(ids) != count or areas[ids[-1] - 1] < rgba.shape[0] * rgba.shape[1] * minimum_fraction:
        raise ValueError(f'{path.name}: expected {count} isolated subjects')
    if len(areas) > count and np.sort(areas)[-count - 1] > areas[ids[-1] - 1] * 0.12:
        raise ValueError(f'{path.name}: unexpected additional subject')

    subjects = []
    for component in ids:
        rows, cols = bounds[component - 1]
        pixels = rgba[rows, cols].copy()
        pixels[components[rows, cols] != component] = 0
        subjects.append(((cols.start + cols.stop) / 2, (rows.start + rows.stop) / 2, Image.fromarray(pixels)))
    return subjects


def registered(art, scale, size, foot):
    scaled = art.resize((round(art.width * scale), round(art.height * scale)), Image.Resampling.LANCZOS)
    canvas = Image.new('RGBA', size)
    canvas.paste(scaled, ((size[0] - scaled.width) // 2, foot - scaled.height))
    return canvas


def nearest(pixels, swatches):
    return ((pixels[:, None].astype(np.int32) - swatches) ** 2).sum(axis=2).argmin(axis=1)


def limit_colors(images, swatches, limit, reserved=()):
    source = [np.array(im) for im in images]
    masks = [rgb[:, :, 3] >= 128 for rgb in source]
    rgb = np.concatenate([im[mask, :3] for im, mask in zip(source, masks)])
    counts = np.bincount(nearest(rgb, swatches), minlength=len(swatches))
    for color in reserved:
        locked = tuple(bytes.fromhex(color))
        match = np.flatnonzero((swatches == locked).all(axis=1))
        if len(match) != 1:
            raise ValueError(f'missing reserved palette color {color}')
        counts[match[0]] = len(rgb) + 1
    chosen = swatches[np.argsort(-counts, kind='stable')[:limit]]
    output = []
    for im, mask in zip(source, masks):
        pixels = np.zeros_like(im)
        pixels[mask, :3] = chosen[nearest(im[mask, :3], chosen)]
        pixels[mask, 3] = 255
        output.append(Image.fromarray(pixels))
    return output


def body_pair(role, swatches):
    source = REF / 'source' / f'{role}-stills.png'
    art = [im for _, _, im in sorted(connected_subjects(source, 2), key=lambda row: row[0])]
    scale = min(156 / max(im.height for im in art), 170 / max(im.width for im in art))
    # The lens is small enough to lose its accent in a frequency-only palette.
    reserved = ('2E4A48', '5E8F8C') if role == 'dustreader' else ()
    frames = limit_colors([registered(im, scale, (192, 192), 179) for im in art], swatches, 16, reserved)
    first, second = [np.asarray(frame)[:, :, 3] == 255 for frame in frames]
    overlap = np.sum(first & second) / np.sum(first | second)
    if overlap >= 0.78:
        raise ValueError(f'{role}: recruits read as the same silhouette ({overlap:.3f})')
    return frames, overlap


def portrait_strip(art, swatches):
    scale = min(83 / max(im.height for im in art), 91 / max(im.width for im in art))
    frames = limit_colors([registered(im, scale, (96, 96), 93) for im in art], swatches, 32)
    if len({frame.tobytes() for frame in frames}) != len(art):
        raise ValueError('repeated portrait expression')
    strip = Image.new('RGBA', (96 * len(frames), 96))
    for index, frame in enumerate(frames):
        strip.paste(frame, (index * 96, 0))
    return strip


def expression_strips(role, swatches):
    source = REF / 'source' / f'{role}-expressions.png'
    # Use the isolated subjects rather than slicing at the nominal cell boundaries.
    # Some of the shoulders cross those boundaries without overlapping another portrait.
    ordered = sorted(connected_subjects(source, len(MOODS) * 2), key=lambda pose: pose[1])
    for row in (ordered[:len(MOODS)], ordered[len(MOODS):]):
        yield portrait_strip([im for _, _, im in sorted(row, key=lambda pose: pose[0])], swatches)


def publish(image, path, check):
    output = io.BytesIO()
    image.save(output, format='PNG', optimize=True)
    if check:
        if not path.is_file() or path.read_bytes() != output.getvalue():
            raise ValueError(f'out of date: {path.relative_to(ROOT)}')
    else:
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(output.getvalue())


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check', action='store_true')
    args = parser.parse_args()
    swatches = palette()
    for role in ROLES:
        body_swatches = swatches
        if role == 'knight':
            lock = (REF.parent / 'd54-characters-16.hex').read_text(encoding='utf-8')
            body_swatches = np.array([tuple(bytes.fromhex(row[1:])) for row in lock.splitlines()], dtype=np.int32)
        frames, overlap = body_pair(role, body_swatches)
        for index, frame in enumerate(frames, 1):
            publish(frame, REF / 'stills' / f'{role}_r{index}.png', args.check)
        for index, strip in enumerate(expression_strips(role, swatches), 1):
            publish(strip, PORTRAITS / f'{role}_r{index}.png', args.check)
        print(f'{role}: registered silhouette IoU {overlap:.3f}')
    merchant = connected_subjects(REF / 'source' / 'merchant-expressions.png', 3)
    poses = [im for _, _, im in sorted(merchant, key=lambda pose: pose[0])]
    publish(portrait_strip(poses, swatches), PORTRAITS / 'merchant.png', args.check)
    print('merchant: steady, surprised, doubtful')


if __name__ == '__main__':
    main()
