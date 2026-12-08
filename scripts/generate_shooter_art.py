"""Original code-drawn arcade art. No third-party game sprites or textures.

Requires Pillow. Ships use layered metal panels, canopy, engines and gun pods.
Outputs are shared/arcade/shooter, copied by the existing app asset pipeline.
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter
import math
import random

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / 'shared/arcade/shooter'

def panel(im, points, light, dark, outline='#101d2b'):
    mask = Image.new('L', im.size); ImageDraw.Draw(mask).polygon(points, fill=255)
    gradient = Image.new('RGBA', im.size); d = ImageDraw.Draw(gradient)
    low, high = min(p[1] for p in points), max(p[1] for p in points)
    from PIL import ImageColor
    a, b = ImageColor.getrgb(light), ImageColor.getrgb(dark)
    for y in range(im.height):
        f = max(0, min(1, (y-low)/max(1, high-low)))
        d.line((0,y,im.width,y), fill=tuple(round(a[i]*(1-f)+b[i]*f) for i in range(3))+(255,))
    im.paste(gradient,(0,0),mask)
    ImageDraw.Draw(im).line(points+[points[0]], fill=outline, width=2)

def ship(kind):
    im=Image.new('RGBA',(128,160)); d=ImageDraw.Draw(im)
    light,dark,accent=[('#e7eef0','#53738b','#e6ac55'),('#eaad86','#823f50','#f5d185'),('#b6a4d2','#4b426b','#e8949a'),('#a0b5a0','#384b51','#e5b862')][kind]
    def mirrored(points):
        for sign in (-1,1):
            yield [(64+sign*x,y) for x,y in points]
    wing=[(10,43),(50,91),(57,127),(39,120),(14,104)]
    if kind==2:wing=[(12,29),(37,45),(52,132),(31,114),(11,85)]
    if kind==3:wing=[(9,48),(47,57),(54,132),(20,137),(12,105)]
    for points in mirrored(wing):panel(im,points,light,dark)
    for sign in (-1,1):
        x=64+sign*33
        d.rounded_rectangle((x-8,82,x+8,140),radius=4,fill='#243b50',outline='#bad0d1',width=1)
        d.rectangle((x-5,90,x+5,130),fill=dark)
        for y in range(96,128,6):d.line((x-4,y,x+4,y),fill='#101e2b',width=2)
        d.rectangle((x-5,134,x+5,143),fill='#8ce3eb')
        d.line((x,60,x,85),fill='#cbd9d9',width=4)
        d.line((x+sign*3,60,x+sign*3,84),fill='#304251',width=2)
        d.line((64+sign*18,76,64+sign*42,105),fill=accent,width=4)
        for yy in (83,111):d.ellipse((x-2,yy-2,x+1,yy+1),fill='#e8ecde')
    hull=[(64,8),(79,46),(78,104),(71,133),(57,133),(50,104),(49,46)]
    if kind==3:hull=[(64,17),(84,44),(87,116),(74,143),(54,143),(41,116),(44,44)]
    panel(im,hull,light,dark)
    panel(im,[(64,11),(64,128),(57,121),(54,49)],'#f0f1de','#758e9a')
    d.line((65,12,74,48),fill=accent,width=3)
    panel(im,[(56,52),(64,39),(72,52),(73,81),(64,94),(55,81)],'#84f2f4','#1c526c')
    d.line((59,54,62,47,68,50),fill='#e0ffff',width=2)
    d.line((56,72,72,72),fill='#27495c',width=2)
    panel(im,[(55,103),(73,103),(70,123),(58,123)],'#405465','#172a3d')
    for y in range(107,121,4):d.line((59,y,69,y),fill='#8aa1a8')
    d.rectangle((61,24,66,31),fill=accent)
    if kind:im=im.transpose(Image.Transpose.FLIP_TOP_BOTTOM)
    return im

def boss(core):
    im=Image.new('RGBA',(128,128));d=ImageDraw.Draw(im)
    panel(im,[(22,13),(106,13),(120,35),(118,101),(92,121),(36,121),(10,101),(8,35)],'#a1a9ba','#364456')
    panel(im,[(30,20),(98,20),(106,39),(99,103),(29,103),(22,39)],'#665c7b' if core else '#667d8b','#202b42')
    for sign in (-1,1):
        x=64+sign*44
        d.rounded_rectangle((x-8,37,x+8,98),3,fill='#1a2a3e',outline='#8aabb1',width=2)
        for y in range(44,94,7):d.line((x-5,y,x+5,y),fill='#cbaf79',width=2)
        d.rectangle((x-5,104,x+5,114),fill='#fd9375')
    for x in (42,86):
        d.rounded_rectangle((x-5,65,x+5,117),3,fill='#203447',outline='#a4b7ba',width=2)
        d.rectangle((x-3,106,x+3,116),fill='#f9cb73')
    d.ellipse((40,26,88,74),fill='#16283d',outline='#d3b581',width=3)
    d.ellipse((48,34,80,66),fill='#a44961',outline='#ffbc91',width=2)
    d.ellipse((55,41,73,59),fill='#ffdc96')
    for x,y in ((26,26),(102,26),(27,100),(101,100)):d.ellipse((x-2,y-2,x+2,y+2),fill='#d1ddce')
    return im

def terrain(kind):
    rng=random.Random(194+kind);im=Image.new('RGB',(360,640),['#174a64','#263e49','#0b1730'][kind]);d=ImageDraw.Draw(im)
    if kind==0:
        coast=[(int(88+26*math.sin(y*math.pi/160)),y) for y in range(0,641,4)]
        d.polygon([(0,0)]+coast+[(0,640)],fill='#c8bd88')
        coast2=[(x-9,y) for x,y in coast];d.polygon([(0,0)]+coast2+[(0,640)],fill='#356b52')
        for _ in range(240):
            x,y=rng.randrange(15,76),rng.randrange(640);r=rng.randrange(2,7)
            d.ellipse((x-r,y-r,x+r,y+r),fill=rng.choice(['#285044','#40765b','#4a8060']))
        for _ in range(170):
            x,y=rng.randrange(130,355),rng.randrange(640)
            d.line((x,y,x+rng.randrange(5,18),y),fill=rng.choice(['#215c74','#28677d','#306f85']))
        for cy in (180,460):
            d.ellipse((244,cy-32,311,cy+28),fill='#b7b28a');d.ellipse((251,cy-25,304,cy+19),fill='#366954')
        d.line((27,0,27,640),fill='#69796c',width=7)
        for y in range(0,640,16):d.line((27,y,27,y+7),fill='#c7c2a1')
    elif kind==1:
        for x in range(0,360,90):
            d.rectangle((x,0,x+13,640),fill='#182d39')
            for y in range(0,640,80):
                d.rectangle((0,y,360,y+13),fill='#182d39')
                for bx in (x+22,x+52):
                    d.rectangle((bx+4,y+24,bx+30,y+67),fill='#162938')
                    d.rectangle((bx,y+20,bx+26,y+63),fill=rng.choice(['#48616b','#526b73','#385761']))
                    d.rectangle((bx+4,y+24,bx+22,y+59),outline='#79908f')
                    for yy in range(y+29,y+56,9):d.line((bx+7,yy,bx+19,yy),fill='#94b3ac',width=2)
            for yy in range(0,640,22):d.line((x+6,yy,x+6,yy+9),fill='#b3b097')
    else:
        for _ in range(200):
            x,y=rng.randrange(360),rng.randrange(640);v=rng.randrange(70,160);d.point((x,y),fill=(v,v,min(255,v+40)))
        for x,y in ((265,100),(15,400)):
            d.rectangle((x,y,x+75,y+116),fill='#21334f',outline='#4d6980',width=2)
            for xx in range(x+6,x+70,15):
                for yy in range(y+7,y+110,16):d.rectangle((xx,yy,xx+10,yy+10),fill='#315c7a',outline='#44758b')
            d.rectangle((x+29,y-12,x+46,y+130),fill='#7b8897')
    return im

def generate():
    OUT.mkdir(parents=True,exist_ok=True)
    for i,name in enumerate(('player','scout','interceptor','gunship')):ship(i).save(OUT/f'{name}.png',optimize=True)
    boss(True).save(OUT/'boss_core.png',optimize=True);boss(False).save(OUT/'boss_wing.png',optimize=True)
    for i,name in enumerate(('coast','city','orbit')):terrain(i).save(OUT/f'{name}.png',optimize=True)
    cloud=Image.new('RGBA',(180,110));d=ImageDraw.Draw(cloud)
    for x,y,r in ((40,57,29),(74,42,34),(110,55,35),(144,62,24)):d.ellipse((x-r,y-r,x+r,y+r),fill=(210,235,232,75))
    cloud=cloud.filter(ImageFilter.GaussianBlur(5));cloud.save(OUT/'cloud.png',optimize=True)
    preview=Image.new('RGB',(720,640),'#122536')
    coast=terrain(0);preview.paste(coast,(0,0));preview.paste(terrain(1),(360,0))
    for kind,x,y in ((0,180,480),(1,110,155),(2,220,260),(3,280,70)):
        sprite=ship(kind).resize((64,80),Image.Resampling.LANCZOS);preview.paste(sprite,(x-32,y-40),sprite)
    for core,x in ((False,450),(True,540),(False,630)):
        sprite=boss(core).resize((85,85),Image.Resampling.LANCZOS);preview.paste(sprite,(x-42,120),sprite)
    preview.save(ROOT/'build/shooter-art-preview.png')

if __name__=='__main__':generate()
