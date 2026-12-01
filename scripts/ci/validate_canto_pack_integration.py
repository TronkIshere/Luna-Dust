"""Verify Canto I pack activation, a cold v2 migration and live risk preview in isolated staging."""
import argparse
import base64
import json
import os
from pathlib import Path
import secrets
import shutil
import socket
import subprocess
import time
import urllib.error
import urllib.request

from validate_canto_integration import register
from validate_trade_pair import play

SCENARIO = {"scenario_id": "canto1:root_mother", "tier": "easy"}
ROSTER = {"roster": ["knight_1", "rogue_2"]}
MODIFIER = {"format": "world-modifier-v1", "id": "canto_ruins_ip4b", "revision": 1,
            "light_decay_per_move": 5}


def run(loop, package, output, pack):
    def call(path, token, method="GET", body=None, version=None, expected=200):
        headers = {"Authorization": f"Bearer {token}", "Content-Type": "application/json",
                   "Idempotency-Key": secrets.token_hex(16)}
        if version is not None:
            headers["X-Content-Packs"] = f"core=1,canto1={version}"
        request = urllib.request.Request(loop.URL + path, None if body is None else json.dumps(body).encode(),
                                         method=method, headers=headers)
        try:
            response = urllib.request.urlopen(request, timeout=10)
        except urllib.error.HTTPError as error:
            response = error
        with response:
            text = response.read().decode("utf-8")
            assert response.status == expected, (method, path, response.status, text)
            return json.loads(text) if text else None

    def login(player):
        return loop.post("/auth/login", {"email": player[0], "password": player[1]})["accessToken"]

    def healthy():
        for _ in range(60):
            try:
                with urllib.request.urlopen(loop.URL + "/actuator/health", timeout=2):
                    return
            except OSError:
                time.sleep(1)
        raise RuntimeError("Canto pack fixture did not reach healthy")

    def party(name):
        users = [register(loop, f"{name}-{role}") for role in ("host", "guest")]
        host, guest = map(login, users)
        for client in (host, guest):
            call("/sanctuary/enter", client, "POST")
        invitation = call("/sanctuary/invitations", host, "POST", {"to": str(users[1][2])}, expected=201)
        joined = call(f"/sanctuary/invitations/{invitation['id']}/accept", guest, "POST")
        path = f"/coop/v1/parties/{joined['id']}"
        for client in (host, guest):
            call(path + "/ready", client, "POST", ROSTER)
        return path, host, guest

    def move(path, token, snapshot):
        view = snapshot["view"]
        return call(path + "/explore", token, "POST", {"revision": snapshot["revision"],
                    "action": {"type": "move", "exit_id": view["exits"][0]}})

    active = "/packs/active"
    activate = "/admin/packs/canto1/activate"
    world = "/admin/world/regions/ruins/modifier"
    healthy()
    admin = register(loop, "admin")
    subprocess.run(loop.COMPOSE + ["run", "--rm", "--no-deps", "service",
                                   "--spring.main.web-application-type=none",
                                   f"--luna.admin.grant={admin[0]}"], check=True)
    token = login(admin)
    assert "canto1" not in call(active, token)
    assert call(activate, token, "POST", {"version": 1})["canto1"]["version"] == "1"
    lobby, host, guest = party("before-bump")
    legacy = call(lobby + "/embark", host, "POST", SCENARIO, version=0, expected=426)
    assert legacy["code"] == "update_required" and legacy["required"] == {"canto1": "1"}
    missing = call(lobby + "/embark", host, "POST", SCENARIO, expected=426)
    assert missing["code"] == "update_required" and missing["required"]["canto1"] == "1"
    first = call(lobby + "/embark", host, "POST", SCENARIO, version=1)
    expedition = int(first["expedition_id"])
    path = f"/coop/v1/expeditions/{expedition}"
    before = move(path, host, first)
    assert before["view"]["expedition"]["room_seed"] is not None
    assert first["view"]["light"] - before["view"]["light"] == 4
    ready = call(path, guest)["view"]

    manifest_path = pack / "manifest.json"
    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    manifest["version"] = 2
    manifest_path.write_text(json.dumps(manifest) + "\n", encoding="utf-8")
    subprocess.run(loop.COMPOSE + ["restart", "service"], check=True)
    healthy()
    token = login(admin)
    assert call(activate, token, "POST", {"version": 2})["canto1"]["version"] == "2"
    call(world, token, "POST", {"modifier": MODIFIER})
    print("PASS deployed and activated Canto I versions 1 and 2 across a real service restart", flush=True)

    loaded = call(path, host)
    assert loaded["revision"] == before["revision"] and loaded["view"] == before["view"]
    assert call(path, guest)["view"] == ready
    continued = move(path, host, loaded)
    assert loaded["view"]["light"] - continued["view"]["light"] == 4
    for client in (host, guest):
        snapshot = call(path, client)
        receipt = call(path + "/explore", client, "POST", {"revision": snapshot["revision"],
                       "action": {"type": "desperate_retreat"}})
        assert receipt["view"]["ending"] == "desperate_retreat"
        call("/sanctuary/leave", client, "POST")
    assert loop.sql(f"SELECT count(*) FROM coop_company_settlements WHERE expedition_id={expedition}") == "2"
    print("PASS real pre-bump V4 save reconstructed after restart, resumed on its pinned modifier and persisted two receipts", flush=True)

    lobby, old_client, old_partner = party("outdated")
    rejected = call(lobby + "/embark", old_client, "POST", SCENARIO, version=1, expected=426)
    assert rejected["code"] == "update_required" and rejected["required"] == {"canto1": "2"}

    for outdated in (old_client, old_partner):
        call("/sanctuary/leave", outdated, "POST")

    client = output / "client-v2"
    shutil.copytree(package, client)
    manifest_target = client / "content/cantos/canto_01/manifest.json"
    shutil.copyfile(manifest_path, manifest_target)
    assert (client / "luna-dust.pck").read_bytes() == (package / "luna-dust.pck").read_bytes()
    captures = output / "matching-client"
    captures.mkdir()
    traces = play(loop, client, captures, True, mode="coop", scenario=SCENARIO["scenario_id"], risk_light=5)
    for role in ("host", "guest"):
        assert "CANTO PACK RISK 5" in (captures / role / "game.log").read_text(encoding="utf-8")
        assert traces[role][-1]["settlement"]["ending"] == "full_extraction"
    matched = int(traces["host"][0]["expedition"])
    assert matched == int(traces["guest"][0]["expedition"])
    assert loop.sql(f"SELECT pinned_inputs->'modifier'->>'light_decay_per_move' FROM coop_expeditions WHERE id={matched}") == "5"
    print("PASS stale v1 rejected, both matching v2 Windows clients display risk 5 and extract on the new Ruins modifier", flush=True)
    return {"old_version": 1, "new_version": 2, "pre_bump_run": expedition, "new_run": matched,
            "old_light_decay": 4, "new_light_decay": 5, "resumed_both_accounts": True,
            "old_client_code": rejected["code"], "client_binary_unchanged": True}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("package", type=Path)
    parser.add_argument("--output", required=True, type=Path)
    args = parser.parse_args()
    package, output = args.package.resolve(), args.output.resolve()
    output.mkdir(parents=True, exist_ok=False)
    pack = output / "canto-server"
    shutil.copytree(Path("content/cantos/canto_01"), pack)
    with socket.socket() as port:
        port.bind(("127.0.0.1", 0))
        os.environ["LUNA_STAGING_PORT"] = str(port.getsockname()[1])
    os.environ["LUNA_DB_PASSWORD"] = secrets.token_urlsafe(24)
    os.environ["LUNA_JWT_SECRET"] = base64.b64encode(secrets.token_bytes(32)).decode()
    import validate_online_loop as loop

    override = output / "pack-compose.json"
    override.write_text(json.dumps({"services": {"service": {
        "environment": {"LUNA_COOP_FIXTURE_SEED": "417", "LUNA_COOP_FIXTURE_LAYOUT_VERSION": "4"},
        "volumes": [{"type": "bind", "source": str(pack), "target": "/app/content/cantos/canto_01", "read_only": True}],
    }}}), encoding="utf-8")
    loop.COMPOSE.extend(["-f", str(override)])
    try:
        subprocess.run(loop.COMPOSE + ["up", "-d", "--build"], check=True)
        report = run(loop, package, output, pack)
        (output / "summary.json").write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    finally:
        subprocess.run(loop.COMPOSE + ["down", "-v"], check=True)


if __name__ == "__main__":
    main()
