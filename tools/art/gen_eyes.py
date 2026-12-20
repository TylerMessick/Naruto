# Preserved Eye textures: a blocky glass jar with a floating eye, 16x16 pixel art. Run from repo root.
from PIL import Image
import json, os
OUT = "src/main/resources/assets/shinobipath/textures/item"
def hexc(h, a=255): h=h.lstrip('#'); return (int(h[0:2],16),int(h[2:4],16),int(h[4:6],16),a)
EYES = {
 # iris colours + pupil pattern
 "sharingan": ("#c0141e", "#ff6a5a", "#101010", "tomoe"),
 "mangekyo":  ("#b00010", "#ff4a3a", "#080808", "pinwheel"),
 "byakugan":  ("#e8e4f4", "#ffffff", "#b8b0d8", "pale"),
 "rinnegan":  ("#9a7ad8", "#c8b4f4", "#3a2468", "rings"),
 "tenseigan": ("#4aa8f0", "#b4e4ff", "#1a3a8a", "star"),
 "jogan":     ("#5ab4f8", "#e0f4ff", "#1a5aa0", "diamond"),
}
GLASS_D=hexc("#5a7a86"); GLASS_L=hexc("#bfe4ea"); GLASS_M=hexc("#8fb8c2")
LIQ=hexc("#5a9a7a",170); LIQ_L=hexc("#8acaa6",170)
CORK=hexc("#8a5a32"); CORK_D=hexc("#5a3a1e"); CORK_L=hexc("#b07a48")
WHITE=hexc("#f2ece0"); WHITE_D=hexc("#c8beb0"); VEIN=hexc("#c04040")
for name,(mid,light,dark,pat) in EYES.items():
    im=Image.new("RGBA",(16,16),(0,0,0,0)); px=im.load()
    # cork 5..10 x, rows 1..2
    for x in range(5,11):
        px[x,1]=CORK_L if x<8 else CORK; px[x,2]=CORK_D if x in (5,10) else CORK
    # neck rows 3
    for x in range(4,12): px[x,3]=GLASS_D if x in (4,11) else GLASS_M
    # body rows 4..14, x 2..13
    for y in range(4,15):
        for x in range(2,14):
            edge = x in (2,13) or y==14
            if edge: px[x,y]=GLASS_D
            elif y>=6: px[x,y]=LIQ if not (x==3) else LIQ_L
            else: px[x,y]=GLASS_M
    for y in range(5,13): px[3,y]=GLASS_L  # highlight
    px[4,5]=GLASS_L
    # eye: 6x6 at x 5..10, y 7..12
    cx,cy=8,10
    for y in range(7,13):
        for x in range(5,11):
            dx=x-7.5; dy=y-9.5
            if dx*dx+dy*dy<=9.5: px[x,y]=WHITE if dy<1 else WHITE_D
    px[5,12]=px[10,12]=px[5,7]=px[10,7]=LIQ
    px[10,9]=VEIN; px[5,11]=VEIN  # little veins
    I=hexc(mid); L=hexc(light); D=hexc(dark)
    if pat=="pale":
        for (x,y) in [(7,9),(8,9),(7,10),(8,10)]: px[x,y]=I
        px[7,9]=L
        px[6,9]=px[9,10]=D
    else:
        for (x,y) in [(6,9),(7,8),(8,8),(9,9),(6,10),(9,10),(7,11),(8,11),(7,9),(8,9),(7,10),(8,10)]: px[x,y]=I
        if pat=="tomoe": px[7,9]=px[8,10]=D; px[6,10]=D; px[8,8]=L
        if pat=="pinwheel": px[7,9]=px[8,10]=D; px[7,8]=px[9,10]=px[6,9]=px[8,11]=D; px[8,9]=L
        if pat=="rings": px[7,9]=px[8,10]=px[8,9]=px[7,10]=D; px[7,8]=px[9,9]=L
        if pat=="star": px[7,9]=px[8,10]=L; px[8,9]=px[7,10]=D; px[7,8]=px[8,11]=L
        if pat=="diamond": px[7,9]=px[8,10]=px[8,9]=px[7,10]=L; px[7,8]=px[8,11]=D
    im.save(f"{OUT}/preserved_{name}.png")
    os.makedirs("src/main/resources/assets/shinobipath/models/item",exist_ok=True)
    json.dump({"parent":"minecraft:item/generated","textures":{"layer0":f"shinobipath:item/preserved_{name}"}},
              open(f"src/main/resources/assets/shinobipath/models/item/preserved_{name}.json","w"),indent=2)
print("ok")
