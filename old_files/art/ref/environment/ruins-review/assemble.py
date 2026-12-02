"""Slice original ImageGen masters into palette-limited Ruins review assets."""

from pathlib import Path
import json

import numpy as np
from PIL import Image, ImageFilter

ROOT = Path(__file__).resolve().parent
REPO = ROOT.parents[3]
COMBAT = (640, 272)
MAP_WIDTH = 576
PALETTE = """
060707 121212 1E1E1E 1A1F1E 232624 363636 34352F 424242
4E4E42 5A5A4E 6E6A5C 727266 7E7E72 96968A AEAEA2 C6C6BA
182828 284848 385858 1C2420 2E3A30 3E4A32 2E4A48 5E8F8C
""".split()
TILE_PALETTE = """
060707 121212 1E1E1E 232624 363636 34352F 424242 4E4E42
5A5A4E 6E6A5C 727266 7E7E72 96968A 182828 284848 385858
""".split()


def snap(image: Image.Image, colors: list[str]) -> Image.Image:
    image = image.convert("RGB")
    palette = np.array([list(bytes.fromhex(value)) for value in colors], dtype=np.int32)
    pixels = np.asarray(image, dtype=np.int32)
    distances = np.sum((pixels[:, :, None, :] - palette) ** 2, axis=-1)
    return Image.fromarray(palette[np.argmin(distances, axis=2)].astype(np.uint8)).convert("RGBA")


def save_strips(image: Image.Image, bounds: list[tuple[str, int, int]], folder: Path) -> None:
    folder.mkdir(parents=True, exist_ok=True)
    for name, start, end in bounds:
        layer = Image.new("RGBA", image.size)
        layer.paste(image.crop((0, start, image.width, end)), (0, start))
        assert layer.getchannel("A").getbbox()
        layer.save(folder / f"{name}.png")


def masked(image: Image.Image, selection: np.ndarray) -> Image.Image:
    pixels = np.asarray(image).copy()
    pixels[~selection] = 0
    return Image.fromarray(pixels)


def slice_stage(row: dict, foreground: Image.Image) -> None:
    stage_id = row["id"]
    source = Image.open(ROOT / "source" / f"{stage_id}.png").convert("RGB")
    top_end, bottom_start, floor_start = [round(source.height * row[key]) for key in ("combat_end", "map_start", "floor_start")]
    trim_x = max(1, round(source.width * 0.0015))
    maps = ROOT / "assets" / stage_id / "map"
    battle = ROOT / "assets" / stage_id / "combat"
    wall = source.crop((trim_x, 0, source.width - trim_x, floor_start))
    floor = source.crop((trim_x, floor_start, source.width - trim_x, top_end))
    wall = wall.resize((640, 182), Image.Resampling.BOX)
    r, g, b = np.moveaxis(np.asarray(wall.filter(ImageFilter.MedianFilter(3)), dtype=np.int16), 2, 0)
    distant = (g - r >= 6) & (b - r >= 5) & (b >= g - 5)
    painted = snap(wall, PALETTE)
    far_wall = Image.new("RGBA", COMBAT, "#182828")
    far_wall.alpha_composite(masked(painted, distant))
    mid_props = Image.new("RGBA", COMBAT)
    mid_props.paste(masked(painted, ~distant))
    floor_strip = Image.new("RGBA", COMBAT)
    floor_strip.paste(snap(floor.resize((640, 90), Image.Resampling.BOX), PALETTE), (0, 182))
    battle.mkdir(parents=True, exist_ok=True)
    stage = Image.new("RGBA", COMBAT)
    for name, art in [("far_wall", far_wall), ("mid_props", mid_props), ("floor_strip", floor_strip)]:
        art.save(battle / f"{name}.png")
        stage.alpha_composite(art)
    foreground.save(battle / "foreground_frame.png")
    stage.alpha_composite(foreground)
    stage.save(battle / "composite.png")

    room = source.crop((trim_x, bottom_start, source.width - trim_x, source.height - 2))
    # The authored sheet has wide panels. Preserve their horizontal framing, with a
    # restrained vertical expansion for the review at a readable room size.
    map_height = round(room.height * MAP_WIDTH / room.width * 1.32)
    room = snap(room.resize((MAP_WIDTH, map_height), Image.Resampling.BOX), PALETTE)
    north = round(map_height * row["map_wall"])
    near = round(map_height * 0.80)
    xx = np.arange(MAP_WIDTH)[None, :]
    yy = np.arange(map_height)[:, None]
    edge_width = 36 + np.maximum(yy - near, 0) * 1.25
    in_front = (yy >= near) & ((xx < edge_width) | (xx >= MAP_WIDTH - edge_width))
    far_floor = np.asarray(room).copy()
    far_floor[in_front] = np.asarray(room)[yy + np.where(yy >= near, -24, 0), np.clip(xx, 112, 464)][in_front]
    save_strips(Image.fromarray(far_floor), [("background", 0, north), ("flagstones", north, map_height)], maps)
    masked(room, in_front).save(maps / "foreground.png")
    room.save(maps / "composite.png")


def slice_tiles() -> None:
    image = Image.open(ROOT / "source/ruins-tiles.png")
    tile_output = Image.new("RGBA", (320, 64))
    for index in range(20):
        x, y = index % 5, index // 5
        left, right = [round(i * image.width / 5) for i in (x, x + 1)]
        top, bottom = [round(i * image.height / 4) for i in (y, y + 1)]
        tile = image.crop((left + 2, top + 2, right - 2, bottom - 2))
        tile = snap(tile.resize((32, 32), Image.Resampling.BOX), TILE_PALETTE)
        tile_output.paste(tile, ((index % 10) * 32, (index // 10) * 32))
    pixels = np.asarray(tile_output).copy()
    horizontal_edge = pixels[0, :32].copy()
    vertical_edge = pixels[:32, 0].copy()
    for edge in (horizontal_edge, vertical_edge):
        edge[:2] = edge[0]
        edge[-2:] = edge[0]
    for index in range(6):
        tile = pixels[:32, index * 32:(index + 1) * 32]
        tile[:2] = tile[-2:] = horizontal_edge
        tile[:, :2] = tile[:, -2:] = vertical_edge[:, None, :]
    tile_output = Image.fromarray(pixels)
    (ROOT / "assets").mkdir(exist_ok=True)
    tile_output.save(ROOT / "assets/ruins-tiles.png")


def main() -> None:
    official = json.loads((REPO / "art/palette.json").read_text(encoding="utf-8"))
    assert {"#" + value for value in PALETTE + TILE_PALETTE} <= {color["hex"] for color in official["colours"]}
    original = Image.open(REPO / "game/assets/art/environment/ruins_hall/combat/foreground_frame.png").convert("RGBA")
    foreground = Image.new("RGBA", COMBAT)
    for area, at in [((0, 0, 100, 272), (-38, 0)), ((536, 0, 640, 272), (574, 0))]:
        foreground.alpha_composite(original.crop(area), at)
    for row in json.loads((ROOT / "catalog.json").read_text(encoding="utf-8")):
        slice_stage(row, foreground)
    slice_tiles()


if __name__ == "__main__":
    main()
