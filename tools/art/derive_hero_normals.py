"""Derive normal atlases for the approved Knight and Awakened sprites."""

from pathlib import Path

import numpy as np
from PIL import Image


ROOT = Path(__file__).resolve().parents[2]


def normal_image(diffuse):
    rgba = np.asarray(diffuse.convert('RGBA'))
    height = rgba[:, :, :3].astype(np.float32) @ np.array([0.30, 0.59, 0.11], dtype=np.float32)
    mask = rgba[:, :, 3] > 0
    padded = np.pad(height, 1, mode='edge')
    padded_mask = np.pad(mask, 1, mode='edge')
    # Transparent neighbours use the centre height, so aligned atlas padding contributes no slope.
    left = np.where(padded_mask[1:-1, :-2], padded[1:-1, :-2], height)
    right = np.where(padded_mask[1:-1, 2:], padded[1:-1, 2:], height)
    up = np.where(padded_mask[:-2, 1:-1], padded[:-2, 1:-1], height)
    down = np.where(padded_mask[2:, 1:-1], padded[2:, 1:-1], height)
    vectors = np.stack(((left - right) / 255, (down - up) / 255, np.ones_like(height)), axis=-1)
    vectors /= np.linalg.norm(vectors, axis=-1, keepdims=True)
    encoded = np.rint((vectors + 1) * 127.5).astype(np.uint8)
    encoded[~mask] = (128, 128, 255)
    return Image.fromarray(encoded)


def main():
    characters = ROOT / 'game/assets/art/characters/heroes'
    for character in ('knight', 'awakened'):
        for view in ('map', 'combat'):
            source = characters / character / f'{character}_{view}-atlas-00.png'
            with Image.open(source) as diffuse:
                normal_image(diffuse).save(source.with_name(source.stem + '-normal.png'), optimize=True)


if __name__ == '__main__':
    main()
