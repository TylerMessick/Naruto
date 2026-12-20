#!/usr/bin/env python3
"""Textures for jutsu effects, all generated here from noise (no copied art).
- soft.png       64x64   round soft glow, white (tinted by vertex colour)
- spark.png      32x32   hot pin-point with a faint cross, white
- streak.png     64x16   a soft line tapering at both ends, white (wind lines, lightning sheaths)
- flow.png       128x32  wispy strands along U that tile in U, white (scrolling water and wind bodies)
- flame.png      256x256 4x4 atlas of fire tongues in their own colours: white-yellow core, orange, red-brown edge
- smoke.png      256x256 4x4 atlas of soft grey puffs
- water.png      256x256 4x4 atlas of water blobs: dark body, light rim, white glints
- foam.png       256x256 4x4 atlas of spray clumps, white
- scorch.png     128x128 dark burnt ground decal with cracks
- crack.png      128x128 split earth decal
Usage: python3 tools/art/gen_fx_textures.py"""
import math, os
import numpy as np
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources', 'assets', 'shinobipath', 'textures', 'fx')
os.makedirs(OUT, exist_ok=True)
rng = np.random.default_rng(7)

def vnoise(n, cells, seed, tile=True):
    r = np.random.default_rng(seed); g = r.random((cells + 1, cells + 1))
    if tile: g[-1, :] = g[0, :]; g[:, -1] = g[:, 0]
    x = np.linspace(0, cells, n, endpoint=False); xi = x.astype(int); xf = x - xi; xf = xf * xf * (3 - 2 * xf)
    a = g[np.ix_(xi, xi)]; b = g[np.ix_(xi, xi + 1)]; c = g[np.ix_(xi + 1, xi)]; d = g[np.ix_(xi + 1, xi + 1)]
    fx = xf[None, :]; fy = xf[:, None]
    return (a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy
def fbm(n, seed, oct=5, base=3):
    s = np.zeros((n, n)); w = 0.5; t = 0
    for o in range(oct): s += vnoise(n, base * 2 ** o, seed + o) * w; t += w; w *= 0.5
    return s / t
def save(a, name):
    Image.fromarray(np.clip(a * 255, 0, 255).astype(np.uint8), 'RGBA').save(os.path.join(OUT, name))
def rgba(rgb, alpha):
    return np.dstack([rgb[..., 0], rgb[..., 1], rgb[..., 2], alpha])

def grid(n):
    y, x = np.mgrid[0:n, 0:n] / (n - 1) * 2 - 1; return x, y

# soft
x, y = grid(64); r = np.sqrt(x * x + y * y); a = np.exp(-(r / 0.42) ** 2) * (r < 1)
save(rgba(np.ones((64, 64, 3)), a), 'soft.png')
# spark
x, y = grid(32); r = np.sqrt(x * x + y * y)
a = np.clip(np.exp(-(r / 0.16) ** 2) + 0.5 * np.exp(-(np.abs(x) / 0.05) ** 2 - (np.abs(y) / 0.7) ** 2) + 0.5 * np.exp(-(np.abs(y) / 0.05) ** 2 - (np.abs(x) / 0.7) ** 2), 0, 1)
save(rgba(np.ones((32, 32, 3)), a), 'spark.png')
# streak: across V gaussian, along U tapered
u = np.linspace(0, 1, 64)[None, :]; v = np.linspace(-1, 1, 16)[:, None]
a = np.exp(-(v / 0.45) ** 2) * np.sin(np.pi * u) ** 0.6
save(rgba(np.ones((16, 64, 3)), a), 'streak.png')
# flow: strands that tile along U (128) with soft V edges
n = fbm(128, 11, 4, 2)[:32, :]
strands = np.zeros((32, 128))
for k in range(9):
    ph = rng.random() * 2 * np.pi; c = 0.15 + rng.random() * 0.7; w = 0.04 + rng.random() * 0.06
    uu = np.linspace(0, 2 * np.pi, 128)
    centre = c + 0.08 * np.sin(uu * (1 + k % 3) + ph)
    vv = np.linspace(0, 1, 32)[:, None]
    strands += np.exp(-((vv - centre[None, :]) / w) ** 2) * (0.5 + 0.5 * np.sin(uu * (2 + k % 2) + ph * 2)[None, :] ** 2)
edge = np.sin(np.pi * np.linspace(0, 1, 32))[:, None] ** 0.7
a = np.clip(strands * 0.55 + n * 0.35, 0, 1) * edge
save(rgba(np.ones((32, 128, 3)), a), 'flow.png')

def atlas(cell_fn, name):
    big = np.zeros((256, 256, 4))
    for i in range(16):
        cx, cy = i % 4, i // 4
        big[cy * 64:(cy + 1) * 64, cx * 64:(cx + 1) * 64] = cell_fn(i)
    save(big, name)

def flame_cell(i):
    x, y = grid(64); n = fbm(64, 100 + i, 5, 2)
    # a tongue: wide at the bottom, narrow wavy tip; distorted by noise
    yy = (y + 1) / 2  # 0 top .. 1 bottom
    xs = x + (n - 0.5) * 0.9 * (1.2 - yy)
    width = 0.22 + 0.78 * yy ** 0.7
    bottom = np.clip((1.0 - yy) * 3.5, 0, 1)
    body = np.clip(1 - np.abs(xs) / width, 0, 1) ** 0.7 * bottom
    body *= np.clip((n * 1.8 - 0.35 + yy * 0.9), 0, 1)
    heat = np.clip(body * 1.25 * (0.25 + yy * 0.75), 0, 1)
    r = np.clip(0.7 + heat * 0.45, 0, 1); g = np.clip(0.08 + heat ** 1.4 * 0.95, 0, 1); b = np.clip(heat ** 3.5 * 0.8, 0, 1)
    a = np.clip(body * 2.4, 0, 1) ** 1.1
    return rgba(np.dstack([r, g, b]), a)
atlas(flame_cell, 'flame.png')

def puff_cell(i, seed=300):
    x, y = grid(64); r = np.sqrt(x * x + y * y); n = fbm(64, seed + i, 5, 3)
    a = np.clip((1 - r / (0.55 + 0.4 * n)) * 1.4, 0, 1) * np.clip(n * 1.5, 0, 1)
    shade = 0.55 + 0.45 * np.clip(0.6 - y * 0.5 + (n - 0.5), 0, 1)
    return rgba(np.dstack([shade] * 3), a)
atlas(puff_cell, 'smoke.png')

def water_cell(i):
    x, y = grid(64); n = fbm(64, 500 + i, 5, 3)
    rr = np.sqrt(x * x + y * y) / (0.6 + 0.35 * n)
    body = np.clip((1 - rr) * 3, 0, 1)
    rim = np.clip(1 - np.abs(rr - 0.85) / 0.12, 0, 1)
    glint = np.clip(1 - np.sqrt((x + 0.25) ** 2 + (y + 0.3) ** 2) / 0.12, 0, 1)
    col = 0.45 + 0.35 * n + 0.5 * rim + 0.8 * glint
    a = np.clip(body * (0.55 + 0.25 * n) + rim * 0.4 + glint, 0, 1)
    return rgba(np.dstack([np.clip(col, 0, 1)] * 3), a)
atlas(water_cell, 'water.png')

def foam_cell(i):
    x, y = grid(64); a = np.zeros((64, 64)); r2 = np.random.default_rng(900 + i)
    for k in range(14):
        cx, cy, s = r2.normal(0, 0.35), r2.normal(0, 0.35), 0.06 + r2.random() * 0.14
        a += np.exp(-(((x - cx) ** 2 + (y - cy) ** 2) / s ** 2))
    n = fbm(64, 950 + i, 4, 4)
    a = np.clip(a * (0.5 + n), 0, 1) * np.clip(1 - np.sqrt(x * x + y * y), 0, 1) * 1.4
    return rgba(np.ones((64, 64, 3)), np.clip(a, 0, 1))
atlas(foam_cell, 'foam.png')

def decal(seed, cracks, name, tone):
    x, y = grid(128); r = np.sqrt(x * x + y * y); n = fbm(128, seed, 5, 3)
    a = np.clip((1 - r / (0.7 + 0.3 * n)) * 2.2, 0, 1) * (0.55 + 0.45 * n)
    c = np.zeros((128, 128)); r2 = np.random.default_rng(seed)
    for k in range(cracks):
        ang = r2.random() * 2 * np.pi; px, py = 0.0, 0.0
        for s in range(60):
            ang += r2.normal(0, 0.3); px += math.cos(ang) * 0.018; py += math.sin(ang) * 0.018
            if px * px + py * py > 0.8: break
            ix, iy = int((px + 1) / 2 * 127), int((py + 1) / 2 * 127)
            c[max(0, iy - 1):iy + 1, max(0, ix - 1):ix + 1] = 1
    a = np.clip(a + c * 0.6 * (r < 0.9), 0, 1)
    shade = tone * (1 - 0.6 * c)
    return rgba(np.dstack([shade] * 3), a)
save(decal(41, 7, 'scorch', 0.1), 'scorch.png')
save(decal(77, 10, 'crack', 0.22), 'crack.png')
print('fx textures written to', os.path.normpath(OUT))
