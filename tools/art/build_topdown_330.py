"""Pack the #330 top-down kit materials, three-state props and floor decals."""
import argparse
import hashlib
import io
import json

import numpy as np
from PIL import Image

from build_environment_330 import ART, ROOT, alpha_cutout, fit, gamut, indexed

ENV = ART / "environment"
SOURCE = ROOT / "art/ref/environment/phase65-330/topdown"
RECORD = ROOT / "art/pixellab/environment"
REGIONS = ("cliff", "ruins", "sanctuary", "tidecaves")
PROP_GROUPS = (
    ("chest", "strongbox", "crate", "barrel", "sack", "cart"),
    ("bed", "bench", "chair", "counter", "long_table", "recruit_table"),
    ("candelabra", "candle_rack", "ember_pile", "fireplace", "hanging_lamp", "lantern_post"),
    ("carpet", "bookshelf", "portrait", "door_wood", "stairs", "window"),
    ("bone_pile", "fallen_altar", "fallen_column", "carved_rock", "memorial_stone", "stele"),
    ("barnacle_rock", "coral_shard", "driftwood", "rotten_boat", "net", "shell_heap"),
    ("crystal_cluster", "root_bed", "tide_pool", "trapdoor", "urn", "well"),
    ("market_stall", "notice_board", "sign", "table_broken"),
)
OVERLAYS = ("cracks", "rubble", "roots", "tide", "soot")
OUTLINE = (6, 7, 7)
# Windows around freestanding props or pillar bases in the approved combat mid layers.
COMBAT_CONTACTS = {
    "ruins_hall": ((219, 252), (398, 423)),
    "ruins_corridor": ((323, 350), (416, 499)),
    "ruins_shrine": ((198, 236), (270, 365), (417, 461)),
    "prologue_ruin": ((24, 71), (266, 311)),
    "boss_ossuary_well": ((218, 245), (259, 373), (393, 434)),
    "boss_moonwatch": ((265, 372), (425, 454)),
    "boss_tide_matriarch": ((34, 101), (525, 612)),
    "boss_tidewarden_grotto": ((30, 104), (480, 594)),
}
TILE = 32
MATERIAL = 96


def path_for(name):
    return SOURCE / "source" / f"{name}.png"


def open_master(name):
    with Image.open(path_for(name)) as image:
        return image.convert("RGBA")


