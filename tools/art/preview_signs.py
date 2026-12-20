#!/usr/bin/env python3
"""Contact sheet of the twelve hand signs (final pose), seen by the audience and from first person.
Usage: python3 tools/art/preview_signs.py out.png"""
import sys, os, math
import numpy as np
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(__file__))
import gen_hand_sign as G

def boxes_for(P):
    out = []
    for sd in ('l', 'r'):
        h = P[sd]; Rh = h['R']; pos = h['pos']; V = G.bone_values(P)
        parts = {name: (parent, np.array(pv, float), bx) for name, parent, pv, bx in G.hand_parts(sd)}
        def chain(name):
            c = []
            while name != 'hand_' + sd: c.append(name); name = parts[name][0]
            return c[::-1]
        for name, (parent, pv, bxs) in parts.items():
            for bx, uvk in bxs:
                corners = np.array([[x, y, z] for x in (bx['x0'], bx['x1']) for y in (bx['y0'], bx['y1']) for z in (bx['z0'], bx['z1'])], float)
                pts = corners.copy()
                for bn in reversed(chain(name)) if name != 'hand_' + sd else []:
                    piv = parts[bn][1]; R = G.euler_to_R(V[bn][0])
                    pts = (pts - piv) @ R.T + piv
                pts = pts @ Rh.T + pos
                out.append((pts, uvk))
    return out

FACES = [(0, 1, 3, 2), (4, 6, 7, 5), (0, 4, 5, 1), (2, 3, 7, 6), (0, 2, 6, 4), (1, 5, 7, 3)]
def render(P, view, size=200, scale=13):
    img = Image.new('RGB', (size, size), (32, 34, 40)); d = ImageDraw.Draw(img)
    polys = []
    for pts, uvk in boxes_for(P):
        if view == 'front':  # audience at -Z looking toward +Z: wearer's right appears on the left
            sx, sy, depth = -pts[:, 0], pts[:, 1], pts[:, 2]
        else:                # first person: behind the hands, a little above, looking toward -Z
            a = math.radians(25); y = pts[:, 1] * math.cos(a) - pts[:, 2] * math.sin(a); z = pts[:, 1] * math.sin(a) + pts[:, 2] * math.cos(a)
            sx, sy, depth = pts[:, 0], y, -z
        cen = pts.mean(0)
        for f in FACES:
            q = pts[list(f)]; n = np.cross(q[1] - q[0], q[2] - q[0]); n = n / (np.linalg.norm(n) + 1e-9)
            if np.dot(n, q.mean(0) - cen) < 0: n = -n
            light = 0.55 + 0.45 * max(0.0, float(np.dot(n, G.unit((0.4, 0.8, -0.5 if view == 'front' else 0.5)))))
            base = (52, 56, 72) if uvk == 'cuff' else (206, 158, 122)
            col = tuple(int(c * light) for c in base)
            polys.append((float(depth[list(f)].mean()), [(size / 2 + sx[i] * scale, size * 0.62 - sy[i] * scale) for i in f], col))
    for dep, pl, col in sorted(polys, key=lambda t: -t[0]):
        d.polygon(pl, fill=col, outline=(20, 20, 24))
    return img

if __name__ == '__main__':
    out = sys.argv[1] if len(sys.argv) > 1 else '/tmp/signs.png'
    W = 200; sheet = Image.new('RGB', (W * 6, (W + 18) * 4), (18, 18, 22)); d = ImageDraw.Draw(sheet)
    for i, name in enumerate(G.ORDER):
        P = G.SIGNS[name]; cx, cy = (i % 6) * W, (i // 6) * 2 * (W + 18)
        sheet.paste(render(P, 'front'), (cx, cy + 18)); sheet.paste(render(P, 'fp'), (cx, cy + W + 36))
        d.text((cx + 6, cy + 3), name + ' (front)', fill=(230, 230, 230)); d.text((cx + 6, cy + W + 21), name + ' (first person)', fill=(180, 180, 190))
    sheet.save(out); print(out)
