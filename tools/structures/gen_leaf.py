#!/usr/bin/env python3
"""Structure templates for Shinobi Path, built block by block here (original builds, no copied maps):

  data/shinobipath/structure/leaf/<piece>.nbt     the Hidden Leaf village, cut into 32x32 pieces from one grid
  data/shinobipath/shinobipath/leaf_site.json     piece offsets, markers, villagers and dummies (LeafSite places them)
  data/shinobipath/structure/waves/bridge.nbt     the Land of Waves' unfinished bridge (WavesSite places it)
  data/shinobipath/structure/camp/bandit_camp.nbt a bandit camp (worldgen structure in forests)

Village grid: x east, z south, walking level y = 0 (the ground's top block is y = -1). Gate on the south wall.
Usage: python3 tools/structures/gen_leaf.py [--preview dir]
"""
import json, math, os, random, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from nbtw import Grid

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources', 'data', 'shinobipath')
SX, SZ, D = 112, 112, 3

def hrand(x, y, z, s=0):
    h = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ (s * 2654435761)
    h ^= h >> 13; h = (h * 0x5bd1e995) & 0xffffffff
    return ((h ^ (h >> 15)) & 0xffff) / 65535.0

# ------------------------------------------------------------------ generic helpers (work on any Grid)
def fill(g, x0, y0, z0, x1, y1, z1, name, **p):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                g.set(x, y, z, name, **p)

def clear(g, x0, y0, z0, x1, y1, z1):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                g.set(x, y, z, 'air')

def leaves(g, x, y, z, name='oak_leaves'):
    if g.get(x, y, z) in (None, 'minecraft:air', 'minecraft:short_grass'): g.set(x, y, z, name, persistent='true', distance=1)

def tree(g, x, z, h=6, r=3, seed=0, log='oak_log', leaf='oak_leaves'):
    rr = random.Random(seed)
    for y in range(h): g.set(x, y, z, log, axis='y')
    cy = h
    for dx in range(-r, r + 1):
        for dy in range(-2, 3):
            for dz in range(-r, r + 1):
                d = dx * dx / (r + 0.5) ** 2 + dy * dy / 2.4 ** 2 + dz * dz / (r + 0.5) ** 2
                if d < 1.0 - rr.random() * 0.22: leaves(g, x + dx, cy + dy, z + dz, leaf)

