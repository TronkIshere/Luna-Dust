"""Pack the reviewed, independently generated VFX cells into transparent Godot atlases."""
import argparse
import hashlib
import json
from pathlib import Path

from PIL import Image, ImageColor

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "art/ref/phase65/cinematic-v3"
OUT = ROOT / "game/assets/art/phase65/vfx/cinematic_v3"
CELL = 128
MATTE_THRESHOLD = 168
RECIPES = {
    "physical_slash": {
        "pivot": [112, 76], "placement": "directional", "extent": 0.78,
        "palette": ["#120F13", "#2A151A", "#641F24", "#A23E3B", "#D77858", "#F0DDC3"],
        "durations_ms": [50, 55, 45, 68, 55, 47],
    },
    "sea_sweep": {
        "pivot": [96, 80], "placement": "ground", "extent": 0.85,
        "palette": ["#10191D", "#14282B", "#224340", "#396562", "#659187", "#B9D5C7"],
        "durations_ms": [80, 76, 62, 100, 78, 72],
    },
    "heavy_impact": {
        "pivot": [53, 65], "placement": "impact", "extent": 0.63,
        "palette": ["#131217", "#282426", "#4E4543", "#79665C", "#AB9074", "#E0B477", "#F3E5CD"],
        "durations_ms": [45, 50, 55, 75, 70, 60],
    },
}


def pack(name, recipe, check, source=None, output=None, require_maximum_area=True):
    filename = f"vfx__{name}__shared__6f.png"
    src = source if source is not None else SOURCE / filename
    with Image.open(src) as picture:
        if picture.mode != "RGBA" or picture.width % 3 or picture.height % 2:
            raise ValueError(f"{name} must be an evenly divisible 3 by 2 RGBA source")
        sw, sh = picture.width // 3, picture.height // 2
        sheet = Image.new("RGBA", (CELL * 3, CELL * 2))
        palette = Image.new("P", (1, 1))
        colors = [ImageColor.getrgb(value) for value in recipe["palette"]]
        palette.putpalette([channel for rgb in colors + [colors[0]] * (256 - len(colors)) for channel in rgb])
        bounds = []
        opacity = []
        for index in range(6):
            x, y = index % 3 * sw, index // 3 * sh
            frame = picture.crop((x, y, x + sw, y + sh)).resize((CELL, CELL), Image.Resampling.NEAREST)
            alpha = frame.getchannel("A").point(lambda value: 255 if value >= MATTE_THRESHOLD else 0)
            box = alpha.getbbox()
            if not box or min(box[0], box[1], CELL - box[2], CELL - box[3]) < 1:
                raise ValueError(f"{name} F{index + 1:02d} is empty or touches a cell boundary")
            recolored = frame.convert("RGB").quantize(palette=palette, dither=Image.Dither.NONE).convert("RGBA")
            recolored.putalpha(alpha)
            clean = Image.new("RGBA", (CELL, CELL))
            clean.alpha_composite(recolored)
            sheet.paste(clean, (index % 3 * CELL, index // 3 * CELL))
            bounds.append(list(box))
            opacity.append(alpha.histogram()[255])
    if require_maximum_area and opacity[3] != max(opacity):
        raise ValueError(f"{name} F04 is not the largest authored impact")
    dest = output if output is not None else OUT / filename
    if check:
        with Image.open(dest) as existing:
            if sheet.tobytes() != existing.tobytes():
                raise ValueError(f"{name} runtime pixels differ from the approved packing inputs")
    else:
        sheet.save(dest, optimize=True)
    return {**recipe, "file": filename, "grid": [3, 2], "cell": [CELL, CELL],
            "peak_frame": 4, "source_sha256": hashlib.sha256(src.read_bytes()).hexdigest(),
            "source_route": "host_image", "authored_cells": len(bounds), "alpha_threshold": MATTE_THRESHOLD,
            "content_bounds": bounds, "opaque_pixels": opacity}


def main():
    options = argparse.ArgumentParser(description=__doc__)
    options.add_argument("--check", action="store_true")
    check = options.parse_args().check
    OUT.mkdir(parents=True, exist_ok=True)
    records = {name: pack(name, recipe, check) for name, recipe in RECIPES.items()}
    data = json.dumps(records, indent=2) + "\n"
    manifest = OUT / "recipes.json"
    if check:
        if manifest.read_text(encoding="utf-8") != data:
            raise ValueError("Runtime VFX recipe metadata is out of date")
    else:
        manifest.write_text(data, encoding="utf-8", newline="\n")
    for name, entry in records.items():
        print(f"{name}: {entry['authored_cells']} cells, binary alpha, F04 peak {entry['opaque_pixels'][3]} pixels")


if __name__ == "__main__":
    main()
