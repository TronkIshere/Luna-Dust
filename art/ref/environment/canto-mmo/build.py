"""Register the manually isolated ImageGen parts for gameplay nearest-neighbor rendering."""
import hashlib
import json
from pathlib import Path

from PIL import Image, ImageColor

SOURCE = Path(__file__).resolve().parent
OUT = SOURCE.parents[3] / "game/assets/art/environment/canto_mmo"
STONE = "060707 121212 1E1E1E 232624 34352F 363636 424242 4E4E42 5A5A4E 727266 7E7E72 3E4A32 4F5A3A"
WOOD = "060707 121212 1E1712 2E2219 3A2A20 4A3626 584838 685848 6B5238 3E4A32 3E3A32 4F5A3A 5A5A4E 727266 7E7E72 6E6A5C"
FIGURE = "060707 121212 232624 2E2219 3A2A20 4A3626 584838 685848 6B5238 3E4A32 4F5A3A 6E6A5C 7E7E72 96968A 8C7A4A 385858"
FIRE = "182828 2E4A48 385858 5E8F8C 8FC7C4 C6E6E2"

STRUCTURES = [
    ("gate_jamb", (17, 13, 468, 501), (51, 65), STONE),
    ("gate_lintel", (490, 40, 1005, 353), (104, 53), STONE),
    ("retaining_wall", (1006, 224, 1533, 446), (96, 33), STONE),
    ("ruin_paving", (4, 647, 535, 974), (89, 48), STONE),
    ("guild_column", (578, 507, 901, 998), (39, 73), WOOD),
    ("guild_counter", (973, 583, 1509, 956), (86, 35), WOOD),
]
NPCS = [
    ("registrar", (0, 0, 512, 640), (19, 38), FIGURE),
    ("quartermaster", (512, 0, 1024, 640), (17, 38), FIGURE),
    ("recruiter", (1024, 0, 1536, 640), (21, 38), FIGURE),
]
FLAMES = [
    (f"flame_{i + 1}", (i * 512, 690, (i + 1) * 512, 1007), (10, height), FIRE)
    for i, height in enumerate((10, 12, 10))
]


OVERLAND = [
    ("waymarker", (18, 27, 480, 480), (34, 38), STONE),
    ("road_cart", (518, 39, 1012, 480), (63, 34), WOOD),
    ("repair_cottage", (1029, 16, 1520, 481), (119, 116), WOOD),
    ("awning_house", (17, 529, 500, 992), (105, 119), WOOD),
    ("dust_merchant", (530, 529, 1005, 997), (18, 38), FIGURE),
    ("dust_pickup", (1045, 555, 1499, 997), (13, 10), FIRE + " 232624 424242 5A5A4E"),
]


WORLD_NPCS = [
    (name, (i % 3 * 512, i // 3 * 512, (i % 3 + 1) * 512, (i // 3 + 1) * 512), (width, 38), FIGURE)
    for i, (name, width) in enumerate((("julian", 24), ("alice", 23), ("marta", 21), ("ines", 19), ("odo", 27), ("pell", 23)))
]


def pixels(image):
    return list(image.getdata())


def keyed(image):
    tile = Image.new("RGBA", image.size)
    tile.putdata([
        (0, 0, 0, 0) if r > 110 and b > 95 and min(r, b) > g * 1.45 + 25 else (r, g, b, 255)
        for r, g, b in pixels(image)
    ])
    return tile.crop(tile.getbbox())


def finish(source, spec):
    name, box, size, colours = spec
    palette = [ImageColor.getrgb("#" + colour) for colour in colours.split()]
    tile = keyed(source.crop(box)).resize(size, Image.Resampling.NEAREST)
    if name.startswith("flame"):
        frame = Image.new("RGBA", (14, 12))
        frame.paste(tile, (2, 12 - tile.height))
        tile = frame
    map_rgb = {}
    original = pixels(tile)
    for r, g, b, a in set(original):
        closest = min(palette, key=lambda colour: sum((c - p) ** 2 for c, p in zip((r, g, b), colour)))
        map_rgb[(r, g, b, a)] = (*closest, 255) if a else (0, 0, 0, 0)
    tile.putdata([map_rgb[pixel] for pixel in original])
    out = OUT / (name + ".png")
    tile.save(out)
    return {"file": out.name, "size": list(tile.size), "colours": len({p for p in pixels(tile) if p[3]}),
            "sha256": hashlib.sha256(out.read_bytes()).hexdigest()}


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    reports = []
    jobs = [("structures-source.png", STRUCTURES), ("guild-source.png", NPCS + FLAMES), ("overland-source.png", OVERLAND),
            ("world-npcs-source.png", WORLD_NPCS)]
    if (SOURCE / "guild-idle-source.png").exists():
        jobs.append(("guild-idle-source.png", [(name + "_idle", box, size, colours) for name, box, size, colours in NPCS]))
    for file, specs in jobs:
        path = SOURCE / file
        source = Image.open(path).convert("RGB")
        assert source.size == (1536, 1024)
        reports.append({"generator": "host_image", "source": file, "sha256": hashlib.sha256(path.read_bytes()).hexdigest(),
                        "assets": [finish(source, spec) for spec in specs]})
    (SOURCE / "generation.json").write_text(json.dumps(reports, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
