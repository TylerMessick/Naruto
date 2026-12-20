#!/usr/bin/env python3
"""The Shinobi Path arsenal: every weapon as a blocky 3D item model with its Epic Fight weapon type.

Each weapon is built from boxes along a vertical axis (grip at the pivot, blade up) and the whole model is turned 45
degrees, so it sits in the hand exactly like a vanilla handheld sprite and Epic Fight holds it the same way. Each weapon
gets a 16x16 palette texture of 2x2 colour cells (the box faces sample one cell each), its Epic Fight capability JSON,
and, for the new weapons, the Java registration (gear/ArsenalGen.java), a Ninja Workbench recipe and English names.

Run: python3 tools/art/gen_arsenal.py   (after tools/data/gen_gear.py, which writes the older flat models)
"""
import json, math, os, sys
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..')
RES = os.path.join(ROOT, 'src', 'main', 'resources')
NS = 'shinobipath'
PX, PY, PZ = 2.0, 2.0, 8.0   # pivot: the grip, bottom-left like a handheld sprite

C = {
    'steel': (196, 203, 214), 'steel_d': (132, 140, 154), 'edge': (236, 241, 248), 'black': (30, 30, 36),
    'wrap': (44, 44, 58), 'wrap_l': (214, 212, 200), 'gold': (214, 172, 62), 'gold_d': (150, 112, 40),
    'brown': (104, 68, 40), 'wood': (152, 106, 62), 'wood_d': (110, 76, 44), 'red': (176, 32, 38), 'red_d': (104, 16, 22),
    'bone': (238, 232, 212), 'bone_d': (196, 188, 164), 'blue': (122, 162, 204), 'blue_d': (70, 100, 142),
    'shark': (78, 108, 150), 'shark_d': (52, 74, 108), 'bandage': (226, 216, 190), 'purple': (118, 62, 150),
    'cream': (236, 226, 196), 'green': (72, 132, 84), 'bolt': (150, 212, 255), 'bolt_l': (220, 242, 255),
    'paper': (232, 216, 170), 'rope': (182, 150, 98), 'chain': (112, 118, 130), 'jade': (88, 172, 142),
    'glow': (246, 250, 255), 'orange': (230, 130, 40), 'iron': (80, 84, 92), 'tan': (196, 160, 110),
    'teal': (60, 150, 160), 'pink': (220, 120, 150), 'leaf': (90, 150, 70), 'ink': (16, 16, 20),
}


class W:
    """One weapon: boxes in the upright frame (x across, y along, z depth), all centred on the pivot line."""

    def __init__(self, name):
        self.name, self.boxes = name, []

    def box(self, x0, x1, y0, y1, z0, z1, c):
        self.boxes.append((min(x0, x1), max(x0, x1), min(y0, y1), max(y0, y1), min(z0, z1), max(z0, z1), c))
        return self

    def bar(self, y0, y1, w, c, d=None, dx=0.0, dz=0.0):
        d = w if d is None else d
        return self.box(PX + dx - w / 2, PX + dx + w / 2, y0, y1, PZ + dz - d / 2, PZ + dz + d / 2, c)

    def taper(self, y0, y1, w0, w1, c, d=0.6, steps=4, dx=0.0):
        """A blade narrowing from w0 to w1 in steps (blocky taper)."""
        h = (y1 - y0) / steps
        for i in range(steps):
            w = w0 + (w1 - w0) * i / max(1, steps - 1)
            self.bar(y0 + h * i, y0 + h * (i + 1), w, c, d, dx)
        return self

    def wrap(self, y0, y1, w, c1='wrap', c2='wrap_l', n=None):
        """A wrapped grip: dark bands with light diamonds."""
        n = n or max(2, int((y1 - y0) / 1.5))
        h = (y1 - y0) / n
        for i in range(n):
            self.bar(y0 + h * i, y0 + h * (i + 1), w if i % 2 else w + 0.15, c1 if i % 2 else c2, w if i % 2 else w * 0.7)
            if not i % 2:
                self.bar(y0 + h * i, y0 + h * (i + 1), w, c1, w)
        return self

    def star(self, r, arm, c, c2, d=0.5, hole='black'):
        """A flat four-point throwing star in the x/y plane around the pivot."""
        self.bar(PY - arm / 2 - 0.0, PY + arm / 2, 2.2, c, d)
        for k in range(1, int(r)):
            wv = max(0.4, arm * (1 - k / r))
            self.box(PX - wv / 2, PX + wv / 2, PY + k - 0.5, PY + k + 0.5, PZ - d / 2, PZ + d / 2, c)
            self.box(PX - wv / 2, PX + wv / 2, PY - k - 0.5, PY - k + 0.5, PZ - d / 2, PZ + d / 2, c)
            self.box(PX + k - 0.5, PX + k + 0.5, PY - wv / 2, PY + wv / 2, PZ - d / 2, PZ + d / 2, c)
            self.box(PX - k - 0.5, PX - k + 0.5, PY - wv / 2, PY + wv / 2, PZ - d / 2, PZ + d / 2, c)
        self.box(PX - 0.6, PX + 0.6, PY - 0.6, PY + 0.6, PZ - d / 2 - 0.1, PZ + d / 2 + 0.1, hole)
        self.box(PX - 1.2, PX + 1.2, PY - 1.2, PY + 1.2, PZ - d / 2 - 0.05, PZ + d / 2 + 0.05, c2)
        return self


# ---------------------------------------------------------------------------------------------- weapon builders

