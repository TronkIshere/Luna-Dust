"""Compare the Godot and Java wire contracts under three schema edits."""
import argparse
from copy import deepcopy
import json
from pathlib import Path
import subprocess
import tempfile

from jsonschema import Draft202012Validator

ROOT = Path(__file__).resolve().parent

def revisions():
    baseline = json.loads((ROOT / "schema.json").read_text(encoding="utf-8"))
    command = deepcopy(baseline)
    act = command["$defs"]["commands"]["oneOf"][1]
    act["properties"]["turn"] = {"type": "string"}
    act["required"].append("turn")
    event = deepcopy(baseline)
    hurt = event["$defs"]["events"]["oneOf"][2]
    hurt["properties"]["target"] = hurt["properties"].pop("actor")
    hurt["required"] = ["type", "target"]
    optional = deepcopy(baseline)
    optional["$defs"]["commands"]["oneOf"][1]["properties"]["note"] = {"type": "string"}
    return baseline, command, event, optional

def run(*args):
    return subprocess.run(args, capture_output=True, text=True, encoding="utf-8", errors="replace")

def valid(schema, group, path):
    validator = Draft202012Validator(schema["$defs"][group])
    return all(validator.is_valid(item) for item in json.loads(path.read_text(encoding="utf-8")))

def check(condition, message):
    if not condition:
        raise RuntimeError(message)

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--godot", required=True)
    parser.add_argument("--gson", required=True)
    args = parser.parse_args()
    godot = (args.godot, "--headless", "--path", str(ROOT), "--script", "client.gd", "--")
    java = ("java", "-cp", args.gson, str(ROOT / "Server.java"))
    baseline, command, event, optional = revisions()
    cases = [
        ("baseline", baseline, "base", "base", None),
        ("required command, stale Godot writer", command, "base", "command", "command"),
        ("required command, updated writer", command, "command", "command", None),
        ("renamed event, stale Java writer", event, "event", "base", "event"),
        ("renamed event, updated writer", event, "event", "event", None),
        ("optional command field", optional, "base", "base", None),
    ]
    with tempfile.TemporaryDirectory() as temp:
        commands = Path(temp) / "commands.json"
        events = Path(temp) / "events.json"
        for name, schema, client, server, expected in cases:
            Draft202012Validator.check_schema(schema)
            events.unlink(missing_ok=True)
            emit = run(*godot, "emit", client, str(commands))
            check(emit.returncode == 0, emit.stderr + emit.stdout)
            java_result = run(*java, server, str(commands), str(events))
            command_valid = valid(schema, "commands", commands)
            if expected == "command":
                check(not command_valid and java_result.returncode != 0
                      and "Missing or invalid command field: turn" in java_result.stderr,
                      java_result.stderr + java_result.stdout)
                print(f"{name}: expected schema rejection + Java reader rejection (turn)")
                continue
            check(command_valid and java_result.returncode == 0,
                  java_result.stderr + java_result.stdout)
            consume = run(*godot, "consume", client, str(events))
            event_valid = valid(schema, "events", events)
            if expected == "event":
                check(not event_valid and consume.returncode != 0
                      and "Missing or invalid event field for hurt: target" in consume.stderr,
                      consume.stderr + consume.stdout)
                print(f"{name}: expected schema rejection + Godot reader rejection (target)")
                continue
            check(event_valid and consume.returncode == 0, consume.stderr + consume.stdout)
            print(f"{name}: Java + Godot pass (3 commands, 5 events)")
    print("Result: 6/6 cases, 2/2 expected breakages, optional edit compatible")

if __name__ == "__main__":
    main()
