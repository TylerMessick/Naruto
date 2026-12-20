#!/usr/bin/env python3
"""Gear item, block and armor textures for Shinobi Path, all drawn here as 16x16 pixel maps (vanilla style).
Usage: python3 tools/art/gen_items.py [--preview out.png]"""
import os, sys
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources', 'assets', 'shinobipath', 'textures')

def C(h): h = h.lstrip('#'); return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)
PAL = {
    '.': (0, 0, 0, 0), 'K': C('#1c1b22'),
    'd': C('#4d535f'), 'S': C('#8e97a5'), 's': C('#c8cfd9'), 'h': C('#f1f4f8'),
    'w': C('#26272f'), 'W': C('#474b59'), 'r': C('#6d7482'),
    'p': C('#efe4c4'), 'P': C('#cbbb92'), 'R': C('#b3222c'), 'Q': C('#7a1219'),
    'o': C('#6a3d1e'), 'O': C('#9b6534'), 'u': C('#c48a4c'), 'y': C('#e0b85a'), 'Y': C('#a17a2a'),
    'g': C('#2c4f33'), 'G': C('#4b7546'), 'L': C('#77a065'),
    'b': C('#26315e'), 'B': C('#3f4f95'), 'v': C('#6b7dc6'),
    'n': C('#5a3a21'), 'N': C('#8a5e36'),
    'c': C('#33b3c4'), 'C': C('#93eaf1'), 'm': C('#1b6672'), 'M': C('#0f3d46'),
    'e': C('#2e2a24'), 'E': C('#4a443b'),
    'x': C('#f4efe2'), 'X': C('#cfc6ae'), 'f': C('#e9c07a'), 'F': C('#b07a35'),
    'z': C('#8c1d1d'), 'Z': C('#c6403a'), 't': C('#f2d38a'), 'T': C('#d9a23f'), 'i': C('#ffffff'),
    'k': C('#5c6b3a'), 'l': C('#a7b86a'), 'a': C('#3a3a3a'), 'A': C('#6a6a6a'),
    'q': C('#b8a0e8'), 'j': C('#5a3a8a'),
}

ITEMS = {
'kunai': [
"................",
"..............Kh",
".............Khs",
"............KhsS",
"...........KhsSd",
"..........KhsSdK",
".........KhsSdK.",
"........KhsSdK..",
".......KdsSdK...",
"......KdddK.....",
".....KWwK.......",
"....KwWK........",
"...KWwK.........",
"..KrrK..........",
".Kr.rK..........",
".KrrK...........",
],
'shuriken': [
"................",
".......Ks.......",
".......KsK......",
"......KhsK......",
"......KsSK......",
".KKK..KSSK..KK..",
".KshhKdSSdKSSdK.",
"..KsSSdKKdSSdK..",
"..KdSSdKKdSShK..",
".KdSSKdSSdKhhsK.",
"..KK..KSSK..KKK.",
"......KSsK......",
"......KSsK......",
"......KsSK......",
".......KsK......",
"........K.......",
],
'explosive_tag': [
"................",
"...KKKKKKKKKK...",
"...KppppppppK...",
"...KpRRRRRRpK...",
"...KppppppppK...",
"...KpPRRRRPpK...",
"...KppRppRppK...",
"...KpRRRRRRpK...",
"...KppRppRppK...",
"...KpRRppRRpK...",
"...KppRRRRppK...",
"...KpppRRpppK...",
"...KppppppppK...",
"...KpRRRRRRpK...",
"...KPPPPPPPPK...",
"...KKKKKKKKKK...",
],
'smoke_bomb': [
"................",
"................",
".........KK.....",
"........KtTK....",
".......KK.K.....",
"......KaaaK.....",
".....KAAaaaK....",
"....KAiAaaaaK...",
"....KAAaaaaaK...",
"....KaaaaaaaK...",
"....KaaaaaaeK...",
"....KaaaaaeeK...",
".....KaaaeeK....",
"......KKKKK.....",
"................",
"................",
],
'katana': [
"..............Kh",
".............Khs",
"............KhsK",
"...........KhsK.",
"..........KhsK..",
".........KhsK...",
"........KhsK....",
".......KhsK.....",
"......KhsK......",
"....KyKsK.......",
"....KYyKK.......",
"...KwKYyK.......",
"..KWwK.K........",
".KwWK...........",
".KWwK...........",
"..KK............",
],
'leaf_headband': [
"................",
"................",
"................",
"................",
"bbbbb......bbbbb",
"BbbbKKKKKKKKbbbB",
"bBbKhsssssshKbBb",
"bbBKsSSdSSSsKBbb",
"bbbKsSdSdSSsKbbb",
"bbBKsSSdSSSsKBbb",
"bBbKSssssssSKbBb",
"BbbbKKKKKKKKbbbB",
"bbbbb......bbbbb",
"................",
"................",
"................",
],
'chunin_vest': [
"................",
"...KK......KK...",
"..KGLK....KLGK..",
"..KGGLKKKKLGGK..",
"..KgGGLggLGGgK..",
"..KgGGGggGGGgK..",
"..KgLLGggGLLgK..",
"..KgGGGggGGGgK..",
"..KgLLGggGLLgK..",
"..KgGGGggGGGgK..",
"..KgGGGggGGGgK..",
"..KgLLGggGLLgK..",
"..KgGGGggGGGgK..",
"..KggggKKggggK..",
"..KKKKK..KKKKK..",
"................",
],
'jonin_vest': [
"................",
"...KK......KK...",
"..KGLK....KLGK..",
"..KGGLKKKKLGGK..",
"..KgGGLggLGGgK..",
"..KgGGGggGGGgK..",
"..KgLLGggGLLgK..",
"..KgGGGggGGGgK..",
"..KgLLGggGLLgK..",
"..KRRRRRRRRRRK..",
"..KgGGGggGGGgK..",
"..KgLLGggGLLgK..",
"..KgGGGggGGGgK..",
"..KggggKKggggK..",
"..KKKKK..KKKKK..",
"................",
],
'shinobi_pants': [
"................",
"..KKKKKKKKKKKK..",
"..KbBBBBBBBBbK..",
"..KbbbbbbbbbbK..",
"..KBBBbKKbBBBK..",
"..KBbbK..KbbBK..",
"..KBbbK..KbbBK..",
"..KBbbK..KbbBK..",
"..KBbbK..KbbBK..",
"..KBbbK..KbbBK..",
"..KBbbK..KbbBK..",
"..KxxxK..KxxxK..",
"..KXXXK..KXXXK..",
"..KBbbK..KbbBK..",
"..KKKKK..KKKKK..",
"................",
],
'shinobi_sandals': [
"................",
"................",
"................",
"................",
"................",
"...KK......KK...",
"..KbbK....KbbK..",
"..KbBK....KBbK..",
"..KbbK....KbbK..",
"..KbbKK..KKbbK..",
"..KbbbbK.KbbbbK.",
".KbbBBbKKbBBbbK.",
".KbbbbbKKbbbbbK.",
".KnNNNNKKNNNNnK.",
"..KKKKK..KKKKK..",
"................",
],
'chakra_paper': [
"................",
"................",
"....KKKKKKKK....",
"....KxxxxxxK....",
"....KxxxxxxK....",
"....KxxcxxxK....",
"....KxcCcxxK....",
"....KxxcxxxK....",
"....KxxxxxXK....",
"....KxxxxxXK....",
"....KxxxxXXK....",
"....KxxxxXXK....",
"....KxxxXXXK....",
"....KKKKKKKK....",
"................",
"................",
],
'soldier_pill': [
"................",
"................",
"................",
"................",
"......KKKK......",
".....KkllkK.....",
"....KkliilkK....",
"....KklllkkK....",
"....KkkllkkK....",
"....KkkkkkkK....",
".....KkkkkK.....",
"......KKKK......",
"................",
"................",
"................",
"................",
],
'food_pill': [
"................",
"................",
"................",
"................",
"......KKKK......",
".....KFfffK.....",
"....KFfiifFK....",
"....KFfffFFK....",
"....KFFffFFK....",
"....KFFFFFFK....",
".....KFFFFK.....",
"......KKKK......",
"................",
"................",
"................",
"................",
],
'blood_pill': [
"................",
"................",
"................",
"................",
"......KKKK......",
".....KzZZzK.....",
"....KzZiiZzK....",
"....KzZZZzzK....",
"....KzzZZzzK....",
"....KzzzzzzK....",
".....KzzzzK.....",
"......KKKK......",
"................",
"................",
"................",
"................",
],
'ichiraku_ramen': [
"................",
"..........K.....",
".........KxK....",
"........KxK.....",
".......KxKK.....",
"..KKKKKKKKKKKK..",
".KtfTtfNtfTftfK.",
".KfTtfxxtTfTtTK.",
".KZZZZZZZZZZZZK.",
"..KzZxZZZxZZzK..",
"..KzzZZZZZZzzK..",
"...KzzzzzzzzK...",
"....KzzzzzzK....",
".....KKKKKK.....",
"................",
"................",
],
'jutsu_scroll': [
"................",
"..........KKK...",
".........KOuOK..",
"........KOuuOK..",
".......KppPOK...",
"......KppPpK....",
".....KpRpPK.....",
"....KppRPK......",
"...KpRpPK.......",
"..KpppPK........",
".KOuOPK.........",
".KOuuOK.........",
"..KOOK..........",
"................",
"................",
"................",
],
'raw_chakra_metal': [
"................",
"................",
"................",
".....KKKK.......",
"....KcCcmK......",
"...KcCCcmmKK....",
"...KcccmmmcmK...",
"..KmccmmmmcCmK..",
"..KmcmmmmmccmK..",
"..KmmmmMmmmmmK..",
"...KmmMMmmmmK...",
"....KMMMmmMK....",
".....KKKKKK.....",
"................",
"................",
"................",
],
'chakra_metal_ingot': [
"................",
"................",
"................",
"................",
"................",
".......KKKKKK...",
".....KKCCCCcK...",
"...KKCCCcccmK...",
".KKCCCcccmmmK...",
".KCCcccmmmmK....",
".KcccmmmmmK.....",
".KmmmmmMMK......",
".KMMMMMKK.......",
"..KKKKK.........",
"................",
"................",
],
'chakra_metal_nugget': [
"................",
"................",
"................",
"................",
"................",
"................",
"......KKK.......",
".....KCcmK......",
"....KCcmmK.KK...",
"....KcmmMKKCmK..",
".....KMMKKcmMK..",
"......KK..KKK...",
"................",
"................",
"................",
"................",
],
'ninja_ink': [
"................",
"................",
"......KKKK......",
"......KOOK......",
"......KuuK......",
".....KKKKKK.....",
"....KeEEEEeK....",
"...KeEaaaaEeK...",
"...KeaaaaaaeK...",
"...KeaaiaaaeK...",
"...KeaaaaaaeK...",
"...KeaaaaaaeK...",
"...KeeaaaaeeK...",
"....KeeeeeeK....",
".....KKKKKK.....",
"................",
],
'leaf_map': [
"................",
"................",
"..KKKKKKKKKKKK..",
"..KpPpppppPppK..",
"..KpGGpppppPpK..",
"..KpGLGpPpppPK..",
"..KpGGppbbpppK..",
"..KppPpbBbppPK..",
"..KPppppbppppK..",
"..KpppRppPpppK..",
"..KppRRRpppGpK..",
"..KpppRppPGLpK..",
"..KpPpppppGGpK..",
"..KKKKKKKKKKKK..",
"................",
"................",
],
}

