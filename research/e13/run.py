"""Exercise an ephemeral browser wallet and a loopback Java verifier."""
import argparse
import os
from pathlib import Path
import subprocess
import tempfile


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    default = Path(os.environ.get("ProgramFiles", "C:/Program Files"))
    parser.add_argument("--browser", default=str(default / "Google/Chrome/Application/chrome.exe"))
    args = parser.parse_args()
    root = Path(__file__).resolve().parent
    with tempfile.TemporaryDirectory() as temp:
        subprocess.run(["javac", "-d", temp, str(root / "WalletVerifier.java")], check=True)
        with subprocess.Popen(["java", "-cp", temp, "WalletVerifier", str(root / "wallet.html")],
                              stdout=subprocess.PIPE, text=True) as server:
            try:
                port = int(server.stdout.readline())
                subprocess.run(["node", str(root / "browser.cjs"), args.browser,
                                f"http://127.0.0.1:{port}"], check=True, timeout=45)
            finally:
                server.terminate()


if __name__ == "__main__":
    main()
