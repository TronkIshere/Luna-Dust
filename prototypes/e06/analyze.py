"""E-06 frame-time analysis, RESEARCH_AND_REFERENCE_PLAN §5.0 method.

Drops the first 10 s (warm-up); average fps = frames / seconds; 1 % low = 1 / 99th-percentile frame time.
Usage: python analyze.py <bench.csv[.gz]> [...]
"""
import gzip
import math
import sys

WARMUP_S = 10.0


def p99(values):
    s = sorted(values)
    return s[max(0, math.ceil(0.99 * len(s)) - 1)]  # nearest-rank percentile


def analyze(lines):
    header = next((l[2:].strip() for l in lines if l.startswith('#')), '')
    rows = [l.split(',') for l in lines if l and l[0].isdigit()]
    ms = [float(r[1]) for r in rows if float(r[0]) >= WARMUP_S]
    secs = sum(ms) / 1000.0
    by_state = {}
    for r in rows:
        if float(r[0]) >= WARMUP_S:
            by_state.setdefault(r[2].strip(), []).append(float(r[1]))
    return {
        'header': header,
        'frames': len(ms),
        'seconds': secs,
        'avg_fps': len(ms) / secs,
        'p99_ms': p99(ms),
        'low1_fps': 1000.0 / p99(ms),
        'max_ms': max(ms),
        'state_avg_fps': {k: len(v) / (sum(v) / 1000.0) for k, v in by_state.items()},
    }


# self-check: 1000 frames of 10 ms after warm-up, 10 of them 40 ms -> avg ~97 fps, p99 = 10 ms
_t = ['# test', 't_s,frame_ms,state'] + ['5.0,99.0,dim'] + [f'{10 + i / 100:.2f},{40.0 if i % 100 == 0 else 10.0},dim' for i in range(1000)]
_r = analyze(_t)
assert _r['frames'] == 1000 and abs(_r['avg_fps'] - 1000 / 10.3) < 1e-6 and _r['p99_ms'] == 10.0, _r

if __name__ == '__main__':
    for path in sys.argv[1:]:
        with (gzip.open if path.endswith('.gz') else open)(path, 'rt', encoding='utf-8') as f:
            r = analyze(f.read().splitlines())
        states = ' '.join(f'{k}={v:.1f}' for k, v in r['state_avg_fps'].items())
        print(f"{path}\n  {r['header']}\n  frames={r['frames']} seconds={r['seconds']:.2f} avg_fps={r['avg_fps']:.1f} "
              f"p99_ms={r['p99_ms']:.3f} 1%low_fps={r['low1_fps']:.1f} max_ms={r['max_ms']:.2f}\n  per-state avg fps: {states}")
