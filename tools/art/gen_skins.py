#!/usr/bin/env python3
"""NPC skins (64x64, player layout) for Shinobi Path. Every character is an original design painted here from parts.
Usage: python3 tools/art/gen_skins.py [--preview out.png]"""
import os, sys
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources', 'assets', 'shinobipath', 'textures', 'entity', 'npc')

def C(h): h = h.lstrip('#'); return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)
def shade(c, k): return tuple(max(0, min(255, int(v * k))) for v in c[:3]) + (255,)

def faces(u, v, w, h, d):
    return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
            'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}

PARTS = {  # base uv, overlay uv, size (w, h, d)
    'head': ((0, 0), (32, 0), (8, 8, 8)), 'body': ((16, 16), (16, 32), (8, 12, 4)),
    'rarm': ((40, 16), (40, 32), (4, 12, 4)), 'larm': ((32, 48), (48, 48), (4, 12, 4)),
    'rleg': ((0, 16), (0, 32), (4, 12, 4)), 'lleg': ((16, 48), (0, 48), (4, 12, 4)),
}

class Char:
    def __init__(self, **k):
        self.skin = C(k.get('skin', '#d9a97c')); self.hair = C(k.get('hair', '#2a2018')); self.style = k.get('style', 'short')
        self.eyes = C(k.get('eyes', '#3a2a1a')); self.top = C(k.get('top', '#2c3a6a')); self.vest = k.get('vest') and C(k['vest'])
        self.sleeve = k.get('sleeve', 'long'); self.pants = C(k.get('pants', '#2a3050')); self.shoes = C(k.get('shoes', '#262a40'))
        self.belt = k.get('belt') and C(k['belt']); self.extra = set(k.get('extra', [])); self.accent = C(k.get('accent', '#a02a2a'))
        self.wrap = C(k.get('wrap', '#e8e2d2'))

