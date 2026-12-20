#!/usr/bin/env python3
"""CI gate for the client smoke scene: the client reaches the world and SMOKE OK, every jutsu in the data was cast
(the driver logs SMOKE FAIL for any it missed or that threw), no crash report, and no exception through shinobipath
code or ERROR from a shinobipath logger in the client log. Writes smoke-check.txt."""
import glob, json, os, re, sys

run = sys.argv[1]
problems = []
smoke = os.path.join(run, 'smoke.log')
latest = os.path.join(run, 'logs', 'latest.log')
text = open(smoke, encoding='utf-8', errors='replace').read() if os.path.exists(smoke) else ''
log = open(latest, encoding='utf-8', errors='replace').read() if os.path.exists(latest) else ''
if 'Loaded advancements' not in log and 'SMOKE in world' not in text:
    problems.append('client never got into the world (blocking screen?)')
if 'SMOKE OK' not in text:
    problems.append('smoke scene did not finish (no SMOKE OK)')
for line in text.splitlines():
    if 'SMOKE FAIL' in line:
        problems.append(line.strip())
lines = log.splitlines(); seen = set()
for i, line in enumerate(lines):
    if re.search(r'/ERROR\] \[com\.tylermessick\.shinobipath', line) or re.search(r'/ERROR\].*(loading|load) (recipe|loot|advancement|tag)[^:]*shinobipath:', line):
        problems.append('shinobipath error: ' + line.strip()[:240])
    if line.lstrip().startswith('at com.tylermessick.shinobipath.'):
        j = i
        while j > 0 and (lines[j].startswith('\t') or lines[j].lstrip().startswith(('at ', '...', 'Caused by', 'Suppressed'))):
            j -= 1
        if j not in seen:
            seen.add(j); problems.append('exception through shinobipath code: ' + lines[j].strip()[:200] + ' / ' + line.strip()[:160])
if os.path.isdir(os.path.join(run, 'crash-reports')) and os.listdir(os.path.join(run, 'crash-reports')):
    problems.append('crash report written')
shots = [f for f in os.listdir(os.path.join(run, 'screenshots'))] if os.path.isdir(os.path.join(run, 'screenshots')) else []
data = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'data', 'shinobipath', 'shinobipath', 'jutsu')
part = sys.argv[2] if len(sys.argv) > 2 else 'all'
ELEM = {'fire', 'wind', 'lightning', 'water', 'earth'}
ids = []
for f in glob.glob(os.path.join(data, '*.json')):
    try:
        d = json.load(open(f)); c = d.get('category', 'none')
        if part == 'all' or (part == 'other' and c not in ELEM and c not in ('rare', 'taijutsu')) or part == c: ids.append(d['id'])
    except Exception: pass
ok = set(re.findall(r'SMOKE cast ok (\S+)', text))
report = ['part: ' + part, 'screenshots: %d' % len(shots), 'jutsu cast: %d/%d' % (len(ok & set(ids)), len(ids))]
missing = sorted(set(ids) - ok)
if missing: report.append('not cast: ' + ', '.join(missing))
report += (['PROBLEMS:'] + problems) if problems else ['smoke OK']
open(os.path.join(run, 'smoke-check.txt'), 'w').write('\n'.join(report) + '\n')
print('\n'.join(report))
# make the cause readable from the job log itself
cr = os.path.join(run, 'crash-reports')
if os.path.isdir(cr):
    for f in sorted(os.listdir(cr))[:2]:
        print('==== crash report ' + f)
        print(''.join(open(os.path.join(cr, f), encoding='utf-8', errors='replace').readlines()[:90]))
if problems and text:
    print('==== smoke.log tail')
    print('\n'.join(text.splitlines()[-30:]))
if problems and log:
    print('==== latest.log tail')
    print('\n'.join(log.splitlines()[-80:]))

# effect cost per jutsu (1.2.0): the ten heaviest by blocks asked for in one frame, and any that hit the block budget
perf = re.findall(r'SMOKE perf (\S+) boxes=(\d+) wanted=(\d+) avg_ms=([\d.]+) max_ms=([\d.]+)', text)
if perf:
    rows = sorted(perf, key=lambda r: -int(r[2]))
    out = ['effect cost (heaviest frame): name blocks_drawn blocks_wanted avg_ms max_ms'] + [' '.join(r) for r in rows]
    open(os.path.join(run, 'smoke-perf.txt'), 'w').write('\n'.join(out) + '\n')
    print('==== heaviest effects'); print('\n'.join(out[:11]))
sys.exit(1 if problems else 0)