BLOCKS = {
'chakra_metal_ore': None, 'deepslate_chakra_metal_ore': None,
}

ITEMS.update({
'fuma_shuriken': [
"................",
".......Kh.......",
"......KsS.......",
"......KsSK......",
".....KSsSK......",
"..KK.KSSdK...KK.",
".KhsSSdwwdSSShK.",
"..KSSdwnnwdSSK..",
"..KSSdwnnwdSSK..",
".KhSSSdwwdSssK..",
".KK...KSSdK.KK..",
"......KSsSK.....",
"......KSsK......",
".......SsK......",
".......hK.......",
"................"],
'senbon': [
"................",
"...........K..h.",
"..........K..hs.",
".........K..hs..",
"........K..sS...",
".......K..sS....",
"......K..sS..Kh.",
".....K..sS..Khs.",
"....K..sS..KsS..",
"...K..sS..KsS...",
"..K..sS..KsS....",
"..Q.sS..KsS.....",
"...QS..KsS......",
"......KsS.......",
".....QQ.........",
"................"],
'flash_bomb': [
"................",
"........K.......",
".......KtK......",
"........K.......",
"......KKKK......",
".....KxxxXK.....",
"....KxiixxXK....",
"....KxixxxXK....",
"....KxxxxxXK....",
"....KXxxxXXK....",
"....KXXXXXXK....",
".....KXXXXK.....",
"......KKKK......",
"................",
"................",
"................"],
'ninja_wire': [
"................",
"................",
".....KKKKKK.....",
"....KAsAAsAK....",
"...KAsKKKKsAK...",
"...KsK....KsK...",
"...KAK.aa.KAK...",
"...KsK.aa.KsK...",
"...KAsKKKKsAKs..",
"....KAsAAsAK..s.",
".....KKKKKK....s",
"...............s",
"..............s.",
".............s..",
"................",
"................"],
'chakra_blade': [
"................",
".............Kh.",
"............KhC.",
"...........KhCK.",
"..........KhCK..",
".........KhCK...",
"........KhCK....",
".......KhCK.....",
"..KK..KhCK......",
"..KaKKsCK.......",
"...KaaaK........",
"...KaKaK........",
"..KaK.KaK.......",
"..KaaaaaK.......",
"...KKKKK........",
"................"],
'bo_staff': [
"..............KK",
".............KON",
"............KONK",
"...........KONK.",
"..........KONK..",
".........KaaK...",
"........KONK....",
".......KONK.....",
"......KONK......",
".....KONK.......",
"....KaaK........",
"...KONK.........",
"..KONK..........",
".KONK...........",
"KONK............",
"KK.............."],
'training_weights': [
"................",
"................",
"...KKKKKKKKKK...",
"..KaAAAAAAAAaK..",
"..KAaAaAaAaAAK..",
"..KaAAAAAAAAaK..",
"...KKbBKKbBKK...",
"....KbBK.KbBK...",
"....KbBK.KbBK...",
"...KKKKKKKKKKK..",
"..KaAAAAAAAAAaK.",
"..KAaAaAaAaAaAK.",
"..KaAAAAAAAAAaK.",
"...KKKKKKKKKKK..",
"................",
"................"],
'ninken_pup': [
"................",
"................",
"...KK.....KK....",
"..KEEK...KEEK...",
"..KEeEKKKEeEK...",
"..KEEEEEEEEEK...",
"..KEiKEEEKiEK...",
"..KEEEEEEEEEK...",
"...KEEKKKEEK....",
"...KEEEaEEEKK...",
"....KZZZZZKXXK..",
"...KXXXXXXXXXK..",
"..KXFXFXFXFXFXK.",
"..KFXFXFXFXFXFK.",
"...KKKKKKKKKKK..",
"................"],
'heaven_scroll': [
"................",
"................",
"...KKKKKKKKK....",
"..KnNNNNNNNnK...",
"..KpPpbBbPpPKK..",
"..KpPbvivbPpPnK.",
"..KpPpbBbPpPPnK.",
"..KpPpPbPpPpPnK.",
"..KpPpPbPpPpPnK.",
"..KpPpbBbPpPPnK.",
"..KpPpPpPpPpKK..",
"..KnNNNNNNNnK...",
"...KKKKKKKKK....",
"................",
"................",
"................"],
'earth_scroll': [
"................",
"................",
"...KKKKKKKKK....",
"..KnNNNNNNNnK...",
"..KpPpoOoPpPKK..",
"..KpPoOuOoPpPnK.",
"..KpPpoOoPpPPnK.",
"..KpPpPoPpPpPnK.",
"..KpPoOoOoPpPnK.",
"..KpPpPoPpPPPnK.",
"..KpPpPpPpPpKK..",
"..KnNNNNNNNnK...",
"...KKKKKKKKK....",
"................",
"................",
"................"],
})

