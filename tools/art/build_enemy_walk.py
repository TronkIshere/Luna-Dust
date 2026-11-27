"""Animate the approved 32×48 Canto I map masters and export Godot SpriteFrames."""

import argparse
from dataclasses import dataclass
from io import BytesIO
import json
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageOps


ROOT = Path(__file__).resolve().parents[2]
ART = ROOT / 'game/assets/art/phase65/enemies'
RESOURCE = 'res://assets/art/phase65/enemies'
CELL = (32, 48)
SOLE = 45
NEAREST = Image.Resampling.NEAREST
DIRECTIONS = ('S', 'E', 'N', 'W')


@dataclass(frozen=True)
class Motion:
    fps: float
    # Exclusive bounds around the limbs that move. Props and the body remain outside them.
    limbs: tuple[tuple[int, int, int, int], ...]
    lift: int
    reach: int
    rear_head: tuple[int, int, int, int]
    rear_body: tuple[tuple[int, int], ...]
    profile_width: float
    lean: int
    hem: int = 0
    stutter: bool = False


MOTIONS = {
    'repeater': Motion(7, ((9, 31, 16, 46), (16, 31, 24, 46)), 3, 2,
                       (10, 6, 19, 14), ((10, 14), (20, 13), (22, 22), (18, 29), (10, 28)), 0.81, 3,
                       stutter=True),
    'lamp_keeper': Motion(5, (), 0, 0, (12, 8, 19, 17),
                          ((12, 18), (19, 18), (21, 30), (20, 43), (9, 42)), 0.83, 2, hem=2),
    'crystal_sentinel': Motion(5, ((9, 33, 17, 46), (17, 33, 24, 46)), 3, 2,
                                (13, 12, 19, 19), ((9, 19), (22, 19), (24, 26), (20, 32), (11, 31)), 0.74, 3,
                                stutter=True),
    'ossuary_hound': Motion(9, ((1, 38, 9, 46), (9, 37, 17, 46), (17, 35, 24, 46), (24, 33, 31, 46)), 3, 2,
                           (5, 25, 14, 37), ((9, 28), (20, 22), (25, 23), (21, 34), (10, 37)), 0.96, 2),
    'tide_eye': Motion(9, ((1, 36, 10, 46), (10, 38, 16, 46), (16, 38, 23, 46), (23, 36, 31, 46)), 2, 2,
                       (8, 36, 24, 43), ((6, 36), (15, 30), (24, 35), (25, 40), (11, 42)), 0.94, 2),
    'maddened_merfolk': Motion(8, ((7, 32, 16, 46), (16, 32, 27, 46)), 4, 2,
                               (9, 8, 23, 17), ((10, 16), (21, 15), (23, 24), (19, 32), (12, 31)), 0.83, 4),
    'shellback': Motion(5, ((1, 36, 9, 46), (9, 37, 16, 46), (16, 38, 24, 46), (24, 39, 31, 46)), 2, 1,
                        (4, 33, 19, 42), ((6, 35), (14, 31), (18, 36), (15, 42), (7, 43)), 0.96, 2),
    'tide_caller': Motion(6, (), 0, 0, (12, 8, 20, 15),
                          ((11, 17), (21, 16), (21, 28), (23, 39), (10, 42)), 0.81, 2, hem=2),
    'dust_drowned_miner': Motion(6, ((9, 33, 17, 46), (17, 32, 26, 46)), 2, 1,
                                  (9, 10, 19, 19), ((9, 18), (23, 14), (25, 22), (22, 32), (12, 31)), 0.88, 3),
}


def nearest_colour(colours, target):
    return min(colours, key=lambda pixel: sum((pixel[i] - target[i]) ** 2 for i in range(3)))


def rear_view(master: Image.Image, motion: Motion) -> Image.Image:
    """Paint back-facing plates, carapace or cloth over the front-facing landmarks."""
    colours = [pixel for _, pixel in master.getcolors() if pixel[3] == 255]
    muted = [pixel for pixel in colours if max(pixel[:3]) - min(pixel[:3]) < 35 and max(pixel[:3]) < 120]
    dark = nearest_colour(muted, (38, 41, 40))
    middle = nearest_colour(colours, (68, 71, 63))
    edge = nearest_colour(colours, (88, 91, 82))
    face = Image.new('L', CELL)
    x0, y0, x1, y1 = motion.rear_head
    ImageDraw.Draw(face).rectangle((x0, y0, x1 - 1, y1 - 1), fill=255)
    shape = Image.new('L', CELL)
    ImageDraw.Draw(shape).polygon(motion.rear_body, fill=255)

    back = master.copy()
    alpha = master.getchannel('A')
    # Preserve the existing folds and shell texture as muted back-facing material.
    remap = {pixel: nearest_colour(muted, tuple(sum(pixel[:3]) / 4 for _ in range(3))) for pixel in colours}
    shaded = Image.new('RGBA', CELL)
    shaded.putdata([remap.get(pixel, pixel) for pixel in master.get_flattened_data()])
    back.paste(shaded, mask=ImageChops.multiply(shape, alpha))
    planes = Image.new('RGBA', CELL)
    draw = ImageDraw.Draw(planes)
    draw.rectangle((x0, y0, x1 - 1, y1 - 1), fill=dark)
    draw.polygon(((x0 + 1, y0 + 1), (x1 - 3, y0 + 1), (x1 - 2, y0 + 3),
                  (x0 + 2, y1 - 2)), fill=middle)
    p0, p1, *_, p_end = motion.rear_body
    draw.line((p0, p1), fill=edge)
    draw.line((p0, p_end), fill=middle)
    plane_mask = ImageChops.multiply(alpha.filter(ImageFilter.MinFilter(3)), planes.getchannel('A'))
    back.paste(planes, mask=plane_mask)
    back.paste(shaded, mask=ImageChops.subtract(ImageChops.multiply(face, alpha), plane_mask))
    return back


