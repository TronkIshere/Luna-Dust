"""Prepare the six authored swatches at their gameplay texel scale."""
import argparse
from pathlib import Path

from PIL import Image, ImageColor

SWATCHES = {
    "bedrock": (0, 0, 128, "34352F 363636 424242 4E4E42 5A5A4E 727266"),
    "cliff_face": (1, 0, 128, "121212 232624 363636 34352F 424242 4E4E42 5A5A4E 727266"),
    "deep_water": (2, 0, 192, "1A1F1E 182828 284848 2E4A48"),
    "wash": (0, 1, 128, "182828 232624 284848 2E4A48 385858 424242 4E4E42 5A5A4E"),
    "street": (1, 1, 96, "232624 34352F 363636 424242 4E4E42 5A5A4E 727266"),
    "oak": (2, 1, 112, "121212 1E1712 2E2219 3A2A20 4A3626 584838 685848 6B5238"),
}


def close_seams(tile: Image.Image) -> Image.Image:
    """Blend opposing borders in a five-texel strip, then quantize."""
    for axis in range(2):
        if axis:
            tile = tile.transpose(Image.Transpose.TRANSPOSE)
        pixels = tile.load()
        width, height = tile.size
        for x in range(5):
            opposite = width - 1 - x
            for y in range(height):
                left, right = pixels[x, y], pixels[opposite, y]
                pixels[x, y] = tuple(round(a + (b - a) * (5 - x) / 10) for a, b in zip(left, right))
                pixels[opposite, y] = tuple(round(b + (a - b) * (5 - x) / 10) for a, b in zip(left, right))
        if axis:
            tile = tile.transpose(Image.Transpose.TRANSPOSE)
    return tile


def snap(tile: Image.Image, colours: str) -> Image.Image:
    palette = [ImageColor.getrgb("#" + colour) for colour in colours.split()]
    mapping = {}
    for pixel in set(tile.getdata()):
        mapping[pixel] = min(palette, key=lambda c: sum((a - b) ** 2 for a, b in zip(pixel, c)))
    result = Image.new("RGB", tile.size)
    result.putdata([mapping[pixel] for pixel in tile.getdata()])
    return result


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("sheet", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    source = Image.open(args.sheet).convert("RGB")
    if source.size != (1536, 1024):
        parser.error("expected a 3×2 sheet of 512 px swatches")
    args.output.mkdir(parents=True, exist_ok=True)
    for material, (col, row, extent, colours) in SWATCHES.items():
        x, y = col * 512, row * 512
        tile = source.crop((x + 3, y + 3, x + 509, y + 509))
        tile = close_seams(tile.resize((extent, extent), Image.Resampling.BOX))
        snap(tile, colours).save(args.output / f"{material}.png")
        if material == "street":
            masonry = snap(tile, colours).point(lambda value: min(255, int(value * 1.17)))
            masonry = snap(masonry, "121212 232624 34352F 363636 424242 4E4E42 5A5A4E 727266")
            masonry.resize((96, 80), Image.Resampling.NEAREST).save(args.output / "masonry.png")
        if material == "bedrock":
            snap(tile, "182828 232624 34352F 363636 424242").save(args.output / "damp_rock.png")
            basalt = snap(tile.point(lambda value: int(value * 0.78)), "1E1E1E 232624 34352F 363636 424242")
            basalt.save(args.output / "basalt.png")
            snap(basalt.point(lambda value: int(value * 0.53)), "121212 1A1F1E 1E1E1E 232624").save(
                args.output / "interior_void.png"
            )
            snap(tile.point(lambda value: min(255, value + 7)), "363636 424242 4E4E42 5A5A4E 727266").save(args.output / "footpath.png")


if __name__ == "__main__":
    main()
