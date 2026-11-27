"""Key, register and palette the six separate V3 architecture and furniture swatches."""
import argparse
from pathlib import Path

from PIL import Image, ImageColor

STONE = "060707 121212 232624 34352F 363636 424242 4E4E42 5A5A4E 727266 7E7E72"
OAK = "060707 121212 1E1712 2E2219 3A2A20 4A3626 584838 685848 6B5238 8C7A4A"
HOUSE = STONE + " 2E2219 4A3626 584838 685848 6B5238"
PROPS = [
    ("patched_house", (111, 115), HOUSE),
    ("chapel", (127, 111), HOUSE),
    ("hearth", (112, 78), STONE + " 385858 5E8F8C 8FC7C4"),
    ("trestle", (52, 21), OAK),
    ("bench", (50, 14), OAK),
    ("market_stall", (76, 69), HOUSE),
]


def key(tile):
    result = Image.new("RGBA", tile.size)
    result.putdata([
        (0, 0, 0, 0) if r > 115 and b > 105 and min(r, b) > (g * 1.5 + 26) else (r, g, b, 255)
        for r, g, b in tile.getdata()
    ])
    return result.crop(result.getbbox())


def finish(tile, size, colours):
    tile = tile.resize(size, Image.Resampling.NEAREST)
    palette = [ImageColor.getrgb("#" + colour) for colour in colours.split()]
    mapping = {(0, 0, 0, 0): (0, 0, 0, 0)}
    for pixel in set(tile.getdata()) - mapping.keys():
        rgb = min(palette, key=lambda c: sum((a - b) ** 2 for a, b in zip(pixel, c)))
        mapping[pixel] = (*rgb, 255)
    tile.putdata([mapping[pixel] for pixel in tile.getdata()])
    return tile


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("sheet", type=Path)
    parser.add_argument("existing_fire", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    sheet = Image.open(args.sheet).convert("RGB")
    assert sheet.size == (1536, 1024)
    for i, (name, size, palette) in enumerate(PROPS):
        x, y = i % 3 * 512, i // 3 * 512
        tile = finish(key(sheet.crop((x + 3, y + 3, x + 509, y + 509))), size, palette)
        tile.save(args.output / f"{name}.png")
        if name == "bench":
            broken = tile.crop((0, 0, 29, 14)).rotate(-12, Image.Resampling.NEAREST, expand=True)
            broken.crop(broken.getbbox()).save(args.output / "bench_broken.png")
        if name == "hearth":
            fire_source = Image.open(args.existing_fire).convert("RGBA")
            teal = Image.new("RGBA", fire_source.size)
            teal.putdata([
                (94, 143, 140, 255) if a > 128 and g > 72 and g - r > 12 and b - r > 8 else (0, 0, 0, 0)
                for r, g, b, a in fire_source.getdata()
            ])
            core = teal.crop((24, 41, 55, 66))
            tile.alpha_composite(core, (44, 48))
            tile.save(args.output / "hearth_lit.png")


if __name__ == "__main__":
    main()
