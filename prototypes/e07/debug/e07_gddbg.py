# Drives Godot's command-line debugger (-d): stop at each crit, compare dmg before/after the crit line.
import subprocess, sys, time, threading, queue, re
G, proj, one, out = sys.argv[1:5]
p = subprocess.Popen([G, '--headless', '-d', '--path', proj, '--', f'--vectors={one}', f'--out={out}'],
                     stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, bufsize=0)
q = queue.Queue()
threading.Thread(target=lambda: [q.put(c) for c in iter(lambda: p.stdout.read(1), '')], daemon=True).start()
buf = ''
def until(pat, t=30):
    global buf; end = time.time() + t
    while time.time() < end:
        try: buf += q.get(timeout=0.2)
        except queue.Empty:
            if p.poll() is not None: return None
        m = re.search(pat, buf)
        if m: s = buf[:m.end()]; buf = buf[m.end():]; return s
    raise SystemExit('timeout waiting for ' + pat + '\n' + buf[-800:])
P = r'debug> '
def cmd(c): p.stdin.write(c + '\n'); return until(P)
first = until(P)
print(first.strip().splitlines()[-3:])
crits = 0
while first is not None:
    crits += 1
    before = int(re.search(r'(-?[0-9]+)', cmd('p dmg')).group(1))
    cmd('n'); cmd('n'); after = int(re.search(r'(-?[0-9]+)', cmd('p dmg')).group(1))
    print(f'crit {crits}: dmg {before} -> {after} (expected x1.5 floor = {before*3//2})')
    if after != before * 3 // 2:
        print('MISMATCH; backtrace:'); print(cmd('bt').strip()[:400]); break
    p.stdin.write('c\n'); first = until(P)
p.kill()