def reposition_limb(image, top, source_sole, target_sole, reach):
    span = max(1, target_sole - top)
    y_ratio = max(1, source_sole - top) / span
    x_ratio = reach / span
    pivot = top + 0.5
    moved = image.transform(CELL, Image.Transform.AFFINE,
                            (1, -x_ratio, pivot * x_ratio, 0, y_ratio, pivot * (1 - y_ratio)), NEAREST)
    moved.paste((0, 0, 0, 0), (0, target_sole + 1, CELL[0], CELL[1]))
    bottom = moved.getbbox()[3] - 1
    if bottom < target_sole:
        sole = moved.crop((0, bottom, CELL[0], bottom + 1))
        moved.paste(sole.resize((CELL[0], target_sole - bottom), NEAREST), (0, bottom + 1))
    return moved


def stepping(master: Image.Image, motion: Motion, index: int, profile: bool) -> Image.Image:
    pose = master.copy()
    limbs = []
    # Plant alternate feet on the same floor line. Passing frames move the raised
    # feet independently, keeping the walk readable even at the original pixel size.
    raised = ((1, 0), (2, 0), (0, 1), (0, 2))[index]
    stride = (1, 0, -1, 0)[index]
    for part, bounds in enumerate(motion.limbs):
        patch = master.crop(bounds)
        pixels = patch.getbbox()
        if pixels is None:
            continue
        lift = round(motion.lift * raised[part % 2] / 2)
        source_sole = bounds[1] + pixels[3] - 1
        reach = stride * motion.reach * (1 if part % 2 else -1) if profile else 0
        reach = max(1 - bounds[0] - pixels[0], min(CELL[0] - 1 - bounds[0] - pixels[2], reach))
        limb = Image.new('RGBA', CELL)
        limb.paste(patch, bounds[:2])
        pose.paste((0, 0, 0, 0), bounds)
        limbs.append((lift, reposition_limb(limb, bounds[1], source_sole, SOLE - lift, reach)))
    for _, limb in sorted(limbs, key=lambda pair: pair[0], reverse=True):
        pose.alpha_composite(limb)
    return pose


def moving_hem(master: Image.Image, amount: int, index: int) -> Image.Image:
    bend = (0, amount, 1, -amount)[index]
    pose = Image.new('RGBA', CELL)
    for y in range(CELL[1]):
        dx = round(bend * max(0, y - 23) / 22)
        if y < 23:
            dx = (0, -1, 0, 1)[index] if amount and y < 17 else 0
        pose.paste(master.crop((0, y, CELL[0], y + 1)), (dx, y))
    return pose


def shudder(master: Image.Image, index: int) -> Image.Image:
    pose = Image.new('RGBA', CELL)
    for y in range(CELL[1]):
        # Flex the crown around the stationary root bed.
        x = round((0, -2, 1, 0)[index] * max(0, 40 - y) / 18)
        pose.paste(master.crop((0, y, CELL[0], y + 1)), (x, y))
    if index == 3:
        colours = [pixel for _, pixel in master.getcolors() if pixel[3] == 255]
        glow = nearest_colour(colours, (150, 200, 196))
        dim = nearest_colour(colours, (82, 121, 114))
        pose.putdata([dim if pixel == glow else pixel for pixel in pose.get_flattened_data()])
    return pose


