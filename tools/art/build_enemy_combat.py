"""Bake indexed-color combat in-betweens from the approved Canto I sheets.

Requires the art pipeline's Pillow and NumPy, plus opencv-python-headless.
The entries name source poses in order and the pose that owns the cue.
"""

from pathlib import Path
import hashlib
import json

import cv2
import numpy as np
from PIL import Image

from derive_hero_normals import normal_image

ROOT = Path(__file__).resolve().parents[2]
ART = ROOT / 'game/assets/art/phase65'
MAP = ROOT / 'game/assets/art/enemies/enemy_art.json'
PACK = ROOT / 'content/cantos/canto_01/enemies.json'

# Source pose indices, contact pose (0-based), movement, visual effect, placement, color.
MOVES = {
    'repeater': {
        'repeater_cut': ([0, 2, 3, 4, 1], 2, 'step', 'slash_arc', 'target', None),
    },
    'dust_root': {
        'dust_root_entwine': ([0, 2, 3, 4, 1], 2, 'hold', 'threads', 'bridge', '#9A6FB5'),
        'dust_root_siphon': ([1, 5, 6, 2, 0], 2, 'hold', 'heal_glow', 'caster', '#8FC7C4'),
    },
    'lamp_keeper': {
        'lamp_keeper_flare': ([0, 2, 3, 4, 1], 2, 'hold', 'dust_bolt', 'travel', '#E5C684'),
        'lamp_keeper_dim': ([1, 2, 5, 6, 0], 2, 'hold', 'amber_haze', 'target', '#6F7FB8'),
        'lamp_keeper_tend': ([0, 1, 4, 2, 0], 2, 'hold', 'heal_glow', 'target', '#C9B26A'),
    },
    'crystal_sentinel': {
        'crystal_sentinel_hammer': ([0, 2, 3, 4, 1], 2, 'bash', 'impact_sparks', 'target', '#B8862B'),
        'crystal_sentinel_ward': ([1, 2, 5, 6, 0], 2, 'hold', 'silver_seams', 'target', '#8FC7C4'),
    },
    'ossuary_hound': {
        'ossuary_hound_leap': ([0, 2, 5, 3, 4, 1], 3, 'leap', 'impact_sparks', 'target', None),
        'ossuary_hound_bite': ([0, 2, 3, 4, 1], 2, 'jab', 'slash_arc', 'target', None),
    },
    'tide_eye': {
        'tide_eye_bite': ([0, 2, 3, 4, 1], 2, 'jab', 'slash_arc', 'target', '#8FC7C4'),
    },
    'maddened_merfolk': {
        'maddened_merfolk_lunge': ([0, 2, 3, 4, 1], 2, 'leap', 'thrust_streak', 'target', '#8FC7C4'),
        'maddened_merfolk_rake': ([1, 5, 3, 6, 0], 2, 'step', 'slash_arc', 'target', '#9A6FB5'),
    },
    'shellback': {
        'shellback_crush': ([0, 2, 3, 4, 1], 2, 'bash', 'impact_sparks', 'target', None),
        'shellback_withdraw': ([1, 2, 7, 6, 0], 2, 'hold', 'silver_seams', 'caster', '#8FC7C4'),
    },
    'tide_caller': {
        'tide_caller_conch': ([0, 2, 3, 4, 1], 2, 'hold', 'reveal_rings', 'travel', '#8FC7C4'),
        'tide_caller_lash': ([1, 2, 4, 5, 0], 2, 'jab', 'slash_arc', 'target', None),
    },
    'dust_drowned_miner': {
        'dust_drowned_miner_pick': ([0, 5, 2, 3, 4, 1], 3, 'step', 'stone_shards', 'target', None),
        'dust_drowned_miner_murmur': ([1, 2, 5, 6, 0], 2, 'hold', 'dust_grains', 'travel', '#6F7FB8'),
    },
    'root_mother': {
        'root_mother_entangle': ([0, 3, 4, 5, 6, 7, 1], 3, 'hold', 'threads', 'bridge', '#9A6FB5'),
        'root_mother_feed': ([0, 2, 8, 12, 8, 2, 1], 3, 'hold', 'heal_glow', 'caster', '#9A6FB5'),
        'root_mother_sprout': ([0, 1, 3, 14, 3, 2, 1], 3, 'hold', 'dust_grains', 'ground', '#8FC7C4'),
        'root_mother_uproot': ([0, 2, 12, 13, 14, 15], 3, 'hold', 'silver_seams', 'ground', '#9A6FB5'),
        'root_mother_corpse_pull': ([15, 12, 8, 9, 10, 11, 14], 3, 'hold', 'threads', 'bridge', '#C6C6BA'),
    },
    'moonwatch_beast': {
        'moonwatch_beast_maul_chained': ([0, 2, 4, 5, 6, 7, 1], 3, 'tether', 'slash_arc', 'target', None),
        'moonwatch_beast_howl': ([0, 8, 9, 10, 9, 7, 1], 3, 'hold', 'reveal_rings', 'travel', '#6F7FB8'),
        'moonwatch_beast_break_chain': ([0, 8, 12, 13, 14, 15], 3, 'hold', 'stone_shards', 'caster', '#6F7FB8'),
        'moonwatch_beast_maul': ([15, 3, 4, 6, 5, 7, 14], 3, 'step', 'slash_arc', 'target', '#D2D2C6'),
        'moonwatch_beast_pounce': ([15, 2, 3, 4, 5, 6, 14], 3, 'leap', 'impact_sparks', 'target', '#D2D2C6'),
    },
    'tide_eye_matriarch': {
        'tide_eye_matriarch_bite': ([0, 2, 3, 4, 5, 6, 1], 3, 'hold', 'slash_arc', 'target', '#8FC7C4'),
        'tide_eye_matriarch_brood_call': ([0, 2, 7, 11, 10, 11, 1], 3, 'hold', 'dust_grains', 'ground', '#8FC7C4'),
        'tide_eye_matriarch_high_tide': ([0, 7, 8, 9, 10, 8, 1], 3, 'hold', 'reveal_rings', 'bridge', '#8FC7C4'),
        'tide_eye_matriarch_wake_eyes': ([0, 8, 12, 13, 14, 15], 3, 'hold', 'reveal_rings', 'caster', '#8FC7C4'),
        'tide_eye_matriarch_gaze': ([15, 12, 14, 15, 14, 13, 15], 3, 'hold', 'stun_stars', 'target', '#8FC7C4'),
        'tide_eye_matriarch_spring_tide': ([15, 12, 8, 9, 4, 10, 14], 3, 'hold', 'rally_arcs', 'bridge', '#C6E6E2'),
    },
    'tidewarden': {
        'tidewarden_still': ([0, 1, 2, 8, 2, 1, 0], 3, 'hold', 'silver_seams', 'caster', '#8FC7C4'),
        'tidewarden_undertow': ([0, 2, 3, 5, 6, 7, 1], 3, 'hold', 'rally_arcs', 'bridge', '#C9B26A'),
        'tidewarden_crush': ([0, 2, 4, 6, 5, 7, 1], 3, 'hold', 'impact_sparks', 'target', '#B5483A'),
        'tidewarden_murmur': ([0, 8, 11, 13, 11, 8, 1], 3, 'hold', 'reveal_rings', 'travel', '#6F7FB8'),
        'tidewarden_shudder': ([0, 2, 12, 13, 14, 15], 3, 'hold', 'stone_shards', 'ground', '#8FC7C4'),
    },
}

