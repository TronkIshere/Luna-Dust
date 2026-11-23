"""Run the four SPL Token operations against an isolated Agave validator."""
import argparse
import json
from pathlib import Path
import socket
import subprocess
import tempfile
import time
from urllib.request import Request, urlopen


def command(*args):
    result = subprocess.run([str(arg) for arg in args], capture_output=True, text=True, timeout=45)
    if result.returncode:
        raise RuntimeError(result.stderr + result.stdout)
    return result.stdout.strip()


def free_port():
    with socket.socket() as listener:
        listener.bind(("127.0.0.1", 0))
        return listener.getsockname()[1]


def rpc(url, method, *params):
    data = json.dumps(dict(jsonrpc="2.0", id=1, method=method, params=params)).encode()
    request = Request(url, data, {"Content-Type": "application/json"})
    with urlopen(request, timeout=2) as response:
        payload = json.load(response)
    if "error" in payload:
        raise RuntimeError(payload["error"])
    return payload["result"]


def signature_from(value):
    if isinstance(value, dict):
        if isinstance(value.get("signature"), str):
            return value["signature"]
        for item in value.values():
            signature = signature_from(item)
            if signature:
                return signature
    return None


def observe(url, signature):
    levels = []
    deadline = time.monotonic() + 45
    while time.monotonic() < deadline:
        result = rpc(url, "getSignatureStatuses", [signature])["value"][0]
        if result is not None:
            if result["err"] is not None:
                raise RuntimeError(result["err"])
            level = result["confirmationStatus"]
            if level not in levels:
                levels.append(level)
            if level == "finalized":
                return levels
        time.sleep(0.1)
    raise TimeoutError(f"Finalization not observed: {signature}")


def experiment(bin_dir, scratch, url, java_classpath):
    solana = bin_dir / "solana"
    token = bin_dir / "spl-token"
    keygen = bin_dir / "solana-keygen"
    for executable in (solana, token):
        print(command(executable, "--version"), flush=True)
    payer, mint, recipient = [scratch / f"{name}.json" for name in ("payer", "mint", "recipient")]
    for identity in (payer, mint, recipient):
        command(keygen, "new", "--no-bip39-passphrase", "--silent", "--outfile", identity)
    mint_id = command(keygen, "pubkey", mint)
    recipient_id = command(keygen, "pubkey", recipient)
    payer_id = command(keygen, "pubkey", payer)
    config = scratch / "client.yml"
    config.write_text(f"json_rpc_url: {url}\nwebsocket_url: ''\n"
                      f"keypair_path: {payer}\ncommitment: processed\n")
    command(solana, "--config", config, "airdrop", 10, payer_id)

    def spl(*args):
        return json.loads(command(token, "--config", config, "--output", "json", *args))

    def measured(name, *args):
        signature = signature_from(spl(*args))
        if signature is None:
            raise RuntimeError(f"No signature for {name}")
        levels = observe(url, signature)
        print(f"{name}: {signature} | {' -> '.join(levels)}", flush=True)

    measured("create mint", "create-token", "--decimals", 0, mint)
    setup = signature_from(spl("create-account", mint_id))
    if setup is None:
        raise RuntimeError("No signature for source account setup")
    observe(url, setup)
    measured("mint", "mint", mint_id, 10)
    measured("transfer", "transfer", mint_id, 4, recipient_id,
             "--fund-recipient", "--allow-unfunded-recipient")
    accounts = rpc(url, "getTokenAccountsByOwner", recipient_id, {"mint": mint_id},
                   {"encoding": "jsonParsed", "commitment": "finalized"})["value"]
    if len(accounts) != 1:
        raise RuntimeError(f"Expected one recipient token account, got {len(accounts)}")
    recipient_account = accounts[0]["pubkey"]
    measured("burn", "burn", recipient_account, 1, "--owner", recipient, "--fee-payer", payer)
    supply = rpc(url, "getTokenSupply", mint_id, {"commitment": "finalized"})["value"]["amount"]
    balance = rpc(url, "getTokenAccountBalance", recipient_account,
                  {"commitment": "finalized"})["value"]["amount"]
    if (supply, balance) != ("9", "3"):
        raise RuntimeError(f"Unexpected ledger state: supply={supply}, recipient={balance}")
    print("4/4 operations finalized, supply=9, recipient balance=3", flush=True)
    if java_classpath:
        java_experiment(keygen, payer, scratch, url, java_classpath)


def java_experiment(keygen, payer, scratch, url, classpath):
    mint, source, recipient = [scratch / f"java-{name}.json" for name in ("mint", "source", "recipient")]
    for identity in (mint, source, recipient):
        command(keygen, "new", "--no-bip39-passphrase", "--silent", "--outfile", identity)
    probe = Path(__file__).with_name("SolanajProbe.java").resolve()
    for operation in ("create", "mint", "transfer", "burn"):
        signature = command("java", "-cp", classpath, probe, url, operation, payer, mint, source, recipient)
        levels = observe(url, signature)
        print(f"solanaj {operation}: {signature} | {' -> '.join(levels)}", flush=True)
    mint_id = command(keygen, "pubkey", mint)
    recipient_id = command(keygen, "pubkey", recipient)
    supply = rpc(url, "getTokenSupply", mint_id, {"commitment": "finalized"})["value"]["amount"]
    balance = rpc(url, "getTokenAccountBalance", recipient_id,
                  {"commitment": "finalized"})["value"]["amount"]
    if (supply, balance) != ("9", "3"):
        raise RuntimeError(f"Unexpected Java ledger state: supply={supply}, recipient={balance}")
    print("solanaj: 4/4 operations finalized, supply=9, recipient balance=3", flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--bin", required=True, type=Path)
    parser.add_argument("--java-classpath", help="Optional solanaj and dependency JARs")
    args = parser.parse_args()
    bin_dir = args.bin.resolve()
    port = free_port()
    url = f"http://127.0.0.1:{port}"
    with tempfile.TemporaryDirectory(prefix="luna-e14-") as folder:
        scratch = Path(folder)
        with (scratch / "validator.log").open("w+") as log:
            process = subprocess.Popen(
                [str(bin_dir / "solana-test-validator"), "--ledger", str(scratch / "ledger"),
                 "--bind-address", "127.0.0.1", "--rpc-port", str(port),
                 "--faucet-port", str(free_port())], stdout=log, stderr=subprocess.STDOUT)
            try:
                deadline = time.monotonic() + 75
                while time.monotonic() < deadline and process.poll() is None:
                    try:
                        if rpc(url, "getHealth") == "ok":
                            break
                    except (OSError, RuntimeError):
                        time.sleep(0.25)
                else:
                    raise RuntimeError("Local validator did not become healthy")
                experiment(bin_dir, scratch, url, args.java_classpath)
            except Exception:
                log.seek(0)
                print(log.read()[-4000:])
                raise
            finally:
                if process.poll() is None:
                    process.terminate()
                    try:
                        process.wait(timeout=10)
                    except subprocess.TimeoutExpired:
                        process.kill()
                        process.wait()


if __name__ == "__main__":
    main()
