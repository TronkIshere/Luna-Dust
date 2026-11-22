# Drives jdb interactively: stop at the crit line, inspect each hit, stop at the first crit.
import subprocess, sys, time, threading, queue, re
J, cp, content, one, out = sys.argv[1:6]
p = subprocess.Popen([J, '-classpath', cp, 'E07Cli', 'vectors', content, one, out],
                     stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, bufsize=0)
q = queue.Queue()
threading.Thread(target=lambda: [q.put(c) for c in iter(lambda: p.stdout.read(1), '')], daemon=True).start()
buf = ''
def until(pat, t=20):
    global buf; end = time.time() + t
    while time.time() < end:
        try: buf += q.get(timeout=0.2)
        except queue.Empty: pass
        m = re.search(pat, buf)
        if m: s = buf[:m.end()]; buf = buf[m.end():]; return s
    raise SystemExit('timeout waiting for ' + pat + '\n' + buf[-500:])
def cmd(c, pat=r'main\[1\] '):
    p.stdin.write(c + '\n'); return until(pat)
until(r'> ')
cmd('stop at E07Rules:101', r'> ')
print(cmd('run').strip().splitlines()[-2])
hits = 0; crits = 0
while True:
    hits += 1
    r = cmd('print crit')
    if 'crit = true' in r:
        crits += 1
        before = int(re.search(r'dmg = (-?\d+)', cmd('print dmg')).group(1))
        cmd('next'); after = int(re.search(r'dmg = (-?\d+)', cmd('print dmg')).group(1))
        print(f'hit {hits} crit {crits}: dmg {before} -> {after} (expected x1.5 floor = {before*3//2})')
        if after != before * 3 // 2:
            print('MISMATCH at', cmd('where').strip().splitlines()[0]); break
    cmd('cont')
p.stdin.write('exit\n'); p.wait(timeout=20)
