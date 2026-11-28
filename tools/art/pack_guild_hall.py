"""Pack the original Guild Hall masters into registered, palette-limited game assets."""

import json
from pathlib import Path

import numpy as np
from PIL import Image

from pack_canto_arena import nearest

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "art/ref/environment/guild_hall"
OUTPUT = ROOT / "game/assets/art/environment/canto_reconstruction"
INTERIOR = (("hearth", 296), ("registrar", 232), ("quartermaster", 232), ("recruitment", 238))
FIRE_CELL = (80, 60)


def pack():
    definition = json.loads((ROOT / "art/palette.json").read_text(encoding="utf-8"))
    palette = np.array([list(bytes.fromhex(row["hex"][1:])) for row in definition["colours"]], dtype=np.int32)
    facade = Image.open(SOURCE / "facade.png").convert("RGBA")
    sheet = Image.open(SOURCE / "interior.png").convert("RGBA")
    tile_w, tile_h = sheet.width // 2, sheet.height // 2
    modules = [("facade", 500, facade)]
    for index, (name, width) in enumerate(INTERIOR):
        x, y = tile_w * (index % 2), tile_h * (index // 2)
        modules.append((name, width, sheet.crop((x, y, x + tile_w, y + tile_h))))
    for name, width, sprite in modules:
        bounds = sprite.getchannel("A").point(lambda a: 255 if a >= 128 else 0).getbbox()
        if bounds is None:
            raise ValueError(f"Missing alpha silhouette for {name}")
        sprite = sprite.crop(bounds)
        sprite = sprite.resize((width, round(width * sprite.height / sprite.width)), Image.Resampling.LANCZOS)
        pixels = np.asarray(sprite)
        solid = pixels[:, :, 3] >= 128
        opaque = pixels[solid, :3].astype(np.int32)
        counts = np.bincount(nearest(opaque, palette), minlength=len(palette))
        ramp = palette[np.argsort(-counts, kind="stable")[:24]]
        packed = np.zeros_like(pixels)
        packed[solid, :3] = ramp[nearest(opaque, ramp)]
        packed[solid, 3] = 255
        Image.fromarray(packed).save(OUTPUT / f"world_guild_hall_{name}.png")
    pack_fire(definition)


def pack_fire(definition):
    ramp = definition["material_ramps"]["crystal"]
    colours = [ramp["shadow"], *ramp["shades"]]
    palette = np.array([list(bytes.fromhex(colour[1:])) for colour in colours], dtype=np.int32)
    source = Image.open(SOURCE / "fire.png").convert("RGBA")
    source_w, source_h = source.width // 2, source.height // 2
    width, height = FIRE_CELL
    atlas = Image.new("RGBA", (width * 4, height))
    for index in range(4):
        x, y = source_w * (index % 2), source_h * (index // 2)
        take = source.crop((x, y, x + source_w, y + source_h))
        bounds = take.getchannel("A").point(lambda a: 255 if a >= 128 else 0).getbbox()
        if bounds is None:
            raise ValueError(f"Missing flame frame {index}")
        take = take.crop(bounds)
        take = take.resize((round(take.width * 0.16), round(take.height * 0.16)), Image.Resampling.LANCZOS)
        if take.width > width or take.height > height - 3:
            raise ValueError(f"Flame frame {index} exceeds the firebox")
        pixels = np.asarray(take)
        solid = pixels[:, :, 3] >= 128
        packed = np.zeros_like(pixels)
        packed[solid, :3] = palette[nearest(pixels[solid, :3].astype(np.int32), palette)]
        packed[solid, 3] = 255
        atlas.paste(Image.fromarray(packed), (width * index + (width - take.width) // 2, height - take.height - 3))
    atlas.save(OUTPUT / "world_guild_hall_fire.png")


if __name__ == "__main__":
    pack()
