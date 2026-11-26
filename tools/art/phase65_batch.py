"""Prepare the Phase 6.5 review assets from checked-in ImageGen source plates."""

from collections import Counter
from pathlib import Path
import json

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
         row_edges: tuple[float, ...] = ()) -> list[Image.Image] | None:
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
            if box is None or (box[2] - box[0]) * (box[3] - box[1]) < crop.width * crop.height * 0.06:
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


def sprite_record(frames: list[Image.Image], path: str, cell: tuple[int, int], anims: dict) -> dict:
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
    row = {"atlas": write(sheet, path, "world_sprite", cell), "cell": list(cell), "animations": anims}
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
            combat = sprite_record(poses, path + "_combat", (128, 160),
                                   {"idle": [0], "attack": [1, 2], "hit": [3], "death": [3], "ready": [0]})
            map_pose = sprite_record(row[:1], path + "_map", (32, 48), {"idle": [0]})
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
        INDEX.setdefault("enemies", {})[unit] = {"combat": sprite_record(
            poses, f"enemies/{unit}_combat", (160, 208), {"idle": [0], "attack": [1, 2], "hit": [3],
            "idle_phase_2": [4], "phase_change": [4], "death": [5]}),
            "map": sprite_record(poses[:1], f"enemies/{unit}_marker", (32, 48), {"idle": [0]})}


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


def prop_states() -> None:
    image = input_image("ruins-prop-states")
    if image is None or (pieces := grid(image, 3, 4)) is None:
        return
    for row, name in enumerate(("fallen_column", "notice_board", "barrel", "bench")):
        for col, state in enumerate(("intact", "damaged", "broken")):
            art = fitted(pieces[row * 3 + col], (64, 64), baseline=True)
            path = f"{name}/{state}"
            palette = colors_used([quantize(art, PALETTE)], 16)
            INDEX.setdefault("prop_states", {})[path] = write(quantize(art, palette), "prop_states/" + path, "world_sprite")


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
    environments()
    tilesets()
    full_icons()
    ui()
    prop_states()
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