def paint(ch):
    im = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    def put(x, y, c):
        if c: im.putpixel((x, y), c)
    def part(name, fn, overlay=False):
        (bu, bv), (ou, ov), (w, h, d) = PARTS[name]
        u, v = (ou, ov) if overlay else (bu, bv)
        for f, (x0, y0, fw, fh) in faces(u, v, w, h, d).items():
            for yy in range(fh):
                for xx in range(fw):
                    put(x0 + xx, y0 + yy, fn(f, xx, yy, fw, fh))
    # ---------- head
    def head(f, x, y, w, h):
        s = ch.skin; hr = ch.hair
        if 'bald' == ch.style:
            if f == 'top': return shade(s, 0.95)
            if f == 'front' and y == 0: return shade(s, 0.9)
        if f == 'top': return hr if ch.style != 'bald' else s
        if f == 'bottom': return shade(s, 0.8)
        if f == 'back':
            if ch.style == 'bald': return s if y < 5 else shade(hr, 1.0) if y < 7 else shade(s, 0.9)
            return hr if y < (8 if ch.style in ('long', 'ponytail') else 6) else shade(s, 0.85)
        if f in ('left', 'right'):
            if ch.style == 'bald': return hr if 3 <= y <= 5 and (x < 2 if f == 'right' else x > 5) else s
            fringe = 3 if ch.style != 'long' else 7
            if y < 2: return hr
            if (f == 'right' and x < 4 or f == 'left' and x > 3) and y < fringe + 2: return hr
            if y == 4 and (x == 5 if f == 'right' else x == 2): return shade(s, 0.75)  # ear shadow
            return s
        # front face
        if ch.style == 'spiky' and y < 2: return hr if (x + y) % 3 else shade(hr, 1.25)
        if ch.style != 'bald' and y < 2: return hr
        if ch.style in ('long', 'ponytail', 'bangs') and y == 2 and x in (0, 7): return hr
        if y == 2 and ch.style in ('bangs',) and x in (1, 2, 5, 6): return hr
        if y == 3 and x in (1, 2, 5, 6): return shade(ch.hair, 0.8) if ch.style != 'bald' else shade(s, 0.7)  # brows
        if y == 4:
            if x in (1, 6): return C('#f4f1ea')
            if x in (2, 5): return ch.eyes
        if y == 6 and x in (3, 4): return shade(s, 0.7)
        if 'mustache' in ch.extra and y == 5 and 2 <= x <= 5: return C('#d8d8d8')
        return s
    part('head', head)
    def hat(f, x, y, w, h):
        e = ch.extra
        if 'headband' in e and f != 'top' and f != 'bottom' and y in (2, 3):
            if f == 'front' and 2 <= x <= 5: return C('#c9d0da') if not ('slashed' in e and x == 3 + (y - 2)) else C('#3a3f48')
            return C('#5a2a6a') if 'band_purple' in e else C('#8a6a3a') if 'band_tan' in e else C('#2b3570')
        if 'paint' in e and f == 'front' and ((y == 5 and x in (1, 6)) or (y in (3, 6) and x in (2, 5))): return C('#6a2a8a')
        if 'dots' in e and f == 'front' and y == 1 and x in (2, 5): return C('#c0303a')
        if 'snake_eyes' in e and f == 'front' and y == 4 and x in (2, 5): return C('#e8c030')
        if 'snake_eyes' in e and f == 'front' and y == 5 and x in (1, 2, 5, 6): return C('#6a3a7a')
        if 'headscarf' in e and f != 'bottom' and (f == 'top' or y < 3): return ch.wrap
        if 'hood' in e and f != 'bottom':
            if f == 'front': return ch.wrap if (y < 2 or x in (0, 7)) else None
            return ch.wrap
        if 'mask_lower' in e and f in ('front', 'left', 'right', 'back') and y >= 5: return C('#6b5a48') if f != 'back' else None
        if 'visor' in e and f == 'front' and y in (3, 4, 5): return C('#dff4ff') if (x + y) % 3 else C('#a8d8f0')
        if 'horn_mask' in e:
            if f == 'front' and y >= 4: return C('#e8e4dc') if not (y == 5 and x in (2, 5)) else C('#222228')
            if f in ('left', 'right') and y >= 4 and (x > 4 if f == 'right' else x < 3): return C('#e8e4dc')
        if 'glasses' in e and f == 'front' and y == 4 and x in (1, 2, 5, 6): return C('#9fc3d8')
        if 'glasses' in e and f == 'front' and y == 4 and x in (3, 4): return C('#202020')
        if ch.style == 'ponytail' and f == 'back' and 4 <= y <= 7 and x in (3, 4): return shade(ch.hair, 0.9)
        if ch.style == 'spiky' and f == 'top' and (x + y) % 2 == 0: return shade(ch.hair, 1.15)
        return None
    part('head', hat, True)
    # horns stick up from the mask band: drawn on the hat layer top row
    if 'horn_mask' in ch.extra:
        for (x, y) in ((33 + 8 + 1, 8), (33 + 8 + 6, 8)):
            pass
    # ---------- body
    def body(f, x, y, w, h):
        t = ch.top
        if f in ('top', 'bottom'): return shade(t, 0.9)
        if ch.belt and y in (8, 9): return ch.belt if not (f == 'front' and x in (3, 4) and y == 8) else shade(ch.belt, 1.4)
        if y >= 10: return ch.pants
        if f == 'front' and y == 0 and 2 <= x <= 5 and ch.sleeve != 'coat': return shade(ch.skin, 0.95)
        if 'coat' in ch.extra and f == 'front' and x in (3, 4): return shade(t, 0.75)
        if 'gourd' in ch.extra and f == 'back' and 1 <= x <= 6 and 1 <= y <= 10 and (x - 3.5) ** 2 / 9 + ((y - 4) if y < 5 else (y - 7) * 0.7) ** 2 / 9 <= 1: return C('#b8865a') if (x + y) % 4 else C('#9a6a40')
        if 'rope' in ch.extra and y == 7: return C('#7a4a9a')
        return t
    part('body', body)
    def jacket(f, x, y, w, h):
        e = ch.extra
        if ch.vest and f in ('front', 'back', 'left', 'right') and y < 9:
            if f == 'front':
                if x in (3, 4): return shade(ch.vest, 0.7)
                if y in (3, 6) and x in (0, 1, 6, 7): return shade(ch.vest, 1.25)
                if y in (4, 7) and x in (0, 1, 6, 7): return shade(ch.vest, 0.82)
            if f == 'back' and 2 <= y <= 4 and 3 <= x <= 4: return ch.accent
            return ch.vest
        if 'apron' in e and f == 'front' and 2 <= y <= 11: return ch.accent if y > 2 or x in (1, 6) else None
        if 'scarf' in e and y < 2 and f != 'bottom': return ch.accent
        if 'sash' in e and y == 7 and f != 'top' and f != 'bottom': return ch.accent
        if 'coat' in e and f in ('front', 'back', 'left', 'right') and y < 12:
            if f == 'front' and x in (3, 4) and y > 1: return None
            return shade(ch.top, 0.85) if (y + x) % 7 else shade(ch.top, 0.7)
        if 'snow' in e and f in ('front', 'back') and (x * 3 + y * 5) % 11 == 0: return ch.accent
        return None
    part('body', jacket, True)
    # ---------- arms
    def arm(side):
        def fn(f, x, y, w, h):
            if f == 'top': return ch.top
            if f == 'bottom': return ch.skin
            if ch.sleeve == 'short': return ch.top if y < 4 else ch.skin
            if y >= 10: return ch.skin
            if 'wraps' in ch.extra and y in (8, 9): return ch.wrap
            return ch.top
        return fn
    part('rarm', arm('r')); part('larm', arm('l'))
    def sleeve_over(f, x, y, w, h):
        if 'coat' in ch.extra and y < 11 and f != 'bottom': return shade(ch.top, 0.85)
        if ch.vest and y < 3 and f != 'bottom': return ch.vest
        if 'snow' in ch.extra and (x + y * 3) % 7 == 0 and y < 10: return ch.accent
        return None
    part('rarm', sleeve_over, True); part('larm', sleeve_over, True)
    # ---------- legs
    def leg(f, x, y, w, h):
        if f == 'top': return ch.pants
        if f == 'bottom': return shade(ch.shoes, 0.7)
        if y >= 10:
            if f == 'front' and y == 10 and x in (1, 2): return ch.skin  # sandal shows the toes' strap
            return ch.shoes
        if 'leg_wraps' in ch.extra and y in (7, 8, 9): return ch.wrap
        if 'kimono' in ch.extra: return ch.top
        return ch.pants
    part('rleg', leg); part('lleg', leg)
    def leg_over(f, x, y, w, h):
        if 'coat' in ch.extra and y < 7 and f != 'bottom' and f != 'top': return shade(ch.top, 0.85)
        if 'kimono' in ch.extra and y < 10 and f != 'bottom' and f != 'top': return ch.top if (x + y * 2) % 9 else ch.accent
        return None
    part('rleg', leg_over, True); part('lleg', leg_over, True)
    return im