def katana(n='katana', blade=18, guard='gold', wrapc=('wrap', 'wrap_l'), steel='steel', tip=1.5, w=1.2):
    m = W(n)
    m.bar(-2.2, -1.2, 1.7, 'gold_d').wrap(-1.2, 5, 1.5, *wrapc)
    m.bar(5, 5.7, 4.2, guard, 3.6).bar(5.7, 6.4, 1.6, 'gold')
    m.bar(6.4, 6.4 + blade, w, steel, 0.5).bar(6.4, 6.4 + blade, 0.35, 'edge', 0.55, dx=w / 2 - 0.1)
    m.taper(6.4 + blade, 6.4 + blade + tip, w * 0.8, 0.3, steel, 0.45, 3)
    return m


def straight(n, blade=17, w=1.3, guard='black', steel='steel', square=True, wrapc=('black', 'red_d')):
    m = W(n)
    m.bar(-2, -1, 1.6, 'iron').wrap(-1, 5, 1.5, *wrapc)
    m.bar(5, 5.8, 4.0 if square else 3.0, guard, 4.0 if square else 3.0)
    m.bar(5.8, 5.8 + blade, w, steel, 0.5).bar(5.8, 5.8 + blade, 0.35, 'edge', 0.55, dx=w / 2 - 0.1)
    m.box(PX - w / 2, PX + w / 2, 5.8 + blade, 5.8 + blade + 1.2, PZ - 0.25, PZ + 0.25, steel)
    m.box(PX - w / 2, PX, 5.8 + blade + 1.2, 5.8 + blade + 2.0, PZ - 0.2, PZ + 0.2, steel)
    return m


def kunai_shape(n, scale=1.0, steel='steel_d', ring='iron', prongs=False):
    m = W(n)
    s = scale
    # ring pommel
    m.box(PX - 1.0 * s, PX + 1.0 * s, -3.4 * s, -3.0 * s, PZ - 0.25, PZ + 0.25, ring)
    m.box(PX - 1.0 * s, PX - 0.6 * s, -3.4 * s, -1.6 * s, PZ - 0.25, PZ + 0.25, ring)
    m.box(PX + 0.6 * s, PX + 1.0 * s, -3.4 * s, -1.6 * s, PZ - 0.25, PZ + 0.25, ring)
    m.box(PX - 1.0 * s, PX + 1.0 * s, -2.0 * s, -1.6 * s, PZ - 0.25, PZ + 0.25, ring)
    m.wrap(-1.6 * s, 3 * s, 1.0 * s, 'wrap', 'wrap_l')
    m.taper(3 * s, 10.5 * s, 2.2 * s, 0.4 * s, steel, 0.5, 5)
    m.bar(3 * s, 9 * s, 0.4 * s, 'edge', 0.55)
    if prongs:
        for dx in (-1.6 * s, 1.6 * s):
            m.box(PX + dx - 0.35 * s, PX + dx + 0.35 * s, 2.6 * s, 7.5 * s, PZ - 0.25, PZ + 0.25, steel)
            m.box(PX + dx - 0.2 * s, PX + dx + 0.2 * s, 7.5 * s, 8.5 * s, PZ - 0.2, PZ + 0.2, 'edge')
        m.box(PX - 1.9 * s, PX + 1.9 * s, 2.6 * s, 3.2 * s, PZ - 0.3, PZ + 0.3, steel)
        m.bar(-1.6 * s, 3 * s, 1.2 * s, 'gold', 0.6)  # inscription wrap
    return m


def pole(n, y0, y1, w, c, cap='iron'):
    m = W(n)
    m.bar(y0, y1, w, c)
    m.bar(y0 - 0.8, y0, w + 0.3, cap).bar(y1, y1 + 0.6, w + 0.3, cap)
    return m


