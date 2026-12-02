"""Pack base-class frames and the Awakened's T01 wake for Godot."""

import argparse
from hashlib import sha256
import io
import json
import subprocess

import numpy as np
from PIL import Image

from build_recruit_art import ROOT, connected_subjects, limit_colors, publish
from build_recruit_combat import resource as combat_resource
from build_recruit_walks import bodies, pack_walk, write
from derive_hero_normals import normal_image

SOURCE_REV = '0112ef8f6fe443f61655f7dbc530ff4f0f73de5b'
PHASE_ART = 'game/assets/art/phase65/'  # layout at SOURCE_REV, read from git history
FOLDER = ROOT / 'game/assets/art/characters/base'
STUDIES = ROOT / 'art/ref/characters/base/source'
RECORD = ROOT / 'art/pixellab/characters/base_characters.json'
CLASSES = {'rogue': 'rogue', 'barber': 'barber_surgeon', 'dustreader': 'dustreader', 'priestess': 'priestess'}
MAP_HEIGHTS = {'rogue': 47, 'barber': 49, 'dustreader': 49, 'priestess': 51}


def source_blob(path):
    return subprocess.check_output(['git', 'show', f'{SOURCE_REV}:{PHASE_ART}{path}'], cwd=ROOT)


def colors(image):
    return sorted({pixel[:3] for _, pixel in image.getcolors(2**16) if pixel[3] == 255})


def combat_pack(role, profile, check):
    base_path = 'skills/combat/' + CLASSES[role] + '.png'
    base_bytes = source_blob(base_path)
    keys_bytes = source_blob(profile['atlas'])
    base, keys = [Image.open(io.BytesIO(raster)).convert('RGBA') for raster in (base_bytes, keys_bytes)]
    swatches = colors(base)
    if len(swatches) > 16:
        raise ValueError(f'{role}: base palette exceeds 16 colors')
    rows = [row for row in profile['rows'] if 'clip' in row]
    reaction = next(row['row'] for row in profile['rows'] if 'reactions' in row)
    frames = [base.crop((256*i, 0, 256*(i+1), 256)) for i in range(4)]
    frames += [keys.crop((i*256, reaction*512, (i+1)*256, reaction*512+256)) for i in (1, 2)]
    clips = [('idle', [0], [1000]), ('guard', [1, 0], [180, 220]), ('hit', [2, 0], [160, 170]),
             ('dodge', [5, 0], [120, 210]), ('death', [4, 3], [110, 230]),
             ('hit_heavy', [4, 0], [160, 220])]
    for row in rows:
        first = len(frames)
        for phase in range(6):
            x, y = (phase % 3) * 256, (row['row'] * 2 + phase // 3) * 256
            frames.append(keys.crop((x, y, x + 256, y + 256)))
        clips.append((row['clip'], range(first, first + 6), row['timing_ms']))
    # Combat keys and idle already use the approved baseline. Preserve the reaction motion within the cell.
    frames = limit_colors(frames, np.array(swatches, dtype=np.int32), len(swatches))
    atlas = Image.new('RGBA', (1536, 256 * (len(frames) // 6)))
    for i, frame in enumerate(frames):
        box = frame.getbbox()
        if box is None or i >= 6 and box[3] != 244:
            raise ValueError(f'{role}: combat cell {i} lost its foot line')
        atlas.paste(frame, ((i % 6)*256, (i // 6)*256))
    output = FOLDER / 'combat'
    publish(atlas, output / f'{role}.png', check)
    publish(normal_image(atlas), output / f'{role}-normal.png', check)
    write(output / f'{role}.tres', combat_resource(role, clips, len(frames), output), check)
    return swatches, {'source_atlases': {base_path: sha256(base_bytes).hexdigest(),
                     profile['atlas']: sha256(keys_bytes).hexdigest()},
                     'skills': [r['clip'] for r in rows], 'timings_ms': {r['clip']: r['timing_ms'] for r in rows}}


def pack_wake(check):
    source = STUDIES / 'awakened-wake.png'
    rows = sorted(connected_subjects(source, 6, minimum_fraction=0.004), key=lambda figure: figure[1])
    poses = [pose for i in (0, 3) for _, _, pose in sorted(rows[i:i+3], key=lambda figure: figure[0])]
    approved = ROOT / 'game/assets/art/characters/heroes/awakened/awakened_map-atlas-00.png'
    swatches = colors(Image.open(approved).convert('RGBA'))
    frames = []
    for pose, height in zip(poses, (19, 22, 26, 31, 34, 39), strict=True):
        scale = min(height / pose.height, 28 / pose.width)
        piece = pose.resize((round(pose.width * scale), round(pose.height * scale)), Image.Resampling.LANCZOS)
        cel = Image.new('RGBA', (32, 48))
        cel.paste(piece, ((32-piece.width)//2, 45-piece.height))
        frames.append(cel)
    frames = limit_colors(frames, np.array(swatches, dtype=np.int32), min(len(swatches), 16))
    atlas = Image.new('RGBA', (32 * 6, 48))
    lines = ['[gd_resource type="SpriteFrames" load_steps=8 format=3]', '',
             '[ext_resource type="Texture2D" path="res://assets/art/characters/base/awakened_wake.png" id="1"]']
    clips = []
    for i, ms in enumerate((320, 150, 150, 160, 170, 220)):
        frame = frames[i]
        x0, y0, x1, y1 = frame.getbbox()
        if not (0 < x0 < x1 < 32 and 0 < y0 < y1 == 45):
            raise ValueError(f'wake frame {i+1} is clipped or lost its floor contact')
        atlas.paste(frame, (i*32, 0))
        lines += ['', f'[sub_resource type="AtlasTexture" id="Wake_{i}"]', 'atlas = ExtResource("1")',
                  f'region = Rect2({i * 32}, 0, 32, 48)', 'filter_clip = true']
        clips.append(f'{{"duration": {ms / 100.0}, "texture": SubResource("Wake_{i}")}}')
    lines += ['', '[resource]', 'animations = [{"frames": [' + ', '.join(clips)
              + '], "loop": false, "name": &"wake", "speed": 10.0}]', '']
    publish(atlas, FOLDER / 'awakened_wake.png', check)
    write(FOLDER / 'awakened_wake.tres', '\n'.join(lines), check)
    return {'source': source.relative_to(ROOT).as_posix(), 'sha256': sha256(source.read_bytes()).hexdigest(),
            'art_source': 'host_image', 'cell': [32, 48], 'foot': 45, 'frames': 6}


def main():
    args = argparse.ArgumentParser(description=__doc__)
    args.add_argument('--check', action='store_true')
    options = args.parse_args()
    registry = json.loads(source_blob('combat_v4/registry.json'))['actors']
    records = {}
    for role, source_role in CLASSES.items():
        swatches, combat = combat_pack(role, registry[source_role], options.check)
        source = STUDIES / f'{role}-walk.png'
        poses = bodies(source)
        atlas_hash = pack_walk(role, poses[:8], poses[8:], swatches, MAP_HEIGHTS[role], FOLDER / 'walk', options.check)
        records[role] = {'combat': combat, 'map': {'art_source': 'host_image', 'source': source.relative_to(ROOT).as_posix(),
                         'sha256': sha256(source.read_bytes()).hexdigest(), 'atlas': atlas_hash}}
    result = {'combat_reference': SOURCE_REV, 'builds': records, 'wake': pack_wake(options.check)}
    write(RECORD, json.dumps(result, indent=2) + '\n', options.check)
    print('Four base class combat sheets verified at 256 x 256')


if __name__ == '__main__':
    main()
