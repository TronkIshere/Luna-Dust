"""Launch the loopback Java server and run the Godot HTTP client tests."""
import argparse
from pathlib import Path
import subprocess
import tempfile


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--godot", required=True)
    args = parser.parse_args()
    root = Path(__file__).resolve().parent
    with tempfile.TemporaryDirectory() as classes:
        subprocess.run(["javac", "-d", classes, str(root / "SpikeServer.java")], check=True)
        with subprocess.Popen(["java", "-cp", classes, "SpikeServer"], stdout=subprocess.PIPE,
                              text=True) as server:
            try:
                port = int(server.stdout.readline())
                subprocess.run([args.godot, "--headless", "--path", str(root), "--script",
                                "client.gd", "--", str(port)], check=True, timeout=150)
            finally:
                server.terminate()


if __name__ == "__main__":
    main()
