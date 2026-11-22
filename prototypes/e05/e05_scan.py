"""E-05 hidden-truth scan (#20, disposable). Criterion (b) of RESEARCH_AND_REFERENCE_PLAN §5.1 E-05.

Usage: python e05_scan.py DIR    (DIR holds seed_NNNN.client.jsonl + seed_NNNN.truth.jsonl from E05Producer)
Every client payload is scanned. A leak is any of:
  - key leak: a truth-only or server-only key appears in a client payload;
  - schema leak: a payload has a field the DRAFT schema does not list (all objects are closed);
  - value leak: while a distorted intent is hidden (from its commit to its resolution or the round end),
    a client payload shows that enemy with its true (skill_id, target_id).
Also checks the GDD §8.4 rules: a distorted round shows the fractured frame; no lie about lethal certainty.
Exit 0 only when leaks == 0 and rule violations == 0.
"""
import json
import sys
from pathlib import Path

SCHEMA = json.loads((Path(__file__).parent / "schema" / "e05_client_payload.draft.schema.json").read_text(encoding="utf-8"))
FORBIDDEN_KEYS = {"truth", "distorted", "lethal_guard", "affected", "commit_seq", "instance_id", "source_id", "applied_seq", "seed", "rng"}
VISIBILITY = {  # mirrors StatusDef.visibility in E05Producer.java
    "core:status.bleed": {"status_id", "stacks", "remaining"},
    "core:status.stun": {"status_id", "remaining"},
    "core:status.mark": {"status_id", "remaining"},
}
TYPES = {"string": str, "object": dict, "array": list, "boolean": bool}


def validate(v, s, path="$"):
    """Minimal JSON Schema subset used by the DRAFT: $ref, oneOf, type, enum, const, min/max, required, properties, closed objects, items."""
    if "$ref" in s:
        return validate(v, SCHEMA["$defs"][s["$ref"].split("/")[-1]], path)
    if "oneOf" in s:
        ok = [b for b in s["oneOf"] if not validate(v, b, path)]
        return [] if len(ok) == 1 else [f"{path}: matches {len(ok)} oneOf branches"]
    errs = []
    t = s.get("type")
    if t == "integer" and not (isinstance(v, int) and not isinstance(v, bool)):
        return [f"{path}: expected integer"]
    if t in TYPES and (not isinstance(v, TYPES[t]) or (t != "boolean" and isinstance(v, bool))):
        return [f"{path}: expected {t}"]
    if "const" in s and v != s["const"]:
        errs.append(f"{path}: not {s['const']}")
    if "enum" in s and v not in s["enum"]:
        errs.append(f"{path}: {v!r} not in enum")
    if "minimum" in s and v < s["minimum"] or "maximum" in s and v > s["maximum"]:
        errs.append(f"{path}: {v} out of range")
    if isinstance(v, dict):
        errs += [f"{path}: missing {k}" for k in s.get("required", []) if k not in v]
        for k, x in v.items():
            if k in s.get("properties", {}):
                errs += validate(x, s["properties"][k], f"{path}.{k}")
            elif s.get("additionalProperties") is False:
                errs.append(f"{path}: unknown field {k}")
    if isinstance(v, list) and "items" in s:
        for i, x in enumerate(v):
            errs += validate(x, s["items"], f"{path}[{i}]")
    return errs


def walk(v):
    """Yield every dict inside a payload."""
    if isinstance(v, dict):
        yield v
        for x in v.values():
            yield from walk(x)
    elif isinstance(v, list):
        for x in v:
            yield from walk(x)


def scan(d):
    c = dict(seeds=0, payloads=0, round_views=0, rounds=0, fractured_rounds=0, turns_distortion_active=0,
             intents=0, intents_in_fractured_rounds=0, distorted_intents=0, lethal_guards=0,
             key_leaks=0, schema_leaks=0, value_leaks=0, rule_violations=0)
    examples = []
    for cf in sorted(Path(d).glob("seed_*.client.jsonl")):
        client = [json.loads(line) for line in cf.read_text(encoding="utf-8").splitlines()]
        truth = [json.loads(line) for line in cf.with_name(cf.name.replace(".client.", ".truth.")).read_text(encoding="utf-8").splitlines()]
        c["seeds"] += 1
        c["payloads"] += len(client)
        for i, p in enumerate(client):
            for e in validate(p, SCHEMA):
                c["schema_leaks"] += 1
                examples.append(f"{cf.name}#{i} schema: {e}")
            for o in walk(p):
                for k in o:
                    if k in FORBIDDEN_KEYS or k.startswith("true_"):
                        c["key_leaks"] += 1
                        examples.append(f"{cf.name}#{i} key: {k}")
                if "remaining" in o and set(o) - VISIBILITY.get(o.get("status_id"), set()):
                    c["key_leaks"] += 1
                    examples.append(f"{cf.name}#{i} status field outside visibility: {sorted(o)}")
        c["round_views"] += sum(p["msg"] == "round_view" for p in client)
        ends = {t["round"]: t["client_seq"] for t in truth if t["rec"] == "round_end"}
        resolved = {(t["round"], t["enemy_id"]): t["client_seq"] for t in truth if t["rec"] == "resolved"}
        fractured = set()
        intents = [t for t in truth if t["rec"] == "intent"]
        for t in intents:
            view = client[t["commit_seq"]]  # the round's committed view
            c["intents"] += 1
            if view["frame"] == "fractured":
                fractured.add(t["round"])
                c["intents_in_fractured_rounds"] += 1
            c["lethal_guards"] += t["lethal_guard"]
            if t["lethal_guard"] and t["distorted"]:
                c["rule_violations"] += 1
                examples.append(f"{cf.name} r{t['round']} {t['enemy_id']}: attack on a dying ally was distorted")
            if not t["distorted"]:
                continue
            c["distorted_intents"] += 1
            if view["frame"] != "fractured":
                c["rule_violations"] += 1
                examples.append(f"{cf.name} r{t['round']}: distorted intent without the fractured frame")
            shown = next(x for x in view["intents"] if x["enemy_id"] == t["enemy_id"])
            tgt = next(x for x in view["combatants"] if x["id"] == shown["target_id"])
            if shown["intent_type"] == "attack" and tgt["last_breath"]:
                c["rule_violations"] += 1
                examples.append(f"{cf.name} r{t['round']} {t['enemy_id']}: false attack shown on a dying ally")
            end = resolved.get((t["round"], t["enemy_id"]), ends[t["round"]])
            for i in range(t["commit_seq"], end):
                for o in walk(client[i]):
                    if o.get("enemy_id") == t["enemy_id"] and (o.get("skill_id"), o.get("target_id")) == (t["true_skill_id"], t["true_target_id"]):
                        c["value_leaks"] += 1
                        examples.append(f"{cf.name}#{i} value: {t['enemy_id']} true intent {t['true_skill_id']}->{t['true_target_id']} visible before resolution")
        c["rounds"] += len(ends)
        c["fractured_rounds"] += len(fractured)
        c["turns_distortion_active"] += sum(p["msg"] == "turn_start" and p["round"] in fractured for p in client)
    c["leaks"] = c["key_leaks"] + c["schema_leaks"] + c["value_leaks"]
    return c, examples


if __name__ == "__main__":
    counts, ex = scan(sys.argv[1])
    print("E05 SCAN " + " ".join(f"{k}={v}" for k, v in counts.items()))
    for e in ex[:5]:
        print("E05 LEAK " + e)
    sys.exit(0 if counts["leaks"] == 0 and counts["rule_violations"] == 0 else 1)
