"""Measure eight labelled first-playthrough machine sessions and query their real staging telemetry."""
import argparse
import base64
from concurrent.futures import ThreadPoolExecutor
import json
import os
from pathlib import Path
import secrets
import socket
import statistics
import subprocess
import time
import urllib.request

from validate_canto_integration import register

VERSIONS = {"contract": "v2", "rules": "p3", "content": "p3"}
FINISH = ("CANTO CAMPAIGN PASS 15 triggers, safe overworld, Ruins survey settled, "
          "4 extracted boss contracts, Sanctuary epilogue")


def session(loop, package, evidence, number):
    output = evidence / f"session-{number:02d}"
    output.mkdir()
    email, password, account = register(loop, f"qa-{number}")
    log = output / "game.log"
    environment = dict(os.environ, TEMP=str(output), TMP=str(output), APPDATA=str(output),
                       XDG_DATA_HOME=str(output), LUNADUST_TEST_SEED="11",
                       JDK_JAVA_OPTIONS="-Dlunadust.review.cantoLayout=4")
    environment.pop("LUNADUST_TEST_TRACE", None)
    args = [str(package / loop.BINARY), "--headless", "--max-fps", "60", "--log-file", str(log), "--",
            "--canto-campaign-test", "--qa-prologue-timed", f"--qa-guild-name=QA Chapter {number}",
            f"--guild-online={loop.URL}", f"--online-email={email}", f"--online-password={password}"]
    began = time.monotonic()
    duration = None
    try:
        with (output / "process.log").open("w", encoding="utf-8") as stdout:
            player = subprocess.run(args, cwd=package, env=environment, stdout=stdout, stderr=subprocess.STDOUT,
                                    timeout=1800)
        duration = round(time.monotonic() - began, 3)
        recording = log.read_text(encoding="utf-8")
        endings = recording.splitlines()
        complete = player.returncode == 0 and FINISH in recording and all(
            not line.startswith(("ERROR:", "SCRIPT ERROR:", "CANTO CAMPAIGN FAIL")) for line in endings)
        if complete:
            settlement_path, = output.rglob("settlements-v1.json")
            receipts = json.loads(settlement_path.read_text(encoding="utf-8"))["receipts"]
            complete = len(receipts) == 5 and all(row["result"]["ending"] == "full_extraction" for row in receipts)
        reason = "ending" if complete else "campaign or durable completion check failed"
    except subprocess.TimeoutExpired:
        duration = round(time.monotonic() - began, 3)
        complete, reason = False, "timeout"
    print(f"MACHINE {number:02d} {duration:.3f} seconds {reason}", flush=True)

    token = loop.post("/auth/login", {"email": email, "password": password})["accessToken"]
    run_id = f"qa-telemetry-{number}"
    headers = {"Authorization": f"Bearer {token}", "Content-Type": "application/json",
               "X-Content-Packs": "core=1,canto1=1"}

    def exchange(path, body):
        request = urllib.request.Request(loop.URL + path, json.dumps(body).encode(), method="POST", headers=headers)
        with urllib.request.urlopen(request, timeout=15) as response:
            return json.load(response)

    def command(seq, revision, action):
        key = f"{run_id}-{seq}"
        return exchange(f"/expeditions/{run_id}/commands", {"seq": seq, "command": {
            "type": "command_request", "request_id": key, "session_id": run_id, "versions": VERSIONS,
            "expected_revision": revision, "idempotency_key": key, "command": action,
        }})["view"]

    preview = exchange("/expeditions/queries", {"type": "query_request", "request_id": run_id,
                       "session_id": run_id, "versions": VERSIONS, "query": {"type": "get_sanctuary"}})["view"]
    assert preview["modifier"]["light_decay_per_move"] == 5
    first = command(1, 0, {"type": "start_run", "scenario_id": "expedition",
                           "party_roles": ["knight", "rogue", "barber_surgeon", "dustreader"]})
    moved = command(2, 1, {"type": "move", "exit_id": first["exits"][0]})
    assert first["light"] - moved["light"] == 5
    receipt = command(3, 2, {"type": "desperate_retreat"})
    assert receipt["ending"] == "desperate_retreat"
    return {"session": number, "machine": True, "seconds": duration, "completed": complete,
            "outcome": reason, "account": account, "online_light_decay": 5, "online_outcome": receipt["ending"]}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("package", type=Path)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    package, output = args.package.resolve(), args.output.resolve()
    output.mkdir(parents=True, exist_ok=False)

    with socket.socket() as port:
        port.bind(("127.0.0.1", 0))
        os.environ["LUNA_STAGING_PORT"] = str(port.getsockname()[1])
    os.environ["LUNA_DB_PASSWORD"] = secrets.token_urlsafe(24)
    os.environ["LUNA_JWT_SECRET"] = base64.b64encode(secrets.token_bytes(32)).decode()
    import validate_online_loop as loop

    loop.COMPOSE[loop.COMPOSE.index("-p") + 1] = "luna-dust-qa-" + secrets.token_hex(5)
    try:
        subprocess.run(loop.COMPOSE + ["up", "-d"], check=True)
        for _ in range(60):
            try:
                with urllib.request.urlopen(loop.URL + "/actuator/health", timeout=2):
                    break
            except OSError:
                time.sleep(1)
        else:
            raise RuntimeError("QA staging failed to start")
        email, password, _ = register(loop, "qa-admin")
        subprocess.run(loop.COMPOSE + ["run", "--rm", "--no-deps", "service",
                                       "--spring.main.web-application-type=none",
                                       f"--luna.admin.grant={email}"], check=True)
        token = loop.post("/auth/login", {"email": email, "password": password})["accessToken"]

        def admin(path, body):
            request = urllib.request.Request(loop.URL + path, json.dumps(body).encode(), method="POST",
                headers={"Authorization": f"Bearer {token}", "Content-Type": "application/json"})
            with urllib.request.urlopen(request, timeout=15):
                pass

        admin("/admin/packs/canto1/activate", {"version": 1})
        admin("/admin/world/regions/ruins/modifier", {"modifier": {"format": "world-modifier-v1",
              "id": "canto_ruins_qa", "revision": 1, "light_decay_per_move": 5}})
        with ThreadPoolExecutor(max_workers=8) as workers:
            rows = list(workers.map(lambda n: session(loop, package, output, n), range(1, 9)))
        times = [row["seconds"] for row in rows if row["completed"]]
        queries = Path("server/service/src/main/resources/telemetry/metrics.sql").read_text(encoding="utf-8")
        metrics = {name.strip(): loop.sql(body.replace(":since", "'-infinity'").replace(":until", "'infinity'"))
                   for name, body in (query.split("\n", 1) for query in queries.split("-- name: ")[1:])}
        counts = json.loads(loop.sql("""SELECT json_object_agg(event, n)::text FROM
            (SELECT event, count(*) AS n FROM telemetry_events GROUP BY event) AS grouped"""))
        summary = {"sessions": rows, "completed": len(times), "total": 8,
                   "median_seconds": statistics.median(times) if times else None,
                   "telemetry_scope": "online extension of the same cohort", "events": counts, "metrics": metrics}
        (output / "summary.json").write_text(json.dumps(summary, indent=2) + "\n", encoding="utf-8")
        assert metrics["active_players"] == metrics["expeditions"] == "8" and counts["expedition_outcome"] == 8
        assert len(times) >= 6, "Completion was under the 75% threshold"
        print(f"PASS {len(times)}/8 machine sessions; median {summary['median_seconds']:.3f} seconds; QA-01 telemetry from all eight accounts")
    finally:
        subprocess.run(loop.COMPOSE + ["down", "-v"], check=True)


if __name__ == "__main__":
    main()