# 0.3 items
ITEMS.update({
'kubikiribocho': [
"................",
".......KKKKK....",
"......KhsssSK...",
".....KhssKsSSK..",
"....KhssKKKsSK..",
"...KhssssKsSK...",
"..KhssssssSK....",
".KhsssssssK.....",
".KssssssSK......",
"..KSSSSdK.......",
"...KKdaK........",
"....KaaK........",
"...KaKaK........",
"..KaK...........",
".KaK............",
"..K............."],
'kusanagi': ['..............Kh', '.............Khs', '............Khs.', '...........Khs..', '..........Khs...', '.........Khs....', '........Khs.....', '.......Khs......', '......Khs.......', '..KK.Khs........', '..KoKhK.........', '...KoK..........', '..KoKoK.........', '.KoK.KK.........', 'KoK.............', 'KK..............'],
'giant_fan': [
"..KKKKKKKKKKKK..",
".KpPpPpPpPpPpPK.",
".KPpRRpPpPpPpPK.",
".KpPRRPpPpPpPpK.",
".KPpPpPpRRPpPpK.",
".KpPpPpPRRpPpPK.",
".KPpPpPpPpPpRRK.",
".KpPpPpPpPpPRRK.",
".KKKKKKKKKKKKKK.",
"......KaaK......",
"......KaaK......",
"......KaaK......",
"......KaaK......",
"......KaaK......",
"......KKKK......",
"................"],
'anbu_mask': [
"................",
".....KKKKKK.....",
"....KxxxxxxK....",
"...KxxRxxRxxK...",
"...KxRxxxxRxK...",
"..KxxxxxxxxxxK..",
"..KxKKxxxxKKxK..",
"..KxKKxxxxKKxK..",
"..KxxxxRRxxxxK..",
"..KxxxRxxRxxxK..",
"...KxxxxxxxxK...",
"...KxxxRRxxxK...",
"....KxxxxxxK....",
".....KxxxxK.....",
"......KKKK......",
"................"],
'slashed_headband': [
"................",
"................",
"................",
"................",
"bbbbb......bbbbb",
"BbbbKKKKKKKKbbbB",
"bBbKhsssKsshKbBb",
"bbBKsSSdKSSsKBbb",
"bbbKsSKdSKSsKbbb",
"bbBKsKSdSSKsKBbb",
"bBbKKssssssKKbBb",
"BbbbKKKKKKKKbbbB",
"bbbbb......bbbbb",
"................",
"................",
"................"],
'toad_contract': [
"................",
"..KKKKKKKKKKKK..",
".KZzKppppppKzZK.",
".KzZKpPpPppKZzK.",
".KZzKppppppKzZK.",
".KzZKpRpRRpKZzK.",
".KZzKppppppKzZK.",
".KzZKpRRpRpKZzK.",
".KZzKppppppKzZK.",
".KzZKpPppPpKZzK.",
".KZzKppppppKzZK.",
"..KKKKKKKKKKKK..",
"....KOOOOOOK....",
"................",
"................",
"................"],
'snake_contract': [
"................",
"..KKKKKKKKKKKK..",
".KgGKppppppKGgK.",
".KGgKpPpPppKgGK.",
".KgGKppppppKGgK.",
".KGgKpkpkkpKgGK.",
".KgGKppppppKGgK.",
".KGgKpkkpkpKgGK.",
".KgGKppppppKGgK.",
".KGgKpPppPpKgGK.",
".KgGKppppppKGgK.",
"..KKKKKKKKKKKK..",
"....KkkkkkkK....",
"................",
"................",
"................"],
'ninken_contract': [
"................",
"..KKKKKKKKKKKK..",
".KbBKppppppKBbK.",
".KBbKpPpPppKbBK.",
".KbBKppppppKBbK.",
".KBbKpnpnnpKbBK.",
".KbBKppppppKBbK.",
".KBbKpnnpnpKbBK.",
".KbBKppppppKBbK.",
".KBbKpPppPpKbBK.",
".KbBKppppppKBbK.",
"..KKKKKKKKKKKK..",
"....KNNNNNNK....",
"................",
"................",
"................"],
})

