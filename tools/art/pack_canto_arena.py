"""Pack the archived Canto I arena objects with binary alpha and the scene palette."""

import json
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "art/ref/environment/canto_reconstruction/source/arenas.png"
DESTINATION = ROOT / "game/assets/art/environment/canto_reconstruction"
CELLS = {
    "root_bed": (0, 0, 1030, 448),
    "oculus": (1030, 0, 1774, 448),
    "tide_gauge": (0, 448, 755, 887),
    "wreck_iron": (755, 448, 1774, 887),
}


def nearest(colours, palette):
    return ((colours[:, None] - palette[None, :]) ** 2).sum(axis=2).argmin(axis=1)


def pack():
    definition = json.loads((ROOT / "art/palette.json").read_text(encoding="utf-8"))
    palette = np.array(
        [list(bytes.fromhex(row["hex"][1:])) for row in definition["colours"]],
        dtype=np.int32,
    )
    source = Image.open(SOURCE).convert("RGBA")
    for name, bounds in CELLS.items():
        cell = source.crop(bounds)
        solid_bounds = cell.getchannel("A").point(lambda a: 255 if a >= 128 else 0).getbbox()
        if solid_bounds is None:
            raise ValueError(f"Empty arena object {name}")
        cell = cell.crop(solid_bounds)
        cell.thumbnail((248, 224), Image.Resampling.LANCZOS)
        pixels = np.array(cell)
        solid = pixels[:, :, 3] >= 128
        colours = pixels[solid, :3].astype(np.int32)
        counts = np.bincount(nearest(colours, palette), minlength=len(palette))
        ramp = palette[np.argsort(-counts, kind="stable")[:24]]
        packed = np.zeros_like(pixels)
        packed[solid, :3] = ramp[nearest(colours, ramp)]
        packed[solid, 3] = 255
        Image.fromarray(packed).save(DESTINATION / f"arena_{name}.png")


if __name__ == "__main__":
    pack()
