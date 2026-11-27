"""Register six-key hero skill sheets from the approved combat art."""

import json
import re

import cv2
import numpy as np
from PIL import Image

from build_enemy_combat import ART, CONTACT, COUNT, DEFAULT_TIMING, ROOT, TweenPoses
from derive_hero_normals import normal_image

INDEX = ART / 'skills/combat/attack_art.json'
BASE = ROOT / 'game/assets/art/characters/d54'
GUARD = {'knight_interpose', 'knight_brace', 'awakened_defensive_stance', 'julian_cover', 'priestess_benediction'}


def cut(sheet, index, width, height):
    return np.array(sheet.crop((index * width, 0, (index + 1) * width, height)))


def native(role):
    path = BASE / role
    data = (path / f'{role}_combat.tres').read_text(encoding='utf-8')
    with Image.open(path / f'{role}_combat-atlas-00.png') as source:
        atlas = source.convert('RGBA')
    cells = {}
    for name, x, y in re.findall(r'id="(AtlasTexture_\w+)"\]\s*atlas[^\n]*\nregion = Rect2\((\d+), (\d+), 256, 256\)', data):
        x, y = int(x), int(y)
        cells[name] = np.array(atlas.crop((x, y, x + 256, y + 256)))
    return {
        name: [cells[frame] for frame in re.findall(r'"texture": SubResource\("(AtlasTexture_\w+)"\)', keys)]
        for keys, name in re.findall(r'"frames": \[(.*?)\],\s*"loop": \w+,\s*"name": &"([^"]+)"', data, re.S)
    }


def grounded(pixels, factor):
    rgba = Image.fromarray(pixels)
    box = rgba.getbbox()
    cutout = rgba.crop(box)
    size = tuple(round(value * factor) for value in cutout.size)
    cutout = cutout.resize(size, Image.Resampling.NEAREST)
    canvas = Image.new('RGBA', (256, 256))
    canvas.paste(cutout, ((256 - size[0]) // 2, 244 - size[1]))
    return np.array(canvas)


def keyframes(id, idle, skill, peak, hold, guard):
    if id == 'rogue_backstab':
        return skill + [idle[0]]
    anticipate = skill[0] if len(skill) > 1 else idle[0]
    impact = skill[peak]
    carry = skill[-1] if len(skill) > 1 and peak < len(skill) - 1 else idle[-1]
    poses = [idle[0], anticipate, impact, carry, idle[-1]]
    transition = TweenPoses(poses)
    frames = [poses[0], poses[1], transition.between(1, 2, 0.43), poses[2], poses[3], poses[4]]
    seen = set()
    for i, frame in enumerate(frames):
        if frame.tobytes() in seen:
            # Keep the planted feet. A small hip/shoulder lean separates poses that share a source key.
            strength = 4 if hold or guard else 9
            grid = transition.grid.copy()
            grid[:, :, 0] += (i - 2) * strength * ((244 - grid[:, :, 1]) / 244) ** 2
            frames[i] = cv2.remap(frame, grid, None, cv2.INTER_NEAREST)
        seen.add(frames[i].tobytes())
    return frames


def main():
    data = json.loads(INDEX.read_text(encoding='utf-8'))
    poses = json.loads((ART / 'ui_art.json').read_text(encoding='utf-8'))['poses']
    roster = json.loads((ROOT / 'content/cantos/canto_01/classes.json').read_text(encoding='utf-8'))
    registry = ROOT / 'art/assets.json'
    out = ART / 'skills/combat/keys'
    out.mkdir(parents=True, exist_ok=True)
    rows = []
    old = data['attacks']
    profiles = {}
    for member in roster['classes'] + roster['prologue']['kits']:
        role = member['id'].removeprefix('canto1:')
        base = native(role) if role in {'knight', 'awakened'} else {}
        fighter = data['cast'].setdefault(role, {'clips': {}})
        source = None if base else Image.open(ART / fighter['atlas']).convert('RGBA')
        idle = base['idle'] if base else [cut(source, i, 256, 256) for i in fighter['clips']['idle'][0]]
        skills = member['skills']
        sheet = Image.new('RGBA', (3 * 256, len(skills) * 2 * 256))
        for row, ability in enumerate(skills):
            id = ability['id'].split(':')[-1]
            clip = id.removeprefix(role + '_') if base else id
            motion = old.get(id, {}).get('motion', 'hold')
            if clip in base:
                keys = base[clip]
                peak = 1 if len(keys) > 1 else 0
            elif id in fighter['clips']:
                keys = [cut(source, i, 256, 256) for i in fighter['clips'][id][0]]
                peak = 3 if id == 'rogue_backstab' else 1
            else:
                path, start, count = poses[id]
                with Image.open(ART / path) as art:
                    art = art.convert('RGBA')
                    role_scale = 1.30 if role == 'rogue' else 1.50
                    keys = [grounded(cut(art, i, 128, 160), role_scale) for i in range(start, start + count)]
                peak = len(keys) // 2
            sequence = keyframes(id, idle, keys, peak, motion == 'hold', id in GUARD)
            assert len(sequence) == COUNT, id
            for i, pixels in enumerate(sequence):
                sheet.paste(Image.fromarray(pixels), (i % 3 * 256, (row * 2 + i // 3) * 256))
            timing = DEFAULT_TIMING
            if motion in {'bash', 'charge', 'saw'}:
                timing = [100, 150, 140, 150, 130, 150]
            elif motion in {'jab', 'tap'}:
                timing = [80, 85, 80, 105, 100, 120]
            profiles[id] = dict(clip=clip, contact=CONTACT, motion=motion, timing_ms=timing, row=row,
                                weight='heavy' if motion in {'bash', 'charge', 'saw'} else 'light',
                                role=role, target=ability['target'], kind=ability['kind'])
        path = out / f'{role}.png'
        sheet.save(path, optimize=True)
        normal_image(sheet).save(out / f'{role}_normal.png', optimize=True)
        fighter['key_atlas'] = path.relative_to(ART).as_posix()
        fighter['key_normal'] = (out / f'{role}_normal.png').relative_to(ART).as_posix()
        rows.append(dict(path=path.relative_to(ROOT).as_posix(), kind='world_sprite', cell=[256, 256],
                         frames=COUNT * len(skills), batch=f'sheet_{"barber" if role == "barber_surgeon" else role}'))
    assert profiles.keys() == poses.keys(), profiles.keys() ^ poses.keys()
    data['attacks'] = profiles
    INDEX.write_text(json.dumps(data, indent=1) + '\n', encoding='utf-8')
    old = registry.read_text(encoding='utf-8').splitlines()
    old = [line for line in old if '"path": "game/assets/art/phase65/skills/combat/keys/' not in line]
    index = next(i for i, line in enumerate(old) if '"path": "game/assets/art/phase65/skills/combat/rogue.png"' in line)
    old[index:index] = ['  ' + json.dumps(row) + ',' for row in rows]
    registry.write_text('\n'.join(old) + '\n', encoding='utf-8')
    print(f'{len(profiles)} hero skills × {COUNT} registered keys')


if __name__ == '__main__':
    main()
