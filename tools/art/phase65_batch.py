"""Prepare the Phase 6.5 review assets from checked-in ImageGen source plates."""

from collections import Counter
from pathlib import Path
import json
import re

import numpy as np
from PIL import Image, ImageOps
from scipy import ndimage


ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "art/ref/phase65/source"
OUTPUT = ROOT / "game/assets/art/phase65"
PALETTE = [tuple(bytes.fromhex(c["hex"][1:])) for c in json.loads(
    (ROOT / "art/palette.json").read_text(encoding="utf-8"))["colours"]]
STONE = ["060707", "121212", "1E1E1E", "1A1F1E", "232624", "363636", "34352F", "424242",
         "4E4E42", "5A5A4E", "6E6A5C", "727266", "7E7E72", "96968A", "AEAEA2", "C6C6BA",
         "182828", "284848", "385858", "1C2420", "2E3A30", "3E4A32", "2E4A48", "5E8F8C"]
ASSET_ROWS: list[dict] = []
INDEX: dict[str, dict] = {}
HERO_POSES = {
    "rogue": {"shiv": [1], "backstab": [2, 3], "throw": [4], "fan": [5], "smoke_step": [6], "mark": [7]},
    "barber": {"bonesaw": [1], "field_surgery": [2], "tourniquet": [3], "leech_jar": [4],
               "bloodletting": [5], "laudanum": [6], "amputate": [7]},
    "dustreader": {"pale_bolt": [1], "moonsight": [2], "silver_seams": [3], "weave_wounds": [4],
                   "hush": [5], "unmaking": [6]},
    "priestess": {"rod_strike": [1], "mending": [2], "prayer": [3], "cleanse_dust": [4],
                  "vigil": [5], "benediction": [6]},
    "julian": {"piercing_thrust": [1], "shield_bash": [2], "cover": [3], "rallying_call": [4]},
    "alice": {"healing": [1], "prayer": [2, 4]},
}
ENEMY_NEUTRALS = "060707 121212 1E1E1E 232624 363636 424242 5A5A4E 727266 96968A C6C6BA"
MAP_ENEMY_ACCENTS = {
    "repeater": "182828 284848 385858 8FA3A8 580808 B5483A",
    "dust_root": "1E1712 3A2A20 584838 685848 5E8F8C 8FC7C4",
    "lamp_keeper": "1C2420 2E3A30 3E4A32 8C7A4A D9A441 F0D58A",
    "crystal_sentinel": "182828 284848 385858 8FA3A8 8FC7C4 B9B07A",
    "ossuary_hound": "1C2420 2E3A30 3E4A32 6E7A50 5E8F8C 8FC7C4",
    "tide_eye": "182828 284848 385858 5E8F8C 8FC7C4 C6E6E2",
    "maddened_merfolk": "182828 284848 385858 3FA9A0 8FC7C4 9A6FB5",
    "shellback": "1C2420 2E3A30 3E4A32 6E7A50 5E8F8C 8FC7C4",
    "dust_drowned_miner": "1C2420 2E3A30 3E4A32 6E7A50 5E8F8C 8FC7C4",
    "tide_caller": "182828 284848 385858 5E8F8C 8FC7C4 C6E6E2",
    "root_mother": "1E1712 3A2A20 584838 685848 9A6FB5 C9C4B0",
    "moonwatch_beast": "182828 284848 385858 6F7FB8 8FA3A8 D2D2C6",
    "tide_eye_matriarch": "182828 2E4A48 385858 5E8F8C 8FC7C4 8FA3A8",
    "tidewarden": "1E1712 3A2A20 685848 8C7A4A 5E8F8C 8FC7C4",
}


def input_image(name: str) -> Image.Image | None:
    path = SOURCE / f"{name}.png"
    return Image.open(path).convert("RGBA") if path.exists() else None


