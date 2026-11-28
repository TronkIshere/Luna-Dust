"""Register separately authored V4 poses against the existing Luna Dust pixel atlas."""
from collections import defaultdict
import hashlib
import json
from pathlib import Path

from PIL import Image, ImageChops
import numpy as np

from derive_hero_normals import normal_image
from pack_cinematic_vfx import pack as pack_effect

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "art/ref/phase65/cinematic-v4"
PHASE = ROOT / "game/assets/art/phase65"
OUT = PHASE / "combat_v4"
MANIFEST = ROOT / "docs/art/combat_v3_manifest.json"
FILENAMES = {
    "crush-p01": ("tidewarden_crush", "p01"), "crush-p02": ("tidewarden_crush", "p02"),
    "high-tide": ("tide_eye_matriarch_high_tide", "p01"), "knight-strike": ("knight_strike", "base"),
    "repeater-cut": ("repeater_cut", "base"), "rogue-shiv": ("rogue_shiv", "base"),
    "root_mother_entangle": ("root_mother_entangle", "p01"),
}
REACTIONS = ("hit_light", "hit_heavy", "pulled")
BODY_HEIGHT = {"tidewarden_crush": 0.82, "repeater_cut": 0.83, "knight_strike": 0.96,
               "rogue_shiv": 0.92, "tide_eye_matriarch_high_tide": 1.07}
MATTE_THRESHOLDS = {"priestess_vigil": 192, "barber_leech_jar": 192, "barber_bloodletting": 192,
                    "lamp_keeper_reaction": 205}
VFX = {
    "repeater_cut": ("repeater-trail", [108, 85], "directional", 0.83,
                     ["#131217", "#282629", "#47434c", "#6a6171", "#9c939f", "#d4cbc3", "#ede0cb"],
                     [27, 39, 44, 80, 63, 41]),
    "crush_impact": ("crush-impact", [64, 102], "impact", 0.66,
                     ["#171719", "#353233", "#574e47", "#766754", "#ac916c", "#d4c3a1", "#f4e7cb"],
                     [42, 52, 64, 97, 80, 61]),
    "claw_trail": ("claw-trail", [109, 74], "directional", 0.85,
                   ["#14151b", "#2c2c3c", "#4d536c", "#79859b", "#adb9c0", "#e4e0d4"],
                   [29, 42, 48, 73, 58, 38]),
    "rod_strike": ("rod-strike", [108, 76], "directional", 0.74,
                   ["#251c19", "#493b29", "#74644c", "#a69062", "#d5c38a", "#f2e4be"],
                   [29, 36, 43, 69, 51, 36]),
}
ABILITY_VFX = {
    "repeater_cut": "repeater_cut",
    "tidewarden_crush": "crush_impact", "shellback_crush": "crush_impact", "crystal_sentinel_hammer": "crush_impact",
    "moonwatch_beast_pounce": "claw_trail", "moonwatch_beast_maul": "claw_trail",
    "moonwatch_beast_maul_chained": "claw_trail", "maddened_merfolk_rake": "claw_trail",
    "maddened_merfolk_lunge": "claw_trail", "ossuary_hound_leap": "claw_trail",
    "alice_holy_rod_strike": "rod_strike", "priestess_rod_strike": "rod_strike",
}


def model_frames(image, threshold):
    frames = []
    clean_columns = (np.asarray(image.getchannel("A")) >= threshold).any(axis=0)
    edges = [0]
    for i in (1, 2):
        boundary = i * image.width // 3
        window = image.width // 12
        candidates = [x for x in range(boundary - window, boundary + window)
                      if not clean_columns[x - 2:x + 3].any()]
        if not candidates:
            raise ValueError("source sheet has no transparent gutter near the frame boundary")
        edges.append(min(candidates, key=lambda x: abs(x - boundary)))
    edges.append(image.width)
    for i in range(3):
        x0, x1 = edges[i:i + 2]
        frame = image.crop((x0, 0, x1, image.height))
        alpha = frame.getchannel("A").point(lambda value: 255 if value >= threshold else 0)
        box = alpha.getbbox()
        if not box or min(box[0], frame.width - box[2]) < 2:
            raise ValueError("opaque pixels cross a source cell boundary")
        frame.putalpha(alpha)
        frames.append(frame.crop(box))
    return frames


def source_row(picture, index, threshold):
    if index is None:
        return picture
    opaque = (np.asarray(picture.getchannel("A")) >= threshold).any(axis=1)
    center = picture.height // 2
    margin = picture.height // 16
    candidates = [y for y in range(center - margin, center + margin) if not opaque[y - 2:y + 3].any()]
    if not candidates:
        raise ValueError("source sheet has no transparent gutter between abilities")
    split = min(candidates, key=lambda y: abs(y - center))
    y0, y1 = (0, split) if index == 0 else (split, picture.height)
    return picture.crop((0, y0, picture.width, y1))


