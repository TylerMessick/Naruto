#!/usr/bin/env python3
"""Jutsu icons (16x16) and hand-sign icons (32x32), all drawn here.
Jutsu icons are painted at 64x64 from simple shapes in the element's palette, reduced to 16x16 and given a 1 px dark
outline so they read on the slot frame. Sign icons are the sign's own 3D pose rendered from the front in grey (the HUD
tints them). Usage: python3 tools/art/gen_icons.py [--preview out.png]"""
import math, os, sys, random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
sys.path.insert(0, os.path.dirname(__file__))

OUT = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources', 'assets', 'shinobipath', 'textures', 'gui')
S = 64

def C(h, a=255): h = h.lstrip('#'); return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)
PAL = {
    'fire': dict(dark=C('#5a1205'), mid=C('#f0661a'), light=C('#ffd46b'), hot=C('#fff4c8')),
    'wind': dict(dark=C('#1d4a3e'), mid=C('#7fe0c0'), light=C('#dbfff2'), hot=C('#ffffff')),
    'lightning': dict(dark=C('#13205e'), mid=C('#5aa8ff'), light=C('#d6ecff'), hot=C('#ffffff')),
    'water': dict(dark=C('#0b2b63'), mid=C('#2f86e6'), light=C('#a6dcff'), hot=C('#eaf8ff')),
    'earth': dict(dark=C('#3a2412'), mid=C('#9a6a3a'), light=C('#d9b98a'), hot=C('#f3e4c4')),
    'none': dict(dark=C('#1a2c5e'), mid=C('#4f8cff'), light=C('#bfe0ff'), hot=C('#f4fbff')),
    'taijutsu': dict(dark=C('#1f3d16'), mid=C('#4caf3c'), light=C('#c8f0a0'), hot=C('#fff6d8')),
    'shadow': dict(dark=C('#050508'), mid=C('#2a2a3a'), light=C('#6c6c88'), hot=C('#b8b8d0')),
    'mind': dict(dark=C('#4b2a6e'), mid=C('#c49af0'), light=C('#f2e2ff'), hot=C('#ffffff')),
    'medical': dict(dark=C('#0f4a2a'), mid=C('#3fd47a'), light=C('#bff7d2'), hot=C('#f2fff6')),
    'genjutsu': dict(dark=C('#3a0f2e'), mid=C('#b03a8a'), light=C('#f0b8e0'), hot=C('#fff0fa')),
    'ice': dict(dark=C('#1c4a66'), mid=C('#8fd8f2'), light=C('#e2f8ff'), hot=C('#ffffff')),
    'eye': dict(dark=C('#2a2a38'), mid=C('#d8d8ec'), light=C('#f4f4ff'), hot=C('#ffffff')),
    'sand': dict(dark=C('#7a5a2a'), mid=C('#d2ae6c'), light=C('#f0dca8'), hot=C('#fff6e0')),
    'clay': dict(dark=C('#8a7a5a'), mid=C('#e8dcc0'), light=C('#fff6e0'), hot=C('#ffd080')),
    'iron': dict(dark=C('#101014'), mid=C('#3a3a44'), light=C('#8a8a9a'), hot=C('#c8c8d8')),
    'bone': dict(dark=C('#8a8478'), mid=C('#e8e4d8'), light=C('#ffffff'), hot=C('#ffffff')),
    'wood': dict(dark=C('#3e2a14'), mid=C('#8a6a3a'), light=C('#c8a066'), hot=C('#5a9a3a')),
    'lava': dict(dark=C('#4a1a0a'), mid=C('#e0501a'), light=C('#ffb040'), hot=C('#fff0c0')),
    'boil': dict(dark=C('#7a9a6a'), mid=C('#d8e8d0'), light=C('#ffffff'), hot=C('#c8f040')),
    'red': dict(dark=C('#3a0508'), mid=C('#c8141e'), light=C('#ff6a5a'), hot=C('#ffd8c8')),
}
SKIN = C('#d8a47a'); INK = C('#14110c'); PAPER = C('#efe3c2'); RED = C('#c0303a'); STEEL = C('#b9c0cc'); WOOD = C('#7a4a22')

def new(): im = Image.new('RGBA', (S, S), (0, 0, 0, 0)); return im, ImageDraw.Draw(im)
def disc(d, cx, cy, r, c): d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=c)
def orb(d, cx, cy, r, p):
    for i, (k, f) in enumerate(((1.0, 'dark'), (0.86, 'mid'), (0.6, 'light'), (0.32, 'hot'))):
        disc(d, cx - (1 - k) * r * 0.3, cy - (1 - k) * r * 0.3, r * k, p[f])
def flame(d, cx, cy, w, h, p, lean=0.0):
    for k, f in ((1.0, 'dark'), (0.8, 'mid'), (0.55, 'light'), (0.3, 'hot')):
        ww, hh = w * k, h * k
        pts = [(cx - ww, cy), (cx - ww * 0.6 + lean * hh * 0.3, cy - hh * 0.55), (cx + lean * hh, cy - hh),
               (cx + ww * 0.6 + lean * hh * 0.3, cy - hh * 0.55), (cx + ww, cy), (cx, cy + ww * 0.9)]
        d.polygon(pts, fill=p[f])
def bolt(d, pts, p, w=5):
    d.line(pts, fill=p['dark'], width=w + 4, joint='curve'); d.line(pts, fill=p['mid'], width=w + 1, joint='curve')
    d.line(pts, fill=p['hot'], width=max(1, w - 2), joint='curve')
def zig(x0, y0, x1, y1, n, amp, seed):
    r = random.Random(seed); pts = [(x0, y0)]
    for i in range(1, n):
        t = i / n; nx, ny = -(y1 - y0), (x1 - x0); L = math.hypot(nx, ny) or 1
        o = (r.random() * 2 - 1) * amp
        pts.append((x0 + (x1 - x0) * t + nx / L * o, y0 + (y1 - y0) * t + ny / L * o))
    pts.append((x1, y1)); return pts
def arc(d, cx, cy, r, a0, a1, c, w): d.arc([cx - r, cy - r, cx + r, cy + r], a0, a1, fill=c, width=w)
def figure(d, cx, cy, s, c):
    disc(d, cx, cy - 13 * s, 5 * s, c)
    d.rounded_rectangle([cx - 6 * s, cy - 7 * s, cx + 6 * s, cy + 8 * s], 3 * s, fill=c)
    d.rectangle([cx - 5 * s, cy + 6 * s, cx - 1 * s, cy + 18 * s], fill=c); d.rectangle([cx + 1 * s, cy + 6 * s, cx + 5 * s, cy + 18 * s], fill=c)
def wave(d, y, amp, p, x0=0, x1=S, phase=0.0, k=0.25):
    pts = [(x, y + math.sin(x * k + phase) * amp) for x in range(x0, x1 + 1, 2)]
    return pts
def crescent(d, cx, cy, r, p, ang=0):
    m = Image.new('L', (S, S), 0); md = ImageDraw.Draw(m)
    md.ellipse([cx - r, cy - r, cx + r, cy + r], fill=255)
    ox, oy = math.cos(math.radians(ang)) * r * 0.45, math.sin(math.radians(ang)) * r * 0.45
    md.ellipse([cx - r + ox, cy - r + oy, cx + r + ox, cy + r + oy], fill=0)
    return m

