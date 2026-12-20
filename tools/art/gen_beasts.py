#!/usr/bin/env python3
"""Skins for the Forest of Death beasts, drawn on vanilla body layouts: centipede and leech on the 64x32 silverfish
layout, tiger on the 64x32 ocelot layout. Every pixel is drawn here.
Usage: python3 tools/art/gen_beasts.py"""
import os, random
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources', 'assets', 'shinobipath', 'textures', 'entity', 'beast')

def C(h): h = h.lstrip('#'); return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)

def segmented(name, base, dark, light, belly, eye, seed):
    r = random.Random(seed)
    im = Image.new('RGBA', (64, 32))
    px = im.load()
    for y in range(32):
        for x in range(64):
            band = (x // 2) % 3 == 0
            c = dark if band else base
            if y % 6 == 0: c = light
            if (x + y * 3) % 11 == 0: c = light
            if r.random() < 0.06: c = dark
            px[x, y] = c
    # bottom faces lighter (belly), plus eyes on the head box front (silverfish head: uv 0,0 size 3x2x2)
    for y in range(26, 32):
        for x in range(64): px[x, y] = belly
    for (x, y) in ((2, 2), (4, 2)): px[x, y] = eye
    im.save(os.path.join(OUT, name + '.png'))

def tiger():
    im = Image.new('RGBA', (64, 32))
    px = im.load()
    orange, dark, cream, black = C('#d9782a'), C('#a5521a'), C('#efe2c4'), C('#1a1410')
    for y in range(32):
        for x in range(64):
            c = orange
            if (x + y // 2) % 5 == 0: c = black
            elif (x * 3 + y) % 13 == 0: c = dark
            px[x, y] = c
    # head (ocelot head box at uv 0,0, 5x4x5): face front is x 5..10, y 5..9
    for y in range(5, 9):
        for x in range(5, 10): px[x, y] = orange
    for x in (6, 8): px[x, 6] = C('#e8c020'); px[x, 6 if x == 6 else 6] = C('#e8c020')
    px[6, 6] = black if False else C('#e8c020')
    px[7, 8] = C('#2a1a14')
    for x in range(5, 10): px[x, 9 - 1] = cream if x != 7 else C('#2a1a14')
    # chest / belly cream on the body's bottom
    for y in range(26, 32):
        for x in range(20, 40): px[x, y] = cream
    im.save(os.path.join(OUT, 'forest_tiger.png'))

if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    segmented('giant_centipede', C('#7a1e14'), C('#3a0a08'), C('#c8502a'), C('#d8a060'), C('#f0d020'), 3)
    segmented('giant_leech', C('#2e3a24'), C('#1a2214'), C('#4e5e34'), C('#6a4a3a'), C('#d0d0a0'), 9)
    tiger()
    print('beast skins: 3')