def quadrant(source, x, y):
    return source.crop((x * source.width // 2, y * source.height // 2,
                        (x + 1) * source.width // 2, (y + 1) * source.height // 2))


def periodic(data, width):
    """Blend opposite edges inward so the same texture wraps along both axes."""
    output = data.copy()
    for axis in (0, 1):
        rows = output.swapaxes(0, axis)
        for i in range(width):
            average = (rows[i].copy() + rows[-i - 1]) / 2
            mix = 1 - i / width
            rows[i] = rows[i] * (1 - mix) + average * mix
            rows[-i - 1] = rows[-i - 1] * (1 - mix) + average * mix
    return output


def rgba(data):
    return Image.fromarray(np.rint(data).clip(0, 255).astype(np.uint8), "RGB").convert("RGBA")


def materials(region):
    source = open_master(f"tile_{region}")
    samples = []
    for x, y in ((0, 0), (1, 0), (0, 1), (1, 1)):
        part = quadrant(source, x, y)
        # Crop away the generator's quadrant seam before making a periodic material.
        x_pad, y_pad = part.width // 20, part.height // 20
        center = part.crop((x_pad, y_pad, part.width - x_pad, part.height - y_pad))
        pixels = np.asarray(fit(center.convert("RGB"), (MATERIAL, MATERIAL)), dtype=float)
        if region == "tidecaves" and x == y:
            pixels *= 1.15
        samples.append(periodic(pixels, 9))
    return samples


def tile_products(region):
    floor, wall, bevel, alt = materials(region)
    target = ENV / "tiles" / f"{region}_tiles.png"
    template_path = SOURCE / "legacy_tiles" / target.name
    with Image.open(template_path) as template:
        legacy_sheet = np.asarray(template.convert("RGB"), dtype=float)
    floors = []
    base = periodic(floor[16:48, 16:48], 7)
    edge = np.minimum(np.arange(TILE), np.arange(TILE)[::-1])
    blend = np.minimum(edge[:, None], edge[None, :])[:, :, None].clip(0, 7) / 7
    y_positions = (14, 39, 18, 43, 23, 47)
    x_positions = (15, 17, 40, 44, 31, 25)
    for i, (x, y) in enumerate(zip(x_positions, y_positions)):
        sample = (floor if i < 4 else alt)[y:y + TILE, x:x + TILE].copy()
        sample += base.mean(axis=(0, 1)) - sample.mean(axis=(0, 1))
        floors.append(base * (1 - blend) + sample * blend)
    wall_strip = periodic(wall[28:60, 9:41], 6)
    wall_variants = [wall_strip] + [
        wall_strip * (1 - blend) + wall[y:y + TILE, x:x + TILE] * blend
        for x, y in ((32, 17), (47, 50))
    ]
    trim = bevel[18:50, 25:57]
    additions = [trim * 0.47, *wall_variants]
    for i in range(10, 20):
        x, y = i % 10 * TILE, i // 10 * TILE
        older = legacy_sheet[y:y + TILE, x:x + TILE]
        shade = older @ np.array([0.21, 0.72, 0.07])
        if i == 10 or i == 11:
            texture = wall_strip * (0.63 + shade[:, :, None] / 170)
        else:
            texture = floors[0] * 0.7 + trim * 0.3
            texture = texture * (0.57 + shade[:, :, None] / 122)
        texture[shade < 26] = (18, 18, 18)
        accents = shade > 91
        texture[accents] *= 1.2
        additions.append(texture)
    sheet = Image.new("RGBA", (TILE * 10, TILE * 2))
    for i, tile in enumerate(floors + additions):
        sheet.paste(rgba(tile), (i % 10 * TILE, i // 10 * TILE))
    images = [sheet, rgba(floor), rgba(wall), rgba(alt)]
    swatches = gamut(images, 16)
    output = indexed(sheet, swatches)
    pixels = np.asarray(output)
    tiles = [pixels[:TILE, i * TILE:(i + 1) * TILE] for i in range(len(floors))]
    for frame in tiles:
        for other in tiles:
            assert np.array_equal(frame[:, -1], other[:, 0]), region + " horizontal floor seam"
            assert np.array_equal(frame[-1], other[0]), region + " vertical floor seam"
    yield target, output
    for name, texture in zip(("floor", "wall", "path"), images[1:]):
        packed = indexed(texture, swatches)
        data = np.asarray(packed)
        assert np.array_equal(data[:, 0], data[:, -1]) and np.array_equal(data[0], data[-1]), (region, name)
        yield ENV / "generated" / f"{region}_{name}.png", packed


def bands(projection, count):
    # Find the transparent gutters instead of assuming the model evenly spaced the rows.
    filled = np.flatnonzero(projection > max(5, projection.max() * 0.02))
    strips = [strip for strip in np.split(filled, np.flatnonzero(np.diff(filled) > 6) + 1) if strip.size >= 5]
    if len(strips) != count:
        raise ValueError(f"Expected {count} isolated strips, found {len(strips)}")
    gaps = [(a[-1] + b[0]) // 2 for a, b in zip(strips, strips[1:])]
    return [0, *gaps, len(projection)]


def cells(sheet, rows, columns):
    solid = np.asarray(sheet.getchannel("A")) >= 128
    ys = bands(solid.sum(axis=1), rows)
    xs = bands(solid.sum(axis=0), columns)
    for row in range(rows):
        for col in range(columns):
            yield alpha_cutout(sheet, (xs[col], ys[row], xs[col + 1], ys[row + 1]))


def outline_sprite(sprite):
    pixels = np.array(sprite)
    mask = pixels[:, :, 3] >= 128
    solid = np.pad(mask, 1, constant_values=False)
    interior = solid[1:-1, :-2] & solid[1:-1, 2:] & solid[:-2, 1:-1] & solid[2:, 1:-1]
    pixels[:, :, 3] = np.where(mask, 255, 0)
    pixels[mask & ~interior, :3] = OUTLINE
    return Image.fromarray(pixels, "RGBA")


def prop_products(number, entries):
    group = PROP_GROUPS[number - 1]
    sheet = open_master(f"props_{number}")
    sprites = list(cells(sheet, len(group), 3))
    # Use one world scale and baseline for all three states of the same prop.
    for row, name in enumerate(group):
        path = ENV / "props" / f"{name}.png"
        relative = path.relative_to(ROOT).as_posix()
        width, height = entries[relative]["cell"]
        row_sprites = sprites[row * 3:(row + 1) * 3]
        scale = min((width - 4) / max(p.width for p in row_sprites),
                    (height - 4) / max(p.height for p in row_sprites))
        packed = Image.new("RGBA", (width * 3, height))
        for col, sprite in enumerate(row_sprites):
            size = tuple(max(1, round(n * scale)) for n in sprite.size)
            scaled = outline_sprite(sprite.resize(size, Image.Resampling.LANCZOS))
            packed.alpha_composite(scaled, (col * width + (width - scaled.width) // 2, height - 2 - scaled.height))
        chosen = gamut([packed], 15)
        palette = np.vstack((np.asarray(OUTLINE, dtype=np.int32), chosen))
        yield path, indexed(packed, palette)


def overlay_products():
    decals = list(cells(open_master("overlays"), len(OVERLAYS), 7))
    for row, name in enumerate(OVERLAYS):
        sheet = Image.new("RGBA", (TILE * 7, TILE))
        for column, decal in enumerate(decals[row * 7:(row + 1) * 7]):
            decal.thumbnail((29, 29), Image.Resampling.LANCZOS)
            sheet.alpha_composite(decal, (column * TILE + (TILE - decal.width) // 2, (TILE - decal.height) // 2))
        yield ENV / "overlays" / f"{name}.png", indexed(sheet, gamut([sheet], 16))


def write_asset(path, image, check):
    buffer = io.BytesIO()
    image.save(buffer, format="PNG", optimize=True)
    data = buffer.getvalue()
    if check:
        if not path.is_file() or path.read_bytes() != data:
            raise SystemExit(f"Out of date: {path.relative_to(ROOT)}")
    else:
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(data)
    return hashlib.sha256(data).hexdigest()


def combat_contacts(check):
    path = ENV.parent / "phase65/environment/stage_floor_casters.tres"
    groups = []
    inputs = {}
    for stage, windows in COMBAT_CONTACTS.items():
        if stage == "ruins_hall":
            mid = ENV / stage / "combat/mid_props.png"
        elif stage.startswith("boss_tide"):
            mid = path.parent / stage / "combat/mid_props.png"
        else:
            mid = ENV / "ruins" / stage / "combat/mid_props.png"
        inputs[mid.relative_to(ROOT).as_posix()] = hashlib.sha256(mid.read_bytes()).hexdigest()
        with Image.open(mid) as image:
            alpha = np.asarray(image.convert("RGBA"))[:, :, 3]
        # The alpha strip at the rear floor line supplies the horizontal contact length.
        contacts = []
        for left, right in windows:
            foot = alpha[174:182, left:right]
            yy, xx = np.where(foot >= 128)
            if not len(xx):
                raise ValueError(f"Empty stage contact: {stage} {left}:{right}")
            sx = left + int(xx.min())
            sy = 174 + int(yy.max()) - 3
            width = int(xx.max() - xx.min()) + 1
            contacts.append(f"Rect2({sx}, {sy}, {width}, 4)")
        groups.append(f'"{stage}": [' + ", ".join(contacts) + "]")
    payload = ('[gd_resource type="Resource" format=3]\n\n[resource]\nmetadata/stages = {\n'
               + ",\n".join(groups) + "\n}\n").encode("utf-8")
    record = {
        "batch": "stage_floor_casters", "art_source": "existing",
        "inputs": inputs, "packing_tool": "tools/art/build_topdown_330.py",
        "parameters": {"floor_alpha_rows": [174, 182], "candidate_x_ranges": COMBAT_CONTACTS, "height": 4},
        "outputs": {path.relative_to(ROOT).as_posix(): hashlib.sha256(payload).hexdigest()},
    }
    recipe = RECORD / "stage_floor_casters.json"
    metadata = (json.dumps(record, indent=2) + "\n").encode("utf-8")
    for file, data in ((path, payload), (recipe, metadata)):
        if check:
            if not file.is_file() or file.read_bytes().replace(b"\r\n", b"\n") != data:
                raise SystemExit(f"Out of date: {file.relative_to(ROOT)}")
        else:
            file.write_bytes(data)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    parser.add_argument("--only", nargs="+", help="Subset of the recorded environment groups")
    args = parser.parse_args()
    manifest = json.loads((ROOT / "art/assets.json").read_text(encoding="utf-8"))
    entries = {entry["path"]: entry for entry in manifest["assets"]}
    recorded = []
    for record_path in sorted(RECORD.glob("topdown_*.json")):
        batch = json.loads(record_path.read_text(encoding="utf-8"))
        name = batch["master"]
        if args.only and name not in args.only:
            continue
        if name.startswith("tile_"):
            products = tile_products(name.removeprefix("tile_"))
        elif name.startswith("props_"):
            products = prop_products(int(name.removeprefix("props_")), entries)
        else:
            products = overlay_products()
        expected = batch.get("outputs", {})
        output = {path.relative_to(ROOT).as_posix(): write_asset(path, image, args.check) for path, image in products}
        if args.check and output != expected:
            raise SystemExit(f"Hashes are out of date: {record_path.relative_to(ROOT)}")
        if not args.check:
            batch["outputs"] = output
            record_path.write_text(json.dumps(batch, ensure_ascii=True, indent=2) + "\n", encoding="utf-8", newline="\n")
        recorded.extend(output)
    if not recorded:
        raise SystemExit("No recorded top-down batches selected.")
    if not args.only:
        combat_contacts(args.check)
    print(f"#330 top-down: {len(recorded)} files {'verified' if args.check else 'packed'}.")


if __name__ == "__main__":
    main()
