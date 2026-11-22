# E-08 deterministic replay (disposable prototype)

- Reuses the E-07 rules on this branch (`prototypes/e07`): per-command seeded xorshift32, FNV-1a state hash (`prototypes/e07/shared/SPEC.md`). No rules code was changed.
- `golden_hash.txt` (`6d22c951`) was committed in `f90ced6` before the matrix ran. It equals the replay hash recorded in E-07.
- `python run_e08.py` with `E07_BUILD` pointing at the E-07 packaged exports (`python ../e07/run_e07.py build package`). Needs WSL Ubuntu-24.04 with Temurin 25 at `~/e07_tools/jdk-25.0.5.1+2` and `openjdk-25-jdk-headless` (Ubuntu build).
- Output: `results/e08_run.txt`, `results/e08_results.json`, `results/e08_negative_controls.txt`.
