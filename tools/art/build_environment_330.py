"""Pack the #330 environment masters into deterministic Godot layers and floor casters."""
import argparse
import io
import json
from pathlib import Path

import numpy as np
from PIL import Image, ImageOps

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "art/ref/environment/phase65-330/source"
ART = ROOT / "game/assets/art"
SIZE = (640, 272)
FLOOR_Y = 146
TITLE_SIZE = (1280, 720)
HORIZON = 440
LAYERS = ("far_wall", "mid_props", "floor_strip", "foreground_frame")
STAGES = {
    "tidecaves_tunnel": ("stage_tunnel", 0.601, ((0, 38, 0, 174), (1, 63, 571, 178)), (3, 81, 0)),
    "tidecaves_pool": ("stage_pool", 0.650, ((1, 59, 27, 167), (4, 80, 550, 174)), (5, 83, 556)),
    "tidecaves_grotto": ("stage_grotto", 0.584, ((5, 62, 30, 168), (0, 47, 586, 174)), (3, 80, 560)),
}
SWATCHES = np.array([
    tuple(bytes.fromhex(entry["hex"][1:]))
    for entry in json.loads((ROOT / "art/palette.json").read_text(encoding="utf-8"))["colours"]
    if entry["hex"] not in {"#000000", "#FFFFFF"}
], dtype=np.int32)


def master(name):
    with Image.open(SOURCE / f"{name}.png") as image:
        return image.convert("RGBA")


def fit(image, size):
    return ImageOps.fit(image, size, method=Image.Resampling.LANCZOS)


def split_view(image, size, seam, source_seam):
    """Register the painted floor/horizon without warping the horizontal framing."""
    width, height = size
    source_y = round(image.height * source_seam)
    top = image.crop((0, 0, image.width, source_y)).resize((width, seam), Image.Resampling.LANCZOS)
    bottom = image.crop((0, source_y, image.width, image.height)).resize(
        (width, height - seam), Image.Resampling.LANCZOS
    )
    return top, bottom


def alpha_cutout(sheet, bounds):
    image = sheet.crop(bounds)
    alpha = image.getchannel("A").point(lambda a: 255 if a >= 128 else 0)
    box = alpha.getbbox()
    if box is None:
        raise ValueError(f"Empty cutout at {bounds}")
    image.putalpha(alpha)
    return image.crop(box)


def fit_cutout(image, size):
    copy = image.copy()
    copy.thumbnail(size, Image.Resampling.LANCZOS)
    return copy


def distances(rgb, palette):
    weighted = (rgb[:, None].astype(np.int32) - palette[None]) ** 2
    return weighted @ np.array([3, 5, 2], dtype=np.int32)


