"""Export the PixelLab swatch grid and Godot resource from art/palette.json."""

import argparse
from pathlib import Path
import sys


ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'scripts/ci'))
from validate_art import MATERIAL_ROLES, contrast, hex_rgb, palette_v2_errors, read_palette, read_png, write_png  # noqa: E402


def pixel_grid(swatches):
    columns = 8
    size = 16
    width = columns * size
    height = ((len(swatches) + columns - 1) // columns) * size
    colours = [hex_rgb(swatch) + (255,) for swatch in swatches]
    colours.extend([(0, 0, 0, 0)] * (columns * height // size - len(colours)))
    pixels = [colours[(y // size) * columns + x // size] for y in range(height) for x in range(width)]
    return width, height, pixels


def godot_resource(definition, swatches):
    def components(token):
        return ', '.join(f'{channel / 255:.9f}' for channel in hex_rgb(token)) + ', 1.0'

    def colour(token):
        return f'Color({components(token)})'

    def packed(tokens):
        return 'PackedColorArray(' + ', '.join(components(token) for token in tokens) + ')'

    lines = ['[gd_resource type="Resource" format=3]', '', '[resource]',
             f'metadata/palette_format = "{definition["format"]}"',
             f'metadata/outline = {colour(definition["outline"])}',
             f'metadata/swatches = {packed(swatches)}', 'metadata/material_ramps = {']
    for name, ramp in definition['material_ramps'].items():
        lines.extend((f'"{name}": {{', f'"shades": {packed(ramp["shades"])},'))
        lines.extend(f'"{role}": {colour(ramp[role])},' for role in MATERIAL_ROLES)
        lines.append('},')
    lines.extend(('}', 'metadata/scene_tints = {'))
    lines.extend(f'"{name}": {colour(token)},' for name, token in definition['scene_tints'].items())
    return '\n'.join(lines + ['}', ''])


def render_evidence(definition, path):
    from PIL import Image, ImageDraw, ImageFont

    paper = '#121212'
    text = '#D2D2C6'
    muted = '#AEAEA2'
    canvas = Image.new('RGB', (1224, 706), paper)
    draw = ImageDraw.Draw(canvas)
    title = ImageFont.load_default(size=31)
    label = ImageFont.load_default(size=16)
    small = ImageFont.load_default(size=14)
    draw.text((24, 18), 'Luna Dust · Material palette v2', font=title, fill=text)
    draw.text((25, 60), 'Local form shades and runtime light colours', font=label, fill=muted)

    def chip(x, y, w, h, token):
        draw.rectangle((x, y, x + w, y + h), fill=token, outline='#34352F')
        ink = max((paper, text), key=lambda colour: contrast(colour, token))
        draw.text((x + w / 2, y + h / 2), token, font=small, fill=ink, anchor='mm')

    for col in range(max(len(ramp['shades']) for ramp in definition['material_ramps'].values())):
        draw.text((158 + col * 96, 96), f'Shade {col + 1}', font=small, fill=muted)
    for col, role in enumerate(MATERIAL_ROLES):
        draw.text((774 + col * 105, 96), role.title(), font=label, fill=text)
    for row, (name, ramp) in enumerate(definition['material_ramps'].items()):
        y = 126 + row * 57
        draw.text((24, y + 22), name.title(), font=label, fill=text, anchor='lm')
        for col, token in enumerate(ramp['shades']):
            chip(158 + col * 96, y, 86, 44, token)
        for col, role in enumerate(MATERIAL_ROLES):
            chip(774 + col * 105, y, 91, 44, ramp[role])

    draw.line((24, 586, 1198, 586), fill='#424242')
    draw.text((24, 605), 'Region tints', font=label, fill=text)
    for col, (region, token) in enumerate(definition['scene_tints'].items()):
        x = 158 + col * 181
        draw.text((x, 605), region.title(), font=small, fill=muted)
        chip(x, 632, 161, 46, token)
    canvas.save(path, optimize=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument('--check', action='store_true', help='check that both exports match the source palette')
    mode.add_argument('--evidence', action='store_true', help='also render the labelled evidence image using Pillow')
    args = parser.parse_args()
    definition = read_palette(ROOT)
    errors = palette_v2_errors(definition)
    if errors:
        parser.exit(1, '\n'.join(f'{path} [{code}] {message}' for path, code, message in errors) + '\n')

    swatches = [entry['hex'] for entry in definition['colours']]
    png = ROOT / 'art/pixellab/palette.png'
    resource = ROOT / 'game/assets/art/palette.tres'
    expected_png = pixel_grid(swatches)
    expected_resource = godot_resource(definition, swatches)
    if args.check:
        if not png.is_file() or read_png(png) != expected_png:
            parser.exit(1, 'PixelLab PNG differs from the palette. Run tools/art/export_palette.py.\n')
        if not resource.is_file() or resource.read_text(encoding='utf-8') != expected_resource:
            parser.exit(1, 'Godot resource differs from the palette. Run tools/art/export_palette.py.\n')
    else:
        write_png(png, *expected_png)
        resource.write_text(expected_resource, encoding='utf-8')
        if args.evidence:
            render_evidence(definition, ROOT / 'docs/planning/phases/evidence/P65_ART02_ramps.png')
    print(f'Palette exports: {len(swatches)} swatches, {len(definition["material_ramps"])} ramps, '
          f'{len(definition["scene_tints"])} scene tints')


if __name__ == '__main__':
    main()
