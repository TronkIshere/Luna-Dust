"""Bake six registered combat keys from the approved Canto I sheets.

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
TIMINGS = {
    'root_mother_entangle': [100, 150, 120, 130, 130, 170],
    'root_mother_feed': [100, 180, 200, 220, 180, 220],
    'root_mother_sprout': [100, 180, 180, 160, 220, 160],
    'root_mother_uproot': [150, 250, 300, 300, 250, 250],
    'root_mother_corpse_pull': [80, 120, 160, 140, 180, 120],
    'moonwatch_beast_maul_chained': [80, 120, 90, 110, 100, 100],
    'moonwatch_beast_howl': [100, 180, 200, 250, 180, 190],
    'moonwatch_beast_break_chain': [150, 250, 300, 300, 250, 250],
    'moonwatch_beast_maul': [60, 100, 60, 120, 90, 70],
    'moonwatch_beast_pounce': [80, 140, 100, 120, 160, 100],
    'tide_eye_matriarch_bite': [60, 100, 80, 100, 80, 80],
    'tide_eye_matriarch_brood_call': [100, 180, 220, 200, 200, 200],
    'tide_eye_matriarch_high_tide': [100, 160, 180, 180, 160, 120],
    'tide_eye_matriarch_wake_eyes': [200, 300, 350, 300, 300, 350],
    'tide_eye_matriarch_gaze': [150, 180, 200, 170, 180, 120],
    'tide_eye_matriarch_spring_tide': [80, 100, 120, 160, 140, 100],
    'tidewarden_still': [100, 150, 200, 150, 200, 100],
    'tidewarden_undertow': [100, 140, 160, 150, 150, 100],
    'tidewarden_crush': [100, 200, 250, 160, 160, 230],
    'tidewarden_murmur': [150, 200, 200, 250, 200, 200],
    'tidewarden_shudder': [200, 250, 350, 300, 350, 350],
}
MOTIFS = {
    'root_mother_entangle': ('threads', 'bridge', '#C4C44D', 0.95),
    'root_mother_feed': ('dust_grains', 'drain', '#B6C843', 0.65),
    'root_mother_sprout': ('stone_shards', 'ground', '#A4B548', 0.80),
    'root_mother_uproot': ('stone_shards', 'ground', '#C3B653', 1.25),
    'root_mother_corpse_pull': ('threads', 'pull', '#C6AD79', 1.00),
    'moonwatch_beast_maul_chained': ('slash_arc', 'target', '#E09089', 0.95),
    'moonwatch_beast_howl': ('rally_arcs', 'travel', '#A0C5FF', 1.00),
    'moonwatch_beast_break_chain': ('stone_shards', 'caster', '#BCCCE8', 1.20),
    'moonwatch_beast_maul': ('slash_arc', 'target', '#EB8788', 1.15),
    'moonwatch_beast_pounce': ('thrust_streak', 'bridge', '#D2D2C6', 0.95),
    'tide_eye_matriarch_bite': ('slash_arc', 'target', '#E89A87', 0.65),
    'tide_eye_matriarch_brood_call': ('dust_dissolve', 'ground', '#7CCECF', 0.85),
    'tide_eye_matriarch_high_tide': ('rally_arcs', 'pull', '#8FCCD2', 1.20),
    'tide_eye_matriarch_wake_eyes': ('dust_grains', 'caster', '#B2FFF0', 1.15),
    'tide_eye_matriarch_gaze': ('thrust_streak', 'bridge', '#BBEFE7', 0.95),
    'tide_eye_matriarch_spring_tide': ('rally_arcs', 'pull', '#C6E6E2', 1.45),
    'tidewarden_still': ('dust_grains', 'caster', '#913C3D', 0.55),
    'tidewarden_undertow': ('rally_arcs', 'bridge', '#DCA08A', 1.30),
    'tidewarden_crush': ('stone_shards', 'target', '#F16C61', 1.20),
    'tidewarden_murmur': ('smoke_step', 'travel', '#AF505A', 1.10),
    'tidewarden_shudder': ('stone_shards', 'caster', '#ED8074', 1.35),
}
CONTACT = 3
COUNT = 6
DEFAULT_TIMING = [100, 120, 100, 130, 100, 150]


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


def phase_two_sequence(pose, skill):
    height, width = pose.shape[:2]
    direction = 1 if any(part in skill for part in ('feed', 'still', 'gaze', 'howl', 'murmur')) else -1
    peak = 14 if direction < 0 else 9
    # The phase-two anatomy comes entirely from its own approved reference.
    y, x = np.where(pose[:, :, 3] > 0)
    corners = np.float32([[x.min(), y.min(), 1], [x.max(), y.min(), 1],
                         [x.min(), y.max(), 1], [x.max(), y.max(), 1]])
    frames = []
    for index, (angle, offset) in enumerate([(0, 0), (5, 2), (10, 4), (-peak, -8), (-6, -4), (2, 0)]):
        matrix = cv2.getRotationMatrix2D((width * 0.53, height * 0.88), angle * -direction, 1.0)
        box = corners @ matrix.T
        while np.any(np.ptp(box, axis=0) >= [width, height]):
            angle *= 0.8
            matrix = cv2.getRotationMatrix2D((width * 0.53, height * 0.88), angle * -direction, 1.0)
            box = corners @ matrix.T
        matrix[0, 2] += offset if direction < 0 else -offset * 0.5
        if skill == 'moonwatch_beast_pounce':
            matrix[1, 2] -= [0, 0, 12, 24, 0, 0][index]
        box = corners @ matrix.T
        limits = np.array([width - 1, height - 1])
        matrix[:, 2] += np.maximum(0, -box.min(0)) - np.maximum(0, box.max(0) - limits)
        frames.append(cv2.warpAffine(pose, matrix, (width, height), flags=cv2.INTER_NEAREST))
    return frames


def generated_transition(creature, poses, palette):
    path = ROOT / 'art/ref/phase65/source/phase-tells' / f'{creature}.png'
    with Image.open(path) as image:
        width, height = image.width // 3, image.height // 2
        assert image.size == (width * 3, height * 2), path
        cutouts = []
        for index in range(COUNT):
            x, y = index % 3 * width, index // 3 * height
            rgb = np.asarray(image.crop((x, y, x + width, y + height)).convert('RGB'), dtype=np.int16)
            r, g, b = rgb.transpose(2, 0, 1)
            mask = ~((r - g > 47) & (b - g > 42) & (r > 115) & (b > 100))
            alpha = mask.astype(np.uint8) * 255
            cutout = Image.fromarray(np.dstack((rgb, alpha)).astype(np.uint8))
            crop = cutout.getbbox()
            assert crop is not None and crop[0] > 3 and crop[2] < width - 3, (path, index, crop)
            cutouts.append(cutout.crop(crop))
    ready = Image.fromarray(poses[0])
    box = ready.getbbox()
    feet = box[3]
    pivot = (box[0] + box[2]) / 2
    fit = min((feet - box[1]) / cutouts[0].height,
              min(pivot, ready.width - pivot) * 1.97 / max(frame.width for frame in cutouts))
    palette = np.array(palette, dtype=np.int32)
    result = [poses[0].copy()]
    for cutout in cutouts[1:5]:
        scaled = cutout.resize((round(cutout.width * fit), round(cutout.height * fit)), Image.Resampling.NEAREST)
        source = np.array(scaled)
        colors = source[:, :, :3].astype(np.int32)
        nearest = ((colors[:, :, None, :] - palette[None, None, :, :]) ** 2).sum(3).argmin(2)
        source[:, :, :3] = palette[nearest]
        source[source[:, :, 3] == 0] = 0
        cell = Image.new('RGBA', ready.size)
        assert feet >= scaled.height, (path, feet, scaled.height)
        cell.paste(Image.fromarray(source), (round(pivot - scaled.width * 0.5), feet - scaled.height))
        result.append(np.array(cell))
    result.append(poses[15].copy())
    return result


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
    rule_kinds = {skill['id'].removeprefix('canto1:'): skill['kind'] for skill in pack['skills']}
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
        count = COUNT
        recipes = MOVES[key]
        unit_rules = next(unit_rules for unit_rules in pack['enemies'] if unit_rules['id'] == unit)
        phases = unit_rules.get('phases', [])
        shared = set(phases[0]['skills']) & set(phases[1]['skills']) if len(phases) == 2 else set()
        phase_two = set(phases[1]['skills']) - shared if len(phases) == 2 else set()
        sheets = len(recipes) + len(shared)
        atlas = Image.new('RGBA', (width * 3, height * sheets * 2))
        actions = {}
        variant_row = len(recipes)

        def paste(sequence, sheet):
            for index, pixels in enumerate(sequence):
                atlas.paste(Image.fromarray(pixels), (index % 3 * width, (sheet * 2 + index // 3) * height))

        for row, (skill, (keys, pivot, motion, effect, cue, tint)) in enumerate(recipes.items()):
            assert skill not in covered, skill
            covered.add(skill)
            frames = bake_sequence(interpolator, skill, keys, pivot, count, CONTACT)
            if skill in PHASE_TELLS:
                rgba = np.asarray(image)
                palette = np.unique(rgba[rgba[:, :, 3] > 0, :3], axis=0)
                frames = generated_transition(key, poses, palette)
            elif f'canto1:{skill}' in phase_two:
                frames = phase_two_sequence(poses[15], skill)
            distinct = len({hashlib.sha256(pixels.tobytes()).digest() for pixels in frames})
            if distinct < count:
                raise ValueError(f'{skill}: only {distinct} distinct poses in {count} frames')
            paste(frames, row)
            if boss:
                effect, cue, tint, size = MOTIFS[skill]
            else:
                size = 0.68
            actions[skill] = dict(clip='phase_change' if skill in PHASE_TELLS else skill, row=row,
                                  kind=rule_kinds[skill], contact=CONTACT, timing_ms=TIMINGS.get(skill, DEFAULT_TIMING),
                                  motion='hold' if boss else motion, effect=effect, cue=cue, size=size,
                                  weight='phase' if skill in PHASE_TELLS else 'heavy' if size >= 0.9 else 'light')
            if f'canto1:{skill}' in shared:
                paste(phase_two_sequence(poses[15], skill), variant_row)
                actions[skill]['phase_two_row'] = variant_row
                variant_row += 1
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
                                  kind='world_sprite', cell=[width, height], frames=count * sheets))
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