CAST = {
    'sensei_0': Char(skin='#d6a27a', hair='#3b2617', style='ponytail', top='#2b3354', vest='#4d7a43', pants='#2b3354', shoes='#272c45',
                     extra=['headband', 'wraps', 'leg_wraps'], accent='#b3332a'),
    'shop_0': Char(skin='#e2b58f', hair='#b9b4ac', style='bald', top='#efe9dc', pants='#5a4a3a', shoes='#3a2c22', extra=['apron', 'mustache'],
                   accent='#6e4a2c', sleeve='short'),
    'ramen_0': Char(skin='#e6bc96', hair='#2a2118', style='short', top='#f6f3ec', pants='#f0ece2', shoes='#3a3a40', extra=['headscarf', 'apron'],
                    accent='#2f56a3', wrap='#ffffff', sleeve='short'),
    'clerk_0': Char(skin='#f0caa6', hair='#1f1a2a', style='long', top='#28305a', pants='#28305a', shoes='#1c1c28', extra=['glasses', 'sash'],
                    accent='#c9a24a', eyes='#2a3a5a'),
    'proctor_0': Char(skin='#c8946c', hair='#e2c470', style='short', top='#5b5f68', vest='#3e4a3a', pants='#3a3d44', shoes='#24262c',
                      extra=['scarf', 'headband', 'leg_wraps'], accent='#9b2a2a'),
    'villager_0': Char(skin='#e6b88f', hair='#5a3a22', style='bangs', top='#c86a3a', pants='#4a4a5a', shoes='#3a3028', sleeve='short', belt='#3a2a1a'),
    'villager_1': Char(skin='#c89068', hair='#151515', style='short', top='#3e7a8a', pants='#e8e0cc', shoes='#5a3a22', extra=['sash'], accent='#e0c070'),
    'villager_2': Char(skin='#f2cfae', hair='#8a3a2a', style='long', top='#d7a3b5', pants='#d7a3b5', shoes='#7a4a3a', extra=['kimono', 'sash'],
                       accent='#f6e7b0'),
    'bandit_0': Char(skin='#c8946c', hair='#3a2a1a', style='spiky', top='#6b5238', pants='#4a3a2a', shoes='#2a2018', sleeve='short',
                     extra=['mask_lower', 'headscarf', 'wraps'], wrap='#8a6a48', belt='#2a1a10'),
    'bandit_1': Char(skin='#a9785a', hair='#151210', style='short', top='#5a5a48', pants='#3e3a30', shoes='#2a2018', extra=['mask_lower', 'wraps'],
                     wrap='#7a6a52', belt='#5a2a1a'),
    'rogue_0': Char(skin='#d6a27a', hair='#1a1a22', style='spiky', top='#2a2a30', pants='#2a2a30', shoes='#18181c', extra=['headband', 'slashed', 'scarf', 'leg_wraps'],
                    accent='#7a1a2a', eyes='#6a1010'),
    'rogue_1': Char(skin='#e2b58f', hair='#6a6a74', style='long', top='#3a2e44', pants='#2e2636', shoes='#18181c', extra=['headband', 'slashed', 'scarf', 'wraps'],
                    accent='#4a2a6a', eyes='#3a4a2a'),
    'spar_0': Char(skin='#d8a882', hair='#4a2a18', style='spiky', top='#2b3354', vest='#4d7a43', pants='#2b3354', shoes='#272c45',
                   extra=['headband', 'wraps'], accent='#b3332a'),
    'swordsman_0': Char(skin='#c8a08a', hair='#101418', style='ponytail', top='#24464a', pants='#1c2a2e', shoes='#141a1c',
                        extra=['horn_mask', 'coat', 'leg_wraps'], wrap='#7a8a8a', eyes='#a01818'),
    'mirror_0': Char(skin='#f4dcc8', hair='#e8eef4', style='bangs', top='#eef4fa', pants='#dfe8f0', shoes='#9ab0c8', extra=['visor', 'kimono', 'snow', 'sash'],
                     accent='#7fb4dc', eyes='#5a8ab0'),
    'examinee_0': Char(skin='#d2a07a', hair='#2a2a2a', style='short', top='#7a5a2a', vest='#5a4a28', pants='#3a3020', shoes='#241c14',
                       extra=['headband', 'wraps', 'leg_wraps'], accent='#c8a040', wrap='#d8cfb8'),
    'examinee_1': Char(skin='#e8c09a', hair='#c86a2a', style='spiky', top='#3a4a5a', pants='#2a3440', shoes='#1c2228',
                       extra=['headband', 'scarf'], accent='#3a8a9a'),
    'examinee_2': Char(skin='#b8845e', hair='#1c1418', style='long', top='#6a2a3a', pants='#3a1c24', shoes='#1c1014',
                       extra=['headband', 'sash', 'wraps'], accent='#d0b090'),
    # squad mates (1.1.6): Haru the loud earth fighter, Mika the careful fire user
    'examinee_3': Char(skin='#d8a882', hair='#6a3a1a', style='spiky', top='#4a5a2a', vest='#3a4a22', pants='#2a3220', shoes='#1c2014',
                       extra=['headband', 'wraps', 'leg_wraps'], accent='#e07a20', wrap='#e0d6c0', eyes='#4a2a10'),
    'examinee_4': Char(skin='#f0d0b0', hair='#2a1a30', style='ponytail', top='#a02a2a', pants='#2a1c2a', shoes='#1a121a',
                       extra=['headband', 'sash'], accent='#f0c040', eyes='#3a1a3a'),
    'ambusher_0': Char(skin='#c8b49a', hair='#283020', style='long', top='#3a4a30', pants='#2a3424', shoes='#181c14',
                       extra=['visor', 'coat', 'leg_wraps'], accent='#c8902a', eyes='#c8902a', wrap='#5a6a48'),
    # 0.3: Sound, Sand and the original arc bosses (all original designs)
    'sound_0': Char(skin='#d0a07c', hair='#2a2228', style='spiky', top='#7a7468', pants='#4a4440', shoes='#24201e',
                    extra=['headband', 'band_purple', 'rope', 'wraps'], accent='#7a4a9a', wrap='#c8bca8'),
    'sound_1': Char(skin='#e0b898', hair='#3a3040', style='long', top='#5a5450', pants='#3a3634', shoes='#1c1a18',
                    extra=['headband', 'band_purple', 'rope', 'scarf', 'leg_wraps'], accent='#7a4a9a', wrap='#a89c88'),
    'puppeteer_0': Char(skin='#d8aa84', hair='#2a2420', style='bald', top='#1a1a24', pants='#1a1a24', shoes='#141418',
                        extra=['hood', 'paint', 'leg_wraps'], wrap='#1a1a24'),
    'sound_elite_0': Char(skin='#d6a884', hair='#1a181e', style='spiky', top='#e8e2d4', pants='#2a2630', shoes='#18161a',
                          extra=['headband', 'band_purple', 'rope', 'dots', 'wraps'], accent='#7a4a9a', wrap='#3a3440'),
    'sound_elite_1': Char(skin='#c8946c', hair='#d8d8d8', style='long', top='#e8e2d4', pants='#2a2630', shoes='#18161a',
                          extra=['headband', 'band_purple', 'rope', 'leg_wraps'], accent='#7a4a9a', wrap='#3a3440'),
    'serpent_0': Char(skin='#ece6e0', hair='#141418', style='long', top='#d8d2c2', pants='#2a2440', shoes='#1a1828',
                      extra=['snake_eyes', 'rope', 'coat', 'leg_wraps'], eyes='#e8c030', accent='#7a4a9a', wrap='#3a3260'),
    'sand_warden_0': Char(skin='#e8c4a0', hair='#a83a2a', style='spiky', top='#6a3a2a', pants='#3a2a20', shoes='#241a14',
                          extra=['gourd', 'headband', 'band_tan', 'wraps'], eyes='#5ab890', wrap='#c8a878', belt='#d8c8a8'),
    'bone_wraith_0': Char(skin='#f0e8de', hair='#e8e8ec', style='long', top='#eeeae2', pants='#eeeae2', shoes='#9a9488',
                          extra=['dots', 'kimono', 'rope'], eyes='#3a6a4a', accent='#7a4a9a'),
    'defector_0': Char(skin='#e4c2a2', hair='#1a1a2a', style='spiky', top='#e8e2d4', pants='#2a2630', shoes='#18161a',
                       extra=['rope', 'wraps', 'leg_wraps'], eyes='#a01818', accent='#7a4a9a', wrap='#3a3440'),
    'sand_shinobi_0': Char(skin='#c89068', hair='#3a2418', style='short', top='#b8a078', vest='#8a7a52', pants='#5a4a34', shoes='#2a2018',
                           extra=['headband', 'band_tan', 'headscarf', 'wraps'], wrap='#d8c8a0'),
    'sand_shinobi_1': Char(skin='#e0b490', hair='#5a3a22', style='long', top='#a89068', vest='#7a6a48', pants='#4a3c2a', shoes='#241a12',
                           extra=['headband', 'band_tan', 'scarf', 'leg_wraps'], wrap='#d8c8a0', accent='#a87a40'),
    'broker_0': Char(skin='#c8946c', hair='#2a2a2a', style='short', top='#3a3428', pants='#2a261e', shoes='#1a1812',
                     extra=['hood', 'mask_lower', 'wraps'], wrap='#4a4232'),
    'kazekage_aide_0': Char(skin='#d8aa84', hair='#3a2a22', style='ponytail', top='#e8e0cc', pants='#c8b898', shoes='#6a5a40',
                            extra=['headband', 'band_tan', 'kimono', 'sash'], accent='#3a6a9a'),
    # 0.4: the other great villages' aides and the awakened defector (original designs)
    'mist_aide_0': Char(skin='#e8c8aa', hair='#2a3a4a', style='long', top='#3a5a7a', pants='#2a3a4a', shoes='#1a2430',
                        extra=['headband', 'kimono', 'sash'], accent='#a8d0e8'),
    'cloud_aide_0': Char(skin='#a8744e', hair='#e8e4d8', style='short', top='#e8e8e0', vest='#c8b070', pants='#3a3a40', shoes='#24242a',
                         extra=['headband', 'wraps'], wrap='#d8d0b8'),
    'stone_aide_0': Char(skin='#c8946c', hair='#4a3a2a', style='bald', top='#8a4a2a', pants='#5a3a24', shoes='#2a1a10',
                         extra=['headband', 'band_tan', 'scarf', 'leg_wraps'], wrap='#c8a070', accent='#c84a2a'),
    'awakened_0': Char(skin='#9a929e', hair='#3a3448', style='spiky', top='#e8e2d4', pants='#2a2630', shoes='#18161a',
                       extra=['rope', 'paint', 'wraps', 'leg_wraps'], eyes='#e8c030', accent='#7a4a9a', wrap='#3a3440'),
    # 0.5: the Akatsuki stand-ins and the toad elder (original designs: black coats with red trim, each their own look)
    'clay_artist_0': Char(skin='#ecc8a4', hair='#e8c860', style='ponytail', top='#16141a', pants='#2a2830', shoes='#18161a',
                          extra=['coat', 'scarf'], accent='#c0303a', eyes='#4a7ab0'),
    'stitched_0': Char(skin='#8a6a50', hair='#1a1a1a', style='short', top='#16141a', pants='#2a2830', shoes='#18161a',
                       extra=['coat', 'mask_lower', 'hood'], wrap='#3a3440', eyes='#2a9a4a'),
    'zealot_0': Char(skin='#e8d8c8', hair='#c8ccd4', style='short', top='#16141a', pants='#2a2830', shoes='#18161a',
                     extra=['coat', 'dots'], eyes='#a03070'),
    'crow_0': Char(skin='#e4caa8', hair='#141418', style='long', top='#16141a', pants='#2a2830', shoes='#18161a',
                   extra=['coat', 'headband', 'slashed'], eyes='#c0101a'),
    'shark_0': Char(skin='#6a8aa0', hair='#2a3a5a', style='spiky', top='#16141a', pants='#2a2830', shoes='#18161a',
                    extra=['coat', 'headband', 'slashed', 'wraps'], wrap='#d8d0c0', eyes='#e8e4d0'),
    'toad_elder_0': Char(skin='#c8a07a', hair='#e8e8e8', style='long', top='#3a6a3a', pants='#4a3a2a', shoes='#2a2018',
                         extra=['kimono', 'sash', 'mustache'], accent='#c04a2a'),
    'snake_sage_0': Char(skin='#f0ece4', hair='#f4f4f0', style='long', top='#e8e4dc', pants='#c8c4bc', shoes='#8a8680',
                         extra=['kimono', 'sash', 'snake_eyes'], accent='#6a5a8a', eyes='#e0c040'),
    'slug_sage_0': Char(skin='#e8d8c0', hair='#a8d878', style='long', top='#e8f0d8', pants='#5a7a3a', shoes='#3a4a2a',
                        extra=['kimono', 'sash'], accent='#3fd47a', eyes='#5a7a3a'),
    'arena_master_0': Char(skin='#c89a6e', hair='#3a2a1a', style='short', top='#7a1a1a', vest='#3a3a3a', pants='#2a2a2a', shoes='#1a1a1a',
                           extra=['headband', 'wraps', 'mustache'], wrap='#e8e2d2'),
    'vessel_0': Char(skin='#e8c8a8', hair='#e07a2a', style='spiky', top='#16141a', pants='#2a2830', shoes='#18161a', extra=['coat', 'dots', 'headband', 'slashed'], eyes='#b8a0e8'),
    'vessel_1': Char(skin='#d8b898', hair='#e07a2a', style='bald', top='#16141a', pants='#2a2830', shoes='#18161a', extra=['coat', 'dots'], eyes='#b8a0e8'),
    'vessel_2': Char(skin='#e0c0a0', hair='#e07a2a', style='long', top='#16141a', pants='#2a2830', shoes='#18161a', extra=['coat', 'dots', 'headband', 'slashed'], eyes='#b8a0e8'),
    'vessel_3': Char(skin='#ecd0b4', hair='#e07a2a', style='ponytail', top='#16141a', pants='#2a2830', shoes='#18161a', extra=['coat', 'dots', 'headband', 'slashed'], eyes='#b8a0e8'),
    'vessel_4': Char(skin='#c8a888', hair='#2a2018', style='bald', top='#16141a', pants='#2a2830', shoes='#18161a', extra=['coat', 'dots'], eyes='#b8a0e8'),
    'vessel_5': Char(skin='#e8c8a8', hair='#e07a2a', style='short', top='#16141a', pants='#2a2830', shoes='#18161a', extra=['coat', 'dots', 'headband', 'slashed'], eyes='#b8a0e8'),
    'rain_lord_0': Char(skin='#e8d8d0', hair='#c03a3a', style='long', top='#16141a', pants='#3a3a3a', shoes='#18161a', extra=['coat', 'wraps'], wrap='#7a7a8a', eyes='#b8a0e8'),
    'rain_shinobi_0': Char(skin='#d9a97c', hair='#2a2a30', style='short', top='#4a4e58', pants='#3a3e48', shoes='#262a30', extra=['headband', 'mask_lower', 'wraps'], wrap='#8a8e98'),
    'rain_shinobi_1': Char(skin='#c8986c', hair='#5a5a6a', style='spiky', top='#5a5e68', pants='#3a3e48', shoes='#262a30', extra=['headband', 'visor', 'wraps'], wrap='#8a8e98'),
    'dark_self_0': Char(skin='#4a4458', hair='#16141a', style='spiky', top='#16141a', pants='#16141a', shoes='#0a0a0e', extra=['headband', 'wraps'], wrap='#2a2830', eyes='#c0101a'),
    'masked_man_0': Char(skin='#d8b898', hair='#16141a', style='short', top='#16141a', pants='#2a2830', shoes='#18161a', extra=['coat', 'mask_lower', 'visor'], wrap='#e07a2a', eyes='#c0101a'),
    'spore_0': Char(skin='#e8ece4', hair='#c8f0b0', style='bald', top='#e8ece4', pants='#d0d8c8', shoes='#a8b0a0', extra=['paint'], accent='#4a8a3a', eyes='#e0e0a0'),
    'spore_1': Char(skin='#e0e6dc', hair='#b0e090', style='short', top='#e0e6dc', pants='#c8d0c0', shoes='#a0a898', extra=['paint'], accent='#3a7a2a', eyes='#d8d890'),
    'old_ghost_0': Char(skin='#d8b898', hair='#121016', style='long', top='#7a1e1a', vest='#a8342a', pants='#2a2028', shoes='#18141a', belt='#3a2a20', extra=['wraps'], wrap='#5a1a16', eyes='#c0101a', accent='#d8c060'),
    'reanimated_0': Char(skin='#b8b0a4', hair='#3a2a22', style='spiky', top='#3a2a22', vest='#5a6a3a', pants='#2a2a30', shoes='#1a1a20', extra=['paint', 'headband'], accent='#2a2420', eyes='#e8e0a0'),
    'reanimated_1': Char(skin='#b0aca6', hair='#c8c8d0', style='long', top='#2a3a5a', pants='#22283a', shoes='#181c28', extra=['paint', 'wraps'], accent='#24201c', eyes='#e8e0a0'),
    'reanimated_2': Char(skin='#bab2a6', hair='#5a3a22', style='ponytail', top='#5a3a22', vest='#8a6a3a', pants='#3a2a1e', shoes='#20160e', extra=['paint'], accent='#2a2420', eyes='#e8e0a0'),
    'sentinel_0': Char(skin='#e8e4dc', hair='#f4f0e8', style='long', top='#f4f0e8', vest='#d8d0c0', pants='#e0d8c8', shoes='#a89880', belt='#b8a0e8', extra=['kimono'], eyes='#b8a0e8', accent='#7a5ac8'),
    'empress_0': Char(skin='#f0ebe4', hair='#f4f2ee', style='long', top='#f4f2ee', vest='#d8d0e8', pants='#ece6f0', shoes='#c8c0d8', belt='#7a5ac8', extra=['kimono', 'horn_mask'], eyes='#e8e0ff', accent='#7a5ac8'),
    'dream_echo_0': Char(skin='#f0d8d0', hair='#f0b8c8', style='short', top='#f8e0e8', pants='#e8d0e0', shoes='#d0b8c8', extra=['paint'], eyes='#c8a0d8', accent='#e0a0c0'),
    'dream_echo_1': Char(skin='#e8d8e0', hair='#c8b8f0', style='ponytail', top='#e8e0f8', pants='#d8d0e8', shoes='#c0b8d8', extra=['paint'], eyes='#c8a0d8', accent='#b0a0e0'),
    'dream_echo_2': Char(skin='#f0e0d0', hair='#f0d8a0', style='spiky', top='#f8f0d8', pants='#e8e0c8', shoes='#d0c8b0', extra=['paint'], eyes='#c8a0d8', accent='#e0c890'),
    'hollow_heir_0': Char(skin='#f0ece6', hair='#f4f2ee', style='bangs', top='#f4f2ee', vest='#e0d8e8', pants='#ece6f0', shoes='#b8b0c8', belt='#c02a2a', extra=['kimono', 'horn_mask'], eyes='#b8a0e8', accent='#c02a2a'),
    'hollow_elder_0': Char(skin='#e8e2dc', hair='#f4f2ee', style='long', top='#e8e2dc', vest='#c8c0b0', pants='#d8d0c8', shoes='#a8a090', belt='#7a5ac8', extra=['kimono', 'horn_mask', 'mustache'], eyes='#e8e0d0', accent='#7a5ac8'),
}

