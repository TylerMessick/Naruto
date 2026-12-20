#!/usr/bin/env python3
"""Data checks run in CI before the build: every jutsu and rare-ability JSON parses and has the fields its codec needs,
names an executor that Java registers, signs that have clips, an animation clip that exists, English names, and icons."""
import glob, json, os, re, sys

R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
RES = os.path.join(R, 'src', 'main', 'resources')
JAVA = os.path.join(R, 'src', 'main', 'java')
problems = []
lang = json.load(open(os.path.join(RES, 'assets', 'shinobipath', 'lang', 'en_us.json')))
clips = json.load(open(os.path.join(RES, 'assets', 'shinobipath', 'animmodels', 'clips.json')))
signs = json.load(open(os.path.join(RES, 'assets', 'shinobipath', 'animations', 'hand_sign.animation.json')))['animations']
java = ''.join(open(f, encoding='utf-8').read() for f in glob.glob(os.path.join(JAVA, '**', '*.java'), recursive=True))
executors = set(re.findall(r'Executors\.register\("([a-z0-9_]+)"', java))
m = re.search(r'Set<String> NAMES = Set\.of\((.*?)\);', java, re.S)
placeholders = set(re.findall(r'"([a-z_]+)"', m.group(1))) - executors if m else set()
executors |= placeholders
RANKS = {'academy', 'genin', 'chunin', 'jonin', 'anbu', 'sannin', 'kage'}
CATS = {'fire', 'wind', 'lightning', 'water', 'earth', 'none', 'rare', 'taijutsu', 'medical', 'genjutsu', 'bijuu', 'mangekyo', 'sage'}
INPUTS = {'instant', 'charge', 'channel', 'placed', 'toggle'}
ids = set()
for f in sorted(glob.glob(os.path.join(RES, 'data', 'shinobipath', 'shinobipath', 'jutsu', '*.json'))):
    d = json.load(open(f)); jid = d.get('id'); n = os.path.basename(f)
    if jid + '.json' != n: problems.append(f'{n}: id {jid} does not match file name')
    ids.add(jid)
    for k in ('category', 'rank', 'input', 'cooldown_t', 'executor', 'anim'):
        if k not in d: problems.append(f'{jid}: missing {k}')
    if d.get('category') not in CATS: problems.append(f'{jid}: bad category {d.get("category")}')
    if d.get('rank') not in RANKS: problems.append(f'{jid}: bad rank {d.get("rank")}')
    if d.get('input') not in INPUTS: problems.append(f'{jid}: bad input {d.get("input")}')
    if d.get('executor') not in executors: problems.append(f'{jid}: executor {d.get("executor")} is not registered in Java')
    for s in d.get('signs', []):
        if 'sign_' + s not in signs: problems.append(f'{jid}: sign {s} has no hand-sign clip')
    for k in ('cast', 'hold'):
        c = d.get('anim', {}).get(k)
        if c and c not in clips: problems.append(f'{jid}: anim {k} clip {c} not in clips.json')
    for k in ('jutsu.shinobipath.' + jid, 'jutsu.shinobipath.' + jid + '.desc'):
        if k not in lang: problems.append(f'{jid}: no English text for {k}')
    if not os.path.exists(os.path.join(RES, 'assets', 'shinobipath', 'textures', 'gui', 'jutsu', jid + '.png')):
        problems.append(f'{jid}: no icon textures/gui/jutsu/{jid}.png')
for f in glob.glob(os.path.join(RES, 'data', 'shinobipath', 'shinobipath', 'rare_ability', '*.json')):
    d = json.load(open(f))
    for st in d['stages']:
        for j in st['jutsu']:
            if j not in ids: problems.append(f'{d["id"]}: stage jutsu {j} has no jutsu file')
    if 'rare.shinobipath.' + d['id'] not in lang: problems.append(f'{d["id"]}: no English name')
for s in signs:
    if not os.path.exists(os.path.join(RES, 'assets', 'shinobipath', 'textures', 'gui', 'sign', s[5:] + '.png')):
        problems.append(f'sign {s[5:]}: no icon textures/gui/sign/{s[5:]}.png')
names = {}
for jid in ids:
    n = lang.get('jutsu.shinobipath.' + jid)
    if n in names: problems.append(f'{jid}: same English name as {names[n]} ({n})')
    names[n] = jid
print(f'{len(ids)} jutsu, {len(executors)} executors ({len(placeholders)} still placeholders: {sorted(placeholders)})')
for p in problems: print('PROBLEM', p)
sys.exit(1 if problems else 0)
