"""Pack recruit body keys into six-frame Godot clips at the D-54 combat scale."""

import argparse
from hashlib import sha256
import json

import numpy as np
from PIL import Image

from build_recruit_art import REF, ROOT, connected_subjects, limit_colors, publish
from build_recruit_walks import write
from derive_hero_normals import normal_image

CELL = 256
FLOOR = 244
OUTPUT = ROOT / 'game/assets/art/characters/recruits/combat'
SOURCES = REF / 'source/combat'
PROFILES = ROOT / 'art/pixellab/characters/recruit_combat_profiles.json'
RECORD = ROOT / 'art/pixellab/characters/recruit_combat.json'
NEAREST = Image.Resampling.NEAREST


def source_grid(path, columns, rows):
    figures = connected_subjects(path, columns * rows, minimum_fraction=0.004)
    ordered = sorted(figures, key=lambda figure: figure[1])
    return [[pose for _, _, pose in sorted(ordered[i:i + columns], key=lambda figure: figure[0])]
            for i in range(0, len(ordered), columns)]


def put(body, height, center, master=False):
    # Keep weapons and cloaks inside the frame when the V4 gesture extends far past the torso.
    width = round(body.width * height / body.height)
    if width > CELL - 16:
        height = round(height * (CELL - 16) / width)
        width = CELL - 16
    margin = width // 2 + 4
    center = max(margin, min(CELL - margin, center))
    scaled = body.resize((width, height), NEAREST if master else Image.Resampling.LANCZOS)
    out = Image.new('RGBA', (CELL, CELL))
    out.paste(scaled, (center - width // 2, FLOOR - height))
    return out


def foot_line(frame):
    box = frame.getbbox()
    if box is None:
        raise ValueError('empty keyframe')
    if box[3] == FLOOR:
        return frame
    aligned = Image.new('RGBA', (CELL, CELL))
    aligned.paste(frame, (0, FLOOR - box[3]))
    return aligned


def shift_weight(frame, lean, compress, offset=0):
    # Register motion to the planted boot and shear only by distance above that boot.
    sx, sy, ex, ey = frame.getbbox()
    image = frame.crop((sx, sy, ex, ey)).resize((ex - sx, ey - sy - compress), NEAREST)
    padded = Image.new('RGBA', (CELL, CELL))
    padded.paste(image, (sx + offset, FLOOR - image.height))
    shear = lean / image.height
    return padded.transform((CELL, CELL), Image.Transform.AFFINE, (1, shear, -shear * FLOOR, 0, 1, 0), NEAREST)


def resource(unit, clips, count, output=OUTPUT):
    path = (output / f'{unit}.png').relative_to(ROOT / 'game').as_posix()
    normal = (output / f'{unit}-normal.png').relative_to(ROOT / 'game').as_posix()
    lines = [f'[gd_resource type="SpriteFrames" load_steps={count + 4} format=3]', '',
             f'[ext_resource type="Texture2D" path="res://{path}" id="1"]',
             f'[ext_resource type="Texture2D" path="res://{normal}" id="2"]', '',
             '[sub_resource type="CanvasTexture" id="LitBody"]', 'diffuse_texture = ExtResource("1")',
             'normal_texture = ExtResource("2")']
    for index in range(count):
        x, y = index % 6 * CELL, index // 6 * CELL
        lines += ['', f'[sub_resource type="AtlasTexture" id="Frame_{index:02d}"]',
                  'atlas = SubResource("LitBody")', f'region = Rect2({x}, {y}, {CELL}, {CELL})', 'filter_clip = true']
    animations = []
    for clip, indices, timing in clips:
        frames = [f'{{"duration": {ms / 100.0}, "texture": SubResource("Frame_{index:02d}")}}'
                  for index, ms in zip(indices, timing, strict=True)]
        loop = str(clip == 'idle').lower()
        animations.append('{"frames": [' + ', '.join(frames) + f'], "loop": {loop}, "name": &"{clip}", "speed": 10.0' + '}')
    return '\n'.join(lines + ['', '[resource]', 'metadata/canto_skill_keys = true',
                              'animations = [', ',\n'.join(animations), ']', ''])


def pack(unit, profile, check):
    master = Image.open(REF / 'stills' / f'{unit}.png').convert('RGBA')
    colors = sorted({color[:3] for _, color in master.getcolors(256) if color[3] == 255})
    if not 1 <= len(colors) <= 16:
        raise ValueError(f'{unit}: invalid palette size')
    bounds = master.getbbox()
    scale = (bounds[3] - bounds[1]) / 156
    a, b = [SOURCES / f'{unit}-{group}.png' for group in ('a', 'b')]
    first = source_grid(a, 4, 3)
    second = source_grid(b, 3, len(profile['skills']) - 3)
    rest = put(master.crop(bounds), round(profile['idle_height'] * scale), 128, master=True)
    studies = [rest]
    for row, (height, mid) in zip(first, profile['reactions'], strict=True):
        studies.append(put(row[3], round(height * scale), 128 + round(mid * scale)))
    for row, attack in zip(first + second, profile['skills'].values(), strict=True):
        for pose, (height, mid) in zip(row[:3], attack['pose'], strict=True):
            studies.append(put(pose, round(height * scale), 128 + round(mid * scale)))
    palette = np.array(colors, dtype=np.int32)
    rest, guard, hit, death, *skill_keys = (foot_line(f) for f in limit_colors(studies, palette, len(colors)))
    if death.getbbox()[2] - death.getbbox()[0] < (FLOOR - death.getbbox()[1]) * 1.25:
        raise ValueError(f'{unit}: the death pose is still upright')
    recovery = shift_weight(rest, -2, 3)
    dodge = shift_weight(guard, -6, 4, -5)
    frames = [rest, guard, hit, dodge, death, recovery]
    contacts = set()
    clips = [('idle', [0], [1000]), ('guard', [1, 0], [180, 220]), ('hit', [2, 0], [160, 170]),
             ('dodge', [3, 0], [120, 210]), ('death', [2, 4], [110, 230])]
    for i, (skill, attack) in enumerate(profile['skills'].items()):
        windup, contact, follow = skill_keys[3 * i:3 * i + 3]
        contact_fingerprint = contact.tobytes()
        if contact_fingerprint in contacts:
            raise ValueError(f'{unit} {skill}: contact pose is shared with another skill')
        contacts.add(contact_fingerprint)
        anticipation = shift_weight(windup, 5, 8, 2)
        cycle = [rest, anticipation, windup, contact, follow, recovery]
        if len({frame.tobytes() for frame in cycle}) != 6:
            raise ValueError(f'{unit} {skill}: repeated key pose')
        first_cell = len(frames)
        frames += cycle
        clips.append((skill, range(first_cell, first_cell + 6), attack['ms']))
    atlas = Image.new('RGBA', (CELL * 6, CELL * (len(frames) // 6)))
    for i, frame in enumerate(frames):
        x0, y0, x1, y1 = frame.getbbox()
        if not (0 < x0 < x1 < CELL and 0 < y0 < y1 == FLOOR):
            raise ValueError(f'{unit} frame {i}: bad foot line or clipping')
        atlas.paste(frame, (i % 6 * CELL, i // 6 * CELL))
    path = OUTPUT / f'{unit}.png'
    publish(atlas, path, check)
    publish(normal_image(atlas), OUTPUT / f'{unit}-normal.png', check)
    write(path.with_suffix('.tres'), resource(unit, clips, len(frames)), check)
    print(f'{unit}: {len(profile["skills"])} character actions, {len(colors)} original palette colors')
    return {'sources': {p.relative_to(ROOT).as_posix(): sha256(p.read_bytes()).hexdigest() for p in (a, b)},
            'atlas': sha256(path.read_bytes()).hexdigest(), 'skills': list(profile['skills'])}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check', action='store_true')
    args = parser.parse_args()
    profile = json.loads(PROFILES.read_text(encoding='utf-8'))
    hires = {}
    comparison = {}
    for role, data in profile['actors'].items():
        pair = [f'{role}_r{i}' for i in (1, 2)]
        for unit in pair:
            hires[unit] = pack(unit, data, args.check)
        first, second = [np.asarray(Image.open(OUTPUT / f'{unit}.png').crop((0, 0, CELL, CELL)))[:, :, 3] > 0
                         for unit in pair]
        overlap = np.sum(first & second) / np.sum(first | second)
        if overlap >= 0.78:
            raise ValueError(f'{role}: recruits share a combat silhouette ({overlap:.3f})')
        comparison[role] = round(overlap, 3)
    result = {'art_source': 'host_image', 'generator': 'OpenAI ImageGen', 'cell': [CELL, CELL], 'foot': FLOOR,
              'contact_frame': 4, 'pose_reference': profile['source_commit'],
              'cycle': ['ready', 'anticipation', 'windup', 'contact', 'follow_through', 'recovery'],
              'idle_silhouette_overlap': comparison, 'variants': hires}
    write(RECORD, json.dumps(result, indent=2) + '\n', args.check)


if __name__ == '__main__':
    main()