def main():
    os.makedirs(OUT, exist_ok=True)
    made = {}
    for k, ch in CAST.items():
        im = paint(ch)
        im.save(os.path.join(OUT, k + '.png'))
        made[k] = im
    if '--preview' in sys.argv:
        out = sys.argv[sys.argv.index('--preview') + 1]
        sheet = Image.new('RGBA', (len(made) * 70, 140), (50, 52, 58, 255))
        for i, (k, im) in enumerate(made.items()):
            # flat front view: head front, body front, arms, legs
            fv = Image.new('RGBA', (16, 32), (0, 0, 0, 0))
            def cp(src, dst, ov=None):
                fv.alpha_composite(im.crop(src), dst)
                if ov: fv.alpha_composite(im.crop(ov), dst)
            cp((8, 8, 16, 16), (4, 0), (40, 8, 48, 16))
            cp((20, 20, 28, 32), (4, 8), (20, 36, 28, 48))
            cp((44, 20, 48, 32), (0, 8), (44, 36, 48, 48))
            cp((36, 52, 40, 64), (12, 8), (52, 52, 56, 64))
            cp((4, 20, 8, 32), (4, 20), (4, 36, 8, 48))
            cp((20, 52, 24, 64), (8, 20), (4, 52, 8, 64))
            sheet.alpha_composite(fv.resize((64, 128), Image.NEAREST), (i * 70 + 3, 6))
        sheet.convert('RGB').save(out)
    print(len(made), 'skins')

if __name__ == '__main__':
    main()
