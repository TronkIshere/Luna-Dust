"""Pack Phase 6.5 top-down NPC poses into lit Godot SpriteFrames."""

import argparse

import numpy as np
from PIL import Image

from build_enemy_walk import output
from build_recruit_art import ROOT, connected_subjects, limit_colors, palette, publish
from derive_hero_normals import normal_image


SOURCE = ROOT / 'art/ref/characters/npcs/source'
ART = ROOT / 'game/assets/art/characters/canto_npcs'
CELL = (64, 96)
FOOT = 92
WALKING = ('julian', 'alice', 'dust_merchant', 'old_woman', 'child')
DIRECTIONS = ('S', 'W', 'E', 'N')
POSES = {
    'keepers': {'corwin': 74, 'marta': 67, 'ines': 75, 'odo': 64, 'pell': 72},
    'civilians': {'dust_merchant': 73, 'old_woman': 63, 'child': 45},
    'guests': {'julian': 74, 'alice': 70},
}


def register_pose(art, scale):
    scaled = art.resize((round(art.width * scale), round(art.height * scale)), Image.Resampling.LANCZOS)
    mask = np.asarray(scaled)[:, :, 3] >= 128
    _, xs = np.nonzero(mask[round(scaled.height * 0.86):])
    if not len(xs):
        raise ValueError('missing ground contact')
    # Using the lowest opaque pixels keeps the body anchored when an arm or prop moves.
    foot_x = np.quantile(xs, [0.1, 0.9]).mean()
    x = round(CELL[0] / 2 - foot_x)
    if x < 1 or x + scaled.width >= CELL[0]:
        raise ValueError('pose would clip at the cell edge')
    canvas = Image.new('RGBA', CELL)
    canvas.paste(scaled, (x, FOOT - scaled.height))
    return canvas


def atlas_pair(stills, art_height, swatches, npc):
    scale = min(art_height / max(im.height for im in stills), 48 / max(im.width for im in stills))
    poses = limit_colors([register_pose(im, scale) for im in stills], swatches, 16)
    a, b = [np.array(im)[:, :, 3] == 255 for im in poses]
    overlap = np.sum(a & b) / np.sum(a | b)
    if overlap < 0.7 or poses[0].tobytes() == poses[1].tobytes():
        raise ValueError(f'{npc}: poor or repeated idle registration (IoU {overlap:.3f})')
    if any(im.getbbox()[3] != FOOT for im in poses):
        raise ValueError(f'{npc}: pose moved off the foot line')
    atlas = Image.new('RGBA', (CELL[0] * len(poses), CELL[1]))
    for i, frame in enumerate(poses):
        atlas.paste(frame, (i * CELL[0], 0))
    return atlas, overlap


def idle_resource(npc):
    return f'''[gd_resource type="SpriteFrames" load_steps=6 format=3]

[ext_resource type="Texture2D" path="res://assets/art/characters/canto_npcs/{npc}.png" id="1_diffuse"]
[ext_resource type="Texture2D" path="res://assets/art/characters/canto_npcs/{npc}-normal.png" id="2_normal"]

[sub_resource type="CanvasTexture" id="LitAtlas"]
diffuse_texture = ExtResource("1_diffuse")
normal_texture = ExtResource("2_normal")

[sub_resource type="AtlasTexture" id="Idle"]
atlas = SubResource("LitAtlas")
region = Rect2(0, 0, 64, 96)
filter_clip = true

[sub_resource type="AtlasTexture" id="Gesture"]
atlas = SubResource("LitAtlas")
region = Rect2(64, 0, 64, 96)
filter_clip = true

[resource]
animations = [{{
"frames": [{{"duration": 6.0, "texture": SubResource("Idle")}},
{{"duration": 1.0, "texture": SubResource("Gesture")}}],
"loop": true,
"name": &"idle",
"speed": 2.0
}}]
'''


