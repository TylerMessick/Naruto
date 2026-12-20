#!/usr/bin/env python3
"""Downloads the companion mods Tyler's SLR pack pairs with Shinobi Path (NeoForge 1.21.1) into a mods folder, with their
required dependencies, so the CI client smoke runs with all of them loaded. Pinned by Modrinth version id; prints what it
fetched so the job log records the exact versions tested."""
import json, os, sys, urllib.request

PINNED = {
    'sodium': 'npJ9iftz',
    'modernfix': 'bxqTIGhS',
    'ferrite-core': 'x7kQWVju',
    'shoulder-surfing-reloaded': '3WHToFgZ',
    'waystones': 'EpHwPiaA',
    'balm': 'b9HO7oBA',
    'xaeros-minimap': 'irjR7dHk',
    'xaeros-world-map': 'SnQ4SoDe',
    'jei': 'Eynzc0hl',
    # newest NeoForge 1.21.1 release at run time (version id printed below; tested: Curios 9.6.1, Sophisticated Backpacks 3.26.27)
    'curios': '8lywiRts',
    'sophisticated-backpacks': 'vhkbiwCN',
}
API = 'https://api.modrinth.com/v2'


def get(url):
    req = urllib.request.Request(url, headers={'User-Agent': 'shinobipath-ci'})
    with urllib.request.urlopen(req, timeout=60) as r:
        return json.load(r)


def latest(project):
    vs = get(f'{API}/project/{project}/version?loaders=%5B%22neoforge%22%5D&game_versions=%5B%221.21.1%22%5D')
    rel = [v for v in vs if v['version_type'] == 'release'] or vs
    return rel[0]['id'] if rel else None


def main(out):
    os.makedirs(out, exist_ok=True)
    todo, seen = [v or latest(k) for k, v in PINNED.items()], set()
    todo = [v for v in todo if v]
    while todo:
        vid = todo.pop(0)
        if vid in seen:
            continue
        seen.add(vid)
        v = get(f'{API}/version/{vid}')
        f = next(x for x in v['files'] if x['primary']) if any(x['primary'] for x in v['files']) else v['files'][0]
        urllib.request.urlretrieve(f['url'], os.path.join(out, f['filename']))
        print(f"fetched project {v['project_id']} version {v['id']} {v['version_number']} -> {f['filename']}")
        for d in v['dependencies']:
            if d['dependency_type'] != 'required':
                continue
            dep = d.get('version_id') or latest(d['project_id'])
            if dep and dep not in seen:
                todo.append(dep)


if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else 'run-smoke/mods')
