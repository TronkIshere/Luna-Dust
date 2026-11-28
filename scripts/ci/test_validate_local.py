import io
import os
import sys
import unittest
from unittest import mock

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import validate_local  # noqa: E402


class RunTest(unittest.TestCase):
    def test_import_retries_after_cold_theme_load_failure(self):
        command = ['godot', '--import']
        first = mock.Mock(returncode=1, stdout='ERROR: Error loading custom project theme')
        for second_code, expected in ((0, True), (1, False)):
            second = mock.Mock(returncode=second_code, stdout='')
            with self.subTest(second_code=second_code), \
                    mock.patch('builtins.print'), \
                    mock.patch.object(validate_local.subprocess, 'run', side_effect=[first, second]) as run:
                self.assertEqual(validate_local.godot_command(command, retry_import_theme=True), expected)
                self.assertEqual(run.call_count, 2)

    def test_all_steps_pass(self):
        with mock.patch('builtins.print'):
            self.assertEqual(validate_local.run([('a', lambda: True), ('b', lambda: True)]), 0)

    def test_any_failing_step_fails_and_later_steps_still_run(self):
        ran = []
        steps = [('a', lambda: False), ('b', lambda: ran.append('b') or True)]
        with mock.patch('builtins.print'):
            self.assertEqual(validate_local.run(steps), 1)
        self.assertEqual(ran, ['b'])

    def test_step_that_cannot_start_counts_as_failure(self):
        def boom():
            raise FileNotFoundError('javac')
        with mock.patch('builtins.print'):
            self.assertEqual(validate_local.run([('java', boom)]), 1)

    def test_missing_godot_fails_instead_of_skipping(self):
        with mock.patch.object(validate_local, 'find_godot', return_value=None), mock.patch('builtins.print'):
            self.assertFalse(validate_local.godot_step())

    def test_defer_godot_reports_missing_godot_as_blocked(self):
        with mock.patch.object(validate_local, 'find_godot', return_value=None),                 mock.patch.object(sys, 'argv', ['validate_local.py', '--defer-godot']), mock.patch('builtins.print'):
            self.assertEqual(validate_local.godot_step(), validate_local.BLOCKED)

    def test_blocked_step_exits_zero_but_a_failure_still_exits_one(self):
        blocked = ('godot', lambda: validate_local.BLOCKED)
        with mock.patch('builtins.print'):
            self.assertEqual(validate_local.run([('a', lambda: True), blocked]), 0)
            self.assertEqual(validate_local.run([('a', lambda: False), blocked]), 1)


class BackendStepTest(unittest.TestCase):
    def run_step(self, health_body, build_ok=True):
        commands = []
        response = mock.MagicMock(status=200)
        response.__enter__.return_value = response  # like http.client.HTTPResponse
        response.read.return_value = health_body.encode()

        def sh(cmd):
            commands.append(cmd)
            return build_ok or 'verify' not in cmd
        with mock.patch.object(validate_local, 'sh', side_effect=sh), \
                mock.patch.object(validate_local.urllib.request, 'urlopen', return_value=response), \
                mock.patch.object(validate_local, 'remote_session_test', return_value=True), \
                mock.patch('builtins.print'):
            return validate_local.backend_step(), commands

    def test_healthy_staging_passes_and_is_torn_down(self):
        ok, commands = self.run_step('{"status":"UP","groups":["liveness","readiness"]}')
        self.assertTrue(ok)
        self.assertEqual(commands[-1][-2:], ['down', '-v'])

    def test_unhealthy_staging_fails_and_is_still_torn_down(self):
        ok, commands = self.run_step('{"status":"DOWN"}')
        self.assertFalse(ok)
        self.assertEqual(commands[-1][-2:], ['down', '-v'])

    def test_503_health_fails_at_once_and_is_torn_down(self):
        error = validate_local.urllib.error.HTTPError('u', 503, 'down', {}, io.BytesIO(b'{"status":"DOWN"}'))
        commands = []
        with mock.patch.object(validate_local, 'sh', side_effect=lambda cmd: commands.append(cmd) or True), \
                mock.patch.object(validate_local.urllib.request, 'urlopen', side_effect=error), \
                mock.patch('builtins.print'):
            self.assertFalse(validate_local.backend_step())
        self.assertEqual(commands[-1][-2:], ['down', '-v'])

    def test_failed_build_never_starts_staging(self):
        ok, commands = self.run_step('{"status":"UP"}', build_ok=False)
        self.assertFalse(ok)
        self.assertEqual(len(commands), 1)


if __name__ == '__main__':
    unittest.main()