def resource(npc, walking=False):
    if not walking:
        return idle_resource(npc)
    atlas_root = 'res://assets/art/characters/canto_npcs/'
    lines = []
    frame_sets = [
        (npc, 'IdleArt', [(0, 0), (64, 0)], [('idle', 2.0, [6.0, 1.0])]),
    ]
    frame_sets.append((
        f'walk/{npc}', 'WalkArt',
        [(x * CELL[0], y * CELL[1]) for y in range(4) for x in range(4)],
        [(f'walk_{direction}', 8.0 if npc == 'child' else 6.0, [1.0] * 4) for direction in DIRECTIONS],
    ))
    load_steps = 1 + sum(3 + len(cells) for _, _, cells, _ in frame_sets)
    lines += [f'[gd_resource type="SpriteFrames" load_steps={load_steps} format=3]', '']
    for source, name, _, _ in frame_sets:
        lines += [
            f'[ext_resource type="Texture2D" path="{atlas_root}{source}.png" id="{name}_diffuse"]',
            f'[ext_resource type="Texture2D" path="{atlas_root}{source}-normal.png" id="{name}_normal"]',
        ]
    clips = []
    for _, name, cells, animations in frame_sets:
        lines += [
            '', f'[sub_resource type="CanvasTexture" id="{name}"]',
            f'diffuse_texture = ExtResource("{name}_diffuse")',
            f'normal_texture = ExtResource("{name}_normal")',
        ]
        # Retain the exact old idle rectangles. New directional cells share the same foot line.
        ids = []
        for index, (x, y) in enumerate(cells):
            slot = f'{name}_{index}'
            ids.append(slot)
            lines += [
                '', f'[sub_resource type="AtlasTexture" id="{slot}"]',
                f'atlas = SubResource("{name}")',
                f'region = Rect2({x}, {y}, {CELL[0]}, {CELL[1]})',
                'filter_clip = true',
            ]
        start = 0
        for animation, speed, durations in animations:
            usages = [
                f'{{"duration": {duration}, "texture": SubResource("{ids[start + i]}")}}'
                for i, duration in enumerate(durations)
            ]
            clips.append(
                '{"frames": [' + ', '.join(usages) +
                f'], "loop": true, "name": &"{animation}", "speed": {speed}' + '}'
            )
            start += len(durations)
    return '\n'.join(lines + ['', '[resource]', 'animations = [', ',\n'.join(clips), ']', ''])


def make_walk_atlas(npc, idle_atlas):
    source = SOURCE / f'walk-{npc}.png'
    figures = sorted(connected_subjects(source, 16, minimum_fraction=0.009), key=lambda pose: pose[1])
    rows = [
        [im for _, _, im in sorted(figures[start:start + 4], key=lambda pose: pose[0])]
        for start in range(0, 16, 4)
    ]
    idle_bounds = idle_atlas.crop((0, 0, *CELL)).getbbox()
    height = idle_bounds[3] - idle_bounds[1]
    poses = [pose for row in rows for pose in row]
    scale = min(height / max(pose.height for pose in poses), 52 / max(pose.width for pose in poses))
    idle_colors = sorted({rgb for _, rgb in idle_atlas.getcolors(255) if rgb[3] == 255})
    frames = limit_colors(
        [register_pose(pose, scale) for pose in poses], np.array([p[:3] for p in idle_colors], dtype=np.int32), 16,
    )
    atlas = Image.new('RGBA', (CELL[0] * 4, CELL[1] * 4))
    for index, frame in enumerate(frames):
        if frame.getbbox()[3] != FOOT:
            raise ValueError(f'{npc} walk frame {index + 1}: foot line moved')
        atlas.paste(frame, (index % 4 * CELL[0], index // 4 * CELL[1]))
    for row, direction in enumerate(DIRECTIONS):
        clip = frames[row * 4:row * 4 + 4]
        if len({frame.tobytes() for frame in clip}) != len(clip):
            raise ValueError(f'{npc} {direction}: repeated walk frame')
    return atlas


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check', action='store_true')
    args = parser.parse_args()
    swatches = palette()
    for batch, people in POSES.items():
        width = len(people)
        source = SOURCE / f'{batch}.png'
        figures = sorted(connected_subjects(source, width * 2), key=lambda row: row[1])
        top = sorted(figures[:width], key=lambda row: row[0])
        bottom = sorted(figures[width:], key=lambda row: row[0])
        for (npc, height), idle, gesture in zip(people.items(), top, bottom):
            atlas, overlap = atlas_pair((idle[2], gesture[2]), height, swatches, npc)
            publish(atlas, ART / f'{npc}.png', args.check)
            publish(normal_image(atlas), ART / f'{npc}-normal.png', args.check)
            walking = npc in WALKING
            if walking:
                walk = make_walk_atlas(npc, atlas)
                publish(walk, ART / 'walk' / f'{npc}.png', args.check)
                publish(normal_image(walk), ART / 'walk' / f'{npc}-normal.png', args.check)
            output(ART / f'{npc}.tres', resource(npc, walking).encode('utf-8'), args.check)
            print(f'{npc}: idle overlap={overlap:.3f}')


if __name__ == '__main__':
    main()
