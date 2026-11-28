"""Pack the two directional recruit contact studies into 64 px Godot walks."""

import argparse
from hashlib import sha256
import json

import numpy as np
from PIL import Image

from build_recruit_art import REF, ROLES, ROOT, connected_subjects, limit_colors, publish

CELL = 64
FOOT = 59  # Same floor line as the approved D-54 Knight walk.
DIRECTIONS = ('S', 'SE', 'E', 'NE', 'N', 'NW', 'W', 'SW')
OUTPUT = ROOT / 'game/assets/art/characters/recruits/walk'
SOURCES = REF / 'source/walk'
RECORD = ROOT / 'art/pixellab/characters/recruit_walks.json'


def bodies(path):
    subjects = sorted(connected_subjects(path, 16, minimum_fraction=0.005), key=lambda row: row[1])
    return [body for i in range(0, 16, 4) for _, _, body in sorted(subjects[i:i + 4], key=lambda row: row[0])]


def register(body, height):
    # Anchor from the lower chest rather than the blade, staff or leading boot.
    resized = body.resize((round(body.width * height / body.height), height), Image.Resampling.LANCZOS)
    alpha = np.array(resized.getchannel('A'))
    torso = np.where(alpha[height * 3 // 8:height * 5 // 8] >= 128)[1]
    mid = round((np.quantile(torso, 0.25) + np.quantile(torso, 0.75)) / 2)
    out = Image.new('RGBA', (CELL, CELL))
    out.paste(resized, (CELL // 2 - mid, FOOT - height))
    return out


def passing(contact, lean):
    # Compress the leading step as weight passes over the planted foot.
    # The upper body lifts a pixel and the registered foot line stays fixed.
    canvas = Image.new('RGBA', (CELL, CELL))
    top = contact.getbbox()[1]
    hip = top + (FOOT - top) * 3 // 5
    for y in range(top - 1, FOOT):
        source_y = y + int(y < hip)
        reach = round(max(0, y - hip) / (FOOT - hip) * lean)
        row = contact.crop((0, source_y, CELL, source_y + 1))
        canvas.paste(row, (reach, y))
    return canvas


def write(path, value, check):
    data = value.encode('utf-8')
    if check:
        if not path.is_file() or path.read_bytes() != data:
            raise ValueError(f'out of date: {path.relative_to(ROOT)}')
    else:
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(data)


def sprite_frames(unit_id, output):
    path = (output / f'{unit_id}.png').relative_to(ROOT / 'game').as_posix()
    lines = ['[gd_resource type="SpriteFrames" load_steps=34 format=3]', '',
             f'[ext_resource type="Texture2D" path="res://{path}" id="1"]']
    clips = []
    for y, direction in enumerate(DIRECTIONS):
        frames = []
        for x, duration in enumerate((1.1, 0.9, 1.1, 0.9)):
            key = f'{direction}_{x}'
            lines += ['', f'[sub_resource type="AtlasTexture" id="{key}"]', 'atlas = ExtResource("1")',
                      f'region = Rect2({x * CELL}, {y * CELL}, {CELL}, {CELL})', 'filter_clip = true']
            frames.append(f'{{"duration": {duration}, "texture": SubResource("{key}")}}')
        clips.append('{"frames": [' + ', '.join(frames) + f'], "loop": true, "name": &"walk_{direction}", "speed": 10.0' + '}')
    return '\n'.join(lines + ['', '[resource]', 'animations = [', ',\n'.join(clips), ']', ''])


def pack_walk(unit_id, contacts_a, contacts_b, colors, body_height, output, check):
    images = [register(body, body_height) for body in contacts_a + contacts_b]
    frames = limit_colors(images, np.array(colors, dtype=np.int32), len(colors))
    sheet = Image.new('RGBA', (4 * CELL, 8 * CELL))
    for y, direction in enumerate(DIRECTIONS):
        a, b = frames[y], frames[y + 8]
        horizontal_reach = 2 if 'E' in direction else -2 if 'W' in direction else 1
        cycle = [a, passing(a, -horizontal_reach), b, passing(b, horizontal_reach)]
        if len({frame.tobytes() for frame in cycle}) != 4:
            raise ValueError(f'{unit_id} {direction}: repeated gait frame')
        for x, frame in enumerate(cycle):
            left, top, right, foot = frame.getbbox()
            if not (0 < left < right < CELL and 0 < top < foot == FOOT):
                raise ValueError(f'{unit_id} {direction}: invalid canvas or foot line')
            sheet.paste(frame, (CELL * x, CELL * y))
    path = output / f'{unit_id}.png'
    publish(sheet, path, check)
    write(path.with_suffix('.tres'), sprite_frames(unit_id, output), check)
    print(f'{unit_id}: eight heading loops at 64×64, {len(colors)} master colors, {body_height}px body height')
    return sha256(path.read_bytes()).hexdigest()


def build(unit_id, contacts_a, contacts_b, check):
    master = Image.open(REF / 'stills' / f'{unit_id}.png').convert('RGBA')
    colors = sorted({pixel[:3] for _, pixel in master.getcolors(256) if pixel[3] == 255})
    assert len(colors) <= 16
    body_height = round((master.getbbox()[3] - master.getbbox()[1]) * 51 / 156)
    return pack_walk(unit_id, contacts_a, contacts_b, colors, body_height, OUTPUT, check)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check', action='store_true')
    args = parser.parse_args()
    records = {}
    for role in ROLES:
        sources = [SOURCES / f'{role}-{contact}.png' for contact in ('a', 'b')]
        first, second = map(bodies, sources)
        atlases = {}
        for i in range(2):
            unit = f'{role}_r{i + 1}'
            atlases[unit] = build(unit, first[8 * i:8 * i + 8], second[8 * i:8 * i + 8], args.check)
        records[role] = {
            'source': {p.relative_to(ROOT).as_posix(): sha256(p.read_bytes()).hexdigest() for p in sources},
            'atlases': atlases,
        }
    manifest = {'art_source': 'host_image', 'generator': 'OpenAI ImageGen', 'cell': [64, 64], 'foot': FOOT,
                'headings': DIRECTIONS, 'cycle': ['contact_a', 'passing_a', 'contact_b', 'passing_b'],
                'classes': records}
    write(RECORD, json.dumps(manifest, indent=2) + '\n', args.check)


if __name__ == '__main__':
    main()
