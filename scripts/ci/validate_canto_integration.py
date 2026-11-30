"""Record Sanctuary trade and the V4 co-op and bounty flows on one staging build."""

import argparse
import base64
import json
import os
from pathlib import Path
import secrets
import socket
import subprocess
import time
import urllib.request

from validate_bounty_pair import reconcile as reconcile_hunt
from validate_trade_pair import play, reconcile as reconcile_trade

RUINS = "canto1:root_mother"


def register(loop, role):
    email = f"p6-integration-{role}-{secrets.token_hex(6)}@example.test"
    password = secrets.token_urlsafe(20)
    account = int(loop.post("/auth/register", {"email": email, "password": password})["accountId"])
    return email, password, account


def leave_sanctuary(loop, players):
    for role in ("host", "guest"):
        email, password, _ = players[role]
        token = loop.post("/auth/login", {"email": email, "password": password})["accessToken"]
        request = urllib.request.Request(loop.URL + "/sanctuary/leave", method="POST", headers={
            "Authorization": f"Bearer {token}", "Idempotency-Key": secrets.token_hex(16),
        })
        with urllib.request.urlopen(request, timeout=10):
            pass


def record_flows(loop, package, output, record):
    def clients(name, players, **fixture):
        path = output / name
        path.mkdir()
        return play(loop, package, path, record, players=players, **fixture)

    company = {role: register(loop, role) for role in ("host", "guest", "issuer")}
    trades = reconcile_trade(loop.sql, clients("trade", company, mode="trade"))
    print("PASS two clients traded in Sanctuary and reconciled both ledger results", flush=True)
    leave_sanctuary(loop, company)

    expedition_actors = {role: register(loop, role) for role in ("host", "guest")}
    split = clients("cooperative", expedition_actors, mode="coop", scenario=RUINS, production=True)
    host, guest = split["host"], split["guest"]
    order = ["embarked", "v4-separate", "v4-regrouped", "v4-joint-boss", "v4-objective", "v4-extracted"]
    assert [event["step"] for event in host] == [event["step"] for event in guest] == order
    expedition = int(host[0]["expedition"])
    assert expedition == int(guest[0]["expedition"])
    assert host[1]["encounter"] and guest[1]["encounter"] and host[1]["encounter"] != guest[1]["encounter"]
    assert host[2]["room"] == guest[2]["room"] == "room-5"
    assert host[3]["encounter"] == guest[3]["encounter"] and host[3]["encounter"]
    assert host[-1]["settlement"]["ending"] == guest[-1]["settlement"]["ending"] == "full_extraction"
    assert loop.sql(f"SELECT count(*) FROM coop_company_settlements WHERE expedition_id={expedition}") == "2"
    print("PASS separate V4 encounters, regroup and shared Root-Mother, objective and extraction", flush=True)
    leave_sanctuary(loop, expedition_actors)

    # Use fresh companies for the intentional Last Breath and abandonment case.
    warning_actors = {role: register(loop, role) for role in ("host", "guest")}
    warning = clients("warning", warning_actors, mode="coop", scenario=RUINS, production=True, warning=True)
    host, guest = warning["host"], warning["guest"]
    assert [row["step"] for row in host] == [
        "embarked", "v4-joint-boss", "v4-bounty-warning", "v4-bounty-confirmed",
    ]
    assert [row["step"] for row in guest] == [
        "embarked", "v4-joint-boss", "v4-assistance-requested", "v4-abandoned-settled",
    ]
    assert host[-1]["settlement"]["ending"] == "partial_extraction"
    expedition = int(host[0]["expedition"])
    wanted = int(host[0]["account"])
    contract_id = loop.sql(f"""SELECT c.id FROM bounty_contracts c
        JOIN coop_events e ON e.expedition_id = c.expedition_id AND e.revision = c.extraction_revision
        WHERE c.expedition_id={expedition} AND c.wanted={wanted}
          AND e.event->'action'->>'bounty_confirmation' IS NOT NULL""")
    assert contract_id.isdigit()
    print(f"PASS recorded V4 assistance, visible warning, confirmed extraction and contract {contract_id}", flush=True)
    leave_sanctuary(loop, warning_actors)

    hunt = reconcile_hunt(loop, clients("hunt", {"host": register(loop, "hunter"), "guest": warning_actors["host"]},
                                       mode="bounty"))
    hunt["prior_incident"] = "recorded V4 early extraction"
    assert loop.sql(f"SELECT count(*) FROM bounty_payouts WHERE contract_id={int(contract_id)}") == "1"
    print("PASS hunt for the recorded V4 contract, one reward and zero ledger discrepancies", flush=True)
    return {"trade": trades, "cooperative": split, "warning": warning, "hunt": hunt, "contract": int(contract_id)}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("package", type=Path)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--record", action="store_true")
    args = parser.parse_args()
    output = args.output.resolve()
    output.mkdir(parents=True, exist_ok=False)
    with socket.socket() as port:
        port.bind(("127.0.0.1", 0))
        os.environ["LUNA_STAGING_PORT"] = str(port.getsockname()[1])
    os.environ["LUNA_DB_PASSWORD"] = secrets.token_urlsafe(24)
    os.environ["LUNA_JWT_SECRET"] = base64.b64encode(secrets.token_bytes(32)).decode()
    import validate_online_loop as loop

    override = output / "coop-compose.yml"
    override.write_text('services:\n  service:\n    environment:\n      LUNA_COOP_FIXTURE_SEED: "417"\n      LUNA_COOP_FIXTURE_LAYOUT_VERSION: "4"\n', encoding="utf-8")
    loop.COMPOSE.extend(["-f", str(override)])
    try:
        subprocess.run(loop.COMPOSE + ["up", "-d"], check=True)
        for _ in range(60):
            try:
                with urllib.request.urlopen(loop.URL + "/actuator/health", timeout=2):
                    break
            except OSError:
                time.sleep(1)
        else:
            raise RuntimeError("Canto integration staging did not become healthy")
        report = record_flows(loop, args.package.resolve(), output, args.record)
        (output / "summary.json").write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    finally:
        subprocess.run(loop.COMPOSE + ["down", "-v"], check=True)


if __name__ == "__main__":
    main()