def faction_layers():
    """64x32 armor layer_1 for the ANBU mask (white porcelain face, red stripes) and the slashed headband (a scratch across the plate)."""
    out = {}
    def mk(painter):
        im = Image.new('RGBA', (64, 32))
        u, v, w, h, d = 32, 0, 8, 8, 8
        faces = {'top': (u + d, v, w, d), 'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}
        for f, (x0, y0, fw, fh) in faces.items():
            for yy in range(fh):
                for xx in range(fw):
                    c = painter(f, xx, yy, fw, fh)
                    if c: im.putpixel((x0 + xx, y0 + yy), c)
        return im
    def mask(f, x, y, w, h):
        if f == 'front':
            if y in (3, 4) and x in (1, 2, 5, 6): return PAL['K']
            if (x == 1 and y in (1, 2)) or (x == 6 and y in (1, 2)) or (y == 6 and x in (3, 4)): return PAL['R']
            return PAL['x'] if (x + y) % 5 else PAL['X']
        if f in ('right', 'left') and y in (3, 4): return PAL['a']
        if f == 'back' and y in (3, 4): return PAL['a']
        return None
    out['anbu'] = mk(mask)
    # ANBU body armor: grey vest plates over black, metal arm guards
    def body(im, u, v, w, h, d, painter):
        faces = {'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}
        for f, (x0, y0, fw, fh) in faces.items():
            for yy in range(fh):
                for xx in range(fw):
                    c = painter(f, xx, yy, fw, fh)
                    if c: im.putpixel((x0 + xx, y0 + yy), c)
    def vest(f, x, y, w, h):
        if f in ('front', 'back') and 1 <= y <= 7 and 1 <= x <= w - 2: return PAL['X'] if (x + y) % 4 else PAL['x']
        if y >= 9 and y <= 10: return PAL['a']
        return PAL['K']
    body(out['anbu'], 16, 16, 8, 12, 4, vest)
    def guard(f, x, y, w, h):
        if 5 <= y <= 10: return PAL['S'] if (x + y) % 3 else PAL['s']
        return PAL['K'] if y > 10 or y < 2 else None
    body(out['anbu'], 40, 16, 4, 12, 4, guard)
    def band(f, x, y, w, h):
        if f == 'top' or not (2 <= y <= 4): return None
        if f == 'front' and 1 <= x <= w - 2:
            if y in (2, 4): return PAL['K']
            return PAL['K'] if x in (3, 4) else PAL['s'] if x < w // 2 else PAL['S']
        return PAL['b'] if (x + y) % 3 else PAL['B']
    out['rogue'] = mk(band)
    def allied(f, x, y, w, h):
        if f == 'top' or not (2 <= y <= 4): return None
        if f == 'front' and 1 <= x <= w - 2:
            if y in (2, 4): return PAL['K']
            return PAL['K'] if x in (3, 4) else PAL['s']
        return PAL['a'] if (x + y) % 3 else PAL['A']
    out['allied'] = mk(allied)
    def crest(f, x, y, w, h):
        if f == 'top': return PAL['x'] if (x in (1, 6) and y in (1, 2, 3)) else None
        if f in ('right', 'left') and y in (0, 1) and x in (1, 2, 5, 6): return PAL['x']
        if f == 'front' and y == 1 and x in (3, 4): return PAL['q']
        return None
    out['crest'] = mk(crest)
    # village headbands: dark cloth, steel plate, each village's own mark (simple pixel marks of our own)
    MARKS = {'sand': {(2, 3), (3, 2), (4, 2), (5, 3), (3, 4), (4, 4)}, 'mist': {(2, 2), (3, 3), (4, 2), (5, 3), (2, 4), (4, 4)},
             'cloud': {(2, 3), (3, 2), (4, 3), (5, 2), (3, 4), (5, 4)}, 'stone': {(2, 4), (3, 3), (4, 2), (5, 3), (6, 4), (4, 4)}}
    CLOTH = {'sand': ('#7a5a32', '#9a7a4a'), 'mist': ('#2a4a5a', '#3a6a7a'), 'cloud': ('#2a2a3a', '#4a4a5a'), 'stone': ('#5a2a24', '#7a3a32')}
    for vid, marks in MARKS.items():
        c1, c2 = C(CLOTH[vid][0]), C(CLOTH[vid][1])
        def vband(f, x, y, w, h, marks=marks, c1=c1, c2=c2):
            if f == 'top' or not (2 <= y <= 4): return None
            if f == 'front' and 1 <= x <= w - 2:
                if (x, y + 0) in marks and y == 3: return PAL['K']
                if y in (2, 4): return PAL['K']
                return PAL['K'] if (x, y) in marks else PAL['s'] if x < w // 2 else PAL['S']
            return c1 if (x + y) % 3 else c2
        out[vid + '_band'] = mk(vband)
    return out

def akatsuki_layer():
    # black cloak with a high collar and red cloud blocks outlined in white (a faction emblem, our own pixel layout)
    im = Image.new('RGBA', (64, 32))
    def put(u, v, w, h, d, painter):
        faces = {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
                 'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}
        for f, (x0, y0, fw, fh) in faces.items():
            for yy in range(fh):
                for xx in range(fw):
                    c = painter(f, xx, yy, fw, fh)
                    if c: im.putpixel((x0 + xx, y0 + yy), c)
    black, red, white = C('#16141a'), C('#c0303a'), C('#e8e4dc')
    clouds = {(1, 3), (2, 3), (2, 2), (3, 3), (5, 7), (6, 7), (6, 6), (1, 9), (2, 9)}
    def body(f, x, y, w, h):
        if f == 'top': return black if (x < 2 or x > w - 3) else None
        if (x, y) in clouds: return red
        if any(abs(x - cx) + abs(y - cy) == 1 for (cx, cy) in clouds) and (x + y) % 3 == 0: return white
        if f == 'front' and x in (w // 2 - 1, w // 2): return C('#2a2830')
        return black
    put(16, 16, 8, 12, 4, body)
    def sleeve(f, x, y, w, h):
        if f == 'top': return None
        if (x + y * 2) % 11 == 0: return red
        return black
    put(40, 16, 4, 12, 4, sleeve)
    def collar(f, x, y, w, h):
        if f in ('top', 'bottom') or y < 5: return None
        return black if not (f == 'front' and x in (3, 4)) else None
    put(32, 0, 8, 8, 8, collar)
    return im

# 0.5 items
ITEMS.update({'mangekyo_feather': ['................', '.........KK.....', '........KaaK....', '.......KaKaK....', '......KaKaaK....', '.....KaKaaK.....', '....KaKaaK......', '....KaaaK.......', '...KaKaK........', '...KaaK...KKK...', '..KaaK...KzZzK..', '..KaK....KZKZK..', '.KaK.....KzZzK..', '.KK.......KKK...', 'K...............', '................'], 'akatsuki_ring': ['................', '................', '.....KKKKKK.....', '....KyyyyyyK....', '...KyKKKKKKyK...', '...KyK....KyK...', '..KyK......KyK..', '..KyK.KZZK.KyK..', '..KyK.KzZK.KyK..', '..KyK......KyK..', '...KyK....KyK...', '...KyKKKKKKyK...', '....KyyyyyyK....', '.....KKKKKK.....', '................', '................'], 'akatsuki_cloak': ['..KKKK....KKKK..', '..KaaKKKKKKaaK..', '..KaaaaaaaaaaK..', '.KaaZZaaaaaaaaK.', '.KaZzZaaaaZZaaK.', '.KaaZaaaaaZzZaK.', '.KaaaaaaaaaZaaK.', '.KaaaaZZaaaaaaK.', '.KaaaZzZaaaaaaK.', '.KaaaaZaaaaaaaK.', '.KaaaaaaaaZZaaK.', '.KaaaaaaaZzZaaK.', '.KaaaaaaaaZaaaK.', '.KaaaaaaaaaaaaK.', '.KKKKKKKKKKKKKK.', '................'], 'clay_pouch': ['................', '................', '......KKKK......', '.....KnNNnK.....', '....KnNNNNnK....', '...KxxxxxxxxK...', '...KxXxxxxXxK...', '...KxxxXXxxxK...', '...KxxxxxxxxK...', '...KxXxxxxXxK...', '...KxxxxxxxxK...', '....KxxxxxxK....', '.....KKKKKK.....', '................', '................', '................'], 'zealot_scythe': ['KKKKKK..........', 'KZZZZZKK........', '.KKZZZZZK.......', '...KKZZZZK......', 'KKKKKKKZZK......', 'KZZZZZKKZZK.....', '.KKZZZZZKZK.....', '...KKKZZKoK.....', '.....KKKoK......', '......KoK.......', '.....KoK........', '....KoK.........', '...KoK..........', '..KoK...........', '.KoK............', 'KK..............'], 'samehada': ['..........KKK...', '.........KbBbK..', '........KbBBbK..', '.......KbBhBbK..', '......KbBhBBK...', '.....KbBhBBK....', '....KbBhBBK.....', '...KbBhBBK......', '..KbBBBBK.......', '..KbBBbK........', '..KKbbK.........', '.KaK.KK.........', 'KaK.............', 'KaK.............', 'KK..............', '................'], 'war_scroll': ['................', '..KKKKKKKKKKKK..', '.KRQKppppppKQRK.', '.KQRKpZpZppKRQK.', '.KRQKppppppKQRK.', '.KQRKpZZpZpKRQK.', '.KRQKppppppKQRK.', '.KQRKpZpZZpKRQK.', '.KRQKppppppKQRK.', '.KQRKppZpZpKRQK.', '.KRQKppppppKQRK.', '..KKKKKKKKKKKK..', '................', '................', '................', '................']})

# 0.6 items
ITEMS.update({
'hiramekarei': [
"............KKK.",
"...........KCCcK",
"..........KCCcmK",
".........KCCcmK.",
"........KCCcmK..",
".......KCCcmK...",
"......KCCcmK....",
".....KCCcmK.....",
"....KCCcmK......",
"...KCCcmK.......",
"..KKcmKK........",
".KoKKKoK........",
"KoK.KoK.........",
"KoK.KoK.........",
"KK..KK..........",
"................"],
'kiba': [
"Kh............hK",
"KvK..........KvK",
".KvK........KvK.",
"..KvK......KvK..",
"...KvK....KvK...",
"....KvK..KvK....",
".....KvKKvK.....",
"......KhhK......",
"......KhhK......",
".....KBKKBK.....",
"....KoK..KoK....",
"...KoK....KoK...",
"..KoK......KoK..",
"..KK........KK..",
"................",
"................"],
'shibuki': [
"..........KKKK..",
".........KsSSdK.",
"........KpRpSdK.",
".......KpRpSdK..",
"......KpRpSdK...",
".....KpRpSdK....",
"....KpRpSdK.....",
"...KpRpSdK......",
"..KpRpSdK.......",
"..KsSSdK........",
"..KKKKK.........",
".KoK............",
"KoK.............",
"KoK.............",
"KK..............",
"................"],
'nuibari': [
"..............Kh",
".............KhK",
"............KhK.",
"...........KhK..",
"..........KhK...",
".........KsK....",
"........KsK.....",
".......KsK......",
"......KSK.......",
".....KSK........",
"....KdK...RRR...",
"...KoK...R...R..",
"..KoK.....R..R..",
".KoK.......RR...",
"KK..............",
"................"],
'kabutowari': [
"..KKKKK.........",
".KSSSSSK........",
"KSssSSdK........",
"KshsSddK........",
"KSssSSdK........",
".KSSSSKoK.......",
"..KKKK.KoK......",
"........KoK.....",
".........KoK....",
"..........KoK...",
"...........KoK..",
"........KK..KoK.",
".......KdSK..KoK",
".......KSdK...KK",
"........KK......",
"................"],
'rinnegan_fragment': [
"................",
"......KKKK......",
"....KKqqqqKK....",
"...KqqjjjjqqK...",
"..KqjjqqqqjjqK..",
"..KqjqjjjjqjqK..",
".KqjqjqqqqjqjqK.",
".KqjqjqKKqjqjqK.",
".KqjqjqKKqjqjqK.",
".KqjqjqqqqjqjqK.",
"..KqjqjjjjqjqK..",
"..KqjjqqqqjjqK..",
"...KqqjjjjqqK...",
"....KKqqqqKK....",
"......KKKK......",
"................"],
'kage_hat': [
"................",
"................",
".......KK.......",
"......KRRK......",
".....KxRRxK.....",
"....KxxRRxxK....",
"...KxxxxxxxxK...",
"..KxxxXXXXxxxK..",
".KxxxXRRRRXxxxK.",
"KxxxXRxxxxRXxxxK",
"KKKKKKKKKKKKKKKK",
".KQQQQQQQQQQQQK.",
"..KKKKKKKKKKKK..",
"................",
"................",
"................"],
})

# 0.7 items
ITEMS.update({
'mangekyo_eyes': [
"................",
"................",
"................",
"..KKKKK..KKKKK..",
".KxxxxxK.KxxxxxK",
"KxxzZZzxKxzZZzxK",
"KxzZKKZzKzZKKZzK",
"KxzKZZKzKzKZZKzK",
"KxzZKKZzKzZKKZzK",
"KxxzZZzxKxzZZzxK",
".KxxxxxK.KxxxxxK",
"..KKKKK..KKKKK..",
"................",
"................",
"................",
"................"],
'kamui_scroll': [
"................",
"..KKKKKKKKKKKK..",
".KoKppppppppKoK.",
".KoKpjjjjjjpKoK.",
".KoKpjqqqqjpKoK.",
".KoKpjqKKqjpKoK.",
".KoKpjqKKqjpKoK.",
".KoKpjqqqqjpKoK.",
".KoKpjjjjjjpKoK.",
".KoKppppppppKoK.",
"..KKKKKKKKKKKK..",
"................",
"................",
"................",
"................",
"................"],
'gunbai': [
"....KKKKKKK.....",
"...KxxxxxxxK....",
"..KxxRRRRRxxK...",
"..KxRRRRRRRxK...",
"..KxRRxxxRRxK...",
"..KxRRRRRRRxK...",
"..KxxRRRRRxxK...",
"...KxxxxxxxK....",
"....KKKoKKK.....",
"......KoK.......",
"......KoK.......",
"......KoK.......",
"......KoK.......",
"......KOK.......",
"......KKK.......",
"................"],
'soul_coffin': [
"................",
".....KKKKKK.....",
"....KnNNNNnK....",
"...KnNNNNNNnK...",
"...KnNKKKKNnK...",
"...KnNKxxKNnK...",
"...KnNKxxKNnK...",
"...KnNKKKKNnK...",
"...KnNNNNNNnK...",
"...KnNNNNNNnK...",
"....KnNNNNnK....",
"....KnNNNNnK....",
".....KnNNnK.....",
"......KKKK......",
"................",
"................"],
})

ITEMS.update({
'god_tree_seed': [
"................",
"......KKKK......",
".....KGLLGK.....",
"......KGGK......",
".....KKqqKK.....",
"....KqqiiqqK....",
"...KqqijjiqqK...",
"...KqijjjjiqK...",
"...KqijjjjiqK...",
"...KqqijjiqqK...",
"....KqqiiqqK....",
".....KKqqKK.....",
"......KKKK......",
"................",
"................",
"................"],
'chakra_receiver': [
"..............Ka",
".............KAK",
"............KaK.",
"...........KaK..",
"..........KaK...",
".........KaK....",
"........KwK.....",
".......KwK......",
"......KaK.......",
".....KaK........",
"....KaK.........",
"...KwK..........",
"..KaK...........",
".KaK............",
"KAK.............",
"KK..............",
],
'sealing_tag': [
"................",
"....KKKKKKKK....",
"....KppppppK....",
"....KpRRRRpK....",
"....KppppppK....",
"....KpKKKKpK....",
"....KpKppKpK....",
"....KpKKKKpK....",
"....KppKKppK....",
"....KppKKppK....",
"....KpKKKKpK....",
"....KppppppK....",
"....KpRRRRpK....",
"....KppppppK....",
"....KKKKKKKK....",
"................"],
'ancient_fan': [
"...KKKKKKKKK....",
"..KQQQQQQQQQK...",
".KQQZZZZZZZQQK..",
".KQZZxxxxxZZQK..",
".KQZxxQQQxxZQK..",
".KQZxQQxQQxZQK..",
".KQZxxQQQxxZQK..",
".KQZZxxxxxZZQK..",
"..KQQZZZZZQQK...",
"...KKKKoKKKK....",
"......KoK.......",
"......KoK.......",
"......KoK.......",
"......KyK.......",
"......KoK.......",
"......KKK......."],
'allied_headband': [
"................",
"................",
"................",
"................",
"KKKKKKKKKKKKKKKK",
"aaaKKKKKKKKKKaaa",
"aaaKssssssssKaaa",
"aaaKsSKSSKSsKaaa",
"aaaKsSKKKKSsKaaa",
"aaaKsSKSSKSsKaaa",
"aaaKssssssssKaaa",
"aaaKKKKKKKKKKaaa",
"KKKKKKKKKKKKKKKK",
"................",
"................",
"................"],
})

ITEMS.update({
'otsutsuki_tablet': [
"................",
"...KKKKKKKKKK...",
"..KxxxxxxxxxxK..",
"..KxXxxxxxxXxK..",
"..KxXXxxxxXXxK..",
"..KxxXxqqxXxxK..",
"..KxxxqjjqxxxK..",
"..KxxxqjjqxxxK..",
"..KxxxxqqxxxxK..",
"..KxXxxxxxxXxK..",
"..KxxXXXXXXxxK..",
"..KxxxxxxxxxxK..",
"..KxXxXxXxXxxK..",
"..KxxxxxxxxxxK..",
"...KKKKKKKKKK...",
"................"],
})

ITEMS.update({
'horn_crest': [
"................",
"..K..........K..",
".KxK........KxK.",
".KxK........KxK.",
"..KxK......KxK..",
"..KxK......KxK..",
"...KxK....KxK...",
"...KxxKKKKxxK...",
"....KxxxxxxK....",
"....KxqqqqxK....",
".....KxqqxK.....",
"......KxxK......",
".......KK.......",
"................",
"................",
"................"],
})

ITEMS.update({
'chakra_gauntlet': [
"................",
"....KKKKKK......",
"...KSSSSSSK.....",
"...KSddddSK.....",
"..KSScccSSSK....",
"..KSScCcSdSK....",
"..KSScccSdSK....",
"..KSSSSSSdSK....",
"..KddddddddK....",
"...KSSSSSSK.....",
"...KSdSdSdK.....",
"...KSSSSSSK.....",
"....KKKKKK......",
"................",
"................",
"................"],
'chakra_cartridge': [
"................",
"................",
"......KKKK......",
".....KSSSSK.....",
".....KScCSK.....",
".....KScCSK.....",
".....KScCSK.....",
".....KScCSK.....",
".....KScCSK.....",
".....KScCSK.....",
".....KSSSSK.....",
".....KddddK.....",
"......KKKK......",
"................",
"................",
"................"],
})

def _contract(a, b, glyph):
    return [row.replace('Z', '\x01').replace('z', '\x02').replace('\x01', a).replace('\x02', b).replace('R', glyph) for row in ITEMS['toad_contract']]
ITEMS.update({
    'monkey_contract': _contract('O', 'o', 'Y'),
    'salamander_contract': _contract('G', 'g', 'T'),
    'clam_contract': _contract('C', 'c', 'v'),
    'slug_contract': _contract('B', 'b', 'C'),
    'hawk_contract': _contract('Y', 'y', 'o'),
})

# 1.1.7: each contract scroll shows its animal on the parchment, so scrolls are told apart at a glance
EMBLEMS = {
    'toad_contract': [".G..G.", "GGGGGG", "GKGGKG", "GGGGGG", "G.GG.G"],
    'snake_contract': ["..kk..", ".k..k.", "..kk..", ".k....", "..kkk."],
    'slug_contract': ["..v.v.", "..vvv.", ".vvvv.", "vvvvvv", "......"],
    'ninken_contract': ["n....n", "nn..nn", "nnnnnn", "nKnnKn", ".nnnn."],
    'monkey_contract': [".oooo.", "oOooOo", "oKooKo", ".oOOo.", "..oo.."],
    'salamander_contract': ["..ZZ..", ".ZZZZ.", "Z.ZZ.Z", "..ZZ..", ".Z..Z."],
    'clam_contract': ["......", ".vvvv.", "vvvvvv", "vXvXvX", "vvvvvv"],
    'hawk_contract': ["o....o", "oo..oo", "oooooo", "..oo..", "..y..."],
}

def _emblem(rows, em):
    out = list(rows)
    for i, line in enumerate(em):
        r = list(out[4 + i])
        for j, ch in enumerate(line):
            r[5 + j] = 'p' if ch == '.' else ch
        out[4 + i] = ''.join(r)
    return out

for _k, _em in EMBLEMS.items():
    ITEMS[_k] = _emblem(ITEMS[_k], _em)


ITEMS.update({
'sand_headband': [
"................",
"................",
"................",
"................",
"KKKKKKKKKKKKKKKK",
"OOOKKKKKKKKKKOOO",
"OOOKssssssssKOOO",
"OOOKsSKSSKSsKOOO",
"OOOKsSSKKSSsKOOO",
"OOOKsSKSSKSsKOOO",
"OOOKssssssssKOOO",
"OOOKKKKKKKKKKOOO",
"KKKKKKKKKKKKKKKK",
"................",
"................",
"................"],
'mist_headband': [
"................",
"................",
"................",
"................",
"KKKKKKKKKKKKKKKK",
"mmmKKKKKKKKKKmmm",
"mmmKssssssssKmmm",
"mmmKsKSKSKSsKmmm",
"mmmKsSKSKSKsKmmm",
"mmmKsKSKSKSsKmmm",
"mmmKssssssssKmmm",
"mmmKKKKKKKKKKmmm",
"KKKKKKKKKKKKKKKK",
"................",
"................",
"................"],
'cloud_headband': [
"................",
"................",
"................",
"................",
"KKKKKKKKKKKKKKKK",
"WWWKKKKKKKKKKWWW",
"WWWKssssssssKWWW",
"WWWKsSKKSSSsKWWW",
"WWWKsKKKKSSsKWWW",
"WWWKsSSSSSSsKWWW",
"WWWKssssssssKWWW",
"WWWKKKKKKKKKKWWW",
"KKKKKKKKKKKKKKKK",
"................",
"................",
"................"],
'stone_headband': [
"................",
"................",
"................",
"................",
"KKKKKKKKKKKKKKKK",
"QQQKKKKKKKKKKQQQ",
"QQQKssssssssKQQQ",
"QQQKsSSKKSSsKQQQ",
"QQQKsSKSSKSsKQQQ",
"QQQKsKSSSSKsKQQQ",
"QQQKssssssssKQQQ",
"QQQKKKKKKKKKKQQQ",
"KKKKKKKKKKKKKKKK",
"................",
"................",
"................"],
})

ITEMS.update({
'messenger_hawk': [
"................",
"..........KKK...",
".........KnNNK..",
"........KnNeNKyK",
"........KnNNNKy.",
"...KK..KnnXXK...",
"..KnnKKnnXXxK...",
".KnNNnnnnXxxK...",
"KnNNNNnnnXxK....",
"KnnNNnnnnnK.....",
".KnnnnnnnK......",
"..KKnnnnKpPK....",
"....KKKKKpPpK...",
".......KyKpPK...",
"......KyK.KK....",
"................"],
})

ITEMS.update({
'chakra_wood': [
"................",
"....KKKKKKKK....",
"...KnNNNNNNnK...",
"..KnNOuOuONNnK..",
"..KnOuyuyuOOnK..",
"..KnOucCcuyOnK..",
"..KnOyCcCyuOnK..",
"..KnNOuyuOONnK..",
"..KnNcNNNcNnnK..",
"..KnNCNnNCNnnK..",
"..KnnNcNcNNnnK..",
"..KnNNNCNNNnnK..",
"..KnnNNcNNnnnK..",
"...KnnnnnnnnK...",
"....KKKKKKKK....",
"................"],
'blood_tag': [
"................",
"......KKKK......",
".....KppppK.....",
".....KpzzpK.....",
".....KpZzpK.....",
".....KzZZzK.....",
".....KpzzpK.....",
".....KpZzpK.....",
".....KpzZpK.....",
".....KzzZzK.....",
".....KpZzpK.....",
".....KpzzpK.....",
".....KppppK.....",
"......KzzK......",
".......zz.......",
"................"],
'bijuu_fragment': [
"................",
".......KK.......",
"......KtK.......",
".....KtTfK......",
"....KtTfTK......",
"....KfTtTfK.....",
"...KtTfiTfK.....",
"...KfTtTTfTK....",
"..KtTfTtTfTK....",
"..KfTTfTTTfK....",
"...KTfTTfTK.....",
"....KfTTfK......",
".....KTfK.......",
"......KK........",
"................",
"................"],
})

ITEMS.update({
'bingo_book': [
"................",
"..KKKKKKKKKKKK..",
"..KeeeeeeeeeeK..",
"..KeEEEEEEEEeK..",
"..KeEZZZZZZEeK..",
"..KeEZxxxxZEeK..",
"..KeEZxKKxZEeK..",
"..KeEZxxxxZEeK..",
"..KeEZxKKxZEeK..",
"..KeEZZZZZZEeK..",
"..KeEEEEEEEEeK..",
"..KeEZZEEZZEeK..",
"..KeEEEEEEEEeK..",
"..KeeeeeeeeeeK..",
"..KKKKKKKKKKKK..",
"................"],
})

ITEMS.update({
'kage_robe': [
"................",
"....xxxRRxxx....",
"...xxxxRRxxxx...",
"..xxxxXRRXxxxx..",
"..xxx.xXXx.xxx..",
"..xxx.xXXx.xxx..",
"..RRx.xXXx.xRR..",
"......xXXx......",
"......xXXx......",
"......xXXx......",
".....xxXXxx.....",
".....xxXXxx.....",
".....xxXXxx.....",
".....RRRRRR.....",
"................",
"................"],
'anbu_vest': [
"................",
"....KK....KK....",
"...KXXK..KXXK...",
"..KXxXXKKXXxXK..",
"..KXxXXXXXXxXK..",
"..SSKXxXXxXKSS..",
"..SsKXxXXxXKsS..",
"..SSKXXXXXXKSS..",
"....KXxXXxXK....",
"....KXxXXxXK....",
"....KaaaaaaK....",
"....KXXXXXXK....",
"....KKKKKKKK....",
"................",
"................",
"................"],
})

ITEMS.update({
'bone_blade': ['..............xx', '.............xXx', '............xXx.', '...........xXx..', '..........xXx...', '.........xXx....', '........xXx.....', '.......xXx......', '......xXx.......', '..xx.xXx........', '..xXxXx.........', '...xXx..........', '..xXxXx.........', '.xXx.xx.........', 'xXx.............', 'xx..............'],
'sand_gourd': [
"................",
"......nNNn......",
"......nffn......",
".....uuuuuu.....",
"....uFffffFu....",
"....uffttffu....",
".....uffffu.....",
"......uffu......",
".....uFffFu.....",
"...uFffffffFu...",
"..uFfffttfffFu..",
"..uffffttffffu..",
"..uFffffffffFu..",
"...uFffffffFu...",
".....uuuuuu.....",
"................"],
})

def kage_layer():
    # a broad white hat with a red crown and band, on the head's outer layer (our own pixel layout)
    im = Image.new('RGBA', (64, 32))
    white, red, shade = C('#f4efe2'), C('#c0303a'), C('#cfc6ae')
    def put(u, v, w, h, d, painter):
        faces = {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
                 'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}
        for f, (x0, y0, fw, fh) in faces.items():
            for yy in range(fh):
                for xx in range(fw):
                    c = painter(f, xx, yy, fw, fh)
                    if c: im.putpixel((x0 + xx, y0 + yy), c)
    def hat(f, x, y, w, h):
        if f == 'top': return red if 2 <= x <= w - 3 and 2 <= y <= h - 3 else white
        if f == 'bottom': return None
        if y <= 1: return white
        if y == 2: return red
        if y == 3: return shade
        return None
    put(32, 0, 8, 8, 8, hat)
    put(0, 0, 8, 8, 8, lambda f, x, y, w, h: (red if f == 'top' else None))
    # the Kage robe: long white coat with a red collar and a red band at the hem, white sleeves with red cuffs
    def robe(f, x, y, w, h):
        if f in ('top', 'bottom'): return None
        if y <= 1 and f == 'front' and x in (2, 3, 4, 5): return red
        if y >= h - 2: return red
        if f == 'front' and x in (3, 4) and 2 <= y < h - 2: return shade
        return white if (x + y) % 6 else shade
    put(16, 16, 8, 12, 4, robe)
    def sleeve(f, x, y, w, h):
        if f in ('top', 'bottom'): return None
        if y >= h - 2: return red
        return white if (x + y) % 5 else shade
    put(40, 16, 4, 12, 4, sleeve)
    return im

def grid(rows):
    im = Image.new('RGBA', (16, 16))
    for y, row in enumerate(rows):
        assert len(row) == 16, (row, len(row))
        for x, ch in enumerate(row):
            im.putpixel((x, y), PAL[ch])
    return im

def noise_tile(base, dark, light, seed):
    import random
    r = random.Random(seed)
    im = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            v = r.random()
            im.putpixel((x, y), dark if v < 0.22 else light if v > 0.85 else base)
    return im

ORE_SPOTS = [(3, 3), (4, 3), (3, 4), (10, 5), (11, 5), (11, 6), (10, 6), (5, 10), (6, 10), (6, 11), (12, 11), (12, 12), (13, 12)]

def ore(stone_path):
    stone = Image.open(stone_path).convert('RGBA') if os.path.exists(stone_path) else None
    return stone

def blocks():
    out = {}
    stone = noise_tile(C('#7d7d7d'), C('#6a6a6a'), C('#919191'), 3)
    deep = noise_tile(C('#4b4b52'), C('#3a3a40'), C('#5d5d64'), 5)
    for name, base in (('chakra_metal_ore', stone), ('deepslate_chakra_metal_ore', deep)):
        im = base.copy()
        for i, (x, y) in enumerate(ORE_SPOTS):
            im.putpixel((x, y), PAL['C'] if i % 4 == 0 else PAL['c'] if i % 4 != 3 else PAL['m'])
            if y + 1 < 16: im.putpixel((x, y + 1), PAL['M'])
        out[name] = im
    blk = Image.new('RGBA', (16, 16), PAL['c'])
    for i in range(16):
        blk.putpixel((i, 0), PAL['C']); blk.putpixel((0, i), PAL['C'])
        blk.putpixel((i, 15), PAL['m']); blk.putpixel((15, i), PAL['m'])
    for y in range(3, 13, 3):
        for x in range(2, 14):
            if (x + y) % 5 == 0: blk.putpixel((x, y), PAL['C'])
    out['chakra_metal_block'] = blk
    # Ninja Workbench: dark wood frame, a red scroll laid on top, tools hung on the front, chakra metal plates on the side
    top = noise_tile(PAL['O'], PAL['o'], PAL['u'], 11)
    for i in range(16):
        top.putpixel((i, 0), PAL['o']); top.putpixel((0, i), PAL['o']); top.putpixel((i, 15), PAL['n']); top.putpixel((15, i), PAL['n'])
    for x in range(3, 13):
        for y in range(5, 11):
            top.putpixel((x, y), PAL['p'] if 3 < x < 12 else PAL['Q'])
    for x in range(5, 11):
        top.putpixel((x, 7), PAL['R']); top.putpixel((x, 8), PAL['R'] if x % 2 else PAL['p'])
    side = noise_tile(PAL['O'], PAL['o'], PAL['u'], 13)
    for x in range(16):
        side.putpixel((x, 0), PAL['n']); side.putpixel((x, 1), PAL['o']); side.putpixel((x, 15), PAL['n'])
    for y in range(3, 13):
        side.putpixel((2, y), PAL['c']); side.putpixel((3, y), PAL['m']); side.putpixel((12, y), PAL['c']); side.putpixel((13, y), PAL['m'])
    front = side.copy()
    kunai = grid(ITEMS['kunai']).resize((10, 10), Image.NEAREST)
    shur = grid(ITEMS['shuriken']).resize((8, 8), Image.NEAREST)
    front.alpha_composite(kunai, (1, 4)); front.alpha_composite(shur, (8, 6))
    out['ninja_workbench_top'] = top; out['ninja_workbench_side'] = side; out['ninja_workbench_front'] = front
    return out

def armor_layers():
    """64x32 vanilla armor layers. layer_1: headband (head), flak vest (body, arms), sandals (feet in the leg area).
    layer_2: navy shinobi pants with white leg wraps."""
    L1 = Image.new('RGBA', (64, 32)); L2 = Image.new('RGBA', (64, 32))
    def box(im, u, v, w, h, d, painter):
        # vanilla cube UV: top (u+d, v, w, d), bottom (u+d+w, v, w, d), right (u, v+d, d, h), front (u+d, v+d, w, h),
        # left (u+d+w, v+d, d, h), back (u+2d+w, v+d, w, h)
        faces = {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
                 'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}
        for f, (x0, y0, fw, fh) in faces.items():
            for yy in range(fh):
                for xx in range(fw):
                    c = painter(f, xx, yy, fw, fh)
                    if c: im.putpixel((x0 + xx, y0 + yy), c)
    navy, navy2 = PAL['b'], PAL['B']
    steel = {0: PAL['h'], 1: PAL['s'], 2: PAL['S'], 3: PAL['d']}
    def headband(f, x, y, w, h):
        if f in ('top', 'bottom'): return None
        if not (2 <= y <= 4): return None
        if f == 'front' and 1 <= x <= w - 2:
            if y in (2, 4): return PAL['K']
            # the plate with the leaf mark engraved
            mark = {(3, 3), (4, 3), (5, 3)} if False else set()
            return PAL['d'] if (x in (3, 4) and y == 3) else PAL['s'] if x < w // 2 else PAL['S']
        if f == 'back' and y == 4 and x in (3, 4): return navy2  # knot tails
        return navy if (x + y) % 3 else navy2
    box(L1, 32, 0, 8, 8, 8, headband)  # hat layer (outer head) so it sits over hair
    def vest(f, x, y, w, h):
        g, G, Lc = PAL['g'], PAL['G'], PAL['L']
        if f == 'top':
            return G if (x < 2 or x > w - 3) else None
        if f == 'bottom': return g
        if f == 'front':
            if x in (w // 2 - 1, w // 2): return PAL['K'] if y > 1 else g  # zip
            if y in (3, 4, 7, 8) and 1 <= x <= w - 2 and x not in (w // 2 - 2, w // 2 + 1): return Lc if y in (3, 7) else g  # scroll pouches
            if y >= h - 2: return g
            return G
        if f == 'back':
            if 2 <= y <= 5 and 2 <= x <= w - 3: return PAL['Z'] if (x, y) in ((3, 3), (4, 3), (3, 4), (4, 4)) else g  # red spiral patch
            return G
        return G if y < h - 2 else g
    box(L1, 16, 16, 8, 12, 4, vest)
    def sleeve(f, x, y, w, h):
        if y < 4: return PAL['G'] if f != 'bottom' else None  # shoulder pads
        return None
    box(L1, 40, 16, 4, 12, 4, sleeve)
    def sandal(f, x, y, w, h):
        if f == 'bottom': return PAL['n']
        if f == 'top': return None
        if y >= h - 1: return PAL['n']
        if y >= h - 4: return navy if (f == 'front' and x in (1, 2)) or f != 'front' else None
        if y >= h - 7 and f != 'front': return navy if y % 2 else None
        return None
    box(L1, 0, 16, 4, 12, 4, sandal)
    def pants(f, x, y, w, h):
        if f in ('top',): return None
        if y >= h - 6 and y <= h - 4: return PAL['x'] if (y + x) % 2 else PAL['X']  # leg wraps
        if y > h - 4: return None
        return navy if (x + y * 3) % 7 else navy2
    box(L2, 0, 16, 4, 12, 4, pants)
    def waist(f, x, y, w, h):
        if f in ('top', 'bottom'): return None
        if y >= 8: return navy
        return None
    box(L2, 16, 16, 8, 12, 4, waist)
    return L1, L2

def main():
    os.makedirs(os.path.join(ROOT, 'item'), exist_ok=True)
    os.makedirs(os.path.join(ROOT, 'block'), exist_ok=True)
    os.makedirs(os.path.join(ROOT, 'models', 'armor'), exist_ok=True)
    made = {}
    for k, rows in ITEMS.items():
        im = grid(rows); im.save(os.path.join(ROOT, 'item', k + '.png')); made[k] = im
    for k, im in blocks().items():
        im.save(os.path.join(ROOT, 'block', k + '.png')); made['b:' + k] = im
    L1, L2 = armor_layers()
    L1.save(os.path.join(ROOT, 'models', 'armor', 'shinobi_layer_1.png'))
    L2.save(os.path.join(ROOT, 'models', 'armor', 'shinobi_layer_2.png'))
    akatsuki_layer().save(os.path.join(ROOT, 'models', 'armor', 'akatsuki_layer_1.png'))
    kage_layer().save(os.path.join(ROOT, 'models', 'armor', 'kage_layer_1.png'))
    Image.new('RGBA', (64, 32)).save(os.path.join(ROOT, 'models', 'armor', 'kage_layer_2.png'))
    Image.new('RGBA', (64, 32)).save(os.path.join(ROOT, 'models', 'armor', 'akatsuki_layer_2.png'))
    for k, im in faction_layers().items():
        im.save(os.path.join(ROOT, 'models', 'armor', k + '_layer_1.png'))
        Image.new('RGBA', (64, 32)).save(os.path.join(ROOT, 'models', 'armor', k + '_layer_2.png'))
    if '--preview' in sys.argv:
        out = sys.argv[sys.argv.index('--preview') + 1]
        n = len(made); cols = 8; rows = (n + cols - 1) // cols
        sheet = Image.new('RGBA', (cols * 72, rows * 72 + 140), (58, 60, 66, 255))
        for i, (k, im) in enumerate(made.items()):
            sheet.alpha_composite(im.resize((64, 64), Image.NEAREST), ((i % cols) * 72 + 4, (i // cols) * 72 + 4))
        sheet.alpha_composite(L1.resize((256, 128), Image.NEAREST), (4, rows * 72 + 6))
        sheet.alpha_composite(L2.resize((256, 128), Image.NEAREST), (270, rows * 72 + 6))
        sheet.convert('RGB').save(out)
    print(len(ITEMS), 'items,', len(made) - len(ITEMS), 'block faces, 2 armor layers')

if __name__ == '__main__':
    main()