def gamut(images, limit):
    """Select one shared set of approved swatches for every layer in a scene."""
    pixels = []
    for image in images:
        rgba = np.asarray(image)
        pixels.append((rgba[::2, ::2][rgba[::2, ::2, 3] >= 128, :3] // 8).astype(np.int32))
    rgb, counts = np.unique(np.concatenate(pixels), axis=0, return_counts=True)
    errors = distances(rgb * 8 + 4, SWATCHES)
    best = np.full(len(rgb), 1_000_000, dtype=np.int32)
    selected = []
    for _ in range(limit):
        candidates = np.minimum(best[:, None], errors).T @ counts
        candidates[selected] = np.iinfo(candidates.dtype).max
        index = int(candidates.argmin())
        selected.append(index)
        best = np.minimum(best, errors[:, index])
    return SWATCHES[selected]


def indexed(image, palette):
    rgba = np.asarray(image)
    mask = rgba[:, :, 3] >= 128
    rgb, inverse = np.unique(rgba[mask, :3], axis=0, return_inverse=True)
    result = np.zeros(mask.shape, dtype=np.uint8)
    result[mask] = distances(rgb, palette).argmin(axis=1)[inverse] + 1
    output = Image.fromarray(result, "P")
    output.putpalette([0, 0, 0, *palette.flatten().tolist()])
    output.info["transparency"] = 0
    return output


def products():
    sheet = master("tide_props")
    props = [
        alpha_cutout(sheet, (col * sheet.width // 3, row * sheet.height // 2,
                             (col + 1) * sheet.width // 3, (row + 1) * sheet.height // 2))
        for row in range(2) for col in range(3)
    ]
    for stage_id, (source, source_seam, middle, front) in STAGES.items():
        root = ART / "phase65/environment" / stage_id / "combat"
        far_wall, mid_props, floor, foreground = [Image.new("RGBA", SIZE) for _ in LAYERS]
        top, bottom = split_view(master(source), SIZE, FLOOR_Y, source_seam)
        far_wall.paste(top)
        floor.paste(bottom, (0, FLOOR_Y))
        casters = []
        for prop, max_width, x, foot_y in middle:
            sprite = fit_cutout(props[prop], (max_width, 74))
            mid_props.alpha_composite(sprite, (x, foot_y - sprite.height))
            alpha = np.asarray(sprite.getchannel("A"))
            lowest = int(np.where((alpha >= 128).any(axis=1))[0].max())
            base = np.where((alpha[max(0, lowest - 5):lowest + 1] >= 128).any(axis=0))[0]
            casters.append((x + int(base.min()), foot_y - 3, x + int(base.max()) + 1, foot_y + 1))
        prop, max_width, x = front
        sprite = fit_cutout(props[prop], (max_width, 76))
        y = 0 if prop == 3 else SIZE[1] - sprite.height
        foreground.alpha_composite(sprite, (x, y))
        layers = [far_wall, mid_props, floor, foreground]
        palette = gamut(layers, 24)
        for layer, image in zip(LAYERS, layers):
            yield root / f"{layer}.png", indexed(image, palette)
        yield root / "stage.tscn", stage_scene(stage_id, casters)

    for region in ("ruins", "tidecaves", "sanctuary"):
        plate = fit(master(f"loading_{region}"), (1280, 576))
        yield ART / f"frontend/loading/{region}.png", indexed(plate, gamut([plate], 32))

    atmosphere, water = split_view(master("title_atmosphere"), TITLE_SIZE, HORIZON, 0.61)
    sky = Image.new("RGBA", TITLE_SIZE)
    sky.paste(atmosphere)
    cutouts = master("title_cutouts")
    title_layers = {"sky": sky}
    for row, (name, size, at) in enumerate([
        ("shards", (385, 270), (718, 34)),
        ("aeloria", (330, 258), (439, 167)),
        ("cliff", (690, 275), (690, 445)),
    ]):
        part = alpha_cutout(cutouts, (0, cutouts.height * row // 3,
                                    cutouts.width, cutouts.height * (row + 1) // 3))
        image = fit_cutout(part, size)
        layer = Image.new("RGBA", TITLE_SIZE)
        position = (TITLE_SIZE[0] - image.width, TITLE_SIZE[1] - image.height) if name == "cliff" else at
        layer.alpha_composite(image, position)
        title_layers[name] = layer
    sea = Image.new("RGBA", (4 * water.width, water.height))
    pixels = np.asarray(water)
    for frame, direction in enumerate((0, 1, 0, -1)):
        for row, line in enumerate(pixels):
            shift = direction * (row // 50)
            if shift:
                line = np.pad(line, ((abs(shift), abs(shift)), (0, 0)), mode="edge")
                start = abs(shift) - shift
                line = line[start:start + water.width]
            sea.paste(Image.fromarray(line[None]), (frame * water.width, row))
    for name, image in [*title_layers.items(), ("sea", sea)]:
        yield ART / f"frontend/title/{name}.png", indexed(image, gamut([image], 32))


def stage_scene(stage_id, casters):
    directory = f"res://assets/art/phase65/environment/{stage_id}/combat"
    lines = ["[gd_scene format=3]", ""]
    for layer in LAYERS:
        lines.append(f'[ext_resource type="Texture2D" path="{directory}/{layer}.png" id="{layer}"]')
    for index, (left, top, right, bottom) in enumerate(casters):
        lines += [
            "", f'[sub_resource type="OccluderPolygon2D" id="prop_{index}"]',
            f"polygon = PackedVector2Array({left}, {top}, {right}, {top}, {right}, {bottom}, {left}, {bottom})",
        ]
    lines += ["", f'[node name="{stage_id}" type="Node2D"]', "z_index = -1", "texture_filter = 1"]
    # The mid props stand in front of the floor strip.
    for layer in ("far_wall", "floor_strip", "mid_props", "foreground_frame"):
        lines += ["", f'[node name="{layer}" type="Sprite2D" parent="."]',
                  f'texture = ExtResource("{layer}")', "centered = false"]
        if layer == "foreground_frame":
            lines.append("z_index = 3")
        if layer == "mid_props":
            for index in range(len(casters)):
                lines += [
                    "", f'[node name="PropCaster{index + 1}" type="LightOccluder2D" parent="mid_props"]',
                    f'occluder = SubResource("prop_{index}")', "sdf_collision = false",
                ]
    return "\n".join(lines) + "\n"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    check = parser.parse_args().check
    count = 0
    for path, result in products():
        if isinstance(result, Image.Image):
            buffer = io.BytesIO()
            result.save(buffer, format="PNG", optimize=True)
            payload = buffer.getvalue()
        else:
            payload = result.encode("utf-8")
        if check:
            if not path.exists() or path.read_bytes() != payload:
                raise SystemExit(f"Out of date: {path.relative_to(ROOT)}")
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(payload)
        count += 1
    print(f"#330 environment: {count} assets {'verified' if check else 'packed'}.")


if __name__ == "__main__":
    main()