def write(image: Image.Image, name: str, kind: str, cell: tuple[int, int] | None = None) -> str:
    path = OUTPUT / (name + ".png")
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)
    cell = cell or image.size
    ASSET_ROWS.append({"path": path.relative_to(ROOT).as_posix(), "kind": kind, "cell": list(cell),
                       "frames": (image.width // cell[0]) * (image.height // cell[1])})
    return path.relative_to(OUTPUT).as_posix()


def quantize(image: Image.Image, colors: list[tuple[int, int, int]]) -> Image.Image:
    array = np.asarray(image.convert("RGBA")).copy()
    palette = np.asarray(colors, dtype=np.int32)
    for start in range(0, image.height, 32):
        band = array[start:start + 32]
        rgb = band[:, :, :3].astype(np.int32)
        distance = np.sum((rgb[:, :, None, :] - palette) ** 2, axis=-1)
        band[:, :, :3] = palette[np.argmin(distance, axis=-1)]
    array[:, :, 3] = np.where(array[:, :, 3] >= 128, 255, 0)
    array[array[:, :, 3] == 0] = 0
    return Image.fromarray(array)


def grid(image: Image.Image, columns: int, rows: int,
         row_edges: tuple[float, ...] = (), min_fraction: float = 0.06) -> list[Image.Image] | None:
    if image.getchannel("A").getextrema()[0] > 32:
        image_array = np.asarray(image).copy()
        rgb = image_array[:, :, :3].astype(np.int16)
        border = rgb[[0, -1], :].mean(axis=(0, 1))
        if min(border) < 185:
            return None
        white_matte = (rgb.min(axis=-1) >= 173) & (rgb.max(axis=-1) - rgb.min(axis=-1) < 28)
        image_array[:, :, 3] = np.where(white_matte, 0, 255)
        image = Image.fromarray(image_array)
    edges = row_edges or tuple(y / rows for y in range(rows + 1))
    cells = []
    for y in range(rows):
        for x in range(columns):
            crop = image.crop((round(x * image.width / columns), round(edges[y] * image.height),
                               round((x + 1) * image.width / columns), round(edges[y + 1] * image.height)))
            if row_edges:
                alpha = np.asarray(crop.getchannel("A"))
                clipped = np.asarray(crop).copy()
                labels, count = ndimage.label(alpha >= 136)
                if count:
                    areas = np.bincount(labels.ravel(), minlength=count + 1)
                    largest = int(np.argmax(areas[1:])) + 1
                    radius = max(3, round(min(crop.size) * 0.045))
                    subject = ndimage.binary_dilation(labels == largest, iterations=radius)
                    stray = np.unique(labels[subject])
                    clipped[~np.isin(labels, stray[stray > 0]), 3] = 0
                    crop = Image.fromarray(clipped)
            box = crop.getchannel("A").point(lambda value: 255 if value >= 136 else 0).getbbox()
            if box is None or (box[2] - box[0]) * (box[3] - box[1]) < crop.width * crop.height * min_fraction:
                return None
            cells.append(crop.crop(box))
    return cells


def fitted(image: Image.Image, size: tuple[int, int], baseline: bool = False) -> Image.Image:
    width, height = size
    art = ImageOps.contain(image, (round(width * 0.94), round(height * 0.84)), Image.Resampling.LANCZOS)
    canvas = Image.new("RGBA", size)
    canvas.alpha_composite(art, ((width - art.width) // 2,
                               round(height * 0.97) - art.height if baseline else (height - art.height) // 2))
    return canvas


def colors_used(images: list[Image.Image], count: int) -> list[tuple[int, int, int]]:
    counts = Counter(p[:3] for im in images for p in im.get_flattened_data() if p[3] == 255)
    return [color for color, _ in counts.most_common(count)] or PALETTE[:1]


def enemy_palette(unit: str) -> list[tuple[int, int, int]]:
    colors = [tuple(bytes.fromhex(value)) for value in (ENEMY_NEUTRALS + " " + MAP_ENEMY_ACCENTS[unit]).split()]
    assert set(colors) <= set(PALETTE) and len(set(colors)) == 16
    return colors


def enemy_combat_color(frame: Image.Image, unit: str, palette: list[tuple[int, int, int]]) -> Image.Image:
    pixels = np.asarray(frame).copy()
    rgb = pixels[..., :3].astype(np.float32)
    lightness = rgb.mean(axis=2, keepdims=True)
    # The combat sources use lifted brown-gray midtones. Bring their diffuse
    # values into the map range before snapping to the creature's shared colors.
    anchors = [0, 13, 32, 61, 106, 166, 235]
    if unit == "ossuary_hound":
        anchors = [0, 13, 35, 75, 132, 190, 245]
    tone = np.interp(lightness, [0, 24, 52, 92, 142, 196, 255], anchors)
    chroma = (rgb - lightness) * (0.5 if unit == "ossuary_hound" else 1.7)
    red, green, blue = np.moveaxis(rgb, -1, 0)
    subdued = np.ptp(rgb, axis=2) < 31
    if unit in {"moonwatch_beast", "tide_eye_matriarch", "tide_eye", "maddened_merfolk",
                "crystal_sentinel", "repeater"}:
        chroma[subdued] += (-7, 2, 5)
    elif unit == "tide_caller":
        # The map robes read as cool teal. Preserve the pale horn and bone trims.
        chroma[subdued & (lightness[..., 0] < 136)] += (-16, 6, 10)
    pixels[..., :3] = np.rint(np.clip(tone + chroma, 0, 255)).astype(np.uint8)
    cyan = (green - red >= 24) & (blue - red >= 12) & (green >= 106)
    if unit in {"tide_eye_matriarch", "dust_drowned_miner", "ossuary_hound"}:
        left, top, right, bottom = frame.getchannel("A").point(lambda v: 255 if v >= 128 else 0).getbbox()
        x = np.arange(frame.width)[None, :]
        y = np.arange(frame.height)[:, None]
        if unit == "tide_eye_matriarch":
            # The teal shell edges stay muted. Only the eyes at the front get the high accent.
            cyan &= x < left + 0.41 * (right - left)
        elif unit == "dust_drowned_miner":
            # The lamp is mounted at the brow. Its old warm reflection is teal on the map.
            cyan |= ((y < top + 0.35 * (bottom - top)) & (x < left + 0.64 * (right - left))
                     & (red >= 164) & (green >= 143) & (green - blue >= 28))
        else:
            cyan |= ((y < top + 0.5 * (bottom - top)) & (x < left + 0.30 * (right - left))
                     & (red >= 114) & (red - blue >= 44) & (green - blue >= 18))
    accents = (
        (cyan, (143, 199, 196)),
        ((np.minimum(red, blue) - green >= 13) & (blue >= 89), (154, 111, 181)),
        ((red - green >= 22) & (green - blue >= 13) & (red >= 120), (217, 164, 65)),
    )
    for region, color in accents:
        if color in palette:
            pixels[region, :3] = color
    return quantize(Image.fromarray(pixels), palette)


def sprite_record(frames: list[Image.Image], path: str, cell: tuple[int, int], anims: dict,
                  enemy: str | None = None) -> dict:
    width, height = cell
    draw_scale = min(width * 0.94 / max(frame.width for frame in frames),
                     height * 0.84 / max(frame.height for frame in frames))
    registered = []
    for frame in frames:
        art = frame.resize((max(1, round(frame.width * draw_scale)), max(1, round(frame.height * draw_scale))),
                           Image.Resampling.LANCZOS)
        alpha = np.asarray(art.getchannel("A"))
        _, feet = np.nonzero(alpha[round(art.height * 0.78):] >= 128)
        center = float(np.median(feet)) if feet.size else art.width / 2
        left = max(0, min(round(width / 2 - center), width - art.width))
        canvas = Image.new("RGBA", cell)
        canvas.alpha_composite(art, (left, round(height * 0.97) - art.height))
        registered.append(canvas)
    preview = [quantize(frame, PALETTE) for frame in registered]
    allowed = colors_used(preview, 16)
    sheet = Image.new("RGBA", (cell[0] * len(frames), cell[1]))
    for i, frame in enumerate(registered):
        sheet.alpha_composite(quantize(frame, allowed), (i * cell[0], 0))
    diffuse = sheet
    if enemy is not None:
        palette = enemy_palette(enemy)
        diffuse = Image.new("RGBA", sheet.size)
        for index, frame in enumerate(registered):
            diffuse.alpha_composite(enemy_combat_color(frame, enemy, palette), (index * width, 0))
    row = {"atlas": write(diffuse, path, "world_sprite", cell), "cell": list(cell), "animations": anims}
    if path.endswith("_combat"):
        normal = np.zeros((sheet.height, sheet.width, 3), dtype=np.uint8)
        pixels = np.asarray(sheet, dtype=np.float32)
        for index in range(len(frames)):
            begin = index * width
            art = pixels[:, begin:begin + width]
            opaque = art[..., 3] > 0
            weights = ndimage.gaussian_filter(opaque.astype(np.float32), 1.1)
            height_field = ndimage.gaussian_filter(art[..., :3].mean(axis=2) / 255.0 * opaque, 1.1)
            height_field = height_field / np.maximum(0.08, weights)
            dy, dx = np.gradient(height_field)
            axis = np.stack([-dx * 2.0, -dy * 2.0, np.ones_like(dx)], axis=-1)
            axis[~opaque] = (0, 0, 1)
            axis /= np.linalg.norm(axis, axis=-1, keepdims=True)
            normal[:, begin:begin + width] = np.rint((axis + 1) * 127.5).astype(np.uint8)
        normal_path = OUTPUT / (path + "_normal.png")
        Image.fromarray(normal).save(normal_path)
        row["normal"] = normal_path.relative_to(OUTPUT).as_posix()
    return row


def dedicated_poses(unit: str, group: str, poses: list[Image.Image]) -> tuple[list[Image.Image], dict]:
    clips = {"idle": [0], "attack": [1, 2], "hit": [3], "death": [3], "ready": [0]}
    if group == "enemies":
        new = input_image(f"poses-{unit}")
        if new is not None and (take := grid(new, 3, 3, (0., 1 / 3, 2 / 3, 1.))) is not None:
            return take, {"idle": [0, 1], "ready": [2], "attack": [2, 3, 4], "hit": [5], "death": [6, 7, 8]}
        return poses, clips
    new = input_image(f"keyframes-{unit}")
    if new is not None and (take := grid(new, 4, 2, (0., 0.5, 1.))) is not None:
        scale = take[0].height / poses[0].height
        poses = [take[0]] + [part.resize((max(1, round(part.width * scale)), max(1, round(part.height * scale))),
                                        Image.Resampling.LANCZOS) for part in poses[1:]]
        offset = len(poses) - 1
        poses += take[1:]
        prefix = "dust" if unit == "dustreader" else unit
        for skill, frames in HERO_POSES[unit].items():
            clips[prefix + "_" + skill] = [0] + [offset + index for index in frames] + [0]
    if unit == "alice":
        sheet = input_image("alice-rod-cleanse")
        if sheet is not None and (take := grid(sheet, 4, 2, (0., 0.5, 1.))) is not None:
            offset = len(poses)
            scale = poses[0].height / take[3].height
            poses += [part.resize((max(1, round(part.width * scale)), max(1, round(part.height * scale))),
                                  Image.Resampling.LANCZOS) for part in take]
            clips["alice_holy_rod_strike"] = list(range(offset, offset + 3))
            clips["alice_cleanse_dust"] = [offset + 4, offset + 5]
    return poses, clips


def entities() -> None:
    groups = {
        "ruins-enemies": ("enemies", ["repeater", "dust_root", "lamp_keeper", "crystal_sentinel", "ossuary_hound"]),
        "tide-enemies": ("enemies", ["tide_eye", "maddened_merfolk", "shellback", "dust_drowned_miner", "tide_caller"]),
        "remaining-heroes": ("party", ["rogue", "barber", "dustreader", "priestess", None, None]),
        "story-guests": ("party", ["julian", "alice"]),
    }
    for key, (group, ids) in groups.items():
        image = input_image(key)
        rows = (0.0, 0.185, 0.386, 0.565, 0.759, 1.0) if key == "tide-enemies" else ()
        if image is None or (cells := grid(image, 5, len(ids), rows)) is None:
            continue
        for i, unit in enumerate(ids):
            if unit is None:
                continue
            row = cells[i * 5:i * 5 + 5]
            path = f"{group}/{unit}"
            poses = row[1:]
            if key in ("ruins-enemies", "tide-enemies") and unit != "dust_root":
                poses = [ImageOps.mirror(frame) for frame in poses]
            poses, combat_clips = dedicated_poses(unit, group, poses)
            combat = sprite_record(poses, path + "_combat", (128, 160), combat_clips,
                                   enemy=unit if group == "enemies" else None)
            walks = row[:1]
            map_clips = {"idle": [0]}
            walk = input_image(f"walk-{unit}") if group == "party" else None
            if walk is not None and (take := grid(walk, 4, 2, (0., 0.5, 1.))) is not None:
                walks = take
                map_clips.update({"walk_S": [0, 1], "walk_E": [2, 3], "walk_N": [4, 5], "walk_W": [6, 7]})
            map_pose = sprite_record(walks, path + "_map", (32, 48), map_clips)
            entry = {"combat": combat, "map": map_pose}
            INDEX.setdefault(group, {})[unit] = entry
            if key == "story-guests":
                standing = row[1]
                center = standing.width / 2.0
                portrait = standing.crop((round(center - standing.width * 0.36), 0,
                                          round(center + standing.width * 0.36), round(standing.height * 0.42)))
                art = fitted(portrait, (132, 132))
                palette = colors_used([quantize(art, PALETTE)], 32)
                INDEX.setdefault("portraits", {})[unit] = write(quantize(art, palette), f"portraits/{unit}", "detail")

    for unit in ("root_mother", "moonwatch_beast", "tide_eye_matriarch", "tidewarden"):
        image = input_image(unit)
        rows = (0.0, 0.5, 1.0) if unit == "tidewarden" else ()
        if image is None or (poses := grid(image, 3, 2, rows)) is None:
            continue
        sprites = poses
        clips = {"idle": [0], "attack": [1, 2], "hit": [3],
                 "idle_phase_2": [4], "phase_change": [4], "death": [5]}
        redraw = input_image(f"poses-{unit}")
        if redraw is not None and (take := grid(redraw, 4, 5, (0., 0.2, 0.4, 0.6, 0.8, 1.))) is not None:
            sprites = take
            clips = {"idle": [0, 1], "ready": [2, 3], "attack": [4, 5, 6, 7], "attack_alt": [8, 9, 10, 11], "hit": [10, 11],
                     "idle_phase_2": [15], "phase_change": [12, 13, 14, 15], "death": [16, 17, 18, 19]}
        INDEX.setdefault("enemies", {})[unit] = {"combat": sprite_record(
            sprites, f"enemies/{unit}_combat", (160, 208), clips, enemy=unit),
            "map": sprite_record(poses[:1], f"enemies/{unit}_marker", (32, 48), {"idle": [0]})}


def recover_map_accents(source: Image.Image, pixels: np.ndarray,
                        palette: list[tuple[int, int, int]], matriarch: bool) -> None:
    # At map size, an accent may cover only part of a texel. Reduce its coverage
    # separately so the original rim and pinpoint eye color survive area sampling.
    raw = np.asarray(source, dtype=np.int16)
    red, green, blue, alpha = np.moveaxis(raw, -1, 0)
    rgb = raw[..., :3]
    lightness = rgb.mean(axis=2)
    size = (pixels.shape[1], pixels.shape[0])
    opaque = pixels[..., 3] >= 136

    metal_value = 76 if matriarch else 93
    metal = (alpha >= 224) & (lightness >= metal_value) & (rgb.max(axis=2) - rgb.min(axis=2) <= 34)
    coverage = np.asarray(Image.fromarray(metal.astype(np.uint8) * 255).resize(size, Image.Resampling.BOX))
    # Limit highlights to the strongest existing marks and keep the dark base planes.
    near_ink = ndimage.maximum_filter(pixels[..., :3].mean(axis=2) < 30, size=3)
    shell = np.arange(size[1])[:, None] < size[1] * 0.59
    if matriarch:
        secondary_rim = opaque & near_ink & shell & (coverage >= 37)
        pixels[secondary_rim, :3] = np.maximum(pixels[secondary_rim, :3], (94, 143, 140))
    red8, green8, blue8 = np.moveaxis(pixels[..., :3].astype(np.int16), -1, 0)
    violet = np.minimum(red8, blue8) > green8 + 14
    eligible = opaque & near_ink & ~violet & (coverage >= 72)
    if matriarch:
        eligible &= shell
    candidates = np.flatnonzero(eligible)
    limit = max(2, round(np.count_nonzero(opaque) * (0.065 if matriarch else 0.035)))
    strongest = candidates[np.argsort(-coverage.flat[candidates].astype(np.int16), kind="stable")[:limit]]
    rim = np.zeros_like(opaque)
    rim.flat[strongest] = True
    steel = (143, 163, 168) if matriarch else (150, 150, 138)
    pixels[rim, :3] = np.maximum(pixels[rim, :3], steel)

    teal = (143, 199, 196)
    if teal in palette:
        eyes = (alpha >= 224) & (green >= 102) & (green - red >= 25) & (blue - red >= 12)
        coverage = np.asarray(Image.fromarray(eyes.astype(np.uint8) * 255).resize(size, Image.Resampling.BOX))
        pixels[opaque & (coverage >= 33), :3] = teal


def enemy_map_record(unit: str, frames: list[Image.Image], clips: dict) -> dict:
    width, height = 32, 48
    # The approved Knight uses broad charcoal and steel midtones, with highlights
    # at the few edges that describe its silhouette at game size.
    ink = enemy_palette(unit)
    sheet = Image.new("RGBA", (width * len(frames), height))
    # A narrower front view can use more of the canvas than the profile.
    # Every pose in a gait shares a scale and baseline.
    scales = []
    for start in range(0, len(frames), 4):
        stride = frames[start:start + 4]
        scales.append(min(30 / max(frame.width for frame in stride), 42 / max(frame.height for frame in stride)))
    for index, source in enumerate(frames):
        scale = scales[index // 4]
        size = (max(1, round(source.width * scale)), max(1, round(source.height * scale)))
        art = source.resize(size, Image.Resampling.BOX)
        pixels = np.asarray(art).copy()
        rgb = pixels[..., :3].astype(np.float32)
        lightness = rgb.mean(axis=2, keepdims=True)
        # Keep shadows dark and reserve the steel highlights for the source's strongest lights.
        chroma = (rgb - lightness) * 1.42
        tone = np.interp(lightness, [0, 34, 65, 100, 145, 192, 255], [0, 33, 71, 106, 151, 198, 248])
        pixels[..., :3] = np.rint(np.clip(tone + chroma, 0, 255)).astype(np.uint8)
        alpha = pixels[..., 3] >= 136
        pixels[..., 3] = np.where(alpha, 255, 0)
        edge = alpha & ~ndimage.binary_erosion(alpha)
        pixels[edge & (lightness[..., 0] < 86), :3] = ink[0]
        recover_map_accents(source, pixels, ink, unit == "tide_eye_matriarch")
        ready = quantize(Image.fromarray(pixels), ink)
        bottom = ready.getchannel("A").getbbox()[3]
        sheet.alpha_composite(ready, (width * index + (width - size[0]) // 2, 46 - bottom))
    return {"atlas": write(sheet, f"enemies/{unit}_overworld", "world_sprite", (width, height)),
            "cell": [width, height], "animations": clips}


def enemy_overworld() -> None:
    lineups = {
        "map-enemies-1": ["repeater", "dust_root", "lamp_keeper", "crystal_sentinel"],
        "map-enemies-2": ["ossuary_hound", "tide_eye", "maddened_merfolk", "shellback"],
        "map-enemies-3": ["dust_drowned_miner", "tide_caller"],
    }
    enemies = INDEX["enemies"]
    for batch, units in lineups.items():
        image = input_image(batch + "-ink")
        if image is None:
            image = input_image(batch)
        if image is not None and (parts := grid(image, 2, len(units) // 2)) is not None:
            for id, pose in zip(units, parts, strict=True):
                enemies[id]["map"] = enemy_map_record(id, [pose], {"idle": [0]})
    for id in ("root_mother", "moonwatch_beast", "tide_eye_matriarch", "tidewarden"):
        source = input_image("map-walk-" + id + "-ink")
        if source is None:
            source = input_image("map-walk-" + id)
        if source is None or (parts := grid(source, 4, 4)) is None:
            continue
        if id in {"moonwatch_beast", "tidewarden"}:
            # These source sheets drew both profile rows facing west.
            parts[4:8] = [ImageOps.mirror(frame) for frame in parts[4:8]]
        clips = {f"walk_{direction}": list(range(4 * row, 4 * row + 4))
                 for row, direction in enumerate("SENW")}
        clips["idle"] = [0]
        enemies[id]["map"] = enemy_map_record(id, parts, clips)
        enemies[id]["map"]["speeds"] = {clip: 5.0 for clip in clips if clip.startswith("walk_")}


def palette_cut(image: Image.Image, size: tuple[int, int], limit: int = 24) -> Image.Image:
    image = image.resize(size, Image.Resampling.BOX)
    if limit == 24:
        return quantize(image, [tuple(bytes.fromhex(h)) for h in STONE])
    exact = quantize(image, PALETTE)
    return quantize(image, colors_used([exact], limit))


def write_bands(image: Image.Image, directory: str, names: list[str], splits: list[int]) -> None:
    for name, top, bottom in zip(names, splits[:-1], splits[1:], strict=True):
        layer = Image.new("RGBA", image.size)
        layer.alpha_composite(image.crop((0, top, image.width, bottom)), (0, top))
        write(layer, f"{directory}/{name}", "scene")


def environments() -> None:
    tide = {
        "tidecaves_tunnel": ("tidecaves_tunnel", 0.72),
        "tidecaves_pool": ("tidecaves_pool", 0.75),
        "tidecaves_grotto": ("tidecaves_grotto", 0.72),
        "boss_tide_matriarch": ("boss_tide_matriarch", 0.73),
        "boss_tidewarden": ("boss_tidewarden_grotto", 0.72),
    }
    land = {"cliff-map": "cliff_outcrop", "hill-road-map": "hill_road", "hill-foot-map": "hill_foot",
            "sanctuary-street-map": "sanctuary_street", "sanctuary-hall-map": "sanctuary_hall"}
    for source, spec in {**tide, **land}.items():
        image = input_image(source)
        if image is None:
            continue
        if isinstance(spec, tuple):
            token, horizon = spec
            split = image.height // 2
            seam = round(split * horizon)
            upper = palette_cut(image.crop((0, 0, image.width, seam)), (640, 182))
            floor = palette_cut(image.crop((0, seam, image.width, split - 3)), (640, 90))
            stage = Image.new("RGBA", (640, 272))
            stage.alpha_composite(upper)
            stage.alpha_composite(floor, (0, 182))
            path = f"environment/{token}/combat"
            write_bands(stage, path, ["far_wall", "mid_props", "floor_strip"], [0, 95, 182, 272])
            foreground = Image.new("RGBA", stage.size)
            for x0, x1 in [(0, 30), (610, 640)]:
                foreground.alpha_composite(stage.crop((x0, 133, x1, 272)), (x0, 133))
            write(foreground, path + "/foreground_frame", "scene")
            INDEX.setdefault("stages", {})[token] = True
            image = image.crop((0, split + 4, image.width, image.height))
        else:
            token = spec
        room = palette_cut(image, (576, 352))
        write_bands(room, f"environment/{token}/map", ["background", "flagstones", "foreground"],
                    [0, 120, 290, 352])
        region = "tidecaves" if isinstance(spec, tuple) else "sanctuary" if token.startswith("sanctuary") else "cliff"
        INDEX.setdefault("maps", {})[token] = {"region": region, "floor": [12, 86, 264, 30], "blocks": [],
                                              "doors": {"west": [22, 99], "east": [266, 99]}, "spawn": [144, 101]}


def tilesets() -> None:
    for source, region in (("tide-tiles", "tidecaves"), ("cliff-tiles", "cliff"), ("sanctuary-tiles", "sanctuary")):
        image = input_image(source)
        if image is None:
            continue
        grid_image = palette_cut(image, (160, 128), 16)
        atlas = Image.new("RGBA", (320, 64))
        for i in range(20):
            x, y = i % 5 * 32, i // 5 * 32
            atlas.alpha_composite(grid_image.crop((x, y, x + 32, y + 32)), (i % 10 * 32, i // 10 * 32))
        pixels = np.asarray(atlas).copy()
        horizontal_edge = pixels[0, :32].copy()
        vertical_edge = pixels[:32, 0].copy()
        for edge in (horizontal_edge, vertical_edge):
            edge[:2] = edge[-2:] = edge[0]
        for i in range(6):
            tile = pixels[:32, i * 32:(i + 1) * 32]
            tile[:2] = tile[-2:] = horizontal_edge
            tile[:, :2] = tile[:, -2:] = vertical_edge[:, None, :]
        INDEX.setdefault("tiles", {})[region] = write(Image.fromarray(pixels), f"tiles/{region}", "tile", (32, 32))


def full_icons() -> None:
    groups = {"skills": (5, 3, ["skills-a", "skills-b", "skills-c"]),
              "items": (7, 2, ["items-a", "items-b"])}
    for kind, (columns, rows, sheets) in groups.items():
        source = (ROOT / f"docs/art/specs/{kind}.md").read_text(encoding="utf-8")
        ids = [line.removeprefix("### `canto1:").rstrip("`") for line in source.splitlines()
               if line.startswith("### `canto1:")]
        for block, sheet in enumerate(sheets):
            image = input_image(sheet)
            if image is None or (pieces := grid(image, columns, rows)) is None:
                continue
            selected = ids[block * columns * rows:(block + 1) * columns * rows]
            for name, icon in zip(selected, pieces):
                art = fitted(icon, (64, 64))
                result = quantize(art, colors_used([quantize(art, PALETTE)], 32))
                INDEX.setdefault(kind, {})[name] = write(result, f"{kind}/individual/{name}", "detail")


def ui() -> None:
    sheets = {
        "skill-icons": ("skills", 5, 2, ["knight_strike", "knight_interpose", None, "awakened_standing_cut",
                        "rogue_shiv", None, None, None, None, None]),
        "item-icons": ("items", 5, 2, ["hard_bread", "clean_bandage", "lantern_oil", "key", "tool",
                        "rusted_sword", "tide_eye_tooth_charm", None, "shell_scale_ward", None]),
        "hero-portraits": ("portraits", 4, 2, ["knight", "awakened", "rogue", "barber", "dustreader", "priestess", None, None]),
        "town-npcs": ("npcs", 4, 2, [None, "old_woman", "child", "corwin", None, "ines", "odo", "pell"]),
        "npc-correction": ("npcs", 2, 1, ["merchant", "marta"]),
        "environment-props": ("props", 4, 3, ["column", "pillar", "root_mound", "masonry", "wet_rock", "shells",
                              "mineral_spike", "buoy", "contracts", "barrel", "bench", "hearth"]),
        "fx-forms": ("fx", 5, 2, ["slash", "impact", "healing", "blight", "guard", "dust", "smoke", "shards", "ash", "sparks"]),
        "status-icons": ("status", 5, 2, ["stress", "blight", "bleed", "stun", "guard", "common",
                         "uncommon", "rare", "story", "last_breath"]),
    }
    for source, (kind, columns, rows, names) in sheets.items():
        image = input_image(source)
        if image is None or (icons := grid(image, columns, rows)) is None:
            continue
        cell = (132, 132) if kind == "portraits" else (32, 48) if kind == "npcs" else (64, 64)
        for raw, name in zip(icons, names, strict=True):
            if not name or name in INDEX.get(kind, {}):
                continue
            art = fitted(raw, cell)
            detail = kind in ("portraits", "skills", "items")
            palette_limit = 32 if detail else 16
            ink = quantize(art, colors_used([quantize(art, PALETTE)], palette_limit))
            INDEX.setdefault(kind, {})[name] = write(ink, f"{kind}/{name}", "detail" if detail else "world_sprite")

    image = input_image("loading-plates")
    if image is not None:
        for i, key in enumerate(("ruins", "tidecaves", "sanctuary")):
            a, b = round(i * image.height / 3), round((i + 1) * image.height / 3)
            crop = image.crop((0, a + 2, image.width, b - 2))
            art = palette_cut(ImageOps.fit(crop, (1280, 576), Image.Resampling.BOX), (1280, 576), 32)
            INDEX.setdefault("loading", {})[key] = write(art, f"loading/{key}", "detail")

    image = input_image("title-plate")
    if image is not None:
        art = palette_cut(image, (1280, 720), 32)
        INDEX.setdefault("title", {})["plate"] = write(art, "title/plate", "detail")
        sea = Image.new("RGBA", (1280 * 4, 280))
        # A visible stretch of sea between the distant land and the near cliff.
        for i, shift in enumerate((0, 3, 0, -3)):
            sea.alpha_composite(art.crop((415 + shift, 491, 933 + shift, 564)), (i * 1280 + 415, 51))
        INDEX["title"]["sea"] = write(sea, "title/sea", "detail", (1280, 280))
    emblem = input_image("phase-emblem")
    if emblem is not None and (pieces := grid(emblem, 1, 1)) is not None:
        art = fitted(pieces[0], (160, 160))
        result = quantize(art, colors_used([quantize(art, PALETTE)], 32))
        INDEX.setdefault("title", {})["emblem"] = write(result, "title/emblem", "detail")
    ui_surfaces = input_image("ui-surfaces")
    if ui_surfaces is not None and (pieces := grid(ui_surfaces, 5, 3)) is not None:
        for row, key, size in [(0, "button", (32, 16)), (1, "panel", (24, 24)), (2, "tab", (32, 14))]:
            textures = [part.resize(size, Image.Resampling.BOX) for part in pieces[row * 5:row * 5 + 5]]
            palette = colors_used([quantize(part, PALETTE) for part in textures], 16)
            strip = Image.new("RGBA", (size[0] * 5, size[1]))
            for i, part in enumerate(textures):
                strip.alpha_composite(quantize(part, palette), (i * size[0], 0))
            INDEX.setdefault("controls", {})[key] = write(strip, f"controls/{key}", "world_sprite", size)

    new_controls = input_image("ui-components-2")
    if new_controls is not None and (pieces := grid(new_controls, 4, 3)) is not None:
        entries = {"tooltip": (0, (16, 16)), "slider_track": (3, (16, 6)), "slider_fill": (3, (16, 6)),
                   "slider_grabber": (4, (8, 12)), "selector_left": (5, (8, 12)),
                   "selector_right": (6, (8, 12)), "focus_frame": (7, (16, 16))}
        for key, (part, size) in entries.items():
            base = pieces[part].resize(size, Image.Resampling.BOX)
            pixels = np.asarray(base).copy()
            strip = Image.new("RGBA", (size[0] * 5, size[1]))
            levels = (1.0, 1.22, 0.88, 1.4, 0.62) if key != "slider_fill" else (1.5, 1.75, 1.25, 1.85, 0.82)
            variants = []
            for level in levels:
                tinted = pixels.copy()
                tinted[..., :3] = np.clip(pixels[..., :3] * level, 0, 255).astype(np.uint8)
                variants.append(quantize(Image.fromarray(tinted), PALETTE))
            pallet = colors_used(variants, 16)
            for i, part in enumerate(variants):
                strip.alpha_composite(quantize(part, pallet), (i * size[0], 0))
            INDEX.setdefault("controls", {})[key] = write(strip, f"controls/{key}", "world_sprite", size)

    finishing_controls = input_image("ui-final-controls")
    if finishing_controls is not None and (pieces := grid(finishing_controls, 4, 2)) is not None:
        extra = {"dialog": (0, (32, 32)), "list_row": (1, (32, 14)), "toggle_off": (2, (12, 12)),
                 "toggle_on": (3, (12, 12)), "cursor": (4, (12, 12))}
        for name, (position, size) in extra.items():
            part = pieces[position].resize(size, Image.Resampling.BOX)
            channels = np.asarray(part).copy()
            frames = []
            for light in (1.0, 1.24, 0.8, 1.40, 0.60):
                pixel = channels.copy()
                pixel[..., :3] = np.clip(channels[..., :3] * light, 0, 255).astype(np.uint8)
                frames.append(quantize(Image.fromarray(pixel), PALETTE))
            palette = colors_used(frames, 16)
            strip = Image.new("RGBA", (size[0] * 5, size[1]))
            for i, frame in enumerate(frames):
                strip.alpha_composite(quantize(frame, palette), (size[0] * i, 0))
            INDEX["controls"][name] = write(strip, f"controls/{name}", "world_sprite", size)

    glyphs = input_image("ui-status-rarity")
    if glyphs is not None and (parts := grid(glyphs, 4, 3, min_fraction=0.01)) is not None:
        names = ["bleed", "blight", "stun", "mark", "weaken", "blind", "guard", "taunt",
                 "common", "uncommon", "rare", "story"]
        alternative = ["6F7FB8", "D9A441", "C9B26A", "8FC7C4", "C6C6BA", "AEAEA2", "9A6FB5", "B8862B"]
        for i, (part, name) in enumerate(zip(parts, names, strict=True)):
            size = (24, 24) if i < 8 else (16, 16)
            art = fitted(part, size)
            palette = colors_used([quantize(art, PALETTE)], 16)
            art = quantize(art, palette)
            INDEX["status"][name] = write(art, "status/glyphs/" + name, "detail")
            if i < 8:
                glow = tuple(bytes.fromhex(alternative[i]))
                alts = [tuple(bytes.fromhex(h)) for h in ("060707", "1E1E1E", "727266", "D2D2C6")]
                colours = np.asarray(art).copy()
                lightness = np.asarray(art.convert("L"))
                colours[lightness >= 50, :3] = glow
                colours[lightness >= 188, :3] = alts[-1]
                alt = quantize(Image.fromarray(colours), alts + [glow])
                INDEX.setdefault("status_cb", {})[name] = write(alt, "status/accessible/" + name, "detail")

    wordmark = input_image("title-brand-new")
    if wordmark is not None and (parts := grid(wordmark, 2, 2)) is not None:
        for i, (name, size) in enumerate((("wordmark", (360, 112)), ("shards", (1000, 245)),
                                         ("glow", (200, 180)), ("logo_dust", (240, 120)))):
            part = fitted(parts[i], size)
            art = quantize(part, colors_used([quantize(part, PALETTE)], 32))
            INDEX["title"][name] = write(art, f"title/{name}", "detail")
        dust = Image.new("RGBA", (24, 6))
        for k in range(4):
            grain = fitted(parts[3], (6, 6)).rotate(k * 90)
            dust.alpha_composite(quantize(grain, PALETTE), (k * 6, 0))
        INDEX["title"]["particles"] = write(dust, "title/particles", "detail", (6, 6))
        emblem = Image.open(OUTPUT / INDEX["title"]["emblem"]).convert("RGBA")
        INDEX["title"]["icon"] = write(emblem.resize((64, 64), Image.Resampling.NEAREST), "title/icon", "detail")


def prop_states() -> None:
    geometry = json.loads((SOURCE.parent / "environment_cells.json").read_text(encoding="utf-8"))
    INDEX["prop_cells"] = geometry["prop_cells"]
    image = input_image("ruins-prop-states")
    if image is None or (pieces := grid(image, 3, 4)) is None:
        return
    for row, name in enumerate(("fallen_column", "notice_board", "barrel", "bench")):
        for col, state in enumerate(("intact", "damaged", "broken")):
            art = fitted(pieces[row * 3 + col], (64, 64), baseline=True)
            path = f"{name}/{state}"
            palette = colors_used([quantize(art, PALETTE)], 16)
            INDEX.setdefault("prop_states", {})[path] = write(quantize(art, palette), "prop_states/" + path, "world_sprite")

    interactive = input_image("interactive-props")
    if interactive is not None and (pieces := grid(interactive, 2, 2)) is not None:
        for i, name in enumerate(("fireplace", "trapdoor")):
            versions = [fitted(piece, (64, 64), baseline=True) for piece in pieces[i * 2:i * 2 + 2]]
            palette = colors_used([quantize(part, PALETTE) for part in versions], 16)
            for part, state in zip(versions, ("intact", "damaged"), strict=True):
                key = f"{name}/{state}"
                INDEX["prop_states"][key] = write(quantize(part, palette), "prop_states/" + key, "world_sprite")

    extra = input_image("prop-states-2")
    if extra is not None and (pieces := grid(extra, 4, 3)) is not None:
        for row, name in enumerate(("crate", "urn", "sarcophagus")):
            for col, state in enumerate(("intact", "damaged", "broken", "opened")):
                art = fitted(pieces[row * 4 + col], (64, 64), baseline=True)
                palette = colors_used([quantize(art, PALETTE)], 16)
                path = f"{name}/{state}"
                INDEX["prop_states"][path] = write(quantize(art, palette), "prop_states/" + path, "world_sprite")

    kits = {
        "props-sanctuary": ["bed", "bookshelf", "window", "carpet", "cart", "chair", "counter", "long_table",
                            "market_stall", "portrait", "recruit_table", "sign"],
        "props-ruins": ["bone_pile", "candelabra", "candle_rack", "carved_rock", "crystal_cluster", "door_wood",
                       "ember_pile", "fireplace", "hanging_lamp", "lantern_post", "memorial_stone", "stele"],
        "props-tide": ["barnacle_rock", "coral_shard", "driftwood", "net", "rotten_boat", "sack", "shell_heap",
                       "tide_pool", "trapdoor", "stairs", "well", "table_broken"],
        "props-utility": ["chest", "strongbox", "root_bed", "fallen_column", "fallen_altar", "candle_rack",
                          "door_wood", "window", None, None, None, None],
    }
    for batch, names in kits.items():
        image = input_image(batch)
        if image is None or (pieces := grid(image, 4, 3, min_fraction=0.018)) is None:
            continue
        for name, piece in zip(names, pieces, strict=True):
            if name is None or all(f"{name}/{state}" in INDEX["prop_states"] for state in ("intact", "damaged", "broken")):
                continue
            art = fitted(piece, (64, 64), baseline=True)
            palette = colors_used([quantize(art, PALETTE)], 16)
            clean = quantize(art, palette)
            pixels = np.asarray(clean).copy()
            ys, xs = np.indices(pixels.shape[:2])
            scar = (abs(xs - (19 + (ys // 3) % 20)) <= 1) & (ys > 25) & (ys < 49) & (pixels[..., 3] > 0)
            damage = pixels.copy()
            damage[scar, :3] = min(palette, key=sum)
            broken = clean.resize((59, 36), Image.Resampling.NEAREST).rotate(-12, resample=Image.Resampling.NEAREST)
            debris = Image.new("RGBA", (64, 64))
            debris.alpha_composite(broken, (3, 26))
            for state, variant in (("intact", clean), ("damaged", Image.fromarray(damage)), ("broken", debris)):
                key = f"{name}/{state}"
                if key not in INDEX["prop_states"]:
                    INDEX["prop_states"][key] = write(variant, "prop_states/" + key, "world_sprite")

    overlays = input_image("environment-overlays-2")
    if overlays is not None and (pieces := grid(overlays, 4, 3, min_fraction=0.005)) is not None:
        for key, slots in {"cracks": [0, 1, 2, 3], "rubble": [4, 5, 6, 7], "roots": [8],
                           "tide": [9], "soot": [10, 11]}.items():
            count = geometry["overlay_frames"][key]
            strip = Image.new("RGBA", (count * 32, 32))
            for i in range(count):
                part = fitted(pieces[slots[i % len(slots)]], (32, 32))
                if i >= len(slots):
                    part = part.transpose(Image.Transpose.FLIP_LEFT_RIGHT).rotate(90 * i)
                palette = colors_used([quantize(part, PALETTE)], 16)
                strip.alpha_composite(quantize(part, palette), (i * 32, 0))
            INDEX.setdefault("overlays", {})[key] = write(strip, f"overlays/{key}", "scene", (32, 32))


def skill_effects() -> None:
    spec = (ROOT / "docs/art/specs/skills.md").read_text(encoding="utf-8")
    names = dict(re.findall(r"^\| \d+ \| `fx_(\w+)` \|[^|]+\| (\d+) \|", spec, re.M))
    order = list(names) + ["prayer_failure", "dust_grains", "stone_shards"]
    paths = ("fx-melee", "fx-ritual")
    for sheet, name in enumerate(paths):
        image = input_image(name)
        if image is None or (parts := grid(image, 4, 3, min_fraction=0.008)) is None:
            continue
        for part, effect in zip(parts, order[sheet * 12:], strict=False):
            count = int(names.get(effect, 4))
            strip = Image.new("RGBA", (32 * count, 32))
            art = fitted(part, (32, 32))
            palette = colors_used([quantize(art, PALETTE)], 16)
            for i in range(count):
                progress = i / (count - 1)
                scale = (0.65, 0.9, 1.0, 0.95, 0.8, 0.64)[round(progress * 5)]
                size = (max(1, round(art.width * scale)), max(1, round(art.height * scale)))
                pose = art.resize(size, Image.Resampling.NEAREST)
                rising = effect in {"heal_glow", "guard_ring", "dust_dissolve", "smoke_step", "threads"}
                if effect == "knife_throw":
                    pose = pose.rotate(i * 90, resample=Image.Resampling.NEAREST)
                if effect == "slash_arc":
                    pose = pose.rotate(round(34 - progress * 68), resample=Image.Resampling.NEAREST)
                offset = -round(progress * 4) if rising else 0
                strip.alpha_composite(quantize(pose, palette),
                                      (i * 32 + (32 - pose.width) // 2, (32 - pose.height) // 2 + offset))
            INDEX.setdefault("vfx", {})[effect] = write(strip, "vfx/" + effect, "world_sprite", (32, 32))
    for block in re.split(r"^### `canto1:", spec, flags=re.M)[1:]:
        skill = block.split("`", 1)[0]
        line = re.search(r"^\| VFX library \| (.*?) \|", block, re.M)
        if line:
            INDEX.setdefault("skill_vfx", {})[skill] = re.findall(r"`fx_(\w+)", line[1])


def portrait_expressions() -> None:
    lineups = {
        "portraits-crew-1": ["knight", "rogue", "barber", "dustreader"],
        "portraits-crew-2": ["priestess", "awakened", "julian", "alice"],
        "portraits-town-2": ["merchant", "marta", "odo", "ines"],
    }
    for batch, characters in lineups.items():
        image = input_image(batch)
        if image is None or (pieces := grid(image, 4, 4)) is None:
            continue
        for row, role in enumerate(characters):
            for col, mood in enumerate(("steady", "strained", "afraid", "dying")):
                art = fitted(pieces[row * 4 + col], (132, 132))
                ink = quantize(art, colors_used([quantize(art, PALETTE)], 32))
                key = f"{role}/{mood}"
                INDEX.setdefault("expressions", {})[key] = write(ink, "portraits/expressions/" + key, "detail")
    story = input_image("story-expressions")
    if story is not None and (parts := grid(story, 2, 4)) is not None:
        for row, role in enumerate(("awakened", "julian", "alice", "merchant")):
            for column, mood in enumerate(("surprised", "doubtful")):
                art = fitted(parts[row * 2 + column], (132, 132))
                ink = quantize(art, colors_used([quantize(art, PALETTE)], 32))
                key = f"{role}/{mood}"
                INDEX["expressions"][key] = write(ink, "portraits/expressions/" + key, "detail")


def knight_atlas(mode: str) -> dict:
    base = ROOT / "game/assets/art/characters/d54/knight"
    resource = (base / f"knight_{mode}.tres").read_text(encoding="utf-8")
    atlas = Image.open(base / f"knight_{mode}-atlas-00.png").convert("RGBA")
    rects = re.findall(r'\[sub_resource type="AtlasTexture" id="([^"]+)"\]\s+atlas = [^\n]+\s+region = Rect2\((\d+), (\d+), (\d+), (\d+)\)',
                       resource)
    frames = []
    ids = {}
    for name, x, y, width, height in rects:
        x, y, width, height = map(int, (x, y, width, height))
        ids[name] = len(frames)
        frames.append(atlas.crop((x, y, x + width, y + height)))
    animations = {}
    speeds = {}
    timing = {}
    for sequence, clip, speed in re.findall(r'"frames": \[(.*?)\],\s*"loop": \w+,\s*"name": &"([^"]+)",\s*"speed": (\d+(?:\.\d+)?)', resource, re.S):
        records = re.findall(r'"duration": (\d+(?:\.\d+)?),\s*"texture": SubResource\("([^"]+)"\)', sequence)
        animations[clip] = [ids[name] for _, name in records]
        timing[clip] = [float(duration) for duration, _ in records]
        speeds[clip] = float(speed)
    if mode == "map":
        animations["idle"] = animations["walk_S"][:1]
    return {"images": frames, "cell": list(frames[0].size), "animations": animations, "speeds": speeds, "timing": timing}


def recruit_variants() -> None:
    profiles = json.loads((SOURCE.parent / "recruit-variants.json").read_text(encoding="utf-8"))
    base = {"knight": {mode: knight_atlas(mode) for mode in ("map", "combat")}}
    base.update(INDEX["party"])
    for role in ("knight", "rogue", "barber", "dustreader", "priestess"):
        for suffix, profile in profiles.items():
            unit = f"{role}_{suffix}"
            toned = {tuple(bytes.fromhex(before[1:])): tuple(bytes.fromhex(after[1:]))
                     for before, after in profile["material_switch"].items()}
            assert set(toned.values()) <= set(PALETTE)

            def vary(frame: Image.Image, footing: int) -> Image.Image:
                width, height = frame.size
                pixels = np.asarray(frame).copy()
                for before, after in toned.items():
                    mask = (pixels[..., :3] == before).all(axis=-1) & (pixels[..., 3] > 0)
                    pixels[mask, :3] = after
                width_scale, lean = profile["width_scale"], profile["lean"]
                mid = width / 2
                transform = (1 / width_scale, -lean, mid - mid / width_scale + lean * footing, 0, 1, 0)
                return Image.fromarray(pixels).transform(frame.size, Image.Transform.AFFINE, transform, Image.Resampling.NEAREST)

            result = {}
            for mode, master in base[role].items():
                width, height = master["cell"]
                originals = master.get("images")
                if originals is None:
                    atlas = Image.open(OUTPUT / master["atlas"]).convert("RGBA")
                    originals = [atlas.crop((x, 0, x + width, height)) for x in range(0, atlas.width, width)]
                anchor = (58 if mode == "map" else 244) if role == "knight" else round(height * 0.97)
                variants = [vary(frame, anchor) for frame in originals]
                palette = colors_used(variants, 16)
                art = Image.new("RGBA", (width * len(variants), height))
                for i, frame in enumerate(variants):
                    art.alpha_composite(quantize(frame, palette), (i * width, 0))
                output = write(art, f"recruits/{unit}_{mode}", "world_sprite", (width, height))
                result[mode] = {"atlas": output, "cell": [width, height], "animations": master["animations"]}
                for key in ("timing", "speeds"):
                    if key in master:
                        result[mode][key] = master[key]
            INDEX.setdefault("recruits", {})[unit] = result
            for mood in ("steady", "strained", "afraid", "dying"):
                source = INDEX["expressions"].get(f"{role}/{mood}")
                if source:
                    art = vary(Image.open(OUTPUT / source).convert("RGBA"), 112)
                    art = quantize(art, colors_used([art], 32))
                    INDEX["expressions"][f"{unit}/{mood}"] = write(art, f"portraits/expressions/{unit}/{mood}", "detail")


def story_characters() -> None:
    for role in ("merchant", "old_woman", "child"):
        image = input_image(f"walk-{role}")
        if image is None or (steps := grid(image, 4, 2)) is None:
            continue
        directions = {f"walk_{name}": [pos * 2, pos * 2 + 1] for pos, name in enumerate("SENW")}
        directions["idle"] = [0]
        INDEX.setdefault("town", {})[role] = {"map": sprite_record(steps, f"npcs/{role}_walk", (32, 48), directions)}
    image = input_image("awake-prologue")
    if image is not None and (poses := grid(image, 3, 2)) is not None:
        INDEX.setdefault("story", {})["awakened_wake"] = {"map": sprite_record(
            poses, "story/awakened_wake", (32, 48), {"wake": list(range(6))})}


def vial() -> None:
    image = input_image("vial")
    if image is None or (pieces := grid(image, 1, 1)) is None:
        return
    vessel = ImageOps.contain(pieces[0], (190, 34), Image.Resampling.LANCZOS)
    width, height = vessel.size
    if width < 65 or height < 15:
        return
    wall = np.asarray(vessel.getchannel("A")) > 117
    wall = ndimage.binary_closing(np.pad(wall, 2), iterations=1)[2:-2, 2:-2]
    cavities = ndimage.binary_fill_holes(wall) & ~wall
    labels, count = ndimage.label(cavities)
    if not count:
        return
    components = np.bincount(labels.ravel())[1:]
    largest = int(components.argmax()) + 1
    cavity = labels == largest
    if cavity.sum() < width * height * 0.14:
        return
    mask = Image.new("RGBA", vessel.size, "#5E8F8C")
    mask.putalpha(Image.fromarray(np.where(cavity, 255, 0).astype(np.uint8)))
    frame = quantize(vessel, colors_used([quantize(vessel, PALETTE)], 32))
    data = np.asarray(frame).copy()
    data[np.asarray(mask)[:, :, 3] > 0] = 0
    row_counts = (np.asarray(mask)[:, :, 3] > 0).sum(axis=1)
    from_bottom = np.cumsum(row_counts[::-1])
    levels = [1.0]
    for progress in range(1, 101):
        layers = int(np.searchsorted(from_bottom, progress * from_bottom[-1] / 100)) + 1
        levels.append((height - layers) / height)
    INDEX["vial"] = {"glass": write(Image.fromarray(data), "loading/vial_glass", "detail"),
                     "mask": write(mask, "loading/vial_mask", "detail"), "levels": levels}


def main() -> None:
    assert {tuple(bytes.fromhex(h)) for h in STONE} <= set(PALETTE)
    entities()
    enemy_overworld()
    environments()
    tilesets()
    full_icons()
    ui()
    prop_states()
    skill_effects()
    portrait_expressions()
    recruit_variants()
    story_characters()
    vial()
    for selected, shade in {"lamp_keeper":"#D9A441", "crystal_sentinel":"#8FC7C4",
         "tide_eye":"#8FC7C4", "tide_eye_matriarch":"#8FC7C4", "tidewarden":"#5E8F8C",
         "root_mother":"#9A6FB5"}.items():
        if selected in INDEX.get("enemies", {}):
            INDEX.setdefault("emissions", {})[selected] = shade
    OUTPUT.mkdir(parents=True, exist_ok=True)
    (OUTPUT / "index.json").write_text(json.dumps(INDEX, indent=2) + "\n", encoding="utf-8")
    manifest = ROOT / "art/assets.json"
    text = manifest.read_text(encoding="utf-8")
    lines = [line for line in text.splitlines() if '"path": "game/assets/art/phase65/' not in line]
    header = next(i for i, line in enumerate(lines) if line.strip() == '"assets": [')
    lines[header + 1:header + 1] = ["  " + json.dumps(row) + "," for row in ASSET_ROWS]
    updated = "\n".join(lines) + "\n"
    json.loads(updated)
    manifest.write_text(updated, encoding="utf-8")
    print("Phase 6.5 review assets:", len(ASSET_ROWS), {name: len(rows) for name, rows in INDEX.items()})


if __name__ == "__main__":
    main()