PHASE_TELLS = {'root_mother_uproot', 'moonwatch_beast_break_chain', 'tide_eye_matriarch_wake_eyes', 'tidewarden_shudder'}
EARLY_CUES = {'ossuary_hound_bite', 'tide_eye_bite', 'tide_eye_matriarch_bite', 'moonwatch_beast_pounce'}
LATE_CUES = {'root_mother_feed', 'root_mother_corpse_pull', 'tide_eye_matriarch_high_tide', 'tidewarden_crush'}


class TweenPoses:
    def __init__(self, poses):
        self.poses = poses
        height, width = poses[0].shape[:2]
        self.grid = np.stack(np.meshgrid(np.arange(width), np.arange(height)), axis=-1).astype(np.float32)
        self.grey = []
        for pose in poses:
            shade = cv2.cvtColor(pose[:, :, :3], cv2.COLOR_RGB2GRAY)
            self.grey.append(np.where(pose[:, :, 3] > 0, 74 + shade // 2, 0).astype(np.uint8))
        self.flows = {}

    def warp(self, start, end, fraction):
        fraction = np.float32(fraction)
        pair = (start, end)
        if pair not in self.flows:
            self.flows[pair] = cv2.calcOpticalFlowFarneback(
                self.grey[start], self.grey[end], None, 0.5, 3, 15, 3, 5, 1.2, 0)
        flow = self.flows[pair]
        position = self.grid - fraction * flow
        position = self.grid - fraction * cv2.remap(flow, position, None, cv2.INTER_LINEAR)
        return cv2.remap(self.poses[start], position, None, cv2.INTER_NEAREST)

    def between(self, start, end, fraction):
        if fraction <= 0 or start == end:
            return self.poses[start].copy()
        if fraction >= 1:
            return self.poses[end].copy()
        # Use the nearer pose's texture and binary alpha. Blending RGBA would create ghost limbs.
        if fraction < 0.5:
            return self.warp(start, end, fraction)
        return self.warp(end, start, 1 - fraction)


def shift(pixels, x, y):
    height, width = pixels.shape[:2]
    transform = np.float32([[1, 0, x], [0, 1, y]])
    return cv2.warpAffine(pixels, transform, (width, height), flags=cv2.INTER_NEAREST)


def add_echo(pixels):
    echo = shift(pixels, 4, -1)
    y, x = np.indices(pixels.shape[:2])
    echo[(x + y) % 2 != 0] = 0
    return np.where(pixels[:, :, 3, None] > 0, pixels, echo)


def recolor(pixels, original, replacement):
    mask = np.all(pixels[:, :, :3] == original, axis=-1) & (pixels[:, :, 3] > 0)
    pixels[mask, :3] = replacement


def bake_sequence(interpolator, skill, poses, pivot, count, contact):
    before = np.linspace(0, contact, pivot + 1)
    after = np.linspace(contact, count - 1, len(poses) - pivot)
    times = np.concatenate((before[:-1], after))
    sequence = []
    seen = set()
    for number in range(count):
        position = np.interp(number, times, np.arange(len(poses)))
        key = min(int(position), len(poses) - 2)
        fraction = position - key
        # Hold each extreme briefly and accelerate through the approach to the key.
        fraction = fraction * fraction * (3 - 2 * fraction)
        pixels = interpolator.between(poses[key], poses[key + 1], fraction)
        if skill == 'repeater_cut' and number == contact:
            pixels = add_echo(pixels)
        if skill == 'shellback_withdraw' and abs(number - contact) <= 1:
            height, width = pixels.shape[:2]
            tuck = 0.84 if number == contact else 0.92
            transform = np.float32([[1, 0, 0], [0, tuck, (height - 1) * (1 - tuck)]])
            pixels = cv2.warpAffine(pixels, transform, (width, height), flags=cv2.INTER_NEAREST)
            if number == contact:
                recolor(pixels, (198, 198, 186), (143, 199, 196))
        if skill.startswith('dust_root_'):
            # Reserve one existing accent slot for the violet Blight tell.
            recolor(pixels, (94, 143, 140), (143, 199, 196))
            if skill == 'dust_root_entwine' and number in (contact - 1, contact):
                recolor(pixels, (143, 199, 196), (154, 111, 181))
        if skill == 'tide_eye_matriarch_wake_eyes':
            column = interpolator.grid[:, :, 0]
            centre = 20 + number * 8
            mask = np.all(pixels[:, :, :3] == (94, 143, 140), axis=-1)
            mask &= (np.abs(column - centre) <= 16) & (pixels[:, :, 3] > 0)
            pixels[mask, :3] = (143, 199, 196)
        pixels[pixels[:, :, 3] == 0] = 0
        if pixels.tobytes() in seen:
            # A held key can round to the same pixel positions. Move its crown but register the feet.
            sway = np.square(1 - interpolator.grid[:, :, 1] / (pixels.shape[0] - 1))
            for pixels_x in (2, -2, 4, -4, 6, -6):
                grid = interpolator.grid.copy()
                grid[:, :, 0] -= pixels_x * sway
                moved = cv2.remap(pixels, grid, None, cv2.INTER_NEAREST)
                if moved.tobytes() not in seen:
                    pixels = moved
                    break
        seen.add(pixels.tobytes())
        sequence.append(pixels)
    return sequence


def main():
    manifest = json.loads(MAP.read_text(encoding='utf-8'))
    pack = json.loads(PACK.read_text(encoding='utf-8'))
    covered = set()
    registry = ROOT / 'art/assets.json'
    registry_rows = []
    out = ART / 'enemies/actions'
    out.mkdir(parents=True, exist_ok=True)
    for unit, entry in manifest['enemies'].items():
        key = unit.removeprefix('canto1:')
        combat = entry['combat']
        width, height = combat['cell']
        with Image.open(ART / combat['atlas']) as source:
            image = source.convert('RGBA')
        poses = [np.asarray(image.crop((x, y, x + width, y + height))) for y in range(0, image.height, height)
                 for x in range(0, image.width, width)]
        interpolator = TweenPoses(poses)
        boss = entry['kind'] == 'boss'
        count = 16 if boss else 7
        recipes = MOVES[key]
        atlas = Image.new('RGBA', (width * count, height * len(recipes)))
        actions = {}
        for row, (skill, (keys, pivot, motion, effect, cue, tint)) in enumerate(recipes.items()):
            assert skill not in covered, skill
            covered.add(skill)
            contact = (7 if skill in EARLY_CUES else 9 if skill in LATE_CUES else 8) if boss else 3
            frames = bake_sequence(interpolator, skill, keys, pivot, count, contact)
            distinct = len({hashlib.sha256(pixels.tobytes()).digest() for pixels in frames})
            if distinct < count:
                raise ValueError(f'{skill}: only {distinct} distinct poses in {count} frames')
            for index, pixels in enumerate(frames):
                atlas.paste(Image.fromarray(pixels), (index * width, row * height))
            actions[skill] = dict(clip='phase_change' if skill in PHASE_TELLS else skill, row=row,
                                  contact=contact, fps=20 if boss else 14, motion=motion, effect=effect, cue=cue)
            if tint is not None:
                actions[skill]['tint'] = tint
        path = out / f'{key}.png'
        atlas.save(path, optimize=True)
        normal_image(atlas).save(path.with_name(f'{key}_normal.png'), optimize=True)
        combat['action_atlas'] = path.relative_to(ART).as_posix()
        combat['action_normal'] = path.with_name(f'{key}_normal.png').relative_to(ART).as_posix()
        combat['action_frames'] = count
        combat['skills'] = actions
        registry_rows.append(dict(path=path.relative_to(ROOT).as_posix(), batch=f'sheet_{key}',
                                  kind='world_sprite', cell=[width, height], frames=count * len(recipes)))
        print(f'{key}: {len(recipes)} actions × {count} frames')

    assert covered == {row['id'].removeprefix('canto1:') for row in pack['skills']}
    MAP.write_text(json.dumps(manifest, indent=1, ensure_ascii=False) + '\n', encoding='utf-8')
    old = registry.read_text(encoding='utf-8').splitlines()
    old = [line for line in old if '"path": "game/assets/art/phase65/enemies/actions/' not in line]
    start = next(index for index, line in enumerate(old) if '"path": "game/assets/art/phase65/enemies/repeater_combat.png"' in line)
    old[start:start] = ['  ' + json.dumps(row) + ',' for row in registry_rows]
    registry.write_text('\n'.join(old) + '\n', encoding='utf-8')


if __name__ == '__main__':
    main()