def ICONS():
    I = {}
    def reg(name):
        def w(f): I[name] = f; return f
        return w
    F, W, L_, A, E, N, T, SH, M = (PAL[k] for k in ('fire', 'wind', 'lightning', 'water', 'earth', 'none', 'taijutsu', 'shadow', 'mind'))

    @reg('great_fireball')
    def _(d):
        for i in range(5): flame(d, 20 - i * 3, 46 + i * 2, 9 - i, 22 - i * 2, F, lean=-0.9)
        orb(d, 36, 30, 21, F)
    @reg('phoenix_flower')
    def _(d):
        for (x, y, r) in ((16, 18, 8), (44, 14, 7), (30, 34, 9), (12, 46, 7), (48, 44, 8)):
            flame(d, x - 4, y + 4, r * 0.7, r * 1.6, F, lean=-0.8); orb(d, x, y, r, F)
    @reg('dragon_flame')
    def _(d):
        d.polygon([(6, 30), (60, 8), (60, 56)], fill=F['dark']); d.polygon([(8, 31), (60, 16), (60, 48)], fill=F['mid'])
        d.polygon([(10, 31), (60, 24), (60, 40)], fill=F['light']); d.polygon([(12, 31), (50, 29), (50, 34)], fill=F['hot'])
    @reg('great_fire_annihilation')
    def _(d):
        for i in range(7): flame(d, 6 + i * 9, 56, 9, 30 + (i % 3) * 8, F)
        d.rectangle([0, 52, S, S], fill=F['dark'])
    @reg('majestic_destroyer_flame')
    def _(d):
        d.rectangle([0, 0, S, S], fill=C('#2a0804'))
        for i in range(9): flame(d, i * 8, 60, 10, 40 + (i * 7 % 5) * 6, F)
        for i in range(5): flame(d, 4 + i * 14, 62, 6, 22, F)
    @reg('great_breakthrough')
    def _(d):
        for i, y in enumerate((14, 26, 38, 50)):
            d.line(wave(d, y, 3, W, 4, 60, i), fill=W['dark'], width=7); d.line(wave(d, y, 3, W, 4, 60, i), fill=W['mid'], width=4)
            d.line(wave(d, y, 3, W, 20, 60, i), fill=W['hot'], width=2)
    @reg('vacuum_blade')
    def _(d):
        im = d._image; m = crescent(d, 30, 32, 26, W, 200)
        for col, g in ((W['dark'], 0), (W['mid'], 3), (W['hot'], 6)):
            mm = m.filter(ImageFilter.MinFilter(1 + 2 * (g // 3))) if g else m
            im.paste(Image.new('RGBA', (S, S), col), (0, 0), mm)
    @reg('wind_chakra_blade')
    def _(d):
        d.polygon([(10, 54), (44, 20), (50, 14), (48, 22), (16, 58)], fill=W['mid']); d.polygon([(12, 54), (44, 22), (47, 18)], fill=W['hot'])
        d.line([(8, 60), (18, 50)], fill=WOOD, width=6); disc(d, 6, 61, 4, STEEL)
        for o in (-6, 6): d.line([(18 + o, 48 - o), (54 + o, 10 - o)], fill=W['light'], width=2)
    @reg('vacuum_sphere_barrage')
    def _(d):
        for (x, y) in ((50, 14), (40, 26), (52, 34), (30, 38), (44, 48), (20, 50), (14, 22)):
            d.line([(x - 12, y + 6), (x, y)], fill=W['mid'], width=3); orb(d, x, y, 6, W)
    @reg('rasenshuriken')
    def _(d):
        for a in range(0, 360, 90):
            r = math.radians(a); pts = [(32, 32), (32 + math.cos(r) * 30, 32 + math.sin(r) * 30), (32 + math.cos(r + 0.5) * 18, 32 + math.sin(r + 0.5) * 18)]
            d.polygon(pts, fill=W['light']); d.line(pts[:2], fill=W['hot'], width=2)
        orb(d, 32, 32, 13, N)
    @reg('lightning_current')
    def _(d):
        for a in range(0, 360, 45):
            r = math.radians(a); bolt(d, zig(32, 32, 32 + math.cos(r) * 29, 32 + math.sin(r) * 29, 4, 4, a), L_, 3)
        orb(d, 32, 32, 8, L_)
    @reg('lightning_hound')
    def _(d):
        pts = [(6, 40), (22, 34), (30, 26), (38, 22), (44, 12), (48, 20), (58, 22), (54, 30), (44, 34), (40, 44), (30, 40), (18, 48)]
        d.polygon(pts, fill=L_['dark']); d.polygon([(x * 0.9 + 3, y * 0.9 + 3) for x, y in pts], fill=L_['mid'])
        bolt(d, zig(8, 40, 52, 22, 5, 3, 7), L_, 2); disc(d, 48, 24, 2, L_['hot'])
    @reg('lightning_armor')
    def _(d):
        figure(d, 32, 34, 1.5, L_['dark'])
        for i in range(6): bolt(d, zig(14 + i * 7, 58, 18 + i * 6, 6 + (i % 2) * 8, 4, 4, i), L_, 2)
    @reg('kirin')
    def _(d):
        d.rectangle([0, 0, S, 14], fill=C('#1c2236')); d.ellipse([-6, -4, 40, 18], fill=C('#2b3350')); d.ellipse([24, -6, 70, 16], fill=C('#262d48'))
        bolt(d, [(36, 10), (28, 22), (36, 30), (24, 44), (30, 50), (20, 62)], L_, 6)
        d.polygon([(26, 40), (44, 30), (58, 36), (46, 44), (54, 52), (36, 50)], fill=L_['mid']); disc(d, 48, 37, 2, L_['hot'])
    @reg('water_wall')
    def _(d):
        for i in range(5):
            x = 8 + i * 12; d.rounded_rectangle([x, 8 + (i % 2) * 6, x + 12, 60], 6, fill=A['dark'] if i % 2 else A['mid'])
            d.line([(x + 4, 14 + (i % 2) * 6), (x + 4, 56)], fill=A['light'], width=2)
        d.line(wave(d, 10, 3, A, 4, 60, 0, 0.4), fill=A['hot'], width=3)
    @reg('water_dragon')
    def _(d):
        d.line([(6, 60), (14, 44), (26, 38), (34, 46), (42, 34)], fill=A['dark'], width=14, joint='curve')
        d.line([(6, 60), (14, 44), (26, 38), (34, 46), (42, 34)], fill=A['mid'], width=9, joint='curve')
        d.polygon([(34, 30), (48, 12), (62, 16), (54, 24), (62, 30), (46, 36)], fill=A['mid']); d.polygon([(40, 30), (50, 16), (58, 18)], fill=A['light'])
        disc(d, 52, 21, 2, A['hot']); d.line([(48, 12), (40, 4)], fill=A['light'], width=2)
    @reg('water_prison')
    def _(d):
        orb(d, 32, 32, 27, dict(A, hot=A['light'])); figure(d, 32, 30, 1.1, C('#0b1c3a', 200)); arc(d, 32, 32, 20, 200, 250, A['hot'], 3)
        d.line([(58, 30), (48, 34)], fill=SKIN, width=5)
    @reg('exploding_water_shockwave')
    def _(d):
        d.polygon([(0, 64), (0, 40), (14, 18), (34, 8), (54, 14), (64, 26), (64, 64)], fill=A['dark'])
        d.polygon([(0, 64), (0, 46), (16, 26), (34, 16), (50, 20), (64, 34), (64, 64)], fill=A['mid'])
        d.line([(16, 26), (34, 16), (50, 20), (60, 30)], fill=A['hot'], width=3)
        for x in (10, 22, 40): disc(d, x, 10, 3, A['light'])
    @reg('water_shark_bomb')
    def _(d):
        body = [(4, 36), (18, 26), (38, 22), (56, 26), (62, 34), (52, 40), (36, 44), (16, 44)]
        d.polygon(body, fill=A['dark']); d.polygon([(x * 0.94 + 2, y * 0.9 + 3) for x, y in body], fill=A['mid'])
        d.polygon([(30, 23), (36, 8), (42, 23)], fill=A['mid']); d.polygon([(4, 36), (0, 24), (10, 32)], fill=A['mid'])
        d.line([(46, 38), (60, 34)], fill=A['hot'], width=2); disc(d, 52, 30, 2, A['hot'])
    @reg('earth_wall')
    def _(d):
        d.rectangle([4, 14, 60, 60], fill=E['dark'])
        for r in range(4):
            for c in range(4):
                x = 6 + c * 14 - (7 if r % 2 else 0); y = 16 + r * 11
                d.rectangle([max(6, x), y, min(58, x + 12), y + 9], fill=E['mid']); d.line([(max(6, x), y), (min(58, x + 12), y)], fill=E['light'])
    @reg('headhunter')
    def _(d):
        d.rectangle([0, 40, S, S], fill=E['dark']); d.line([(0, 40), (64, 40)], fill=E['mid'], width=3)
        d.polygon([(26, 42), (24, 20), (28, 14), (32, 12), (36, 14), (40, 20), (38, 42)], fill=SKIN)
        for x in (26, 30, 34, 38): d.line([(x, 16), (x, 6)], fill=SKIN, width=3)
        for x, y in ((12, 46), (50, 48), (20, 56), (44, 58)): disc(d, x, y, 3, E['mid'])
    @reg('mud_wall_rampart')
    def _(d):
        d.polygon([(0, 60), (4, 18), (20, 10), (32, 16), (44, 8), (60, 16), (64, 60)], fill=E['dark'])
        d.polygon([(4, 60), (8, 22), (20, 16), (32, 22), (44, 14), (58, 22), (60, 60)], fill=E['mid'])
        for x in (14, 32, 50): disc(d, x, 34, 5, E['dark']); disc(d, x, 34, 2, E['light'])
    @reg('earth_dragon_bullets')
    def _(d):
        d.polygon([(2, 62), (6, 34), (18, 22), (30, 24), (34, 34), (24, 40), (20, 62)], fill=E['dark'])
        d.polygon([(6, 60), (9, 36), (19, 27), (28, 28), (30, 34), (20, 38), (16, 60)], fill=E['mid']); disc(d, 22, 30, 2, E['hot'])
        for (x, y, r) in ((42, 30, 6), (52, 22, 5), (56, 38, 5)): disc(d, x, y, r + 1, E['dark']); disc(d, x - 1, y - 1, r - 1, E['mid'])
    @reg('light_weight_rock')
    def _(d):
        d.polygon([(14, 34), (24, 22), (42, 20), (52, 30), (46, 44), (24, 46)], fill=E['dark'])
        d.polygon([(18, 34), (26, 25), (40, 24), (48, 31), (43, 41), (26, 42)], fill=E['mid'])
        for y in (52, 58): d.line([(20, y), (44, y)], fill=E['light'], width=2)
        d.line([(30, 14), (34, 6)], fill=E['light'], width=2)
    @reg('clone_jutsu')
    def _(d):
        figure(d, 22, 30, 1.3, C('#6d86c0', 150)); figure(d, 42, 30, 1.3, N['mid'])
    @reg('transformation')
    def _(d):
        for (x, y, r) in ((20, 36, 13), (36, 30, 16), (48, 40, 12), (30, 46, 12)): disc(d, x, y, r, C('#c8c8d0'))
        for (x, y, r) in ((22, 34, 9), (36, 27, 11), (46, 38, 8)): disc(d, x, y, r, C('#f2f2f6'))
    @reg('shadow_clone')
    def _(d):
        for i, x in enumerate((16, 32, 48)): figure(d, x, 32 + (i % 2) * 2, 1.1, N['mid'] if i == 1 else N['dark'])
        for (x, y) in ((8, 54), (56, 52), (32, 58)): disc(d, x, y, 6, C('#d8d8e0', 180))
    @reg('rasengan')
    def _(d):
        orb(d, 32, 32, 26, N)
        for a in range(0, 360, 60): arc(d, 32, 32, 14 + (a % 120) / 12, a, a + 70, N['hot'], 2)
    @reg('chidori')
    def _(d):
        d.polygon([(20, 50), (24, 34), (34, 28), (42, 32), (40, 48), (30, 54)], fill=SKIN)
        for a in range(0, 360, 40):
            r = math.radians(a); bolt(d, zig(32, 38, 32 + math.cos(r) * 28, 38 + math.sin(r) * 24, 4, 5, a), L_, 2)
        disc(d, 32, 38, 6, L_['hot'])
    @reg('explosive_tag_formation')
    def _(d):
        d.rectangle([20, 4, 44, 60], fill=PAPER); d.rectangle([20, 4, 44, 60], outline=INK)
        d.line([(32, 10), (32, 54)], fill=RED, width=3); d.line([(24, 20), (40, 20)], fill=INK, width=2); d.line([(24, 38), (40, 34)], fill=INK, width=2)
        disc(d, 32, 28, 5, RED)
    @reg('leaf_hurricane')
    def _(d):
        for i in range(3): arc(d, 32, 32, 26 - i * 7, 20 + i * 30, 300 + i * 30, T['mid'] if i % 2 else T['light'], 4)
        d.polygon([(44, 8), (56, 14), (50, 22)], fill=T['mid'])
    @reg('leaf_rising_wind')
    def _(d):
        d.polygon([(32, 4), (46, 22), (36, 22), (36, 58), (28, 58), (28, 22), (18, 22)], fill=T['mid'])
        d.polygon([(32, 8), (42, 20), (34, 20), (34, 54), (32, 54)], fill=T['light'])
    @reg('primary_lotus')
    def _(d):
        for i in range(4): arc(d, 32, 26, 22 - i * 5, i * 70, i * 70 + 260, PAPER, 4)
        d.polygon([(30, 44), (34, 44), (36, 62), (28, 62)], fill=T['mid'])
    @reg('shadow_bind')
    def _(d):
        d.polygon([(4, 60), (12, 52), (44, 46), (56, 48), (60, 56), (48, 58)], fill=SH['dark']); figure(d, 48, 26, 1.1, SH['light'])
    @reg('shadow_neck_bind')
    def _(d):
        disc(d, 32, 26, 14, SKIN)
        for i, x in enumerate((20, 28, 36, 44)): d.line([(x, 62), (x + 2, 44), (24 + i * 5, 34)], fill=SH['dark'], width=5)
    @reg('shadow_stitching')
    def _(d):
        d.rectangle([0, 50, S, S], fill=SH['dark'])
        for x, h in ((10, 30), (22, 40), (34, 46), (46, 36), (56, 28)): d.polygon([(x - 3, 52), (x, 52 - h), (x + 3, 52)], fill=SH['mid'])
    @reg('mind_disturbance')
    def _(d):
        disc(d, 32, 30, 22, M['dark'])
        for r in (16, 11, 6): arc(d, 32, 30, r, r * 20, r * 20 + 280, M['light'], 3)
    @reg('mind_transfer')
    def _(d):
        disc(d, 42, 34, 16, M['dark']); d.line([(4, 18), (34, 30)], fill=M['mid'], width=6); d.polygon([(28, 22), (40, 32), (26, 36)], fill=M['hot'])
    @reg('mind_clone_switch')
    def _(d):
        for x, y in ((16, 20), (48, 20), (32, 46)): disc(d, x, y, 10, M['dark']); disc(d, x, y, 4, M['light'])
        d.line([(16, 20), (48, 20), (32, 46), (16, 20)], fill=M['mid'], width=2)
    MD, GJ, IC, EY, RD = (PAL[k] for k in ('medical', 'genjutsu', 'ice', 'eye', 'red'))
    def shard(d, x, y, ang, L, w, p):
        c, s_ = math.cos(math.radians(ang)), math.sin(math.radians(ang))
        pts = [(x + c * L, y + s_ * L), (x - s_ * w, y + c * w), (x - c * L * 0.4, y - s_ * L * 0.4), (x + s_ * w, y - c * w)]
        d.polygon(pts, fill=p['dark']); d.line([pts[2], pts[0]], fill=p['light'], width=2)
    def eye(d, iris, pupil_mark=None):
        d.polygon([(4, 32), (18, 18), (32, 14), (46, 18), (60, 32), (46, 46), (32, 50), (18, 46)], fill=C('#f4f1ea'))
        disc(d, 32, 32, 13, iris); disc(d, 32, 32, 5, INK)
        if pupil_mark: pupil_mark(d)
        d.line([(4, 32), (18, 18), (32, 14), (46, 18), (60, 32)], fill=INK, width=3)

    @reg('body_flicker')
    def _(d):
        for i, a in enumerate((70, 120, 255)): figure(d, 14 + i * 16, 32, 1.05, C('#4f8cff', a))
        for y in (24, 34, 44): d.line([(2, y), (20, y)], fill=N['light'], width=2)
    @reg('mystical_palm')
    def _(d):
        d.polygon([(18, 58), (16, 30), (22, 14), (28, 12), (30, 28), (34, 10), (40, 12), (40, 30), (46, 18), (50, 22), (44, 48), (36, 58)], fill=SKIN)
        for (x, y, r) in ((30, 34, 18), (30, 34, 12)): disc(d, x, y, r, MD['mid'] if r > 12 else MD['light'])
        d.rectangle([27, 26, 33, 42], fill=MD['hot']); d.rectangle([22, 31, 38, 37], fill=MD['hot'])
    @reg('mist_servant')
    def _(d):
        for (x, y, r) in ((14, 50, 14), (32, 54, 16), (50, 50, 14)): disc(d, x, y, r, C('#c8c0d8', 200))
        for i, x in enumerate((18, 32, 46)): figure(d, x, 28, 1.1, GJ['mid'] if i == 1 else GJ['dark'])
    @reg('eight_gates')
    def _(d):
        figure(d, 32, 34, 1.5, T['dark'])
        for x in (12, 52):
            for y in (18, 30, 42): d.polygon([(x - 3, y + 6), (x, y - 6), (x + 3, y + 6)], fill=C('#f0f4f0', 220))
        d.rectangle([24, 22, 40, 26], fill=RD['mid'])
    @reg('reverse_lotus')
    def _(d):
        d.polygon([(30, 4), (34, 4), (36, 30), (28, 30)], fill=T['mid'])
        for i in range(4): d.polygon([(32, 30 + i * 6), (14 + i * 3, 42 + i * 4), (32, 36 + i * 6), (50 - i * 3, 42 + i * 4)], fill=PAPER if i % 2 else RD['mid'])
        disc(d, 32, 58, 5, E['mid'])
    @reg('ice_senbon')
    def _(d):
        for i, (x, y) in enumerate(((10, 14), (16, 30), (8, 44), (22, 52), (26, 20))): shard(d, x, y, 18 + i * 4, 34, 3, IC)
    @reg('ice_mirrors')
    def _(d):
        for (x, y) in ((6, 10), (38, 10), (6, 38), (38, 38)):
            d.rectangle([x, y, x + 20, y + 16], fill=IC['mid']); d.rectangle([x + 2, y + 2, x + 18, y + 14], fill=IC['light'])
            d.line([(x + 4, y + 12), (x + 14, y + 4)], fill=IC['hot'], width=2)
    @reg('ice_dome')
    def _(d):
        d.pieslice([6, 14, 58, 82], 180, 360, fill=IC['mid']); d.pieslice([14, 22, 50, 74], 180, 360, fill=IC['light'])
        for x in (18, 32, 46): d.line([(x, 48), (32 + (x - 32) * 0.3, 18)], fill=IC['dark'], width=2)
        d.rectangle([0, 48, S, S], fill=IC['dark'])
    @reg('byakugan')
    def _(d):
        eye(d, C('#e8e8f6'))
        for (x0, y0, x1, y1) in ((18, 16, 10, 6), (46, 16, 54, 6), (20, 48, 12, 58), (44, 48, 52, 58)): d.line([(x0, y0), (x1, y1)], fill=EY['dark'], width=2)
    @reg('sixty_four_palms')
    def _(d):
        for i in range(8):
            a = math.radians(-60 + i * 17); x, y = 20 + math.cos(a) * 26, 32 + math.sin(a) * 26
            d.polygon([(x - 4, y - 5), (x + 5, y - 5), (x + 7, y + 4), (x - 4, y + 5)], fill=SKIN if i % 2 else C('#f0d0b0'))
        disc(d, 20, 32, 8, EY['mid'])
    @reg('rotation')
    def _(d):
        d.pieslice([4, 10, 60, 90], 180, 360, fill=N['mid']); d.pieslice([12, 18, 52, 82], 180, 360, fill=N['light'])
        figure(d, 32, 36, 0.9, N['dark']); d.rectangle([0, 50, S, S], fill=E['dark'])
    @reg('sharingan')
    def _(d):
        def tomoe(d):
            for a in (90, 210, 330):
                r = math.radians(a); disc(d, 32 + math.cos(r) * 8, 32 + math.sin(r) * 8, 2.5, INK)
        eye(d, RD['mid'], tomoe)
    @reg('sharingan_copy')
    def _(d):
        eye(d, RD['mid'], lambda d: [disc(d, 32 + math.cos(math.radians(a)) * 8, 32 + math.sin(math.radians(a)) * 8, 2.5, INK) for a in (90, 270)])
        d.rectangle([40, 44, 60, 60], fill=PAPER); d.line([(44, 50), (56, 50)], fill=INK, width=2); d.line([(44, 55), (54, 55)], fill=INK, width=2)
    SD, CL, IR, BN = (PAL[k] for k in ('sand', 'clay', 'iron', 'bone'))
    @reg('summoning')
    def _(d):
        for i in range(8):
            a = math.radians(i * 45); d.line([(32, 40), (32 + math.cos(a) * 26, 40 + math.sin(a) * 14)], fill=INK, width=3)
        d.rectangle([20, 28, 44, 52], outline=INK, width=3)
        disc(d, 32, 24, 12, C('#e8e8ec')); disc(d, 24, 18, 8, C('#d0d0d8')); disc(d, 40, 18, 8, C('#d0d0d8'))
    @reg('multi_shadow_clone')
    def _(d):
        for r in range(3):
            for k in range(4): figure(d, 10 + k * 15, 18 + r * 16, 0.6, N['mid'] if (r + k) % 2 else N['dark'])
    @reg('curse_mark')
    def _(d):
        disc(d, 32, 32, 22, SKIN)
        for (x, y) in ((22, 24), (40, 22), (30, 40), (44, 38), (20, 42)):
            d.polygon([(x, y + 6), (x - 4, y), (x, y - 6), (x + 4, y)], fill=INK)
    @reg('sand_coffin')
    def _(d):
        figure(d, 32, 30, 1.3, C('#6a6a7a'))
        for y in range(36, 64, 6): d.rectangle([16, y, 48, y + 5], fill=SD['mid'] if (y // 6) % 2 else SD['light'])
    @reg('sand_burial')
    def _(d):
        for i, (x, h) in enumerate(((12, 30), (22, 44), (32, 54), (42, 44), (52, 30))): d.rectangle([x - 5, 64 - h, x + 5, 64], fill=SD['mid'] if i % 2 else SD['light'])
        d.rectangle([0, 58, S, S], fill=SD['dark'])
    @reg('sand_shield')
    def _(d):
        for i in range(10):
            a = math.radians(i * 36); d.rectangle([32 + math.cos(a) * 22 - 4, 32 + math.sin(a) * 22 - 4, 32 + math.cos(a) * 22 + 4, 32 + math.sin(a) * 22 + 4], fill=SD['mid'])
        figure(d, 32, 30, 1.0, C('#7a5a3a'))
    @reg('meditate')
    def _(d):
        d.rectangle([4, 10, 60, 58], fill=C('#1a1a24'))
        for x in range(8, 60, 8): d.line([(x, 12), (x, 56)], fill=C('#6a6a74'), width=2)
        disc(d, 24, 30, 4, C('#f0d040')); disc(d, 40, 30, 4, C('#f0d040'))
    @reg('shukaku_cloak')
    def _(d):
        figure(d, 30, 32, 1.4, SD['mid'])
        for i, (x, y) in enumerate(((44, 44), (50, 36), (54, 26), (56, 16))): d.rectangle([x - 5 + i, y - 5 + i, x + 5 - i, y + 5 - i], fill=SD['light'])
    @reg('drilling_air_bullet')
    def _(d):
        orb(d, 34, 32, 22, W)
        d.rectangle([2, 26, 14, 38], fill=SD['mid'])
    @reg('tailed_beast')
    def _(d):
        d.rectangle([14, 20, 50, 62], fill=SD['mid']); d.rectangle([18, 4, 46, 26], fill=SD['mid'])
        d.rectangle([20, 10, 26, 16], fill=C('#f0d040')); d.rectangle([38, 10, 44, 16], fill=C('#f0d040'))
        d.rectangle([18, 4, 46, 7], fill=C('#2c3868')); d.rectangle([14, 36, 50, 39], fill=C('#2c3868'))
    @reg('exploding_clay_birds')
    def _(d):
        for (x, y) in ((16, 20), (40, 14), (30, 42)):
            d.rectangle([x - 6, y - 3, x + 6, y + 3], fill=CL['mid']); d.polygon([(x - 2, y), (x - 12, y - 8), (x + 2, y - 2)], fill=CL['dark'])
    @reg('clay_spiders')
    def _(d):
        for (x, y) in ((20, 24), (44, 30), (28, 46)):
            d.rectangle([x - 5, y - 4, x + 5, y + 4], fill=CL['mid'])
            for k in (-1, 1):
                for j in range(3): d.line([(x + k * 5, y - 3 + j * 3), (x + k * 11, y + j * 3)], fill=CL['dark'], width=2)
    @reg('c3')
    def _(d):
        d.rectangle([20, 22, 44, 58], fill=CL['mid']); d.rectangle([24, 6, 40, 22], fill=CL['mid'])
        d.rectangle([10, 30, 20, 46], fill=CL['dark']); d.rectangle([44, 30, 54, 46], fill=CL['dark'])
        d.rectangle([27, 12, 30, 15], fill=INK); d.rectangle([34, 12, 37, 15], fill=INK)
    @reg('iron_sand_drizzle')
    def _(d):
        for i in range(9): d.line([(8 + i * 6, 8 + (i % 3) * 6), (2 + i * 6, 34 + (i % 3) * 8)], fill=IR['mid'], width=3)
        d.rectangle([0, 54, S, S], fill=IR['dark'])
    @reg('iron_sand_spikes')
    def _(d):
        for i, h in enumerate((20, 34, 46, 34, 22)): d.polygon([(8 + i * 12 - 5, 62), (8 + i * 12, 62 - h), (8 + i * 12 + 5, 62)], fill=IR['mid'] if i % 2 else IR['dark'])
    @reg('iron_sand_world_order')
    def _(d):
        disc(d, 32, 32, 14, IR['dark'])
        for i in range(12):
            a = math.radians(i * 30); d.line([(32 + math.cos(a) * 12, 32 + math.sin(a) * 12), (32 + math.cos(a) * 30, 32 + math.sin(a) * 30)], fill=IR['mid'], width=3)
    @reg('finger_bullets')
    def _(d):
        d.polygon([(4, 36), (18, 30), (30, 32), (30, 40), (4, 44)], fill=SKIN)
        for (x, y) in ((40, 30), (50, 34), (58, 30)): d.rectangle([x - 4, y - 2, x + 4, y + 2], fill=BN['mid'])
    @reg('larch_dance')
    def _(d):
        figure(d, 32, 32, 1.2, C('#6a5a7a'))
        for i in range(10):
            a = math.radians(i * 36 + 10); d.line([(32 + math.cos(a) * 8, 30 + math.sin(a) * 10), (32 + math.cos(a) * 28, 30 + math.sin(a) * 26)], fill=BN['mid'], width=3)
    @reg('bracken_dance')
    def _(d):
        for i, h in enumerate((24, 40, 52, 36, 48, 28)): d.rectangle([4 + i * 10, 64 - h, 10 + i * 10, 64], fill=BN['mid'] if i % 2 else BN['dark'])

    WD, LV, BO = (PAL[k] for k in ('wood', 'lava', 'boil'))
    @reg('chidori_stream')
    def _(d):
        figure(d, 32, 34, 1.3, C('#13205e'))
        for i in range(10):
            a = math.radians(i * 36); d.line([(32 + math.cos(a) * 8, 34 + math.sin(a) * 8), (32 + math.cos(a) * 30, 34 + math.sin(a) * 26)], fill=L_['light'] if i % 2 else L_['mid'], width=3)
    @reg('gates_4_6')
    def _(d):
        figure(d, 32, 34, 1.5, C('#1a4a2a'))
        for x in (10, 54):
            for y in (14, 28, 42): d.rectangle([x - 4, y - 6, x + 4, y + 6], fill=C('#9af0b0', 230))
    @reg('morning_peacock')
    def _(d):
        for i in range(7):
            a = math.radians(-60 + i * 20); x, y = 10 + math.cos(a) * 40, 32 + math.sin(a) * 26
            d.rectangle([x - 5, y - 5, x + 5, y + 5], fill=F['mid'] if i % 2 else F['light'])
        d.rectangle([2, 28, 14, 36], fill=SKIN)
    @reg('curse_mark_2')
    def _(d):
        d.polygon([(32, 30), (4, 8), (10, 30), (2, 44)], fill=C('#4a4450')); d.polygon([(32, 30), (60, 8), (54, 30), (62, 44)], fill=C('#4a4450'))
        disc(d, 32, 34, 12, C('#8a8290'))
        for (x, y) in ((28, 30), (36, 38)): d.polygon([(x, y + 4), (x - 3, y), (x, y - 4), (x + 3, y)], fill=INK)
    @reg('four_pillar_house')
    def _(d):
        d.rectangle([10, 26, 54, 58], fill=WD['mid']); d.polygon([(4, 28), (32, 6), (60, 28)], fill=WD['dark'])
        for x in (10, 50): d.rectangle([x, 26, x + 4, 58], fill=WD['light'])
        d.rectangle([28, 40, 36, 58], fill=WD['dark'])
    @reg('deep_forest')
    def _(d):
        for i, (x, h) in enumerate(((10, 30), (24, 44), (40, 38), (54, 28))):
            d.rectangle([x - 3, 62 - h, x + 3, 62], fill=WD['mid']); d.rectangle([x - 8, 54 - h, x + 8, 64 - h], fill=WD['hot'])
    @reg('wood_dragon')
    def _(d):
        pts = [(6, 56), (18, 40), (30, 46), (40, 30), (50, 20)]
        for (x, y) in pts: d.rectangle([x - 6, y - 6, x + 6, y + 6], fill=WD['mid'])
        d.rectangle([46, 10, 62, 24], fill=WD['light']); d.rectangle([54, 13, 57, 16], fill=C('#f0d040'))
    @reg('quicklime')
    def _(d):
        for (x, y, r) in ((18, 22, 8), (40, 30, 10), (26, 46, 7)): d.rectangle([x - r, y - r, x + r, y + r], fill=C('#d8d4cc'))
        d.rectangle([0, 56, S, S], fill=C('#8a8680'))
    @reg('lava_spit')
    def _(d):
        for (x, y, r) in ((14, 40, 6), (28, 30, 8), (46, 22, 10)): d.rectangle([x - r, y - r, x + r, y + r], fill=LV['mid']); d.rectangle([x - r // 2, y - r // 2, x, y], fill=LV['light'])
        d.rectangle([0, 56, S, S], fill=LV['dark'])
    @reg('melting_apparition')
    def _(d):
        for i in range(6): d.rectangle([i * 11, 60 - (12 + i * 6), i * 11 + 10, 64], fill=LV['mid'] if i % 2 else LV['light'])
    @reg('acid_mist')
    def _(d):
        for (x, y, r) in ((20, 30, 14), (40, 26, 16), (32, 42, 14)): d.rectangle([x - r, y - r * 0.7, x + r, y + r * 0.7], fill=C('#c8f040', 150))
    @reg('unrivaled_strength')
    def _(d):
        d.rectangle([18, 26, 46, 50], fill=SKIN)
        for (x, y) in ((14, 18), (32, 10), (50, 18)): d.rectangle([x - 5, y - 5, x + 5, y + 5], fill=C('#f4f8f0', 210))

    @reg('kurama_cloak')
    def _(d):
        figure(d, 32, 36, 1.3, C('#5a1a0a'))
        for i in range(4): d.rectangle([40 + i * 5, 12 + i * 8, 46 + i * 5, 18 + i * 8], fill=C('#ff6a1a'))
        d.rectangle([20, 6, 26, 14], fill=C('#ff6a1a')); d.rectangle([38, 6, 44, 14], fill=C('#ff6a1a'))
    @reg('gyuki_cloak')
    def _(d):
        figure(d, 32, 36, 1.3, C('#2a1a3a'))
        d.polygon([(22, 14), (10, 4), (18, 18)], fill=C('#e8dcc8')); d.polygon([(42, 14), (54, 4), (46, 18)], fill=C('#e8dcc8'))
        for i in range(4): d.rectangle([44 + i * 4, 30 + i * 6, 50 + i * 4, 36 + i * 6], fill=C('#8a5a9a'))
    @reg('tailed_beast_bomb')
    def _(d):
        d.rectangle([12, 12, 52, 52], fill=C('#0a0610')); d.rectangle([18, 18, 46, 46], fill=C('#2a1a3a'))
        for (x, y) in ((8, 8), (54, 10), (10, 52), (52, 54)): d.rectangle([x - 3, y - 3, x + 3, y + 3], fill=C('#ffffff'))
    @reg('fox_fire')
    def _(d):
        for (x, y, r) in ((16, 40, 8), (34, 26, 9), (50, 40, 7)): d.rectangle([x - r, y - r, x + r, y + r], fill=C('#ff6a1a')); d.rectangle([x - r // 2, y - r // 2, x + r // 2, y + r // 2], fill=C('#ffc060'))
    @reg('tentacle_grab')
    def _(d):
        for i in range(8): d.rectangle([4 + i * 7, 44 - i * 4, 14 + i * 7, 54 - i * 4], fill=C('#8a5a9a') if i % 2 else C('#6a3a7a'))
    @reg('lariat')
    def _(d):
        figure(d, 22, 36, 1.2, C('#2a1a3a'))
        d.rectangle([26, 24, 58, 30], fill=C('#8a5a9a'))
        for x in (34, 44, 54): d.line([(x, 16), (x - 4, 24), (x + 2, 32)], fill=L_['light'], width=2)
    @reg('amaterasu')
    def _(d):
        for i in range(7): d.rectangle([6 + i * 8, 56 - (10 + (i * 7) % 26), 12 + i * 8, 58], fill=C('#0c0810'))
        for i in range(7): d.rectangle([7 + i * 8, 58 - (10 + (i * 7) % 26), 11 + i * 8, 62 - (10 + (i * 7) % 26)], fill=C('#3a1a4a'))
    @reg('tsukuyomi')
    def _(d):
        d.rectangle([0, 0, S, S], fill=C('#3a0508')); disc(d, 32, 32, 18, C('#c8141e'))
        for a in (0, 120, 240): r = math.radians(a); d.rectangle([32 + math.cos(r) * 9 - 3, 32 + math.sin(r) * 9 - 3, 32 + math.cos(r) * 9 + 3, 32 + math.sin(r) * 9 + 3], fill=C('#101010'))
    @reg('susanoo')
    def _(d):
        for i in range(5): d.rectangle([14, 20 + i * 7, 50, 23 + i * 7], fill=C('#8a4ae0'))
        d.rectangle([30, 14, 34, 56], fill=C('#c8a0ff')); d.rectangle([24, 4, 40, 16], fill=C('#8a4ae0'))
    @reg('kagutsuchi')
    def _(d):
        for i, h in enumerate((22, 34, 46, 34, 24)): d.polygon([(8 + i * 12 - 5, 62), (8 + i * 12, 62 - h), (8 + i * 12 + 5, 62)], fill=C('#0c0810') if i % 2 else C('#3a1a4a'))
    @reg('gather_nature')
    def _(d):
        figure(d, 32, 36, 1.2, C('#2a3a1a'))
        for i in range(8):
            a = math.radians(i * 45); d.rectangle([32 + math.cos(a) * 26 - 3, 32 + math.sin(a) * 22 - 3, 32 + math.cos(a) * 26 + 3, 32 + math.sin(a) * 22 + 3], fill=C('#9ae07a'))
    @reg('sage_mode')
    def _(d):
        disc(d, 32, 32, 24, SKIN)
        for x in (18, 38): d.rectangle([x, 22, x + 8, 30], fill=C('#e07a2a')); d.rectangle([x + 2, 26, x + 6, 28], fill=INK)
    @reg('sage_rasengan')
    def _(d):
        d.rectangle([8, 8, 56, 56], fill=C('#4f8cff')); d.rectangle([16, 16, 48, 48], fill=C('#bfe0ff')); d.rectangle([26, 26, 38, 38], fill=C('#ffffff'))
        d.rectangle([4, 4, 12, 12], fill=C('#e07a2a'))
    @reg('laser_circus')
    def _(d):
        for i in range(6): d.line([(6, 56), (20 + i * 7, 30 - i * 3), (40 + i * 4, 8 + i * 6)], fill=C('#40e0d0') if i % 2 else C('#e0f0ff'), width=3)
    @reg('storm_dragon')
    def _(d):
        d.rectangle([30, 12, 58, 30], fill=C('#4a5a7a'))
        for (x, y) in ((24, 30), (16, 38), (8, 48)): d.rectangle([x - 6, y - 6, x + 6, y + 6], fill=C('#3a4a6a'))
        d.line([(40, 30), (34, 44), (44, 52)], fill=C('#e0f0ff'), width=3)
    @reg('scorch_orbs')
    def _(d):
        for i in range(3):
            a = math.radians(i * 120 - 90); d.rectangle([32 + math.cos(a) * 18 - 7, 32 + math.sin(a) * 18 - 7, 32 + math.cos(a) * 18 + 7, 32 + math.sin(a) * 18 + 7], fill=C('#ff7a2a'))
    @reg('steaming_murder')
    def _(d):
        d.rectangle([20, 20, 44, 44], fill=C('#ff7a2a')); d.rectangle([26, 26, 38, 38], fill=C('#ffe0a0'))
        for (x, y) in ((10, 10), (52, 12), (12, 50), (50, 52)): d.rectangle([x - 4, y - 4, x + 4, y + 4], fill=C('#f4f4f0', 200))
    # ---- 0.6
    def beast_cloak(d, body, ears, tail, n, horns=False):
        figure(d, 32, 36, 1.3, body)
        for i in range(min(n, 5)): d.rectangle([40 + i * 4, 12 + i * 7, 46 + i * 4, 18 + i * 7], fill=tail)
        if horns: d.polygon([(22, 14), (12, 4), (18, 18)], fill=ears); d.polygon([(42, 14), (52, 4), (46, 18)], fill=ears)
        else: d.rectangle([20, 6, 26, 14], fill=ears); d.rectangle([38, 6, 44, 14], fill=ears)
    @reg('matatabi_cloak')
    def _(d): beast_cloak(d, C('#1a2a6a'), C('#3a8af0'), C('#a0e0ff'), 2)
    @reg('isobu_cloak')
    def _(d):
        beast_cloak(d, C('#3a4a40'), C('#5a8a7a'), C('#f07a6a'), 3)
        for x in (24, 32, 40): d.rectangle([x - 2, 14, x + 2, 20], fill=C('#f07a6a'))
    @reg('son_goku_cloak')
    def _(d): beast_cloak(d, C('#5a1a0a'), C('#ff8a1a'), C('#a02a1a'), 4, horns=True)
    @reg('kokuo_cloak')
    def _(d): beast_cloak(d, C('#7a7a7a'), C('#d8c8a0'), C('#f0f4f4'), 5, horns=True)
    @reg('saiken_cloak')
    def _(d): beast_cloak(d, C('#5a7a3a'), C('#a8d878'), C('#e8f4d0'), 5)
    @reg('chomei_cloak')
    def _(d):
        figure(d, 32, 36, 1.3, C('#1a3a1a'))
        for k in (-1, 1): d.polygon([(32, 26), (32 + k * 30, 12), (32 + k * 26, 30)], fill=C('#9ae0c0'))
    @reg('will_o_wisp')
    def _(d):
        for (x, y, r) in ((18, 42, 8), (34, 24, 10), (50, 42, 7)):
            d.rectangle([x - r, y - r, x + r, y + r], fill=C('#3a8af0')); d.rectangle([x - r // 2, y - r // 2, x + r // 2, y + r // 2], fill=C('#a0e0ff'))
    @reg('cat_claws')
    def _(d):
        for i in range(3): d.line([(14 + i * 10, 8), (26 + i * 10, 56)], fill=C('#3a8af0'), width=6); d.line([(14 + i * 10, 8), (26 + i * 10, 56)], fill=C('#a0e0ff'), width=2)
    @reg('coral_spikes')
    def _(d):
        for i, h in enumerate((18, 30, 40, 26, 34)):
            x = 8 + i * 11; d.rectangle([x, 58 - h, x + 7, 58], fill=C('#f07a6a') if i % 2 else C('#e8e0d0'))
    @reg('shell_spin')
    def _(d):
        d.rectangle([12, 20, 52, 46], fill=C('#5a6a5a')); d.rectangle([18, 14, 46, 22], fill=C('#3a4a40'))
        for x in (20, 32, 44): d.rectangle([x - 2, 8, x + 2, 16], fill=C('#f07a6a'))
        for i in range(3): d.line([(4, 30 + i * 6), (12, 30 + i * 6)], fill=C('#e8e0d0'), width=2)
    @reg('magma_fist')
    def _(d):
        d.rectangle([28, 20, 56, 44], fill=C('#4a3a36')); d.rectangle([32, 24, 52, 40], fill=C('#ff8a1a'))
        for (x, y) in ((20, 30), (12, 34), (6, 28)): d.rectangle([x - 3, y - 3, x + 3, y + 3], fill=C('#ff8a1a'))
    @reg('steam_ram')
    def _(d):
        d.rectangle([24, 22, 54, 42], fill=C('#e8e8e0')); d.polygon([(46, 22), (58, 8), (52, 24)], fill=C('#d8c8a0'))
        for (x, y, r) in ((14, 26, 7), (8, 38, 6), (18, 44, 5)): d.rectangle([x - r, y - r, x + r, y + r], fill=C('#f0f4f4'))
    @reg('acid_bubbles')
    def _(d):
        for (x, y, r) in ((18, 40, 9), (36, 26, 8), (48, 44, 7), (28, 50, 5)):
            d.rectangle([x - r, y - r, x + r, y + r], fill=C('#a8d878')); d.rectangle([x - r + 2, y - r + 2, x - r + 5, y - r + 5], fill=C('#f0fae0'))
    @reg('scale_powder')
    def _(d):
        for i in range(18):
            x, y = 8 + (i * 13) % 48, 8 + (i * 29) % 48; d.rectangle([x, y, x + 4, y + 4], fill=C('#e8ffb0') if i % 2 else C('#7ac04a'))
    @reg('wing_gust')
    def _(d):
        for k in (-1, 1): d.polygon([(32, 34), (32 + k * 28, 14), (32 + k * 24, 38)], fill=C('#9ae0c0'))
        for i in range(3): d.line([(14 + i * 14, 46), (20 + i * 14, 58)], fill=C('#e8fff4'), width=3)
    @reg('gate_7')
    def _(d):
        figure(d, 32, 36, 1.2, C('#0a2a4a'))
        for i in range(7): d.rectangle([6 + i * 8, 4, 10 + i * 8, 10], fill=C('#5ab8ff') if i == 6 else C('#4caf3c'))
    @reg('daytime_tiger')
    def _(d):
        d.rectangle([14, 14, 50, 46], fill=C('#bfe8ff')); d.rectangle([18, 20, 46, 40], fill=C('#ffffff'))
        for x in (22, 38): d.rectangle([x, 24, x + 4, 28], fill=C('#1a2c5e'))
        d.polygon([(14, 14), (20, 4), (24, 14)], fill=C('#bfe8ff')); d.polygon([(40, 14), (44, 4), (50, 14)], fill=C('#bfe8ff'))
        for x in (24, 30, 36): d.rectangle([x, 40, x + 3, 46], fill=C('#1a2c5e'))
    @reg('flying_thunder_god')
    def _(d):
        d.rectangle([28, 6, 36, 40], fill=STEEL); d.polygon([(26, 40), (38, 40), (32, 58)], fill=STEEL)
        d.rectangle([12, 18, 26, 30], fill=PAPER); d.line([(15, 21), (23, 27)], fill=INK, width=2); d.line([(23, 21), (15, 27)], fill=INK, width=2)
        bolt(d, zig(40, 10, 58, 50, 4, 5, 6), PAL['lightning'], 3)
    @reg('hundred_seal')
    def _(d):
        disc(d, 32, 34, 24, SKIN); d.polygon([(32, 10), (40, 18), (32, 26), (24, 18)], fill=C('#b03ad0'))
        for i in range(4): d.line([(32, 26), (14 + i * 12, 54)], fill=C('#b03ad0'), width=2)
    @reg('white_snake')
    def _(d):
        pts = [(10, 50), (20, 40), (30, 46), (40, 34), (50, 40), (56, 26)]
        d.line(pts, fill=C('#e8e8f0'), width=9, joint='curve'); d.line(pts, fill=C('#ffffff'), width=4, joint='curve')
        d.rectangle([52, 20, 60, 28], fill=C('#ffffff')); d.rectangle([56, 22, 58, 24], fill=C('#c0303a'))
    @reg('mitotic_regen')
    def _(d):
        for (x, y, r) in ((22, 26, 12), (42, 26, 12), (32, 44, 12)): d.rectangle([x - r, y - r, x + r, y + r], fill=C('#3fd47a')); d.rectangle([x - 4, y - 4, x + 4, y + 4], fill=C('#bff7d2'))
    @reg('dust_cube')
    def _(d):
        d.rectangle([18, 18, 46, 46], fill=C('#e8eef2')); d.rectangle([24, 24, 40, 40], fill=C('#ffffff'))
        for (x, y) in ((8, 8), (54, 8), (8, 54), (54, 54)): d.line([(x, y), (32, 32)], fill=C('#a0e0ff'), width=2)
    @reg('primitive_world')
    def _(d):
        d.rectangle([6, 6, 58, 58], fill=C('#a0e0ff')); d.rectangle([12, 12, 52, 52], fill=C('#e8eef2')); d.rectangle([22, 22, 42, 42], fill=C('#ffffff'))

    # ---- 0.7
    @reg('kamui')
    def _(d):
        for i in range(5):
            r = 26 - i * 5; c = C('#2a1a3a') if i % 2 == 0 else C('#8a6ab0')
            d.rectangle([32 - r, 32 - r, 32 + r, 32 + r], outline=c, width=3)
        d.rectangle([28, 28, 36, 36], fill=C('#0a0610'))
    @reg('kotoamatsukami')
    def _(d):
        disc(d, 32, 32, 24, C('#e8e4dc')); disc(d, 32, 32, 14, C('#c0101a'))
        for i in range(4):
            a = math.radians(i * 90 + 45); d.line([(32, 32), (32 + math.cos(a) * 13, 32 + math.sin(a) * 13)], fill=INK, width=4)
        disc(d, 32, 32, 4, INK)
    @reg('impure_world')
    def _(d):
        d.rectangle([20, 6, 44, 58], fill=C('#4a3a2a')); d.rectangle([24, 10, 40, 54], fill=C('#2a2018'))
        figure(d, 32, 34, 0.9, C('#c8c0b0'))
        for (x, y) in ((12, 40), (52, 22)): d.rectangle([x - 3, y - 3, x + 3, y + 3], fill=C('#8a8478'))
    @reg('tailed_beast_mode')
    def _(d):
        d.rectangle([10, 22, 54, 50], fill=C('#e0601a')); d.rectangle([16, 8, 26, 22], fill=C('#e0601a')); d.rectangle([38, 8, 48, 22], fill=C('#e0601a'))
        for x in (20, 38): d.rectangle([x, 30, x + 6, 34], fill=C('#f8e040'))
        figure(d, 32, 14, 0.5, INK)

    # ---- 0.8
    def ringeye(d, cx, cy, r):
        d.rectangle([cx - r, cy - r, cx + r, cy + r], fill=C('#b8a0e8'))
        for k in range(1, 4):
            q = r - k * (r // 4)
            d.rectangle([cx - q, cy - q, cx + q, cy + q], outline=C('#3a2a5a'), width=2)
        d.rectangle([cx - 2, cy - 2, cx + 2, cy + 2], fill=C('#1a0e2a'))
    @reg('almighty_push')
    def _(d):
        ringeye(d, 32, 32, 12)
        for (x, y) in ((4, 30), (56, 30), (30, 4), (30, 56)): d.rectangle([x, y, x + 4, y + 4], fill=C('#e8e0ff'))
        for (x0, y0, x1, y1) in ((10, 32, 18, 32), (46, 32, 54, 32), (32, 10, 32, 18), (32, 46, 32, 54)): d.line([(x0, y0), (x1, y1)], fill=C('#e8e0ff'), width=3)
    @reg('universal_pull')
    def _(d):
        ringeye(d, 44, 32, 10)
        figure(d, 14, 34, 0.7, INK)
        for x in (22, 28): d.line([(x, 26), (x + 6, 32), (x, 38)], fill=C('#7a5ac8'), width=3)
    @reg('asura_path')
    def _(d):
        d.rectangle([8, 36, 30, 46], fill=C('#8a8a9a'))
        for i, (x, y) in enumerate(((36, 20), (46, 30), (40, 42), (52, 14))):
            d.rectangle([x, y, x + 8, y + 5], fill=C('#c8c8d8')); d.rectangle([x - 4, y + 1, x, y + 4], fill=C('#ffb040'))
    @reg('human_path')
    def _(d):
        figure(d, 24, 36, 1.0, INK)
        d.rectangle([34, 22, 46, 34], fill=C('#d8d8ec')); d.rectangle([46, 26, 56, 30], fill=C('#b8a0e8'))
    @reg('animal_path')
    def _(d):
        d.rectangle([10, 26, 44, 46], fill=C('#5a4a3a')); d.rectangle([40, 18, 54, 32], fill=C('#5a4a3a'))
        d.rectangle([44, 22, 50, 28], fill=C('#b8a0e8')); d.rectangle([14, 46, 20, 54], fill=C('#5a4a3a')); d.rectangle([34, 46, 40, 54], fill=C('#5a4a3a'))
    @reg('preta_path')
    def _(d):
        figure(d, 32, 38, 1.0, INK)
        d.rectangle([12, 14, 52, 18], fill=C('#b8a0e8')); d.rectangle([12, 14, 16, 50], fill=C('#b8a0e8')); d.rectangle([48, 14, 52, 50], fill=C('#b8a0e8'))
        for (x, y) in ((6, 6), (54, 6)): d.rectangle([x, y, x + 5, y + 5], fill=C('#5aa8ff'))
    @reg('naraka_path')
    def _(d):
        d.rectangle([14, 20, 50, 54], fill=C('#2a1a3a')); d.rectangle([20, 26, 44, 40], fill=C('#4a3a5a'))
        for x in (16, 26, 36, 46): d.rectangle([x, 10, x + 4, 20], fill=C('#e0c040'))
        d.rectangle([24, 30, 28, 34], fill=C('#c8141e')); d.rectangle([36, 30, 40, 34], fill=C('#c8141e'))
    @reg('wood_golem')
    def _(d):
        d.rectangle([20, 18, 44, 44], fill=C('#8a6a3a')); d.rectangle([24, 6, 40, 18], fill=C('#8a6a3a'))
        d.rectangle([8, 20, 18, 40], fill=C('#6a4a2a')); d.rectangle([46, 20, 56, 40], fill=C('#6a4a2a'))
        d.rectangle([22, 44, 30, 58], fill=C('#6a4a2a')); d.rectangle([34, 44, 42, 58], fill=C('#6a4a2a'))
        d.rectangle([28, 10, 31, 13], fill=C('#5a9a3a')); d.rectangle([33, 10, 36, 13], fill=C('#5a9a3a'))
    @reg('thousand_arms')
    def _(d):
        d.rectangle([26, 10, 38, 56], fill=C('#8a6a3a'))
        for i in range(6):
            y = 12 + i * 7
            d.rectangle([8 + i % 2 * 3, y, 26, y + 4], fill=C('#c8a066')); d.rectangle([38, y, 56 - i % 2 * 3, y + 4], fill=C('#c8a066'))
    @reg('gate_8')
    def _(d):
        figure(d, 32, 36, 1.2, C('#4a0a0a'))
        for i in range(8): d.rectangle([2 + i * 8, 4, 6 + i * 8, 10], fill=C('#ff3a2a') if i == 7 else C('#4caf3c'))
        for (x, y) in ((14, 20), (48, 22), (20, 50), (44, 48)): d.rectangle([x, y, x + 4, y + 4], fill=C('#ff6a5a'))
    @reg('night_guy')
    def _(d):
        for i in range(8): d.rectangle([4 + i * 6, 52 - i * 6, 14 + i * 6, 58 - i * 6], fill=C('#c8141e') if i % 2 == 0 else C('#ff6a5a'))
        figure(d, 14, 40, 0.8, INK)
    @reg('reaper_seal')
    def _(d):
        d.rectangle([14, 6, 50, 50], fill=C('#d8d8ec')); d.rectangle([20, 12, 44, 30], fill=C('#ffffff'))
        d.rectangle([24, 18, 28, 22], fill=C('#c8141e')); d.rectangle([36, 18, 40, 22], fill=C('#c8141e'))
        d.rectangle([28, 34, 36, 58], fill=C('#5a3a8a')); d.rectangle([10, 40, 54, 44], fill=INK)

    # ---- 0.9
    @reg('chibaku_tensei')
    def _(d):
        d.rectangle([20, 8, 44, 32], fill=C('#5a4a3a')); d.rectangle([24, 12, 40, 28], fill=C('#7a6a5a')); d.rectangle([29, 17, 35, 23], fill=C('#0a0610'))
        for (x, y) in ((10, 50), (22, 44), (40, 46), (52, 52)): d.rectangle([x, y, x + 6, y + 6], fill=C('#7a6a5a'))
        for x in (14, 26, 44): d.line([(x + 2, 44), (30, 32)], fill=C('#b8a0e8'), width=1)
    @reg('steel_skin')
    def _(d):
        figure(d, 32, 36, 1.2, C('#5a6068'))
        for (x, y) in ((20, 22), (40, 26), (28, 44)): d.rectangle([x, y, x + 4, y + 4], fill=C('#c8d0d8'))
    @reg('steel_limbs')
    def _(d):
        d.rectangle([10, 26, 40, 38], fill=C('#5a6068')); d.rectangle([40, 22, 54, 42], fill=C('#8a96a8')); d.rectangle([44, 26, 50, 30], fill=C('#c8d0d8'))
    @reg('steel_spear')
    def _(d):
        for i in range(6): d.rectangle([6 + i * 8, 44 - i * 6, 14 + i * 8, 50 - i * 6], fill=C('#8a96a8') if i % 2 else C('#5a6068'))
        d.polygon([(52, 6), (60, 10), (54, 18)], fill=C('#c8d0d8'))

    # ---- 1.0
    def orbs_row(d, y, n=5):
        for i in range(n): d.rectangle([8 + i * 10, y, 14 + i * 10, y + 6], fill=C('#0a0610'))
    @reg('six_paths_mode')
    def _(d):
        figure(d, 32, 38, 1.2, C('#f0d060')); orbs_row(d, 6)
    @reg('truth_orbs')
    def _(d):
        for (x, y) in ((10, 40), (26, 28), (44, 16)): d.rectangle([x, y, x + 10, y + 10], fill=C('#0a0610')); d.rectangle([x + 2, y + 2, x + 4, y + 4], fill=C('#6a6a88'))
    @reg('six_rasengan')
    def _(d):
        d.rectangle([18, 18, 46, 46], fill=C('#5aa8ff')); d.rectangle([24, 24, 40, 40], fill=C('#d6ecff'))
        for (x, y) in ((8, 8), (50, 8), (8, 50), (50, 50)): d.rectangle([x, y, x + 6, y + 6], fill=C('#0a0610'))
    @reg('six_heal')
    def _(d):
        d.rectangle([26, 10, 38, 54], fill=C('#3fd47a')); d.rectangle([10, 26, 54, 38], fill=C('#3fd47a')); orbs_row(d, 2, 3)
    @reg('tenseigan_orbs')
    def _(d):
        d.rectangle([14, 14, 50, 50], fill=C('#7ac8ff')); d.rectangle([22, 22, 42, 42], fill=C('#e8f6ff'))
        for (x, y) in ((28, 4), (28, 54)): d.rectangle([x, y, x + 8, y + 6], fill=C('#0a0610'))
    @reg('tenseigan_gravity')
    def _(d):
        d.rectangle([26, 26, 38, 38], fill=C('#0a0610'))
        for (x0, y0) in ((6, 6), (52, 6), (6, 52), (52, 52)): d.line([(x0 + 3, y0 + 3), (32, 32)], fill=C('#7ac8ff'), width=3)
    @reg('tenseigan_mode')
    def _(d):
        figure(d, 32, 36, 1.2, C('#f0d060'))
        for (x, y) in ((10, 20), (50, 20), (10, 44), (50, 44)): d.rectangle([x, y, x + 5, y + 5], fill=C('#7ac8ff'))
    @reg('jogan_sight')
    def _(d):
        d.rectangle([8, 22, 56, 42], fill=C('#e0ecff')); d.rectangle([24, 22, 40, 42], fill=C('#5a9aff')); d.rectangle([29, 27, 35, 37], fill=C('#14204a'))
    @reg('rift_step')
    def _(d):
        for i in range(6): d.rectangle([28 + (i % 2) * 4, 6 + i * 9, 34 + (i % 2) * 4, 14 + i * 9], fill=C('#5a9aff'))
        figure(d, 14, 40, 0.7, INK)
    @reg('rift_gate')
    def _(d):
        for x0 in (8, 40):
            d.rectangle([x0, 10, x0 + 16, 54], fill=C('#14204a')); d.rectangle([x0 + 4, 14, x0 + 12, 50], fill=C('#a0f0ff'))

    # ---- 1.1
    def diamond(d, cx, cy, r, c): d.polygon([(cx, cy - r), (cx + r, cy), (cx, cy + r), (cx - r, cy)], fill=c)
    @reg('karma_absorb')
    def _(d):
        d.rectangle([14, 14, 50, 50], fill=C('#d8a47a')); diamond(d, 32, 32, 10, C('#1a0e2a')); diamond(d, 32, 32, 4, C('#7a5ac8'))
    @reg('karma_release')
    def _(d):
        diamond(d, 14, 32, 8, C('#1a0e2a'))
        for i in range(5): d.rectangle([22 + i * 8, 28, 28 + i * 8, 36], fill=C('#7a5ac8') if i % 2 else C('#e8e0ff'))
    @reg('karma_mark')
    def _(d):
        figure(d, 32, 36, 1.2, INK)
        for (x, y) in ((22, 20), (42, 24), (30, 44), (40, 46)): diamond(d, x, y, 4, C('#1a0e2a'))
    @reg('iron_spikes')
    def _(d):
        for i in range(6): d.polygon([(4 + i * 10, 56), (9 + i * 10, 56 - 10 - i * 5), (14 + i * 10, 56)], fill=C('#2a2a30'))
    @reg('iron_arm')
    def _(d):
        d.rectangle([6, 28, 36, 40], fill=C('#2a2a30')); d.rectangle([36, 20, 56, 46], fill=C('#4a4a58')); d.rectangle([40, 24, 46, 30], fill=C('#a07ad0'))
    @reg('iron_wall')
    def _(d):
        for x in range(4):
            for y in range(4): d.rectangle([8 + x * 12, 10 + y * 11, 18 + x * 12, 19 + y * 11], fill=C('#2a2a30') if (x + y) % 2 else C('#4a4a58'))
    @reg('purple_bolt')
    def _(d):
        pts = [(6, 32), (20, 24), (30, 38), (44, 22), (58, 32)]
        d.line(pts, fill=C('#8a4ae0'), width=7); d.line(pts, fill=C('#e0c8ff'), width=3)
    @reg('lightning_hound')
    def _(d):
        d.rectangle([12, 28, 42, 42], fill=C('#8a4ae0')); d.rectangle([38, 20, 54, 34], fill=C('#8a4ae0')); d.rectangle([46, 24, 50, 28], fill=C('#ffffff'))
        for x in (14, 34): d.rectangle([x, 42, x + 5, 52], fill=C('#8a4ae0'))
    @reg('purple_storm')
    def _(d):
        d.rectangle([6, 4, 58, 14], fill=C('#4a3a5a'))
        for x in (12, 30, 48): d.line([(x, 14), (x - 4, 30), (x + 3, 34), (x - 2, 56)], fill=C('#e0c8ff'), width=3)


    # ---- 1.1 polish: roster gaps
    @reg('chakra_scalpel')
    def _(d):
        d.rectangle([10, 26, 34, 40], fill=C('#d8a47a'))
        for i, y in enumerate((24, 31, 38)): d.rectangle([34, y, 56, y + 4], fill=C('#4ae0c0') if i != 1 else C('#c8fff0'))
    @reg('shadow_shuriken')
    def _(d):
        for (cx, cy, s, col) in ((40, 26, 20, '#3a3a44'), (24, 42, 13, '#b0b0c0')):
            d.polygon([(cx, cy - s), (cx + 4, cy - 4), (cx + s, cy), (cx + 4, cy + 4), (cx, cy + s), (cx - 4, cy + 4), (cx - s, cy), (cx - 4, cy - 4)], fill=C(col))
    @reg('tree_binding_death')
    def _(d):
        figure(d, 32, 38, 1.1, C('#2a2a34'))
        for x in (12, 48): d.rectangle([x, 8, x + 6, 60], fill=C('#5a3a1e'))
        for y in (20, 34, 48): d.line([(14, y), (50, y + 6)], fill=C('#8a6a3a'), width=4)
        d.rectangle([20, 2, 44, 12], fill=C('#3a7a2a'))
    @reg('sea_of_shadows')
    def _(d):
        for x in range(8):
            for y in range(4): d.rectangle([x * 8, 32 + y * 8, x * 8 + 7, 39 + y * 8], fill=C('#0a0a12') if (x + y) % 2 else C('#3a3a5a'))
        figure(d, 32, 26, 0.9, C('#6a6a8a'))
    @reg('barrier_formation')
    def _(d):
        d.rectangle([8, 10, 56, 56], outline=C('#8a3ae0'), width=5)
        d.rectangle([14, 16, 50, 50], fill=C('#8a3ae0', 90))
        for (x, y) in ((8, 10), (52, 10), (8, 52), (52, 52)): d.rectangle([x - 2, y - 2, x + 6, y + 6], fill=C('#e0b0ff'))
    @reg('tomoe_genjutsu')
    def _(d):
        eye(d, C('#c0141e'))
        for x in (18, 32, 46): d.rectangle([x - 4, 8, x + 4, 16], fill=C('#101010'))
    @reg('vacuum_palm')
    def _(d):
        d.rectangle([6, 24, 22, 44], fill=C('#d8a47a'))
        for i in range(4): d.rectangle([26 + i * 9, 18 + i * 2, 31 + i * 9, 50 - i * 2], fill=C('#e8f4ff') if i % 2 else C('#a7d8ff'))
    @reg('twin_lion_fists')
    def _(d):
        for x in (8, 36):
            d.rectangle([x, 20, x + 20, 44], fill=C('#5aa0ff')); d.rectangle([x + 4, 14, x + 9, 20], fill=C('#5aa0ff')); d.rectangle([x + 12, 14, x + 17, 20], fill=C('#5aa0ff'))
            d.rectangle([x + 4, 26, x + 8, 30], fill=C('#ffffff')); d.rectangle([x + 12, 26, x + 16, 30], fill=C('#ffffff'))
    @reg('clematis_dance')
    def _(d):
        d.polygon([(32, 4), (38, 40), (26, 40)], fill=C('#eae2cc'))
        for i in range(5): d.polygon([(6 + i * 12, 60), (12 + i * 12, 46 - (i % 2) * 6), (18 + i * 12, 60)], fill=C('#a89e86'))
    @reg('c2_dragon')
    def _(d):
        d.rectangle([20, 22, 44, 34], fill=C('#e8dcc0')); d.rectangle([44, 18, 56, 30], fill=C('#e8dcc0')); d.rectangle([6, 26, 20, 30], fill=C('#8a7a5a'))
        d.polygon([(26, 22), (14, 6), (36, 22)], fill=C('#8a7a5a')); d.polygon([(30, 22), (42, 6), (40, 22)], fill=C('#8a7a5a'))
        for x in (22, 34, 46): d.rectangle([x, 44, x + 6, 50], fill=C('#ffb040'))
    @reg('wood_clone')
    def _(d):
        figure(d, 22, 36, 1.0, C('#2a2a34')); figure(d, 42, 36, 1.0, C('#8a6a3a'))
        d.rectangle([38, 52, 46, 60], fill=C('#5a3a1e'))

    # ---------------------------------------------------------------- 1.3 Puppet Master path
    PW, PWL, CL, ST, TH = C('#8a5a32'), C('#b07a44'), C('#3a2a44'), C('#c8cfd9'), C('#7fd0ff')
    def puppet(d, cx, cy, s=1.0, c=PW):
        d.rectangle([cx - 6 * s, cy - 18 * s, cx + 6 * s, cy - 6 * s], fill=c); d.rectangle([cx - 3 * s, cy - 14 * s, cx - 1 * s, cy - 12 * s], fill=C('#7a1a1a'))
        d.rectangle([cx + 1 * s, cy - 14 * s, cx + 3 * s, cy - 12 * s], fill=C('#7a1a1a'))
        d.rectangle([cx - 8 * s, cy - 6 * s, cx + 8 * s, cy + 10 * s], fill=CL)
        d.rectangle([cx - 14 * s, cy - 4 * s, cx - 9 * s, cy + 8 * s], fill=c); d.rectangle([cx + 9 * s, cy - 4 * s, cx + 14 * s, cy + 8 * s], fill=c)
        d.rectangle([cx - 6 * s, cy + 10 * s, cx - 2 * s, cy + 22 * s], fill=c); d.rectangle([cx + 2 * s, cy + 10 * s, cx + 6 * s, cy + 22 * s], fill=c)
    def threads(d, x0, y0, pts):
        for (x, y) in pts: d.line([(x0, y0), (x, y)], fill=TH, width=1)
    @reg('puppet_technique')
    def _(d):
        puppet(d, 34, 38, 1.1); threads(d, 34, 2, ((22, 30), (46, 30), (34, 18)))
        for x in (26, 34, 42): disc(d, x, 4, 3, TH)
    @reg('chakra_threads')
    def _(d):
        d.polygon([(6, 52), (12, 40), (22, 38), (24, 48), (16, 58)], fill=SKIN)
        for (x, y) in ((58, 8), (60, 24), (56, 40)): d.line([(20, 42), (x, y)], fill=TH, width=2); disc(d, x, y, 3, C('#ffffff'))
    @reg('poison_mist_puppet')
    def _(d):
        puppet(d, 32, 34, 0.9)
        for (x, y, r) in ((14, 20, 10), (50, 18, 11), (12, 48, 9), (52, 50, 10), (32, 10, 8)): disc(d, x, y, r, C('#8a3aa8', 200))
    @reg('iron_maiden')
    def _(d):
        d.rectangle([14, 6, 50, 60], fill=PW); d.rectangle([18, 10, 46, 56], fill=C('#2a1e14'))
        for y in range(14, 54, 8): d.polygon([(18, y), (28, y + 3), (18, y + 6)], fill=ST); d.polygon([(46, y), (36, y + 3), (46, y + 6)], fill=ST)
    @reg('puppet_army')
    def _(d):
        for i, (x, y) in enumerate(((14, 40), (32, 34), (50, 40), (22, 56), (42, 56))): puppet(d, x, y, 0.55, PWL if i % 2 else PW)
        threads(d, 32, 2, ((14, 30), (32, 24), (50, 30)))

    return I

def finish(im, n=16):
    small = im.resize((n, n), Image.LANCZOS)
    a = np.array(small).astype(np.int32)
    alpha = a[..., 3]; solid = alpha > 90
    a[..., 3] = np.where(solid, 255, 0)
    out = a.copy()
    for y in range(n):
        for x in range(n):
            if solid[y, x]: continue
            if any(0 <= y + dy < n and 0 <= x + dx < n and solid[y + dy, x + dx] for dy, dx in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                out[y, x] = (8, 9, 12, 255)
    return Image.fromarray(out.clip(0, 255).astype(np.uint8), 'RGBA')

def sign_icons():
    import gen_hand_sign as G, preview_signs as P
    os.makedirs(os.path.join(OUT, 'sign'), exist_ok=True)
    out = []
    for name in G.ORDER:
        im = P.render(G.SIGNS[name], 'front', size=160, scale=9).convert('RGBA')
        a = np.array(im).astype(np.int32)
        bg = (np.abs(a[..., :3] - np.array([32, 34, 40])).sum(-1) < 6)
        lum = a[..., :3].mean(-1)
        g = np.clip(90 + lum * 0.75, 0, 255)
        rgba = np.stack([g, g, g, np.where(bg, 0, 255)], -1).astype(np.uint8)
        img = Image.fromarray(rgba, 'RGBA'); bb = img.getbbox()
        img = img.crop(bb); w, h = img.size; side = max(w, h) + 8
        sq = Image.new('RGBA', (side, side), (0, 0, 0, 0)); sq.paste(img, ((side - w) // 2, (side - h) // 2))
        sq = sq.resize((32, 32), Image.LANCZOS)
        sq.save(os.path.join(OUT, 'sign', name + '.png')); out.append(sq)
    return out

def art():
    """Menu art (1.2.0): the same painting as each icon kept at 32x32, shown large on the loadout cards and the detail
    panel of the Jutsu Scroll. Writes only textures/gui/jutsu_art, so the 16x16 icons stay byte-for-byte as they were."""
    os.makedirs(os.path.join(OUT, 'jutsu_art'), exist_ok=True)
    done = []
    for name, f in ICONS().items():
        im, d = new(); f(d); ic = finish(im, 32); ic.save(os.path.join(OUT, 'jutsu_art', name + '.png')); done.append((name, ic))
    if '--preview' in sys.argv:
        p = sys.argv[sys.argv.index('--preview') + 1]
        cols = 16; rows = (len(done) + cols - 1) // cols
        sheet = Image.new('RGBA', (cols * 70, rows * 70), (40, 34, 26, 255))
        for i, (n, ic) in enumerate(done): sheet.paste(ic.resize((64, 64), Image.NEAREST), ((i % cols) * 70 + 3, (i // cols) * 70 + 3), ic.resize((64, 64), Image.NEAREST))
        sheet.save(p)
    print('menu art: %d jutsu' % len(done))

def main():
    if '--art' in sys.argv: return art()
    os.makedirs(os.path.join(OUT, 'jutsu'), exist_ok=True)
    I = ICONS(); done = []
    for name, f in I.items():
        im, d = new(); f(d); ic = finish(im); ic.save(os.path.join(OUT, 'jutsu', name + '.png')); done.append((name, ic))
    signs = sign_icons()
    if '--preview' in sys.argv:
        p = sys.argv[sys.argv.index('--preview') + 1]
        cols = 10; rows = (len(done) + cols - 1) // cols
        sheet = Image.new('RGBA', (cols * 72, rows * 72 + 80), (40, 34, 26, 255))
        for i, (n, ic) in enumerate(done): sheet.paste(ic.resize((64, 64), Image.NEAREST), ((i % cols) * 72 + 4, (i // cols) * 72 + 4), ic.resize((64, 64), Image.NEAREST))
        for i, s in enumerate(signs): sheet.paste(s.resize((48, 48), Image.NEAREST), (i * 52 + 4, rows * 72 + 16), s.resize((48, 48), Image.NEAREST))
        sheet.save(p)
    print('icons: %d jutsu, %d signs' % (len(done), len(signs)))

if __name__ == '__main__':
    main()
