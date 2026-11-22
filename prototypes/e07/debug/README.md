# E-07 debuggability session (criterion: step through the same seeded failing case)

- Bug: crit rounding up, `(dmg*3+1)/2` instead of `dmg*3/2`, applied to copies of A's `a/java/E07Rules.java:101` and B's `b/godot/rules.gd` crit line, outside the repository.
- Failing case: vector `v0000` (event 50 `hit:e2:p1:5:1`, expected `hit:e2:p1:4:1`).
- `e07_jdb.py` drives `jdb` with a line breakpoint and inspects `crit`/`dmg` at each hit. `e07_gddbg.py` drives Godot's command-line debugger (`-d`) from a `breakpoint` statement and uses `p`, `n`, `bt`.
- Output: `../results/e07_debug_session.txt`.