def palette_for(reference):
    live = reference.getchannel("A").point(lambda a: 255 if a else 0)
    colors = [rgb[:3] for count, rgb in (reference.getcolors(reference.width * reference.height) or [])
              if count and rgb[3] > 0]
    if len(colors) > 32:
        pixels = [pixel[:3] for pixel in reference.getdata() if pixel[3]]
        selection = Image.new("RGB", (len(pixels), 1))
        selection.putdata(pixels)
        return selection.quantize(colors=16, dither=Image.Dither.NONE)
    if not live.getbbox() or not colors:
        raise ValueError("identity reference has no opaque palette")
    target = Image.new("P", (1, 1))
    target.putpalette([v for rgb in colors + [colors[0]] * (256 - len(colors)) for v in rgb])
    return target


def register(source, reference, profile, dims, baseline, feet, after_reference=None):
    width, height = dims
    cutoff = BODY_HEIGHT.get(profile, 0.92)
    box = reference.getchannel("A").getbbox()
    desired = (box[3] - box[1]) * cutoff / source[1].height
    scale = min(desired, (width - 8) / max(im.width for im in source),
                (baseline - 6 - max(feet)) / max(im.height for im in source))
    if scale < desired * 0.73:
        raise ValueError(f"registration would shrink intended character scale by {1 - scale / desired:.0%}")
    palette = palette_for(reference)
    after_palette = palette_for(after_reference) if after_reference is not None else palette
    poses = []
    for frame, lift, frame_palette in zip(source, feet, [palette, after_palette, after_palette], strict=True):
        sw, sh = (round(frame.width * scale), round(frame.height * scale))
        resized = frame.resize((sw, sh), Image.Resampling.NEAREST)
        recolored = resized.convert("RGB").quantize(palette=frame_palette, dither=Image.Dither.NONE).convert("RGBA")
        recolored.putalpha(resized.getchannel("A"))
        cell = Image.new("RGBA", (width, height))
        cell.alpha_composite(recolored, ((width - sw) // 2, baseline - lift - sh))
        poses.append(cell)
    alpha = [f.getchannel("A") for f in poses]
    changes = [ImageChops.difference(a, b).getbbox() for a, b in zip(alpha, alpha[1:])]
    if None in changes:
        raise ValueError("repeated silhouette after pixel registration")
    return poses, round(scale / desired, 3)


def contact_at(attack, skill):
    data = np.asarray(attack.getchannel("A"))
    y, x = np.where(data > 0)
    if skill in {"knight_strike", "rogue_shiv", "rogue_backstab", "alice_holy_rod_strike", "priestess_rod_strike"}:
        edge = x >= x.max() - 2
    elif skill == "tidewarden_crush":
        edge = (x <= x.min() + 12) & (y > y.max() * 0.87)
    elif skill in {"repeater_cut", "dust_drowned_miner_pick", "root_mother_entangle", "moonwatch_beast_pounce",
                   "moonwatch_beast_maul", "moonwatch_beast_maul_chained", "maddened_merfolk_rake",
                   "maddened_merfolk_lunge", "ossuary_hound_leap"}:
        edge = x <= x.min() + 2
    else:
        return None
    if not edge.any():
        return None
    return [int(np.median(x[edge])), int(np.median(y[edge]))]


def get_reference(unit, phase):
    entry = next((r for r in unit["references"] if r["phase"] == ("p02" if phase == "p02" else "p01")),
                 unit["references"][0])
    x, y, width, height = entry["crop_xywh"]
    with Image.open(ROOT / entry["atlas"]) as image:
        return image.crop((x, y, x + width, y + height)).convert("RGBA"), entry["ground_baseline"]


def main():
    catalog = json.loads(MANIFEST.read_text(encoding="utf-8"))
    units = {unit["id"].split(":")[-1]: unit for unit in catalog["units"]}
    skills = {s["id"].split(":")[-1]: (role, unit, s) for role, unit in units.items() for s in unit["abilities"]}
    atlas_parts = defaultdict(list)
    audit = {"integrated": [], "unregistered": [], "vfx_rejected": []}
    overrides = {}
    OUT.mkdir(parents=True, exist_ok=True)

    effects = {}
    for key, (name, pivot, placement, extent, palette, timing) in VFX.items():
        source = SOURCE / (name + ".png")
        if not source.is_file():
            continue
        output = OUT / f"vfx__{key}__shared__6f.png"
        try:
            effect = pack_effect(key, {"pivot": pivot, "placement": placement, "extent": extent,
                                      "palette": palette, "durations_ms": timing}, False, source, output,
                                 require_maximum_area=key == "crush_impact")
        except ValueError as err:
            audit["vfx_rejected"].append({"source": source.name, "reason": str(err)})
            continue
        effect["resource"] = "res://assets/art/phase65/combat_v4/" + output.name
        effects[key] = effect
    for skill, effect in ABILITY_VFX.items():
        if effect in effects:
            overrides[skill] = {"cinematic_vfx": effect}
            if effect == "crush_impact":
                overrides[skill]["ground_impact"] = True

    sources = []
    vfx_sources = {recipe[0] for recipe in VFX.values()}
    for path in sorted(SOURCE.glob("*.png")):
        if path.stem in vfx_sources:
            continue
        if "~~" in path.stem:
            sources.extend((path, name, index) for index, name in enumerate(path.stem.split("~~")))
        else:
            sources.append((path, path.stem, None))
    accepted = set()
    for path, name, split in sorted(sources, key=lambda source: source[2] is not None):
        raw_name, _, variant = name.partition("--")
        reaction = raw_name.endswith(("-reaction", "_reaction"))
        if reaction:
            role = raw_name[:-len("_reaction")]
            unit = units[role]
            phase = variant or "base"
            skill = role + "_reaction"
            entry = None
        else:
            skill, phase = FILENAMES.get(raw_name, (raw_name, "base"))
            phase = variant or phase
            role, unit, entry = skills[skill]
            if phase == "base":
                phase = entry["phase_rows"][0]["phase"]
        if (skill, phase) in accepted:
            continue
        part = {"character": role, "skill": skill, "phase": phase, "source": path.name,
                "sha256": hashlib.sha256(path.read_bytes()).hexdigest()}
        if split is not None:
            part["source_row"] = split
        try:
            threshold = MATTE_THRESHOLDS.get(skill, 166)
            with Image.open(path) as source:
                authored = model_frames(source_row(source.convert("RGBA"), split, threshold), threshold)
            reference, baseline = get_reference(unit, phase)
            after_reference = get_reference(unit, "p02")[0] if phase == "transition" else None
            cell = unit["combat_cell"]
            lift = [0, 12, 0] if skill == "moonwatch_beast_pounce" else ([0, 12, 0] if skill == "ossuary_hound_leap" else [0, 0, 0])
            poses, retained = register(authored, reference, skill, cell, baseline, lift, after_reference)
            if reaction:
                metadata = {"reactions": [name + "_phase_2" if phase == "p02" else name for name in REACTIONS]}
                frames = poses
            else:
                stage = next(row for row in entry["phase_rows"] if row["phase"] == phase)
                with Image.open(ROOT / entry["atlas"]) as source:
                    width, height = cell
                    frames = [source.crop((i % 3 * width, (stage["row"] * 2 + i // 3) * height,
                                           (i % 3 + 1) * width, (stage["row"] * 2 + i // 3 + 1) * height)).convert("RGBA")
                              for i in range(6)]
                frames[2:5] = poses
                timing = entry["durations_ms"]
                if skill == "tidewarden_crush":
                    timing = [75, 130, 220, 130, 165, 205]
                metadata = {"clip": stage["clip"], "timing_ms": timing}
                part["clip"] = stage["clip"]
                override = overrides.setdefault(skill, {})
                if timing != entry["durations_ms"]:
                    override["timing_ms"] = timing
                xy = contact_at(poses[1], skill)
                if xy:
                    override.setdefault("contact_xy", {})[stage["clip"]] = xy
                if skill == "tidewarden_crush":
                    override["ground_impact"] = True
            atlas_parts[role].append((frames, metadata, cell))
            part["fit_fraction"] = retained
            part["authored_pose_slots"] = list(REACTIONS) if reaction else ["F03", "F04", "F05"]
            audit["integrated"].append(part)
            accepted.add((skill, phase))
        except ValueError as err:
            part["reason"] = str(err)
            audit["unregistered"].append(part)

    actors = {}
    for role, parts in sorted(atlas_parts.items()):
        width, height = parts[0][2]
        sheet = Image.new("RGBA", (width * 3, height * 2 * len(parts)))
        rows = []
        for index, (images, metadata, _) in enumerate(parts):
            for i, frame in enumerate(images):
                sheet.paste(frame, (i % 3 * width, (index * 2 + i // 3) * height))
            rows.append({**metadata, "row": index})
        atlas = OUT / f"{role}.png"
        normal = atlas.with_name(f"{role}_normal.png")
        sheet.save(atlas, optimize=True)
        normal_image(sheet).save(normal, optimize=True)
        actors[role] = {"atlas": atlas.relative_to(PHASE).as_posix(), "normal": normal.relative_to(PHASE).as_posix(),
                        "cell": [width, height], "rows": rows}
    audit["pending"] = []
    for role, unit in units.items():
        for ability in unit["abilities"]:
            skill = ability["id"].split(":")[-1]
            if not ability.get("phase_rows"):
                audit["pending"].append({"character": role, "skill": skill, "art": "legacy"})
            for stage in ability.get("phase_rows", []):
                phase = stage["phase"]
                if (skill, phase) not in accepted:
                    audit["pending"].append({"character": role, "skill": skill, "phase": phase,
                                             "art": "previous six-frame body"})
    data = {"format": "cinematic-v4-follow-through", "actors": actors,
            "skills": {key: value for key, value in overrides.items() if value}, "vfx": effects, "art_review": audit}
    (OUT / "registry.json").write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")
    print(json.dumps({"actors": len(actors), "asset_rows": len(audit["integrated"]),
                      "unregistered": audit["unregistered"], "vfx_rejected": audit["vfx_rejected"]}, indent=2))


if __name__ == "__main__":
    main()
