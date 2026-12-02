"""Inventory the cinematic combat roster from playable content and the Godot asset indexes."""
from collections import Counter
from functools import lru_cache
import argparse
import json
from pathlib import Path
import re

from PIL import Image, ImageChops

ROOT = Path(__file__).resolve().parents[2]
ART = Path("game/assets/art")
PHASE = ART  # art index paths are relative to game/assets/art
CANTO = Path("content/cantos/canto_01")
REPORT = Path("docs/art/combat_v3_manifest.json")
ROLES = {"barber_surgeon": "barber"}
LEGACY = {
    "scout": "game/assets/art/placeholder/scout_combat.tres",
    "foe": "game/assets/art/placeholder/foe_combat.tres",
}
MOVEMENT = {
    "knight": "Grounded shield and sword. Plant the rear boot, load the hips, move the whole armor mass.",
    "awakened": "Human and unsteady, a deliberate full-body step. Closed silhouette and no cast shadow.",
    "rogue": "Compress low, change diagonal and angle sharply, then extend through the target line.",
    "barber_surgeon": "Brace unevenly and direct force through tools and shoulders. Distinguish actions of care.",
    "dustreader": "Gather power with a measured gesture at the Dust focus. Release from a locked stance.",
    "priestess": "Lean into the rod on physical actions. Open the silhouette and direct energy when healing.",
    "julian": "Lead with shield or tip. Keep boots planted until the forward shift and recover under armor weight.",
    "alice": "Small restrained preparation, decisive rod motion, recovery controlled through the shoulders.",
    "repeater": "Asymmetric undead recovery. Keep dragged weight and delayed trailing shoulder.",
    "ossuary_hound": "Load all four limbs, spring from rear legs and finish with a predatory catch.",
    "crystal_sentinel": "Rotate through heavy shoulder and hip, abrupt crystalline stop on impact.",
    "dust_root": "Thorn tendrils coil and release before the planted body follows.",
    "lamp_keeper": "Keep the lantern deliberate and make its direction legible through the torso.",
    "tide_caller": "Interleave a measured conch gesture with the irregular motion of a lash.",
    "tide_eye": "Compress the low body before kicking forward and opening the jaw.",
    "maddened_merfolk": "Wet, asymmetrical acceleration and whip-like follow-through.",
    "shellback": "Armor mass leads the attack, limbs tuck into shell on defense.",
    "dust_drowned_miner": "Set the head of the tool first, then swing the whole weight unnaturally late.",
    "root_mother": "Layered root recoil, taut branches and a delayed heavy trunk rotation.",
    "moonwatch_beast": "Use shortened iron-constrained reach in phase 1 and explosive muscular extension in phase 2.",
    "tide_eye_matriarch": "Flow through a low aquatic spine, gills and caudal layers. Preserve awakened eyes.",
    "tidewarden": "Monumental armor and overt heart rhythm. Phase 2 retains the exposed core.",
}
ART_INDEXES = {
    "heroes": PHASE / "skills/combat/attack_art.json",
    "enemies": ART / "enemies/enemy_art.json",
    "ui": PHASE / "ui/ui_art.json",
    "catalog": Path("art/assets.json"),
}
VFX_RECIPES = PHASE / "vfx/cinematic/recipes.json"
F04_STUDIES = {
    "canto1:knight_strike": "knight__knight_strike__base__body__f04-study.png",
    "canto1:repeater_cut": "repeater__repeater_cut__base__body__f04-study.png",
}
SOURCE_INDEXES = {
    "canto_classes": CANTO / "classes.json",
    "canto_enemies": CANTO / "enemies.json",
    "p3_classes": Path("content/core/characters.json"),
    "p3_ranked": Path("content/core/ranked_encounters.json"),
    "p3_expedition": Path("content/core/expedition.json"),
    "slice": Path("content/core/catalog.json"),
}


def read(path):
    return json.loads((ROOT / path).read_text(encoding="utf-8-sig"))


def local_id(identifier):
    return identifier.split(":")[-1]


def exists(path):
    return path.as_posix() if path and (ROOT / path).is_file() else None


@lru_cache(maxsize=2)
def rgba(path):
    with Image.open(ROOT / path) as src:
        return src.convert("RGBA")