def build():
    out = {}

    def add(m, ef, **kw):
        out[m.name] = (m, ef, kw)

    # ------------------------------------------------------------ existing weapons (flat until now)
    add(katana('katana'), 'uchigatana')
    m = W('chakra_blade')  # Asuma's trench knives
    m.wrap(-1.5, 3.5, 1.6, 'black', 'iron')
    m.box(PX + 0.8, PX + 1.6, -1.8, 3.8, PZ - 0.4, PZ + 0.4, 'steel_d').box(PX - 1.6, PX + 1.6, -2.2, -1.5, PZ - 0.4, PZ + 0.4, 'steel_d')
    m.box(PX - 1.6, PX + 1.6, 3.5, 4.2, PZ - 0.45, PZ + 0.45, 'steel_d')
    m.taper(4.2, 13, 2.4, 0.5, 'steel', 0.5, 5).bar(4.2, 11.5, 0.4, 'bolt', 0.6)
    add(m, 'dagger')
    m = pole('bo_staff', -13, 27, 1.2, 'wood')
    m.wrap(0, 4, 1.35, 'red_d', 'wood_d')
    add(m, 'spear')
    m = W('kubikiribocho')  # Zabuza's cleaver: huge blade with a round hole and a notch
    m.wrap(-5, 5, 1.4, 'wrap', 'bandage').bar(5, 5.8, 2.4, 'iron', 2.0)
    m.box(PX - 0.7, PX + 9.5, 5.8, 21.5, PZ - 0.35, PZ + 0.35, 'steel')
    m.box(PX - 0.7, PX + 4.6, 21.5, 26.0, PZ - 0.35, PZ + 0.35, 'steel')
    m.box(PX + 8.0, PX + 9.5, 21.5, 26.0, PZ - 0.35, PZ + 0.35, 'steel')
    m.box(PX - 0.7, PX + 9.5, 26.0, 28.5, PZ - 0.35, PZ + 0.35, 'steel')
    m.box(PX + 9.5, PX + 10.0, 5.8, 28.5, PZ - 0.3, PZ + 0.3, 'edge')
    m.box(PX - 0.9, PX + 0.4, 9.0, 12.0, PZ - 0.36, PZ + 0.36, 'steel_d')  # half-moon notch
    add(m, 'greatsword', third=1.15)
    m = W('giant_fan')  # Temari's folded fan carried like a club
    m.bar(-2, 26, 3.4, 'cream', 1.8).bar(26, 27, 3.6, 'iron', 2.0).bar(-3, -2, 3.6, 'iron', 2.0)
    for y in (8, 15, 22):
        m.box(PX - 1.0, PX + 1.0, y - 1, y + 1, PZ - 1.0, PZ + 1.0, 'purple')
    for k in range(-1, 2):
        m.box(PX - 1.8, PX + 1.8, 2 + k * 9 + 4, 2 + k * 9 + 4.3, PZ - 0.95, PZ + 0.95, 'tan')
    add(m, 'greatsword')
    add(straight('kusanagi', blade=17, w=0.95, guard='black', square=False, wrapc=('black', 'iron')), 'uchigatana')
    m = pole('zealot_scythe', -9, 26, 1.0, 'red_d')  # three red blades
    for i, y in enumerate((24.5, 20.0, 15.5)):
        for k in range(6 - i):
            m.box(PX + 0.5 + k, PX + 1.5 + k, y - k * 0.55, y + 1.6 - k * 0.35, PZ - 0.3, PZ + 0.3, 'red')
        m.box(PX + 0.5 + 5 - i, PX + 1.2 + 5 - i, y - 3.2, y - 2.0, PZ - 0.25, PZ + 0.25, 'red_d')
    add(m, 'greatsword')
    m = W('samehada')  # bandaged scaly club with a skull-shaped grip end
    m.bar(-5, -3.5, 2.4, 'bone').wrap(-3.5, 4, 1.6, 'wrap', 'shark_d')
    m.bar(4, 27, 6.0, 'shark', 5.0).bar(27, 28.5, 4.6, 'shark', 3.6)
    for y in range(5, 27, 2):
        for xo in (-2.6, 0.0, 2.6):
            m.box(PX + xo - 0.4 + (0.8 if (y // 2) % 2 else 0), PX + xo + 0.4 + (0.8 if (y // 2) % 2 else 0), y, y + 1, PZ + 2.5, PZ + 3.0, 'shark_d')
    for y in (8, 16, 24):
        m.box(PX - 3.1, PX + 3.1, y, y + 1.2, PZ - 2.6, PZ + 2.6, 'bandage')
    add(m, 'greatsword', third=1.1)
    m = W('hiramekarei')  # twin-handled broad sword
    m.wrap(-6, 1, 1.2, 'wrap', 'blue_d').bar(1, 2.2, 2.4, 'blue_d').wrap(2.2, 8, 1.2, 'wrap', 'blue_d')
    m.bar(8, 9, 3.0, 'iron')
    m.taper(9, 28, 7.0, 4.0, 'blue', 0.7, 5).bar(9, 26, 0.5, 'edge', 0.75, dx=3.2)
    add(m, 'greatsword', third=1.1)
    m = W('kiba')  # lightning fang: saw-toothed blade
    m.wrap(-2, 5, 1.4, 'black', 'bolt').bar(5, 5.8, 3.2, 'iron', 2.2)
    m.bar(5.8, 21, 1.8, 'bolt', 0.5)
    for i, y in enumerate(range(6, 21, 2)):
        m.box(PX + (0.9 if i % 2 else -1.7), PX + (1.7 if i % 2 else -0.9), y, y + 1.4, PZ - 0.25, PZ + 0.25, 'bolt_l')
    m.taper(21, 23, 1.4, 0.4, 'bolt_l', 0.45, 2)
    add(m, 'sword')
    m = W('shibuki')  # explosive sword: a blade of stacked scroll tags
    m.wrap(-3, 5, 1.5, 'wrap', 'red').bar(5, 6, 3.6, 'iron', 3.0)
    for i, y in enumerate(range(6, 26, 2)):
        m.bar(y, y + 2, 5.6 - i * 0.15, 'paper' if i % 2 else 'tan', 3.6)
        m.box(PX - 0.8, PX + 0.8, y + 0.3, y + 1.7, PZ + 1.8, PZ + 1.95, 'red')
    add(m, 'greatsword')
    m = W('nuibari')  # long needle sword with a threading eye
    m.wrap(-2, 5, 1.2, 'black', 'steel_d').bar(5, 5.6, 2.2, 'iron', 1.6)
    m.bar(5.6, 29, 0.7, 'steel', 0.5)
    m.box(PX - 0.6, PX + 0.6, 29, 31, PZ - 0.25, PZ + 0.25, 'steel').box(PX - 0.2, PX + 0.2, 29.4, 30.4, PZ - 0.3, PZ + 0.3, 'black')
    m.bar(-4, -2, 0.3, 'edge', 0.3)  # the wire
    add(m, 'longsword')
    m = pole('kabutowari', -3, 15, 1.2, 'wood_d')  # axe with a hammer back
    m.box(PX + 0.6, PX + 7, 10, 17, PZ - 0.5, PZ + 0.5, 'steel').box(PX + 6.4, PX + 7.2, 9.5, 17.5, PZ - 0.55, PZ + 0.55, 'edge')
    m.box(PX - 4.5, PX - 0.6, 11.5, 15.5, PZ - 1.8, PZ + 1.8, 'iron')
    add(m, 'axe')
    m = W('gunbai')  # Madara's war fan
    m.wrap(-2, 9, 1.1, 'wood_d', 'wood').bar(9, 10, 2.4, 'iron')
    for i, wv in enumerate((5, 8.5, 10.5, 11.5, 12, 12, 11.5, 10.5, 8.5, 6, 3)):
        m.bar(10 + i * 1.5, 11.5 + i * 1.5, wv, 'cream', 0.9)
        m.box(PX - wv / 2 - 0.3, PX - wv / 2, 10 + i * 1.5, 11.5 + i * 1.5, PZ - 0.5, PZ + 0.5, 'gold_d')
        m.box(PX + wv / 2, PX + wv / 2 + 0.3, 10 + i * 1.5, 11.5 + i * 1.5, PZ - 0.5, PZ + 0.5, 'gold_d')
    for (x, y) in ((-2.5, 14), (2.5, 14), (-2.5, 21), (2.5, 21)):
        m.box(PX + x - 0.8, PX + x + 0.8, y - 0.8, y + 0.8, PZ + 0.45, PZ + 0.6, 'black')
    m.box(PX - 0.9, PX + 0.9, 16.6, 18.4, PZ + 0.45, PZ + 0.6, 'red')
    add(m, 'greatsword')
    m = W('bone_blade')  # Kimimaro's bone sword
    for y in (-2, 0.5, 3):
        m.bar(y, y + 1.0, 2.0, 'bone_d').bar(y + 1, y + 2.5, 1.5, 'bone')
    m.taper(5.5, 24, 2.2, 0.5, 'bone', 0.9, 6)
    for y in range(7, 22, 3):
        m.box(PX - 0.4, PX + 0.4, y, y + 0.6, PZ - 0.55, PZ + 0.55, 'bone_d')
    add(m, 'sword')
    m = W('chakra_gauntlet')
    m.bar(-1, 5, 3.6, 'iron', 3.4).bar(5, 6.4, 4.2, 'steel_d', 4.0)
    for x in (-1.4, 0, 1.4):
        m.box(PX + x - 0.4, PX + x + 0.4, 6.4, 7.6, PZ - 0.4, PZ + 0.4, 'bolt')
    m.bar(0, 4, 3.8, 'bolt', 0.4, dz=1.9)
    add(m, 'fist')
    m = W('chakra_receiver')  # Pain's black rod
    m.bar(-5, 18, 0.8, 'ink')
    for y in range(-3, 17, 3):
        m.bar(y, y + 0.6, 1.2, 'iron')
    m.taper(18, 21, 0.8, 0.2, 'ink', 0.8, 3)
    add(m, 'dagger')
    m = pole('ancient_fan', -4, 12, 1.1, 'wood_d')  # Bashosen: broad leaf fan
    for i, wv in enumerate((3, 6, 8, 9.5, 10, 10, 9.5, 8, 6, 3.5)):
        m.bar(12 + i * 1.7, 13.7 + i * 1.7, wv, 'jade', 0.8)
    m.bar(12, 29, 0.5, 'gold', 0.9)
    add(m, 'spear')
    add(kunai_shape('kunai'), 'dagger')
    m = W('shuriken').star(5, 2.2, 'steel_d', 'iron')
    add(m, 'dagger', gui_flat=True)
    m = W('fuma_shuriken').star(8, 3.4, 'steel', 'iron', d=0.7)
    for (dx, dy) in ((1, 1), (1, -1), (-1, 1), (-1, -1)):  # hooked inner edges
        m.box(PX + dx * 1.6 - 0.5, PX + dx * 1.6 + 0.5, PY + dy * 1.6 - 0.5, PY + dy * 1.6 + 0.5, PZ - 0.3, PZ + 0.3, 'steel_d')
    add(m, 'sword', gui_flat=True)
    m = W('senbon')
    m.bar(-3, 13, 0.35, 'steel', 0.35).bar(-3, -2, 0.5, 'iron', 0.5)
    add(m, 'dagger')
    m = W('sand_gourd')
    for (y0, y1, wv) in ((-3, -2, 5), (-2, 0, 7), (0, 4, 8), (4, 6, 7), (6, 7.5, 5), (7.5, 8.5, 3.6), (8.5, 11, 5), (11, 13, 5.6), (13, 14, 4.2)):
        m.bar(y0, y1, wv, 'tan', wv)
    m.bar(14, 15.5, 1.6, 'red_d').bar(4.5, 5.5, 8.3, 'brown', 8.3)
    m.box(PX - 0.5, PX + 0.5, -2, 13, PZ + 3.6, PZ + 4.3, 'rope')
    add(m, None)

    # ------------------------------------------------------------ new weapons
    add(katana('tanto', blade=8, guard='iron', tip=1.0), 'dagger', new=('Tanto', 'A short blade for close quarters: quick cuts and stabs.', 3, -1.6, 'common'))
    add(katana('wakizashi', blade=12, guard='gold_d'), 'sword', new=('Wakizashi', 'The companion sword: shorter than a katana, quicker to draw.', 3, -2.0, 'common'))
    add(straight('ninjato', blade=15), 'sword', new=('Ninjato', 'A straight blade with a square guard, made for shinobi.', 4, -2.2, 'common'))
    add(katana('kodachi', blade=10, guard='black', wrapc=('black', 'red')), 'sword', new=('Kodachi', 'A small sword that parries and cuts in the same breath.', 3, -1.8, 'common'))
    add(katana('nodachi', blade=24, guard='gold', w=1.4), 'longsword', new=('Nodachi', 'A field sword longer than a man is tall. Wide, heavy sweeps.', 6, -2.8, 'uncommon'), third=1.1)
    add(katana('tachi', blade=20, guard='gold', wrapc=('red_d', 'gold')), 'tachi', new=('Tachi', 'A curved cavalry blade hung edge-down. Long, flowing cuts.', 5, -2.4, 'common'))
    add(straight('chokuto', blade=19, w=1.1, guard='black', square=False, wrapc=('ink', 'steel_d')), 'uchigatana', new=('Chokuto', 'A straight single-edged blade, the kind a rogue Uchiha carries.', 5, -2.3, 'uncommon'))
    add(katana('samurai_sabre', blade=19, guard='iron', wrapc=('wrap', 'blue')), 'tachi', new=('Samurai Sabre', 'A Land of Iron blade that carries chakra flow down its edge.', 5, -2.4, 'uncommon'))
    m = katana('white_light_sabre', blade=9, guard='iron', steel='glow', wrapc=('wrap', 'steel'))
    m.bar(6.4, 15, 1.6, 'bolt_l', 0.25, dz=0.4)
    add(m, 'dagger', new=('White Light Chakra Sabre', 'A short sabre that glows white as chakra runs through it.', 5, -1.6, 'rare'))
    add(kunai_shape('tri_kunai', prongs=True), 'dagger', new=('Three-Pronged Kunai', 'A marked kunai with three prongs, thrown ahead of a teleport.', 3, -1.6, 'rare'))
    add(kunai_shape('giant_kunai', scale=1.9, steel='steel'), 'sword', new=('Giant Kunai', 'A kunai the size of a short sword. Heavy, simple, brutal.', 5, -2.4, 'uncommon'))
    m = pole('kama', -2, 9, 1.0, 'wood')  # single sickle
    for k in range(6):
        m.box(PX + 0.5 + k, PX + 1.6 + k, 8.6 - k * 0.45, 10.0 - k * 0.2, PZ - 0.3, PZ + 0.3, 'steel')
    m.box(PX + 5.6, PX + 6.4, 6.8, 8.4, PZ - 0.25, PZ + 0.25, 'edge')
    add(m, 'dagger', new=('Kama', 'A farmer\'s sickle turned weapon: hooks and quick slashes.', 3, -1.8, 'common'))
    m = pole('kusarigama', -2, 9, 1.0, 'wood_d')  # sickle with a chain and weight
    for k in range(6):
        m.box(PX + 0.5 + k, PX + 1.6 + k, 8.6 - k * 0.45, 10.0 - k * 0.2, PZ - 0.3, PZ + 0.3, 'steel')
    for i in range(7):
        m.box(PX - 0.35, PX + 0.35, -3 - i * 1.4, -2.2 - i * 1.4, PZ - 0.35 + (0.2 if i % 2 else 0), PZ + 0.35 - (0.2 if i % 2 else 0), 'chain')
    m.box(PX - 0.9, PX + 0.9, -14, -12.2, PZ - 0.9, PZ + 0.9, 'iron')
    add(m, 'spear', new=('Kusarigama', 'A sickle on a chain with an iron weight: long reach, wide swings.', 4, -2.4, 'uncommon'))
    m = W('tessen')  # iron war fan, closed
    m.bar(-1, 12, 1.8, 'iron', 0.8).bar(-1.6, -1, 1.2, 'gold')
    for y in range(1, 12, 2):
        m.box(PX - 0.9, PX + 0.9, y, y + 0.3, PZ - 0.45, PZ + 0.45, 'steel_d')
    m.taper(12, 14, 1.8, 0.6, 'iron', 0.8, 2)
    add(m, 'dagger', new=('Tessen', 'An iron fan: blocks blades shut, strikes like a club.', 3, -1.8, 'common'))
    m = pole('naginata', -12, 20, 1.0, 'red_d')
    m.bar(20, 20.8, 1.8, 'gold')
    m.taper(20.8, 29, 1.8, 0.6, 'steel', 0.5, 5).bar(20.8, 27, 0.4, 'edge', 0.55, dx=0.7)
    add(m, 'spear', new=('Naginata', 'A curved blade on a long shaft: sweeping cuts at range.', 5, -2.6, 'uncommon'))
    m = pole('yari', -12, 21, 1.0, 'wood_d')
    m.bar(21, 22, 1.6, 'iron').taper(22, 30, 1.6, 0.3, 'steel', 1.6, 5)
    add(m, 'spear', new=('Yari', 'A straight spear with a diamond head. Long thrusts.', 4, -2.5, 'common'))
    m = W('jutte')
    m.wrap(-2, 4, 1.2, 'wrap', 'red').bar(4, 13, 0.9, 'steel_d').bar(13, 14, 0.6, 'steel_d')
    m.box(PX + 0.45, PX + 1.4, 4, 4.6, PZ - 0.3, PZ + 0.3, 'steel_d').box(PX + 1.0, PX + 1.4, 4.6, 7.5, PZ - 0.3, PZ + 0.3, 'steel_d')
    m.bar(-3, -2, 1.0, 'red').bar(-4.5, -3, 0.4, 'red_d')
    add(m, 'dagger', new=('Jutte', 'A blunt truncheon with a hook that traps an enemy blade.', 2, -1.6, 'common'))
    m = W('sai')
    m.wrap(-2, 4, 1.1, 'wrap', 'steel_d').bar(4, 15, 0.8, 'steel').taper(15, 16.5, 0.8, 0.2, 'steel', 0.8, 2)
    for s in (-1, 1):
        m.box(PX + s * 0.4, PX + s * 2.2, 4, 4.7, PZ - 0.35, PZ + 0.35, 'steel').box(PX + s * 1.6, PX + s * 2.2, 4.7, 7.2, PZ - 0.35, PZ + 0.35, 'steel')
    add(m, 'dagger', new=('Sai', 'A three-pronged truncheon for catching and turning blades.', 3, -1.6, 'common'))
    m = W('tonfa')
    m.bar(-2, 4, 1.1, 'wood_d').bar(4, 5.2, 1.4, 'wood').box(PX - 0.6, PX + 0.6, 5.2, 17, PZ - 0.7, PZ + 0.7, 'wood')
    m.bar(17, 17.6, 1.5, 'iron', 1.6)
    add(m, 'fist', new=('Tonfa', 'A side-handled baton that guards the forearm and hits hard.', 3, -1.8, 'common'))
    m = W('tekko_kagi')
    m.bar(-1, 4, 3.2, 'iron', 2.8)
    for x in (-1.1, 0, 1.1):
        m.box(PX + x - 0.25, PX + x + 0.25, 4, 9.5, PZ + 0.8, PZ + 1.3, 'steel').box(PX + x - 0.15, PX + x + 0.15, 9.5, 10.3, PZ + 0.9, PZ + 1.2, 'edge')
    add(m, 'fist', new=('Tekko-kagi', 'Iron hand claws: three blades over the knuckles.', 3, -1.4, 'uncommon'))
    m = W('kanabo')
    m.wrap(-3, 5, 1.6, 'wrap', 'red_d').bar(5, 26, 3.6, 'iron', 3.6).taper(26, 28, 3.6, 2.4, 'iron', 3.6, 2)
    for y in range(7, 26, 3):
        for (x, z) in ((-1.9, 0), (1.9, 0), (0, -1.9), (0, 1.9)):
            m.box(PX + x - 0.35 + (0.4 if (y // 3) % 2 else 0) * (1 if z else 0), PX + x + 0.35 + (0.4 if (y // 3) % 2 else 0) * (1 if z else 0),
                  y, y + 0.7, PZ + z - 0.35, PZ + z + 0.35, 'steel_d')
    add(m, 'greatsword', new=('Kanabo', 'A studded iron club. Slow, crushing blows that break guards.', 8, -3.2, 'uncommon'))
    m = pole('ono', -6, 20, 1.3, 'wood_d')
    m.box(PX + 0.6, PX + 8, 13, 22, PZ - 0.5, PZ + 0.5, 'steel').box(PX + 7.4, PX + 8.4, 12.4, 22.6, PZ - 0.55, PZ + 0.55, 'edge')
    m.box(PX - 3.5, PX - 0.6, 15, 20, PZ - 0.5, PZ + 0.5, 'steel_d')
    add(m, 'axe', new=('Ono', 'A two-handed battle axe with a crescent head.', 8, -3.1, 'uncommon'))
    m = pole('shakujo', -12, 22, 1.0, 'iron')  # monk's ringed staff
    m.bar(22, 23, 2.0, 'gold')
    for r in range(3):
        m.box(PX - 2.6 + r * 0.2, PX - 2.0 + r * 0.2, 23 + r * 1.5, 25 + r * 1.5, PZ - 0.3, PZ + 0.3, 'gold_d')
        m.box(PX + 2.0 - r * 0.2, PX + 2.6 - r * 0.2, 23 + r * 1.5, 25 + r * 1.5, PZ - 0.3, PZ + 0.3, 'gold_d')
    m.box(PX - 2.6, PX + 2.6, 27.5, 28.3, PZ - 0.3, PZ + 0.3, 'gold').bar(28.3, 29.5, 0.8, 'gold')
    add(m, 'spear', new=('Shakujo', 'A monk\'s ringed staff that chimes with every strike.', 4, -2.4, 'uncommon'))
    m = W('thunder_god_sword')  # jagged lightning blade with a long hilt
    m.wrap(-3, 5, 1.4, 'wrap', 'gold').bar(5, 5.8, 2.6, 'gold', 2.0)
    for i, y in enumerate(range(6, 24, 2)):
        x = (0.9 if i % 2 else -0.9)
        m.box(PX + x - 0.9, PX + x + 0.9, y, y + 2.2, PZ - 0.3, PZ + 0.3, 'bolt')
        m.box(PX + x - 0.3, PX + x + 0.3, y, y + 2.2, PZ - 0.35, PZ + 0.35, 'bolt_l')
    add(m, 'sword', new=('Sword of the Thunder God', 'A legendary blade of crackling lightning chakra, said to cut anything.', 9, -2.2, 'epic'))
    m = W('seven_star_sword')
    m.wrap(-3, 5, 1.5, 'wrap', 'jade').bar(5, 6, 3.6, 'jade', 2.4)
    m.taper(6, 25, 1.8, 0.6, 'steel', 0.6, 5)
    for k in range(7):
        m.box(PX - 0.35, PX + 0.35, 7.5 + k * 2.3, 8.2 + k * 2.3, PZ - 0.4, PZ + 0.4, 'gold')
    add(m, 'sword', new=('Seven-Star Sword', 'A legendary sword studded with seven stars. Its cuts never quite heal.', 9, -2.3, 'epic'))
    m = W('nunoboko_sword')  # the Sage's sword: white blade, black core
    m.wrap(-3, 5, 1.5, 'ink', 'glow').bar(5, 6, 4.2, 'ink', 2.2)
    m.taper(6, 30, 2.6, 0.8, 'glow', 0.7, 6).bar(6, 28, 0.6, 'ink', 0.75)
    add(m, 'longsword', new=('Sword of Nunoboko', 'The Sage of Six Paths\' blade: white light around a black core.', 11, -2.4, 'epic'), third=1.05)
    m = pole('truth_staff', -12, 24, 1.0, 'ink')
    for r in (24.5, 27):
        m.box(PX - 1.8, PX + 1.8, r, r + 0.8, PZ - 0.4, PZ + 0.4, 'ink')
    m.box(PX - 0.9, PX + 0.9, 28.5, 30.3, PZ - 0.9, PZ + 0.9, 'ink')
    add(m, 'spear', new=('Truth-Seeking Staff', 'A staff of the black orbs that nullify jutsu. Heavy and sure.', 10, -2.6, 'epic'))
    m = pole('uchiha_kama', -8, 14, 1.0, 'ink')  # Madara's great sickle
    for k in range(8):
        m.box(PX + 0.5 + k, PX + 1.8 + k, 13.6 - k * 0.6, 15.4 - k * 0.3, PZ - 0.35, PZ + 0.35, 'steel_d')
    for i in range(6):
        m.box(PX - 0.35, PX + 0.35, -9 - i * 1.3, -8.2 - i * 1.3, PZ - 0.3, PZ + 0.3, 'chain')
    add(m, 'axe', new=('Uchiha Kama', 'A great chained sickle. Long, hooking swings that drag foes in.', 9, -2.8, 'epic'))
    m = W('ice_mirror_needle')  # chakra-frozen senbon blade
    m.bar(-2, 3, 1.0, 'blue_d').taper(3, 17, 1.4, 0.3, 'bolt_l', 0.9, 5)
    add(m, 'dagger', new=('Ice Needle Blade', 'A long needle of chakra-hardened ice that never melts.', 4, -1.6, 'rare'))
    m = W('kurosawa_twin')  # broad black guardian blade
    m.wrap(-3, 5, 1.5, 'wrap', 'red').bar(5, 6, 5, 'red_d', 2.6)
    m.taper(6, 24, 4.0, 2.2, 'ink', 0.8, 5).bar(6, 22, 0.5, 'red', 0.85, dx=1.7)
    add(m, 'greatsword', new=('Guardian Greatsword', 'A broad black greatsword with a red edge, carried by the Twelve Guardians.', 9, -3.0, 'rare'))
    return out


# ---------------------------------------------------------------------------------------------- writing

def rot(x, y):
    a = math.radians(-45)
    dx, dy = x - PX, y - PY
    return PX + dx * math.cos(a) - dy * math.sin(a), PY + dx * math.sin(a) + dy * math.cos(a)


def write_json(rel, obj):
    p = os.path.join(RES, rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, 'w') as f:
        json.dump(obj, f, indent=2)
        f.write('\n')


def model(m, kw):
    colours = []
    for b in m.boxes:
        if b[6] not in colours:
            colours.append(b[6])
    if len(colours) > 64:
        raise SystemExit(f'{m.name}: too many colours')
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for i, c in enumerate(colours):
        r, g, bl = C[c]
        cx, cy = (i % 8) * 2, (i // 8) * 2
        for (dx, dy, k) in ((0, 0, 10), (1, 0, 0), (0, 1, 0), (1, 1, -10)):
            img.putpixel((cx + dx, cy + dy), (max(0, min(255, r + k)), max(0, min(255, g + k)), max(0, min(255, bl + k)), 255))
    tex = os.path.join(RES, 'assets', NS, 'textures', 'item', 'arsenal', m.name + '.png')
    os.makedirs(os.path.dirname(tex), exist_ok=True)
    img.save(tex)
    els, xs, ys = [], [], []
    for (x0, x1, y0, y1, z0, z1, c) in m.boxes:
        for v in (x0, x1, y0, y1, z0, z1):
            if v < -16 or v > 32:
                raise SystemExit(f'{m.name}: box out of range {v}')
        i = colours.index(c)
        cx, cy = (i % 8) * 2, (i // 8) * 2
        uv = [cx + 0.25, cy + 0.25, cx + 1.75, cy + 1.75]
        els.append({'from': [round(x0, 3), round(y0, 3), round(z0, 3)], 'to': [round(x1, 3), round(y1, 3), round(z1, 3)],
                    'rotation': {'angle': -45, 'axis': 'z', 'origin': [PX, PY, PZ]},
                    'faces': {f: {'uv': uv, 'texture': '#0'} for f in ('north', 'south', 'east', 'west', 'up', 'down')}})
        for (x, y) in ((x0, y0), (x0, y1), (x1, y0), (x1, y1)):
            rx, ry = rot(x, y)
            xs.append(rx)
            ys.append(ry)
    w, h = max(xs) - min(xs), max(ys) - min(ys)
    s = min(1.0, 15.0 / max(w, h))
    cx, cy = (max(xs) + min(xs)) / 2, (max(ys) + min(ys)) / 2
    gui = {'rotation': [0, 0, 0] if kw.get('gui_flat') else [12, -28, 0], 'translation': [round(-(cx - 8) * s, 2), round(-(cy - 8) * s, 2), 0], 'scale': [round(s, 3)] * 3}
    t = kw.get('third', 1.0)
    display = {
        'gui': gui,
        'thirdperson_righthand': {'rotation': [0, -90, 55], 'translation': [0, 4.0, 0.5], 'scale': [round(0.85 * t, 3)] * 3},
        'thirdperson_lefthand': {'rotation': [0, 90, -55], 'translation': [0, 4.0, 0.5], 'scale': [round(0.85 * t, 3)] * 3},
        'firstperson_righthand': {'rotation': [0, -90, 25], 'translation': [1.13, 3.2, 1.13], 'scale': [0.68] * 3},
        'firstperson_lefthand': {'rotation': [0, 90, -25], 'translation': [1.13, 3.2, 1.13], 'scale': [0.68] * 3},
        'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [round(0.5 * s, 3)] * 3},
        'fixed': {'rotation': [0, 180, 0], 'translation': [round(-(cx - 8) * s, 2), round(-(cy - 8) * s, 2), 0], 'scale': [round(s, 3)] * 3},
        'head': {'rotation': [0, 180, 0], 'translation': [0, 13, 7], 'scale': [1, 1, 1]},
    }
    write_json(f'assets/{NS}/models/item/{m.name}.json', {
        'credit': 'Shinobi Path arsenal (tools/art/gen_arsenal.py)', 'texture_size': [16, 16],
        'textures': {'0': f'{NS}:item/arsenal/{m.name}', 'particle': f'{NS}:item/arsenal/{m.name}'},
        'elements': els, 'display': display})
    return len(els)


EF_ATTR = {'dagger': (0.6, 1), 'sword': (1.0, 1), 'uchigatana': (1.3, 1), 'tachi': (1.4, 2), 'longsword': (1.6, 2),
           'greatsword': (2.4, 3), 'spear': (1.6, 3), 'axe': (2.2, 2), 'fist': (0.8, 1)}

RECIPE = {
    'common': ({'I': 'shinobipath:chakra_metal_ingot', 'S': 'minecraft:stick', 'L': 'minecraft:leather'},),
}


def recipe(name, ef, rarity):
    I, S, L, W_, B, F, K = ('shinobipath:chakra_metal_ingot', 'minecraft:stick', 'minecraft:leather', 'shinobipath:chakra_wood',
                            'shinobipath:blood_tag', 'shinobipath:bijuu_fragment', 'shinobipath:chakra_metal_block')
    if rarity == 'epic':
        pattern, key = (['FBF', 'BKB', ' S '], {'F': F, 'B': B, 'K': K, 'S': W_})
    elif rarity == 'rare':
        pattern, key = ([' I ', 'BIB', ' L '], {'I': I, 'B': B, 'L': L})
    elif ef in ('spear',):
        pattern, key = (['  I', ' W ', 'W  '], {'I': I, 'W': W_})
    elif ef in ('greatsword', 'axe', 'longsword'):
        pattern, key = ([' II', 'III', 'LI '], {'I': I, 'L': L})
    elif ef in ('dagger', 'fist'):
        pattern, key = (['I', 'L'], {'I': I, 'L': L})
    else:
        pattern, key = (['  I', ' I ', 'L  '], {'I': I, 'L': L})
    write_json(f'data/{NS}/recipe/{name}.json', {
        'type': f'{NS}:ninja_shaped', 'category': 'equipment', 'pattern': pattern,
        'key': {k: {'item': v} for k, v in key.items()}, 'result': {'id': f'{NS}:{name}', 'count': 1}})


def java(new):
    lines = ['package com.tylermessick.shinobipath.gear;', '',
             'import net.minecraft.world.item.Item;', 'import net.minecraft.world.item.Rarity;', 'import net.minecraft.world.item.SwordItem;',
             'import net.neoforged.neoforge.registries.DeferredItem;', '', 'import java.util.List;', '',
             '/** GENERATED by tools/art/gen_arsenal.py: the extra weapons (3D models and Epic Fight types come from the same script). */',
             'public final class ArsenalGen {', '    private ArsenalGen() {}', '']
    names = []
    for name, (dmg, speed, rarity, ef) in new.items():
        const = name.upper()
        names.append(const)
        r = {'common': 'COMMON', 'uncommon': 'UNCOMMON', 'rare': 'RARE', 'epic': 'EPIC'}[rarity]
        lines.append(f'    public static final DeferredItem<SwordItem> {const} = GearReg.ITEMS.register("{name}", () -> new SwordItem(GearReg.CHAKRA_METAL,')
        lines.append(f'            new Item.Properties().rarity(Rarity.{r}).attributes(SwordItem.createAttributes(GearReg.CHAKRA_METAL, {dmg}, {speed}f))));')
    lines += ['', '    /** Every extra weapon, in creative-tab order. */',
              '    public static List<DeferredItem<SwordItem>> all() {',
              '        return List.of(' + ', '.join(names) + ');', '    }', '',
              '    /** Touches the class so the registrations above are queued before the registry fires. */',
              '    public static void init() {}', '}', '']
    p = os.path.join(ROOT, 'src', 'main', 'java', 'com', 'tylermessick', 'shinobipath', 'gear', 'ArsenalGen.java')
    with open(p, 'w') as f:
        f.write('\n'.join(lines))


def main():
    weapons = build()
    lang_path = os.path.join(ROOT, 'tools', 'data', 'lang_base.json')
    lang = json.load(open(lang_path, encoding='utf-8'))
    new = {}
    total = 0
    for name, (m, ef, kw) in weapons.items():
        total += model(m, kw)
        if ef:
            dmg_impact, strikes = EF_ATTR[ef]
            write_json(f'data/{NS}/capabilities/weapons/{name}.json', {
                'attributes': {'common': {'impact': dmg_impact, 'max_strikes': strikes}}, 'type': f'epicfight:{ef}'})
        if 'new' in kw:
            title, desc, dmg, speed, rarity = kw['new']
            new[name] = (dmg, speed, rarity, ef)
            lang[f'item.{NS}.{name}'] = title
            lang[f'item.{NS}.{name}.desc'] = desc
            recipe(name, ef, rarity)
    with open(lang_path, 'w', encoding='utf-8') as f:
        f.write(json.dumps(lang, indent=2, ensure_ascii=False) + '\n')
    java(new)
    print(f'{len(weapons)} weapons ({len(new)} new), {total} boxes')


if __name__ == '__main__':
    main()