# ------------------------------------------------------------------ the village
def village():
    g = Grid()
    STREET_X0, STREET_X1 = 52, 59
    GATE_X0, GATE_X1 = 50, 61
    # ground
    for x in range(SX):
        for z in range(SZ):
            g.set(x, -1, z, 'grass_block', snowy='false')
            if hrand(x, 0, z, 1) < 0.06: g.set(x, 0, z, 'short_grass')

    def pave(x0, z0, x1, z1, kind='street'):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                r = hrand(x, 0, z, 4)
                if kind == 'street': b = 'packed_mud' if r > 0.3 else ('mud_bricks' if r > 0.12 else 'coarse_dirt')
                elif kind == 'plaza': b = 'smooth_stone' if (x + z) % 2 else 'polished_andesite'
                else: b = 'coarse_dirt' if r > 0.35 else ('dirt_path' if r > 0.1 else 'rooted_dirt')
                g.set(x, -1, z, b)
                if g.get(x, 0, z) == 'minecraft:short_grass': g.set(x, 0, z, 'air')

    # streets: main street gate -> plaza, a cross street, plaza
    pave(STREET_X0, 40, STREET_X1, SZ - 1)
    pave(8, 74, 104, 78)
    pave(8, 48, 104, 51)
    pave(34, 30, 78, 40, 'plaza')

    # ---------------- perimeter wall with walkway; the great gate in the south wall
    def wall(x, z, horiz):
        if z == SZ - 1 and GATE_X0 <= x <= GATE_X1: return
        post = ((x if horiz else z) % 9) == 0
        for y in range(0, 7):
            if post: g.set(x, y, z, 'stripped_spruce_log', axis='y')
            elif y == 0: g.set(x, y, z, 'stone_bricks')
            else: g.set(x, y, z, 'smooth_sandstone' if hrand(x, y, z, 3) > 0.1 else 'sandstone')
        g.set(x, 7, z, 'dark_oak_slab', type='bottom')
    for x in range(SX):
        wall(x, 0, True); wall(x, SZ - 1, True)
    for z in range(SZ):
        wall(0, z, False); wall(SX - 1, z, False)

    zc = SZ - 1
    # gate posts: two tall square pillars each side, crossbeams, a tiled roof and the leaf plaque
    for px in (GATE_X0 - 1, GATE_X1 + 1):
        for x in (px - 1, px, px + 1):
            for z in (zc - 1, zc, zc + 1):
                for y in range(0, 14): g.set(x, y, z, 'stripped_spruce_log' if (x == px and z == zc) else 'red_terracotta', **({'axis': 'y'} if (x == px and z == zc) else {}))
    for x in range(GATE_X0 - 3, GATE_X1 + 4):
        for z in (zc - 1, zc, zc + 1):
            g.set(x, 11, z, 'red_terracotta'); g.set(x, 12, z, 'red_terracotta')
        g.set(x, 13, zc - 2, 'dark_oak_stairs', facing='south', half='bottom', shape='straight')
        g.set(x, 13, zc + 2, 'dark_oak_stairs', facing='north', half='bottom', shape='straight')
        for z in (zc - 1, zc, zc + 1): g.set(x, 13, z, 'dark_oak_planks')
        g.set(x, 14, zc, 'dark_oak_slab', type='bottom')
    # plaque: white board with the leaf spiral in black, centred over the opening, on the outside face
    pcx = (GATE_X0 + GATE_X1) // 2
    for x in range(pcx - 3, pcx + 5):
        for y in range(7, 11): g.set(x, y, zc + 1, 'white_concrete')
    spiral = [(0, 9), (1, 9), (2, 9), (3, 8), (3, 7), (2, 7), (1, 8), (4, 9), (-1, 8), (0, 7)]
    for dx, y in spiral: g.set(pcx + dx, y, zc + 2, 'black_concrete')
    # the two great green doors, swung open against the inside of the wall
    for side, x0 in ((-1, GATE_X0), (1, GATE_X1)):
        for k in range(6):
            x = x0 - side * 0  # hinge column
            z = zc - 1 - k
            for y in range(0, 10):
                edge = k in (0, 5) or y in (0, 9)
                g.set(x, y, z, 'green_terracotta' if not edge else 'dark_oak_planks')
            g.set(x, 4, z, 'black_terracotta' if k in (2, 3) else 'green_terracotta')
    # guard booth just inside, east of the gate
    fill(g, 64, 0, 100, 70, 0, 105, 'spruce_planks')
    for x in range(64, 71): g.set(x, 1, 100, 'spruce_slab', type='bottom')
    for (x, z) in ((64, 100), (70, 100), (64, 105), (70, 105)):
        for y in range(1, 4): g.set(x, y, z, 'stripped_spruce_log', axis='y')
    fill(g, 63, 4, 99, 71, 4, 106, 'spruce_slab', type='bottom')
    for x in range(65, 70): g.set(x, 1, 101, 'spruce_trapdoor', facing='north', half='top', open='false')

    # ---------------- the Hokage tower: a round red building with a white band, a cone roof and a balcony
    tcx, tcz, R = 56, 18, 9
    for x in range(tcx - R - 2, tcx + R + 3):
        for z in range(tcz - R - 2, tcz + R + 3):
            d = math.hypot(x - tcx, z - tcz)
            if d <= R + 0.5:
                g.set(x, -1, z, 'polished_andesite')
                for y in range(0, 20):
                    shell = d > R - 0.7
                    if shell:
                        band = y in (7, 13)
                        window = y in (3, 4, 10, 11, 16, 17) and int(math.degrees(math.atan2(z - tcz, x - tcx)) + 360) % 30 < 10
                        if window: g.set(x, y, z, 'glass')
                        elif band: g.set(x, y, z, 'white_concrete')
                        else: g.set(x, y, z, 'red_terracotta' if hrand(x, y, z, 6) > 0.08 else 'terracotta')
                    elif y in (6, 12): g.set(x, y, z, 'spruce_planks')
                    else: g.set(x, y, z, 'air')
            # balcony ring at y 13 (a platform, not a decoration ring)
            elif d <= R + 2 and d > R + 0.5:
                g.set(x, 13, z, 'dark_oak_slab', type='bottom')
    # roof: stepped cone of dark tiles with a red finial
    for y in range(20, 27):
        rr = R + 1.5 - (y - 20) * 1.6
        for x in range(tcx - R - 2, tcx + R + 3):
            for z in range(tcz - R - 2, tcz + R + 3):
                d = math.hypot(x - tcx, z - tcz)
                if d <= rr: g.set(x, y, z, 'deepslate_tiles' if d > rr - 1.4 else 'spruce_planks')
    for y in range(27, 30): g.set(tcx, y, tcz, 'red_terracotta')
    g.set(tcx, 30, tcz, 'lightning_rod', facing='up')
    # big fire mark on the front: a white panel with a red flame shape over the door
    for x in range(tcx - 2, tcx + 3):
        for y in range(14, 19): g.set(x, y, tcz + R + 1, 'white_concrete')
    for (dx, y) in ((0, 15), (0, 16), (0, 17), (-1, 15), (1, 15), (-1, 16), (1, 17), (0, 18)):
        g.set(tcx + dx, y, tcz + R + 2, 'red_concrete')
    # door, stairs inside, the mission desk on the ground floor
    for x in range(tcx - 1, tcx + 2):
        for y in range(0, 4): g.set(x, y, tcz + R, 'air'); g.set(x, y, tcz + R - 1, 'air')
    fill(g, tcx - 3, 0, tcz + 1, tcx + 3, 0, tcz + 1, 'spruce_planks')
    fill(g, tcx - 3, 1, tcz + 1, tcx + 3, 1, tcz + 1, 'spruce_slab', type='bottom')
    for x in (tcx - 2, tcx + 2): g.set(x, 2, tcz + 1, 'lantern', hanging='false')
    g.set(tcx - 1, 2, tcz + 1, 'paper' if False else 'lectern', facing='south', has_book='false')
    for i in range(6):  # spiral stair to the upper floors
        a = i * math.pi / 3
        x, z = tcx + round(math.cos(a) * (R - 2)), tcz + round(math.sin(a) * (R - 2))
        g.set(x, i, z, 'spruce_planks')
    for x in range(tcx - 7, tcx + 8):  # lights
        if x % 4 == 0: g.set(x, 5, tcz - 4, 'lantern', hanging='true')
    clerk = (tcx, 0, tcz - 1, 0.0)

    # ---------------- the rock behind the tower (a plain cliff, no carvings)
    for x in range(14, 98):
        for z in range(1, 10):
            h = 22 + 6 * math.sin((x - 14) / 84 * math.pi) - (z - 1) * 0.0
            h -= max(0, (z - 6)) * 3.5
            h += (hrand(x, 0, z, 9) - 0.5) * 2.5
            for y in range(0, int(h)):
                b = 'stone' if hrand(x, y, z, 10) > 0.25 else ('andesite' if hrand(x, y, z, 11) > 0.4 else 'tuff')
                if y == int(h) - 1: b = 'grass_block' if z < 7 else b
                g.set(x, y, z, b)
            if hrand(x, 1, z, 12) < 0.15: leaves(g, x, int(h), z, 'azalea_leaves')

    # ---------------- houses: flat roofs with a water tank, coloured awnings, lit windows
    roofs = ['cyan_terracotta', 'light_blue_terracotta', 'lime_terracotta', 'orange_terracotta', 'white_terracotta', 'yellow_terracotta']
    def tank(x, y, z):
        for dy in range(3):
            for (dx, dz) in ((0, 0), (1, 0), (0, 1), (1, 1)):
                g.set(x + dx, y + dy, z + dz, 'light_gray_terracotta' if dy else 'iron_bars' if False else 'polished_andesite')
        g.set(x, y + 3, z, 'polished_andesite_slab', type='bottom'); g.set(x + 1, y + 3, z + 1, 'polished_andesite_slab', type='bottom')
        g.set(x + 1, y + 3, z, 'polished_andesite_slab', type='bottom'); g.set(x, y + 3, z + 1, 'polished_andesite_slab', type='bottom')
    def house(x0, z0, w, d, floors, door, seed):
        rr = random.Random(seed)
        wall = rr.choice(['white_terracotta', 'smooth_sandstone', 'light_gray_terracotta', 'calcite', 'birch_planks'])
        roof = rr.choice(roofs)
        H = floors * 4
        x1, z1 = x0 + w - 1, z0 + d - 1
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                g.set(x, -1, z, 'spruce_planks')
                edge = x in (x0, x1) or z in (z0, z1)
                corner = x in (x0, x1) and z in (z0, z1)
                for y in range(0, H):
                    if corner: g.set(x, y, z, 'stripped_spruce_log', axis='y')
                    elif edge:
                        win = (y % 4) == 2 and ((x - x0) % 3 == 1 if z in (z0, z1) else (z - z0) % 3 == 1)
                        g.set(x, y, z, 'glass_pane' if win else wall, **({'north': 'true', 'south': 'true'} if win and x in (x0, x1) else {'east': 'true', 'west': 'true'} if win else {}))
                    elif y % 4 == 0 and y > 0: g.set(x, y, z, 'spruce_planks')
                    else: g.set(x, y, z, 'air')
                g.set(x, H, z, roof if edge else 'smooth_stone_slab', **({} if edge else {'type': 'bottom'}))
        # door + awning
        dx, dz, face = door
        g.set(dx, 0, dz, 'spruce_door', facing=face, half='lower', hinge='left', open='false', powered='false')
        g.set(dx, 1, dz, 'spruce_door', facing=face, half='upper', hinge='left', open='false', powered='false')
        off = {'south': (0, 1), 'north': (0, -1), 'east': (1, 0), 'west': (-1, 0)}[face]
        for k in (-1, 0, 1):
            ax = dx + (k if off[0] == 0 else off[0]); az = dz + (k if off[1] == 0 else off[1])
            g.set(ax, 2, az, rr.choice(['red_carpet', 'blue_carpet', 'green_carpet', 'orange_carpet']) if False else 'spruce_slab', type='top')
        g.set(dx + off[0], 2, dz + off[1], 'lantern', hanging='true') if False else None
        # interior light and a bed
        g.set(x0 + 1, 0, z0 + 1, 'red_bed', facing='north', part='foot', occupied='false')
        g.set(x0 + 1, 0, z0, 'stripped_spruce_log', axis='y') if False else None
        g.set(x1 - 1, 0, z1 - 1, 'barrel', facing='up', open='false')
        g.set((x0 + x1) // 2, H - 1, (z0 + z1) // 2, 'lantern', hanging='true')
        tank(x0 + 1 + rr.randint(0, max(0, w - 4)), H + 1, z0 + 1 + rr.randint(0, max(0, d - 4)))

    hs = [  # (x0, z0, w, d, floors, door(x, z, facing))
        (62, 82, 8, 7, 2, (65, 82, 'north')), (72, 82, 7, 7, 1, (75, 82, 'north')), (82, 82, 9, 8, 2, (86, 82, 'north')), (94, 82, 8, 7, 1, (97, 82, 'north')),
        (62, 92, 8, 7, 1, (61, 95, 'west')), (74, 92, 9, 7, 2, (78, 92, 'north')), (86, 92, 8, 8, 1, (89, 92, 'north')),
        (40, 82, 8, 7, 2, (47, 85, 'east')), (28, 82, 8, 8, 1, (31, 82, 'north')), (16, 82, 9, 7, 2, (20, 82, 'north')), (6, 84, 7, 7, 1, (9, 84, 'north')),
        (40, 92, 8, 8, 1, (47, 95, 'east')), (26, 94, 9, 7, 2, (30, 94, 'north')), (12, 94, 8, 8, 1, (15, 94, 'north')),
        (80, 54, 9, 8, 2, (84, 61, 'south')), (92, 54, 8, 8, 1, (95, 61, 'south')), (80, 64, 8, 7, 1, (83, 64, 'north')), (92, 64, 9, 8, 2, (96, 64, 'north')),
        (84, 40, 8, 7, 2, (87, 46, 'south')), (95, 40, 8, 7, 1, (98, 46, 'south')),
    ]
    for i, (x0, z0, w, d, f, door) in enumerate(hs): house(x0, z0, w, d, f, door, 1000 + i)

    # ---------------- tool shop (east of the street) with counter and awning
    def shopfront(x0, z0, w, d, awning, face_x, seed):
        house(x0, z0, w, d, 1, (face_x, z0 + d // 2, 'west'), seed)
        for z in range(z0 + 1, z0 + d - 1):
            for y in range(0, 3): g.set(x0, y, z, 'air')
            g.set(x0 - 1, 3, z, awning)
            g.set(x0 - 2, 3, z, awning if z % 2 else 'white_wool')
        for z in range(z0 + 1, z0 + d - 1):
            g.set(x0 + 1, 0, z, 'spruce_planks'); g.set(x0 + 1, 1, z, 'spruce_slab', type='bottom')
    shopfront(62, 52, 9, 9, 'red_wool', 62, 77)
    for z in (54, 58): g.set(63, 2, z, 'lantern', hanging='false')
    g.set(68, 0, 53, 'barrel', facing='up', open='false'); g.set(68, 0, 59, 'chest', facing='west', type='single', waterlogged='false')
    shop = (64, 0, 56, 90.0)
    # ramen stand (west of the street): open counter, stools, hanging cloth panels, red lanterns
    rx0, rz0 = 42, 60
    fill(g, rx0, -1, rz0, rx0 + 7, -1, rz0 + 7, 'spruce_planks')
    for (x, z) in ((rx0, rz0), (rx0 + 7, rz0), (rx0, rz0 + 7), (rx0 + 7, rz0 + 7)):
        for y in range(0, 4): g.set(x, y, z, 'stripped_spruce_log', axis='y')
    fill(g, rx0 - 1, 4, rz0 - 1, rx0 + 8, 4, rz0 + 8, 'spruce_slab', type='bottom')
    fill(g, rx0, 4, rz0, rx0 + 7, 4, rz0 + 7, 'spruce_planks')
    for z in range(rz0 + 1, rz0 + 7):
        g.set(rx0 + 5, 0, z, 'spruce_planks'); g.set(rx0 + 5, 1, z, 'smooth_stone_slab', type='bottom')
        g.set(rx0 + 7, 3, z, 'white_wool' if z % 2 else 'white_carpet' if False else 'white_wool')
        g.set(rx0 + 7, 2, z, 'white_banner' if False else 'air')
        if z % 2: g.set(rx0 + 6, 0, z, 'spruce_trapdoor', facing='east', half='top', open='false')
    g.set(rx0 + 1, 0, rz0 + 1, 'smoker', facing='east', lit='true')
    g.set(rx0 + 1, 0, rz0 + 3, 'cauldron'); g.set(rx0 + 1, 0, rz0 + 5, 'barrel', facing='up', open='false')
    for z in (rz0, rz0 + 7): g.set(rx0 + 8, 3, z, 'red_wool'); g.set(rx0 + 8, 2, z, 'lantern', hanging='true')
    ramen = (rx0 + 3, 0, rz0 + 4, 270.0)
    # ---------------- the Academy (west of the plaza) with a swing tree
    ax0, az0, aw, ad = 10, 26, 22, 16
    for x in range(ax0, ax0 + aw):
        for z in range(az0, az0 + ad):
            g.set(x, -1, z, 'spruce_planks')
            edge = x in (ax0, ax0 + aw - 1) or z in (az0, az0 + ad - 1)
            for y in range(0, 9):
                if edge:
                    win = y in (2, 6) and ((x - ax0) % 3 == 1 if z in (az0, az0 + ad - 1) else (z - az0) % 3 == 1)
                    band = y == 4
                    g.set(x, y, z, 'glass' if win else 'white_concrete' if band else 'orange_terracotta')
                elif y == 4: g.set(x, y, z, 'spruce_planks')
                else: g.set(x, y, z, 'air')
            g.set(x, 9, z, 'red_terracotta' if edge else 'smooth_stone_slab', **({} if edge else {'type': 'bottom'}))
    for x in range(ax0 + 9, ax0 + 13):
        for y in range(0, 3): g.set(x, y, az0 + ad - 1, 'air')
    for x in range(ax0 + 8, ax0 + 14): g.set(x, 3, az0 + ad, 'red_terracotta')
    for y in range(10, 14):
        for x in range(ax0 + 8, ax0 + 14): g.set(x, y, az0 + ad - 1, 'red_terracotta' if y < 13 else 'dark_oak_slab', **({'type': 'bottom'} if y == 13 else {}))
    g.set(ax0 + 10, 11, az0 + ad, 'white_concrete'); g.set(ax0 + 11, 11, az0 + ad, 'white_concrete')
    for z in range(az0 + 2, az0 + ad - 2, 3):
        for x in range(ax0 + 2, ax0 + aw - 2, 4): g.set(x, 0, z, 'spruce_stairs', facing='north', half='bottom', shape='straight')
    g.set(ax0 + aw // 2, 3, az0 + 3, 'lantern', hanging='true')
    tree(g, 36, 46, h=7, r=3, seed=5)
    for y in (3, 4, 5): g.set(36, y, 48, 'chain', axis='y') if y > 3 else g.set(36, y, 48, 'spruce_slab', type='bottom')
    g.set(36, 6, 48, 'oak_log', axis='z'); g.set(36, 6, 47, 'oak_log', axis='z')
    sensei = (ax0 + 8, 0, az0 + ad + 2, 0.0)
    proctor = (ax0 + 14, 0, az0 + ad + 2, 0.0)

    # ---------------- training ground (west): a dirt clearing, three posts, a pond, dummies
    pave(6, 54, 38, 72, 'dirt')
    for (x, z) in ((14, 60), (18, 60), (22, 60)):
        for y in range(0, 3): g.set(x, y, z, 'stripped_oak_log', axis='y')
        g.set(x, 3, z, 'oak_slab', type='bottom')
    for x in range(28, 37):
        for z in range(56, 64):
            e = ((x - 32) / 4.2) ** 2 + ((z - 60) / 3.6) ** 2
            if e < 1:
                g.set(x, -1, z, 'water', level=0); g.set(x, -2, z, 'water', level=0); g.set(x, -3, z, 'clay'); g.set(x, 0, z, 'air')
    arena = (20, 0, 66, 0.0)
    dummies = [(12, 0, 70, 0.0), (17, 0, 70, 0.0), (22, 0, 70, 0.0), (27, 0, 70, 0.0)]

    # ---------------- lanterns, trees, benches
    def lamp(x, z):
        g.set(x, 0, z, 'stone_bricks'); g.set(x, 1, z, 'stripped_spruce_log', axis='y'); g.set(x, 2, z, 'stripped_spruce_log', axis='y')
        g.set(x, 3, z, 'spruce_fence', north='false', south='false', east='false', west='false', waterlogged='false')
        g.set(x, 4, z, 'lantern', hanging='false')
    for z in range(44, SZ - 4, 8):
        lamp(STREET_X0 - 1, z); lamp(STREET_X1 + 1, z)
    for i, (x, z) in enumerate([(8, 44), (100, 30), (102, 70), (44, 100), (70, 104), (6, 104), (104, 104), (36, 76), (76, 72), (30, 50),
                                (74, 46), (90, 50), (14, 76)]):
        tree(g, x, z, h=5 + i % 3, r=2 + i % 2, seed=200 + i)
    for (x, z) in ((40, 36), (44, 36), (68, 36), (72, 36)):
        g.set(x, 0, z, 'spruce_stairs', facing='north', half='bottom', shape='straight')

    npcs = [
        {'role': 'clerk', 'at': list(clerk)}, {'role': 'shop', 'at': list(shop)}, {'role': 'ramen', 'at': list(ramen)},
        {'role': 'sensei', 'at': list(sensei)}, {'role': 'proctor', 'at': list(proctor)},
        {'role': 'villager', 'skin': 0, 'at': [56, 0, 70, 0.0]}, {'role': 'villager', 'skin': 1, 'at': [54, 0, 90, 180.0]},
        {'role': 'villager', 'skin': 2, 'at': [70, 0, 76, 90.0]}, {'role': 'villager', 'skin': 0, 'at': [30, 0, 76, 270.0]},
        {'role': 'villager', 'skin': 1, 'at': [56, 0, 36, 0.0]},
    ]
    markers = {'gate': [56, 0, SZ + 3], 'square': [56, 0, 36], 'shop': list(shop[:3]), 'ramen': list(ramen[:3]), 'sensei': list(sensei[:3]),
               'proctor': list(proctor[:3]), 'clerk': list(clerk[:3]), 'arena': list(arena[:3])}
    return g, npcs, [list(d) for d in dummies], markers

def write_village(preview):
    g, npcs, dummies, markers = village()
    out = os.path.join(ROOT, 'structure', 'leaf'); os.makedirs(out, exist_ok=True)
    for f in os.listdir(out): os.remove(os.path.join(out, f))
    pieces = []
    T = 32
    total = 0
    for i in range(0, SX, T):
        for j in range(0, SZ, T):
            box = ((i, -D, j), (min(SX, i + T) - 1, 40, min(SZ, j + T) - 1))
            # fill the foundation under the piece so it sits solid
            for x in range(box[0][0], box[1][0] + 1):
                for z in range(box[0][2], box[1][2] + 1):
                    for y in range(-D, -1):
                        if g.get(x, y, z) is None: g.set(x, y, z, 'dirt')
            name = f'p{i // T}_{j // T}'
            mn, size, n = g.export(os.path.join(out, name + '.nbt'), box)
            total += n
            pieces.append({'template': name, 'offset': [i, 0, j]})
    lay = {'size_x': SX, 'size_z': SZ, 'foundation': D, 'pieces': pieces, 'markers': markers, 'npcs': npcs, 'dummies': dummies}
    p = os.path.join(ROOT, 'shinobipath', 'leaf_site.json'); os.makedirs(os.path.dirname(p), exist_ok=True)
    json.dump(lay, open(p, 'w'), indent=1)
    print('village:', len(pieces), 'pieces,', total, 'blocks')
    if preview:
        import iso
        iso.render(g, os.path.join(preview, 'leaf_iso.png'), quad=0, scale=3)
        iso.render(g, os.path.join(preview, 'leaf_iso_back.png'), quad=2, scale=3)

# ------------------------------------------------------------------ Land of Waves bridge
def bridge():
    g = Grid()
    LEN, W, SEA, DECK = 56, 9, 6, 9
    # shore abutment: stone from the sea floor up to the deck, x 0..7
    for x in range(0, 8):
        for z in range(-1, W + 1):
            for y in range(0, DECK + 1):
                g.set(x, y, z, 'stone_bricks' if hrand(x, y, z) > 0.2 else 'mossy_stone_bricks')
    # piers every 8 blocks
    for x in range(12, LEN - 6, 8):
        for z in (0, W - 1):
            for y in range(0, DECK):
                g.set(x, y, z, 'stone_bricks' if y < SEA + 1 else 'spruce_log', **({} if y < SEA + 1 else {'axis': 'y'}))
                g.set(x + 1, y, z, 'stone_bricks' if y < SEA + 1 else 'spruce_log', **({} if y < SEA + 1 else {'axis': 'y'}))
    # deck: planks with log beams, finished up to LEN-10, then gaps, scaffolds and stacked timber
    for x in range(0, LEN):
        for z in range(0, W):
            done = x < LEN - 10
            if not done and hrand(x, 0, z, 7) < (x - (LEN - 10)) / 10: continue
            g.set(x, DECK, z, 'spruce_planks' if z not in (0, W - 1) else 'stripped_spruce_log', **({} if z not in (0, W - 1) else {'axis': 'x'}))
        if x < LEN - 10:
            for z in (0, W - 1):
                if x % 4 == 0: g.set(x, DECK + 1, z, 'spruce_log', axis='y'); g.set(x, DECK + 2, z, 'lantern', hanging='false') if x % 16 == 0 else None
                else: g.set(x, DECK + 1, z, 'spruce_fence', north='false', south='false', east='true', west='true', waterlogged='false')
    for x in range(LEN - 10, LEN, 3):
        for y in range(SEA, DECK):
            g.set(x, y, 1, 'scaffolding', bottom='false', distance=0, waterlogged='false')
            g.set(x, y, W - 2, 'scaffolding', bottom='false', distance=0, waterlogged='false')
    for (x, z) in ((LEN - 14, 2), (LEN - 13, 2), (LEN - 14, 3)):
        g.set(x, DECK + 1, z, 'stripped_spruce_log', axis='x')
    g.set(LEN - 15, DECK + 1, W - 3, 'barrel', facing='up', open='false')
    g.set(LEN - 16, DECK + 1, W - 3, 'crafting_table')
    g.export(os.path.join(ROOT, 'structure', 'waves', 'bridge.nbt') if os.makedirs(os.path.join(ROOT, 'structure', 'waves'), exist_ok=True) is None else None)
    print('bridge written')
    return g

# ------------------------------------------------------------------ bandit camp (worldgen)
def camp():
    g = Grid()
    S = 21
    for x in range(S):
        for z in range(S):
            d = math.hypot(x - S // 2, z - S // 2)
            if d < S / 2:
                g.set(x, 0, z, 'coarse_dirt' if hrand(x, 0, z) > 0.3 else 'dirt_path' if hrand(x, 1, z) > 0.5 else 'gravel')
    c = S // 2
    g.set(c, 1, c, 'campfire', lit='true', signal_fire='false', waterlogged='false', facing='north')
    for (x, z) in ((c - 2, c), (c + 2, c), (c, c - 2), (c, c + 2)):
        g.set(x, 1, z, 'spruce_log', axis='x' if z == c else 'z')
    # three lean-to tents: wool roofs on fence posts
    for k, (tx, tz, col) in enumerate(((3, 4, 'brown_wool'), (14, 3, 'gray_wool'), (4, 14, 'brown_wool'))):
        for dx in range(0, 4):
            for dz in range(0, 4):
                h = 3 - abs(dz - 1.5) * 1.2
                g.set(tx + dx, int(1 + h), tz + dz, col)
        for (dx, dz) in ((0, 0), (3, 0), (0, 3), (3, 3)):
            g.set(tx + dx, 1, tz + dz, 'spruce_fence', north='false', south='false', east='false', west='false', waterlogged='false')
        g.set(tx + 1, 1, tz + 1, 'white_bed' if False else 'hay_block', axis='y')
    g.set(16, 1, 15, 'chest', facing='north', type='single', waterlogged='false',
          nbt={'LootTable': 'shinobipath:chests/bandit_camp'})
    g.set(15, 1, 15, 'barrel', facing='up', open='false'); g.set(15, 2, 15, 'barrel', facing='up', open='false')
    # palisade stakes in a broken half circle
    for i in range(28):
        a = i / 28 * math.pi * 2
        if 0.9 < a < 1.6: continue
        x, z = round(c + math.cos(a) * 9.4), round(c + math.sin(a) * 9.4)
        for y in range(1, 3 + (i % 2)): g.set(x, y, z, 'stripped_spruce_log' if y < 3 else 'spruce_fence', **({'axis': 'y'} if y < 3 else {'north': 'false', 'south': 'false', 'east': 'false', 'west': 'false', 'waterlogged': 'false'}))
    # bandits standing in the camp
    for (x, z, kind) in ((c - 3, c + 2, 'bandit'), (c + 3, c - 1, 'bandit'), (c + 1, c + 4, 'bandit')):
        g.entity(x + 0.5, 1.0, z + 0.5, {'id': f'shinobipath:{kind}', 'PersistenceRequired': True})
    out = os.path.join(ROOT, 'structure', 'camp'); os.makedirs(out, exist_ok=True)
    g.export(os.path.join(out, 'bandit_camp.nbt'))
    print('camp written')
    return g

if __name__ == '__main__':
    prev = sys.argv[sys.argv.index('--preview') + 1] if '--preview' in sys.argv else None
    write_village(prev)
    b = bridge()
    c = camp()
    if prev:
        import iso
        iso.render(b, os.path.join(prev, 'bridge_iso.png'), quad=1, scale=5)
        iso.render(c, os.path.join(prev, 'camp_iso.png'), quad=0, scale=8)