def sprite_cell(path, width, height, column, row):
    x, y = column * width, row * height
    return rgba(path).crop((x, y, x + width, y + height))


def native_clips(path):
    text = (ROOT / path).read_text(encoding="utf-8-sig")
    return re.findall(r'"name": &"([^"]+)"', text)


def portrait(role):
    return exists(ART / "portraits" / f"{ROLES.get(role, role)}.png")


def register_reference(unit, art, phase, index=0, stage="base"):
    if stage == "native":
        data = (ROOT / art).read_text(encoding="utf-8")
        matches = dict(re.findall(r'id="(AtlasTexture_\w+)"\]\s*atlas[^\n]*\nregion = Rect2\(([^)]+)\)', data))
        idle = next(frames for frames, name in re.findall(r'"frames": \[(.*?)\],\s*"loop": \w+,\s*"name": &"([^"]+)"', data, re.S) if name == "idle")
        name = re.search(r'"texture": SubResource\("(AtlasTexture_\w+)"\)', idle).group(1)
        x, y, width, height = [int(v) for v in matches[name].split(", ")]
        atlas = art.parent / (art.stem + "-atlas-00.png")
        frame = rgba(atlas).crop((x, y, x + width, y + height))
        crop = [x, y, width, height]
        art = atlas
    else:
        width, height = unit["combat_cell"]
        # Base sheets are horizontal strips, and boss phase references live in the idle strip.
        frame = sprite_cell(art, width, height, index, 0)
        crop = [index * width, 0, width, height]
    bounds = frame.getchannel("A").getbbox()
    if bounds is None:
        raise ValueError(f"{unit['id']} has an empty reference pose in {art}")
    anchor = bounds[3]
    if unit["side"] == "party" and width == 256:
        anchor = 244
    return {"phase": phase, "atlas": art.as_posix(), "crop_xywh": crop,
            "silhouette_bbox": list(bounds), "pivot_xy": [width // 2, anchor],
            "ground_baseline": anchor, "facing": unit["facing"], "status": "reference_locked",
            "review": "owner-approved reference pack" if unit["id"] in ["canto1:knight", "canto1:awakened"] else "existing runtime identity reference"}


def inspect_clip(path, cell, row):
    width, height = cell
    image = rgba(path)
    if image.width < width * 3 or (row + 1) * height * 2 > image.height:
        return {"error": "six-frame row extends outside the atlas"}
    frames = [sprite_cell(path, width, height, i % 3, 2 * row + i // 3) for i in range(6)]
    bboxes = [im.getchannel("A").getbbox() for im in frames]
    if any(box is None for box in bboxes):
        return {"error": "empty frame or missing transparency"}
    if any(im.getchannel("A").getextrema() == (255, 255) for im in frames):
        return {"error": "opaque frame"}
    changed = ImageChops.difference(frames[2], frames[3]).convert("RGB").getbbox()
    a, b = (im.getchannel("A").point(lambda n: 255 if n >= 128 else 0) for im in frames[2:4])
    changed_area = ImageChops.difference(a, b).histogram()[255]
    union = ImageChops.lighter(a, b).histogram()[255]
    return {
        "frame_count": 6, "bboxes": [list(box) for box in bboxes],
        "distinct_cells": len({image.tobytes() for image in frames}),
        "f03_f04_silhouette_delta": round(changed_area / max(1, union), 4),
        "f03_f04_rgb_changes": changed is not None,
        "cells_touch_edge": [i + 1 for i, (x0, y0, x1, y1) in enumerate(bboxes)
                             if min(x0, y0, width - x1, height - y1) <= 0],
    }


def ability(unit, skill, profile, phases, art, ui):
    key = local_id(skill["id"])
    phase_rows = []
    prompt = (
        f"{unit['id']} performing {skill['id']} ({skill['kind']}, target {skill['target']}). "
        f"{unit['movement_language']} Match its locked phase reference exactly. "
        "Draw F04 first, then F03 in contrasting full-body tension. Closed registration, pixel clusters, "
        "hard gothic ink masses, transparent RGBA. Keep the pose and directional VFX independent."
    )
    record = {"id": skill["id"], "kind": skill["kind"], "target": skill["target"],
              "authority": {field: skill[field] for field in ["actor_ranks", "target_ranks", "effects", "hooks", "displacement",
                            "to_front", "summon", "heart", "heal_per_blighted"] if field in skill},
              "phases": phases, "appearance_prompt": prompt,
              "icon": exists(PHASE / ui["skills"][key]) if key in ui["skills"] else None,
              "approved_v3": False}
    if skill["id"] in F04_STUDIES:
        record["f04_study"] = {"source": exists(Path("art/ref/vfx/cinematic") / F04_STUDIES[skill["id"]]),
                                "status": "generated_candidate", "source_route": "host_image",
                                "pending": ["pixel_density_and_pose_continuity", "f03_and_follow_through"]}
    ids = ui["skill_vfx"].get(key, []) if "effect" not in profile else [profile["effect"]]
    record["effect_strips"] = [exists(PHASE / ui["vfx"][fx]) for fx in ids]
    if not profile or not art:
        record.update({"status": "fallback", "pending": ["six_key_body", "attachment_points", "cinematic_visual_review"]})
        return record
    for phase in phases:
        row = profile["phase_two_row"] if phase == "p02" and "phase_two_row" in profile else profile["row"]
        suffix = "_phase_2" if row != profile["row"] else ""
        phase_rows.append({"phase": phase, "row": row, "clip": profile["clip"] + suffix,
                           "pose_qa": inspect_clip(art, unit["combat_cell"], row)})
    record.update({
        "status": "integrated_candidate", "atlas": art.as_posix(), "frame_size": unit["combat_cell"],
        "frame_layout": [3, 2], "phase_rows": phase_rows, "durations_ms": profile["timing_ms"],
        "impact_frame": profile["contact"] + 1, "vfx_cue": profile.get("cue", "skill_cue_shown"),
        "motion": profile["motion"], "camera_weight": profile["weight"],
        "feedback_source": "action_resolved/status_applied/rank_changed",
        "audio_source": "action_resolved", "loop": False,
        "recovery": "idle_phase_2" if phases == ["transition"] else "phase_idle",
        "pending": ["f03_f04_art_review", "authored_attachment_points"],
    })
    return record


def production_manifest():
    databases = {name: read(path) for name, path in SOURCE_INDEXES.items()}
    indexes = {name: read(path) for name, path in ART_INDEXES.items()}
    hero_index, enemy_index, ui = indexes["heroes"], indexes["enemies"]["enemies"], indexes["ui"]
    units = []
    legacy_hero = {u["id"]: u for u in databases["p3_classes"]["classes"]}
    canto = databases["canto_classes"]
    for fighter in canto["classes"] + canto["prologue"]["kits"]:
        role = local_id(fighter["id"])
        catalog = hero_index["cast"].get(role, {})
        d54 = ART / "characters/heroes" / role / f"{role}_combat.tres"
        art = PHASE / catalog["atlas"] if "atlas" in catalog else (d54 if exists(d54) else None)
        key_atlas = PHASE / catalog["key_atlas"] if catalog.get("key_atlas") else None
        clips = catalog.get("clips", {})
        unit = {
            "id": fighter["id"], "aliases": [role] if role in legacy_hero else [],
            "kind": "class" if fighter in canto["classes"] else ("prologue_player" if role == "awakened" else "companion"),
            "side": "party", "facing": "right", "combat_cell": [256, 256], "portrait": portrait(role),
            "idle_clips": list(clips) if "atlas" in catalog else (native_clips(d54) if art else []),
            "movement_language": MOVEMENT.get(role, "Lock an approved silhouette and document movement before authoring."),
            "catalog_source": SOURCE_INDEXES["canto_classes"].as_posix(),
            "variants": [exists(ART / "portraits" / f"{ROLES.get(role, role)}_r{i}.png") for i in range(1, 3)
                         if exists(ART / "portraits" / f"{ROLES.get(role, role)}_r{i}.png")],
        }
        unit["references"] = [register_reference(unit, art, "base", clips.get("idle", [[0]])[0][0],
                                                 "native" if art.suffix == ".tres" else "base")] if art else []
        unit["abilities"] = [ability(unit, s, hero_index["attacks"].get(local_id(s["id"]), {}), ["base"],
                                     key_atlas, ui) for s in fighter["skills"]]
        units.append(unit)

    foes = databases["canto_enemies"]
    enemy_skills = {skill["id"]: skill for skill in foes["skills"]}
    summons = {s["summon"] for s in enemy_skills.values() if "summon" in s}
    for fighter in foes["enemies"]:
        role = local_id(fighter["id"])
        runtime = enemy_index.get(fighter["id"], {}).get("combat", {})
        unit = {
            "id": fighter["id"], "aliases": [], "kind": fighter["kind"], "side": "enemy",
            "facing": "left", "combat_cell": runtime.get("cell"), "portrait": portrait(role),
            "idle_clips": list(runtime.get("animations", {})), "also_summoned": fighter["id"] in summons,
            "movement_language": MOVEMENT.get(role, "Lock an approved silhouette and document movement before authoring."), "catalog_source": SOURCE_INDEXES["canto_enemies"].as_posix(),
        }
        art = PHASE / runtime["atlas"] if runtime.get("atlas") else None
        action_atlas = PHASE / runtime["action_atlas"] if runtime.get("action_atlas") else None
        phase_key = "p01" if fighter.get("phases") else "base"
        unit["references"] = []
        if art:
            unit["references"].append(register_reference(unit, art, phase_key, runtime["animations"]["idle"][0]))
            if "idle_phase_2" in runtime["animations"]:
                unit["references"].append(register_reference(unit, art, "p02", runtime["animations"]["idle_phase_2"][0]))
        skills = {key: ["base"] for key in fighter.get("skills", [])}
        for i, phase in enumerate(fighter.get("phases", []), 1):
            if "tell" in phase:
                skills[phase["tell"]] = ["transition"]
            for key in phase["skills"]:
                skills.setdefault(key, []).append(f"p{i:02d}")
        unit["abilities"] = [ability(unit, enemy_skills[key], runtime.get("skills", {}).get(local_id(key), {}), phases,
                                     action_atlas, ui) for key, phases in skills.items()]
        units.append(unit)

    legacy = databases["p3_ranked"]
    elite_uses = databases["p3_expedition"]
    for role, fighter in legacy["enemies"].items():
        unit = {
            "id": role, "aliases": [], "kind": "legacy_enemy", "side": "enemy", "facing": "left",
            "combat_cell": None, "portrait": None, "references": [], "idle_clips": [],
            "fallback_reference": LEGACY["foe"],
            "elite_encounters": [enc for enc in elite_uses["elite_encounters"] if role in elite_uses["encounters"][enc]],
            "movement_language": f"Preserve {role}'s actual silhouette when an identity reference has been approved.",
            "catalog_source": SOURCE_INDEXES["p3_ranked"].as_posix(),
        }
        unit["abilities"] = [ability(unit, {"id": key, **legacy["skills"][key]}, {}, ["base"], None, ui)
                             for key in fighter["skills"]]
        units.append(unit)
    slice_pack = databases["slice"]
    for role, side, fighters in [("scout", "party", slice_pack["characters"]), ("foe", "enemy", slice_pack["enemies"])]:
        unit = {
            "id": role, "aliases": [], "kind": "legacy_slice", "side": side,
            "facing": "right" if side == "party" else "left", "combat_cell": None, "portrait": None,
            "references": [], "idle_clips": native_clips(Path(LEGACY[role])), "fallback_reference": LEGACY[role],
            "movement_language": "Establish an approved silhouette before replacing the vertical-slice artwork.",
            "catalog_source": SOURCE_INDEXES["slice"].as_posix(),
        }
        unit["abilities"] = [ability(unit, {"id": key, "kind": "strength", "target": "opponent",
                                           **slice_pack["skills"][key]}, {}, ["base"], None, ui)
                             for key in fighters[role]["skill_ids"]]
        units.append(unit)
    coverage = {s["id"]: s for unit in units for s in unit["abilities"]}
    expected = set(enemy_skills) | set(legacy["skills"]) | set(slice_pack["skills"])
    expected.update(s["id"] for fighter in canto["classes"] + canto["prologue"]["kits"] for s in fighter["skills"])
    if set(coverage) != expected:
        raise ValueError(f"uncovered authority skills: {sorted(expected - set(coverage))}")
    for hero in canto["classes"]:
        if local_id(hero["id"]) in legacy_hero:
            if {local_id(s["id"]) for s in hero["skills"]} != {s["id"] for s in legacy_hero[local_id(hero["id"])]["skills"]}:
                raise ValueError(f"legacy class skill divergence for {hero['id']}")
    for unit in units:
        if unit["references"]:
            unit["reactions"] = {name: name in unit["idle_clips"] for name in ["hit", "guard", "dodge", "death", "stress"]}
        for s in unit["abilities"]:
            if s["status"] == "integrated_candidate":
                if s["impact_frame"] != 4 or len(s["durations_ms"]) != 6 or None in s["effect_strips"]:
                    raise ValueError(f"{s['id']} has invalid cue or asset links")
                if any("error" in p["pose_qa"] for p in s["phase_rows"]):
                    raise ValueError(f"{s['id']} failed atlas layout audit")
    pose_rows = [p for skill in coverage.values() for p in skill.get("phase_rows", [])]
    crafted_effects = {
        name: {"asset": (VFX_RECIPES.parent / recipe["file"]).as_posix(), "recipe": recipe,
               "status": "integrated_candidate", "verified": ["imported", "rendered_in_godot", "f04_alignment", "miss_gating"],
               "approved_v3": False}
        for name, recipe in read(VFX_RECIPES).items()
    }
    return {
        "format": "luna-dust-cinematic-production-v3",
        "baseline": "Cinematic Combat PR #367, 39f77b3",
        "content_sources": {key: path.as_posix() for key, path in SOURCE_INDEXES.items()},
        "asset_indexes": {key: path.as_posix() for key, path in ART_INDEXES.items()},
        "summary": {
            "combatant_types": len(units), "by_kind": dict(Counter(u["kind"] for u in units)),
            "canonical_skills": len(coverage), "skills_by_status": dict(Counter(s["status"] for s in coverage.values())),
            "phase_two_action_rows": sum(p["clip"].endswith("_phase_2") for p in pose_rows),
            "existing_six_frame_rows": len(pose_rows),
            "rows_touching_cell_edge": sum(bool(p["pose_qa"]["cells_touch_edge"]) for p in pose_rows),
            "v3_effect_recipes": len(crafted_effects),
            "existing_art_catalog_entries": len(indexes["catalog"]["assets"]),
            "existing_shared_vfx": len(ui["vfx"]), "status_icons": len(ui["status"]),
        },
        "shared_vfx": {
            "recipes": VFX_RECIPES.as_posix(),
            "integrated_candidates": crafted_effects,
            "pending": ["claw_and_pierce_specific_trails", "toxic_and_psychic_authored_effects",
                        "support_and_summon_effects", "phase_specific_debris", "additional_impacts", "screen_space_accents"],
        },
        "shared_reactions": {
            "confirmed_results": "game/src/presentation/combat_feedback.gd",
            "persistent_statuses": "game/src/presentation/combat_status_fx.gd",
            "primary_status_overlays": ["guard", "bleed"],
            "pending": ["guarded_hit", "armor_and_weight_variants", "stun_and_psychic_poses", "poison_pose", "healing_recovery"],
        },
        "rendering": {
            "field": [640, 220], "viewport": [640, 360], "texture_filter": "nearest",
            "camera": "game/src/presentation/combat_cinematic_director.gd",
            "art_profiles": "game/src/presentation/combat_feedback.gd",
            "legacy_shared_fx": "game/src/presentation/combat_ink_trail.gd",
            "v3_runtime": "game/src/presentation/combat_cinematic_vfx.gd",
            "v3_fixture": "game/tests/cinematic_vfx_test.gd",
        },
        "units": units,
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    options = parser.parse_args()
    document = production_manifest()
    out = json.dumps(document, indent=2, ensure_ascii=False) + "\n"
    if options.check:
        if (ROOT / REPORT).read_text(encoding="utf-8") != out:
            raise SystemExit(f"Out-of-date roster report. Run python {Path(__file__).relative_to(ROOT)}.")
    else:
        (ROOT / REPORT).write_text(out, encoding="utf-8", newline="\n")
    print(json.dumps(document["summary"], ensure_ascii=False))


if __name__ == "__main__":
    main()
