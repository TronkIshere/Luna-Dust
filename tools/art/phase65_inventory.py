"""Build or check the manifest inventory used by the Phase 6.5 review."""

import argparse
from collections import Counter
import hashlib
import json
from pathlib import Path, PurePosixPath
import re


ROOT = Path(__file__).resolve().parents[2]
REPORT = ROOT / "art/ref/phase65/inventory.json"
EVIDENCE = REPORT.with_name("baseline-evidence.json")
REGIONS = {
    "z0_cliff_outcrop": "cliff", "cliff_outcrop": "cliff", "hill_road": "cliff", "hill_foot": "cliff",
    "sanctuary_street": "sanctuary", "sanctuary_hall": "sanctuary",
    "boss_tide_matriarch": "tidecaves", "boss_tidewarden_grotto": "tidecaves",
}


def batch(path: PurePosixPath) -> str:
    parts = path.parts
    if parts[:4] != ("game", "assets", "art", "phase65"):
        return "/".join(parts[:-1])
    kind, name = parts[4], parts[5]
    if kind in {"party", "enemies", "recruits"}:
        actor = re.sub(r"_(map|marker|overworld|combat)$", "", path.stem)
        return "sheet_" + actor
    if kind == "portraits":
        return "portraits_" + (parts[6] if name == "expressions" else path.stem)
    if kind == "environment":
        region = REGIONS.get(name, "tidecaves" if name.startswith("tidecaves") else "ruins")
        return ("backdrop_" if parts[6] == "combat" else "kit_") + region
    if kind == "tiles":
        return "kit_" + path.stem
    return {
        "npcs": "lineup_town", "story": "sheet_awakened", "skills": "icons_skills", "items": "icons_items", "fx": "fx_library",
        "vfx": "fx_library", "status": "ui_kit", "controls": "ui_kit", "props": "kit_props",
        "prop_states": "kit_prop_states", "overlays": "kit_damage", "title": "title",
        "loading": "vial" if path.stem.startswith("vial_") else "loading_plates",
    }[kind]


def inventory() -> dict:
    manifest = json.loads((ROOT / "art/assets.json").read_text(encoding="utf-8"))
    rows = []
    paths = set()
    for asset in manifest["assets"]:
        path = asset["path"]
        if path in paths:
            raise ValueError("duplicate manifest entry " + path)
        paths.add(path)
        if path.startswith("game/assets/art/phase65/"):
            state = "review"
        elif asset.get("placeholder"):
            state = "legacy_placeholder"
        elif path.startswith(("game/assets/art/characters/d54/", "game/assets/art/environment/ruins/",
                              "game/assets/art/environment/ruins_hall/")):
            state = "approved_baseline"
        else:
            state = "existing"
        rows.append({"path": path, "state": state, "batch": batch(PurePosixPath(path)),
                     "cell": asset.get("cell"), "frames": asset.get("frames"), "source": asset.get("source")})
    counts = Counter(row["state"] for row in rows)
    result = {"counts": {state: counts[state] for state in ("review", "approved_baseline", "legacy_placeholder", "existing")},
              "assets": rows}
    if EVIDENCE.exists():
        evidence = json.loads(EVIDENCE.read_text(encoding="utf-8"))
        for record in evidence:
            historical = record["historical_capture"]
            if historical in paths or hashlib.sha256((ROOT / historical).read_bytes()).hexdigest() != record["sha256"]:
                raise ValueError("historical capture changed or was returned to the shipping manifest: " + historical)
            if not (ROOT / record["phase65_capture"]).is_file():
                raise ValueError("missing Phase 6.5 evidence for " + historical)
        result["historical_evidence"] = len(evidence)
    return result


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="check that the tracked report matches the manifest")
    args = parser.parse_args()
    current = inventory()
    if args.check:
        saved = json.loads(REPORT.read_text(encoding="utf-8"))
        if current != saved:
            raise SystemExit("Phase 6.5 inventory differs from art/assets.json. Rebuild it with phase65_inventory.py.")
    else:
        REPORT.write_text(json.dumps(current, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(current["counts"])


if __name__ == "__main__":
    main()
