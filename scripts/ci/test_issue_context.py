import argparse
import contextlib
import io
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / 'planning'))
import issue_context


class IssueContextScopeTest(unittest.TestCase):
    def setUp(self):
        self.directory = tempfile.TemporaryDirectory()
        self.addCleanup(self.directory.cleanup)
        root = Path(self.directory.name)
        self.output = io.StringIO()
        sections = [f'## {section}' for section in issue_context.SECTIONS]
        sections[0] += '\n\n| Title | Selected issue |'
        sections[8] += '\n\n| 1 | Localized title |'
        sections[12] += '\n\n- **Status:** IN PROGRESS'
        (root / 'ISSUE-0343.md').write_text(
            'issue: 343\n\n' + '\n\n'.join(sections) + '\n', encoding='utf-8')
        (root / 'ISSUE-0197.md').write_text('missing marker\n', encoding='utf-8')
        (root / 'ISSUE-0340.md').write_text('issue: 340\n', encoding='utf-8')
        (root / 'INDEX.md').write_text('| [#343]\n| [#340]\n', encoding='utf-8')
        self.issues = {
            343: dict(title='Selected issue', body='docs/planning/issue-context/ISSUE-0343.md',
                      native=[], body_blocked=[], ac=['Localized title'], state='OPEN', phase='BUG', plan=''),
            209: dict(native=[231]),
            231: dict(native=[209]),
        }
        for key, value in [('CTX_DIR', str(root)), ('load_parsed', lambda _: self.issues),
                           ('md_links', lambda: ([], 0))]:
            mock = patch.object(issue_context, key, value)
            mock.start()
            self.addCleanup(mock.stop)

    def run_check(self, issue=None):
        with contextlib.redirect_stdout(self.output):
            result = issue_context.cmd_check(argparse.Namespace(issue=issue, offline=False, repo='example'))
        return result, self.output.getvalue()

    def test_single_issue_excludes_unrelated_document_errors_and_cycles(self):
        result, output = self.run_check(343)
        self.assertEqual(result, 0, output)

    def test_full_audit_reports_unrelated_errors_and_cycles(self):
        result, output = self.run_check()
        self.assertEqual(result, 1)
        self.assertIn('ISSUE-0197.md: missing "issue:" marker', output)
        self.assertIn('#209: GitHub issue has no context document', output)
        self.assertIn('references issue #340', output)
        self.assertIn('dependency cycle: 209 -> 231 -> 209', output)

    def test_single_issue_still_requires_a_github_issue(self):
        result, output = self.run_check(340)
        self.assertEqual(result, 1)
        self.assertIn('references issue #340', output)

    def test_single_issue_still_requires_its_context(self):
        self.issues[344] = dict(native=[])
        result, output = self.run_check(344)
        self.assertEqual(result, 1)
        self.assertIn('#344: no context document', output)

    def test_single_issue_reports_github_lookup_failure(self):
        with patch.object(issue_context, 'load_parsed', side_effect=RuntimeError('network unavailable')):
            result, output = self.run_check(343)
        self.assertEqual(result, 1)
        self.assertIn('GitHub unavailable, online checks NOT run: network unavailable', output)

    def test_single_issue_still_checks_direct_prerequisites(self):
        self.issues[343]['native'] = [209]
        result, output = self.run_check(343)
        self.assertEqual(result, 1)
        self.assertIn('direct prerequisite #209 missing from §D', output)

    def test_single_issue_reports_cycles_in_reachable_prerequisites(self):
        self.issues[343]['native'] = [209]
        result, output = self.run_check(343)
        self.assertEqual(result, 1)
        self.assertIn('dependency cycle: 343 -> 209 -> 231 -> 209', output)

    def test_single_issue_reports_missing_transitive_prerequisites(self):
        self.issues[343]['native'] = [209]
        self.issues[209]['native'] = [999]
        result, output = self.run_check(343)
        self.assertEqual(result, 1)
        self.assertIn('#209: native prerequisite #999 does not exist', output)
