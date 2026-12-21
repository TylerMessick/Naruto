#!/usr/bin/env python3
"""Labelled montages of the smoke screenshots, one per group: hud, each element, and other.
Shots are named <nn>_<jutsu id>_<stage>.png by the smoke driver; the jutsu's category comes from its data file."""
import glob, json, os, subprocess, sys

HERE = os.path.dirname(os.path.abspath(__file__))
DATA = os.path.join(HERE, '..', 'src', 'main', 'resources', 'data', 'shinobipath', 'shinobipath', 'jutsu')


def categories():
    out = {}
    for f in glob.glob(os.path.join(DATA, '*.json')):
        try:
            d = json.load(open(f, encoding='utf-8')); out[d['id']] = d.get('category', 'none')
        except (OSError, ValueError, KeyError):
            pass
    return out


def group_of(name, cats):
    stem = os.path.splitext(name)[0]
    parts = stem.split('_', 1)
    rest = parts[1] if len(parts) > 1 else stem
    for jid in sorted(cats, key=len, reverse=True):
        if rest.startswith(jid):
            return cats[jid]
    if rest.startswith('model_') or stem.startswith('smoke_model_'):
        return 'models'
    if rest.startswith('gear_'):
        return 'gear'
    if rest.startswith(('leaf_', 'people', 'foes')):
        return 'world'
    return 'hud' if rest.startswith('hud') else 'other'


def montage(shots, out, sha):
    cats = categories(); groups = {}
    for f in sorted(glob.glob(os.path.join(shots, '*.png'))):
        groups.setdefault(group_of(os.path.basename(f), cats), []).append(f)
    for g, files in groups.items():
        args = []
        for f in files:
            args += ['-label', os.path.splitext(os.path.basename(f))[0], f]
        subprocess.run(['montage'] + args + ['-tile', '4x', '-geometry', '480x270+3+3', '-pointsize', '14',
                                             '-title', f'{g} {sha}', '-quality', '82', os.path.join(out, f'montage-{g}.jpg')], check=False)


if __name__ == '__main__':
    if len(sys.argv) >= 5 and sys.argv[1] == 'montage':
        montage(sys.argv[2], sys.argv[3], sys.argv[4])
