"""Runs the P14 UX-01 wallet/custody JavaScript tests (node --test) from the Python CI suite."""
import shutil
import subprocess
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
TESTS = ROOT / "server" / "service" / "src" / "test" / "js"


class CustodyJavaScript(unittest.TestCase):
    @unittest.skipUnless(shutil.which("node"), "node is not installed")
    def test_custody_core(self):
        files = sorted(str(p) for p in TESTS.glob("*.test.mjs"))
        self.assertTrue(files, "no JavaScript tests found")
        result = subprocess.run(["node", "--test", *files], capture_output=True, text=True)
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)


if __name__ == "__main__":
    unittest.main()