def profile_view(frame: Image.Image, motion: Motion) -> Image.Image:
    x0, top, x1, foot = frame.getbbox()
    width = round((x1 - x0) * motion.profile_width)
    face_y = (motion.rear_head[1] + motion.rear_head[3]) / 2
    pose = Image.new('RGBA', CELL)
    for y in range(top, foot):
        lead = round(motion.lean * max(0, 1 - abs(y - face_y) / (foot - face_y)))
        x = max(1, (CELL[0] - width) // 2 - lead)
        source = frame.crop((x0, y, x1, y + 1))
        row = source.resize((width, 1), NEAREST)
        pixels = source.getbbox()
        if pixels is not None and row.getbbox() is None:
            # Keep a one-pixel contact or extremity when nearest sampling misses it.
            tip = pixels[0]
            row.putpixel((tip * width // source.width, 0), source.getpixel((tip, 0)))
        pose.paste(row, (x, y))
    return pose


def frames_for(unit: str, master: Image.Image):
    if unit == 'dust_root':
        return {'shudder': [shudder(master, i) for i in range(4)]}, 4.0, [1.25, 0.75, 0.75, 1.25]
    motion = MOTIONS[unit]
    north = rear_view(master, motion)
    animations = {}
    for direction in DIRECTIONS:
        profile = direction in ('E', 'W')
        pose = north if direction == 'N' else master
        strip = []
        for index in range(4):
            frame = moving_hem(pose, motion.hem, index) if motion.hem else stepping(pose, motion, index, profile)
            if profile:
                frame = profile_view(frame, motion)
            if direction in ('N', 'E'):
                frame = ImageOps.mirror(frame)
            strip.append(frame)
        animations['walk_' + direction] = strip
    durations = [1.35, 0.65, 1.35, 0.65] if motion.stutter else [1.0] * 4
    return animations, motion.fps, durations


def sprite_frames(unit, clips, fps, durations):
    total = sum(map(len, clips.values()))
    lines = [f'[gd_resource type="SpriteFrames" load_steps={total + 4} format=3]', '',
             f'[ext_resource type="Texture2D" path="{RESOURCE}/{unit}_overworld.png" id="1_idle"]',
             f'[ext_resource type="Texture2D" path="{RESOURCE}/walk/{unit}.png" id="2_walk"]', '',
             '[sub_resource type="AtlasTexture" id="Idle"]', 'atlas = ExtResource("1_idle")',
             'region = Rect2(0, 0, 32, 48)', 'filter_clip = true', '']
    for index in range(total):
        x, y = index % 4 * CELL[0], index // 4 * CELL[1]
        lines.extend([f'[sub_resource type="AtlasTexture" id="Frame_{index}"]',
                      'atlas = ExtResource("2_walk")', f'region = Rect2({x}, {y}, 32, 48)',
                      'filter_clip = true', ''])
    lines.extend(['[resource]', 'animations = [{',
                  '"frames": [{"duration": 1.0, "texture": SubResource("Idle")}],',
                  '"loop": true, "name": &"idle", "speed": 1.0'])
    start = 0
    for name, frames in clips.items():
        lines.extend(['}, {', '"frames": ['])
        entries = [f'{{"duration": {ticks}, "texture": SubResource("Frame_{start + i}")}}'
                   for i, ticks in enumerate(durations)]
        lines.append(',\n'.join(entries))
        lines.extend(['],', f'"loop": true, "name": &"{name}", "speed": {float(fps)}'])
        start += len(frames)
    lines.extend(['}]', ''])
    return '\n'.join(lines)


def output(path: Path, data: bytes, check: bool) -> None:
    if check:
        actual = path.read_bytes() if path.exists() else b''
        if path.suffix == '.tres':
            actual = actual.replace(b'\r\n', b'\n')
        if actual != data:
            raise SystemExit(f'Stale export: {path.relative_to(ROOT)}')
    else:
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(data)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check', action='store_true')
    args = parser.parse_args()
    roster = json.loads((ROOT / 'game/assets/art/enemies/enemy_art.json').read_text(encoding='utf-8'))['enemies']
    units = {key.split(':', 1)[1]: row for key, row in roster.items() if row['kind'] == 'enemy'}
    if set(units) != set(MOTIONS) | {'dust_root'}:
        raise SystemExit('The authored motions must match the ten regular Canto I enemies.')
    for unit, row in units.items():
        master = Image.open(ART / row['map_atlas']).convert('RGBA')
        assert master.size == CELL
        clips, fps, durations = frames_for(unit, master)
        atlas = Image.new('RGBA', (CELL[0] * 4, CELL[1] * len(clips)))
        for row_index, clip in enumerate(clips.values()):
            assert len({frame.tobytes() for frame in clip}) == 4, unit
            for col, frame in enumerate(clip):
                x0, _, x1, foot = frame.getbbox()
                assert 0 < x0 < x1 < CELL[0] and foot == SOLE + 1, (unit, frame.getbbox())
                atlas.paste(frame, (col * CELL[0], row_index * CELL[1]))
        png = BytesIO()
        atlas.save(png, format='PNG', optimize=True)
        output(ART / 'walk' / f'{unit}.png', png.getvalue(), args.check)
        data = sprite_frames(unit, clips, fps, durations).encode('utf-8')
        output(ART / 'walk' / f'{unit}.tres', data, args.check)
    print(f'{len(units)} enemy atlases and SpriteFrames match their approved sources.')


if __name__ == '__main__':
    main()
