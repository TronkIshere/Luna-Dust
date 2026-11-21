import os
import sys
import tempfile
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import check_links  # noqa: E402


def write(root, rel, text):
    path = os.path.join(root, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        f.write(text)


class CheckLinksTest(unittest.TestCase):
    def run_on(self, files):
        with tempfile.TemporaryDirectory() as root:
            for rel, text in files.items():
                write(root, rel, text)
            return check_links.check(root)

    def test_valid_file_and_anchor_links_pass(self):
        _, links, broken = self.run_on({
            'README.md': '[a](docs/a.md#p0--alignment-and-environment) [b](docs/a.md#scope-1) [dir](docs/)',
            'docs/a.md': '# P0 — Alignment and Environment\n## Scope\n## Scope\n',
        })
        self.assertEqual(links, 3)
        self.assertEqual(broken, [])

    def test_missing_file_is_reported(self):
        _, _, broken = self.run_on({'README.md': '[x](docs/missing.md)'})
        self.assertEqual(len(broken), 1)
        self.assertIn('missing file', broken[0])

    def test_missing_anchor_is_reported(self):
        _, _, broken = self.run_on({'README.md': '[x](docs/a.md#nope)', 'docs/a.md': '# Title\n'})
        self.assertEqual(len(broken), 1)
        self.assertIn('missing anchor', broken[0])

    def test_links_in_code_and_external_links_are_ignored(self):
        _, links, broken = self.run_on({
            'README.md': '`[x](missing.md)`\n```\n[y](missing.md)\n```\n[z](https://example.com/missing.md)',
        })
        self.assertEqual((links, broken), (0, []))

    def test_github_directory_is_scanned(self):
        _, _, broken = self.run_on({'.github/pull_request_template.md': '[x](../nope.md)'})
        self.assertEqual(len(broken), 1)


if __name__ == '__main__':
    unittest.main()
