"""Pack the selected 5×4 ImageGen source sheet into the game's world sprites."""
from collections import Counter
import json
from pathlib import Path

import numpy as np
from PIL import Image, ImageColor
from scipy.ndimage import binary_dilation, label

SOURCE = Path(__file__).resolve().parent
ROOT = SOURCE.parents[2]
OUTPUT = ROOT / "game/assets/art/phase65/items/minerals"
CELL = (32, 24)
ROWS, COLUMNS = 4, 5
ALPHA = 190
WEIGHTS = np.array([0.24, 0.55, 0.21])


def extract(sheet, row, column):
    box = (round(column * sheet.width / COLUMNS), round(row * sheet.height / ROWS),
           round((column + 1) * sheet.width / COLUMNS), round((row + 1) * sheet.height / ROWS))
    pixels = np.array(sheet.crop(box))
    parts, _ = label(pixels[..., 3] >= ALPHA, structure=np.ones((3, 3), dtype=int))
    sizes = np.bincount(parts.ravel())
    # A fragment smaller than 64 source pixels cannot survive at world scale.
    solid = (parts != 0) & (sizes[parts] >= 64)
    if not solid.any() or solid[0, :].any() or solid[-1, :].any() or solid[:, 0].any() or solid[:, -1].any():
        raise ValueError(f"Empty or clipped mineral at row {row + 1}, column {column + 1}")
    pixels[..., 3] = solid * 255
    crop = Image.fromarray(pixels)
    return crop.crop(crop.getbbox())


def pack(sprite, scale, palette, outline, *, garnet=False):
    size = tuple(round(length * scale) for length in sprite.size)
    sampled = np.asarray(sprite.resize(size, Image.Resampling.BOX))
    mask = np.pad(sampled[..., 3] >= 128, 1)
    outline_mask = binary_dilation(mask) & ~mask
    pixels = np.zeros((*mask.shape, 4), dtype=np.uint8)
    pixels[outline_mask] = (*outline, 255)
    samples = sampled[sampled[..., 3] >= 128, :3].astype(float)
    distance = ((samples[:, None, :] - palette[None, :, :]) ** 2 * WEIGHTS).sum(axis=-1)
    if garnet:
        # Keep the crystal's ruby faces distinct from brown iron oxide and scoria.
        tinted = (samples[:, 0] - samples[:, 1] >= 20) & (samples[:, 0] - samples[:, 2] >= 5)
        ruby = (palette[:, 0] - palette[:, 1] >= 45) & (palette[:, 0] - palette[:, 2] >= 45)
        distance[tinted[:, None] & ~ruby[None, :]] += 100000
    nearest = distance.argmin(axis=1)
    retained = [index for index, _ in Counter(nearest).most_common(15)]
    pixels[mask, :3] = palette[retained][distance[:, retained].argmin(axis=1)]
    pixels[mask, 3] = 255
    part = Image.fromarray(pixels)
    part = part.crop(part.getbbox())
    frame = Image.new("RGBA", CELL)
    frame.paste(part, ((CELL[0] - part.width) // 2, CELL[1] - part.height))
    return frame


def main():
    sheet = Image.open(SOURCE / "source.png").convert("RGBA")
    ids = json.loads((SOURCE / "provenance.json").read_text(encoding="utf-8"))["source_order"]
    palette_data = json.loads((ROOT / "art/palette.json").read_text(encoding="utf-8"))
    outline = ImageColor.getrgb(palette_data["outline"])
    palette = np.array([ImageColor.getrgb(col["hex"]) for col in palette_data["colours"]
                        if col["hex"] != palette_data["outline"]], dtype=float)
    crops = [extract(sheet, row, col) for row in range(ROWS) for col in range(COLUMNS)]
    scale = min(26 / max(crop.width for crop in crops), 22 / max(crop.height for crop in crops))
    OUTPUT.mkdir(parents=True, exist_ok=True)
    images = [pack(crop, scale, palette, outline, garnet=name == "mineral_garnet")
              for name, crop in zip(ids, crops, strict=True)]
    moon = Image.open(SOURCE / "moondew-source.png").convert("RGBA")
    moon.putalpha(moon.getchannel("A").point(lambda value: 255 if value >= ALPHA else 0))
    moon = moon.crop(moon.getbbox())
    images.append(pack(moon, min(23 / moon.width, 21 / moon.height), palette, outline))
    ids.append("mineral_moondew_stone")
    if len({frame.tobytes() for frame in images}) != len(ids):
        raise ValueError("A mineral sprite is missing or duplicated")
    for name, frame in zip(ids, images, strict=True):
        frame.save(OUTPUT / f"{name}.png", optimize=True)
    print(f"Packed {len(images)} unique {CELL[0]}×{CELL[1]} mineral sprites")


if __name__ == "__main__":
    main()
