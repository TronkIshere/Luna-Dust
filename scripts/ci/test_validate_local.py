import os
import sys
import unittest
from unittest import mock

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import validate_local  # noqa: E402


class RunTest(unittest.TestCase):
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


if __name__ == '__main__':
    unittest.main()
