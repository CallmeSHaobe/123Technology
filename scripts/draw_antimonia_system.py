"""Paint the three map symbols and their larger sky plates. Run from the repository root."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path('src/main/resources/assets/123technology/textures')
MAP = ROOT / 'gui/celestialbodies/antimonia'
SKY = ROOT / 'sky/antimonia'
OUT = Path('build/reports/antimonia')
for directory in (MAP, SKY, OUT):
    directory.mkdir(parents=True, exist_ok=True)


def palette(s):
    return ['#' + c for c in s.split()]


# Water, rock and high cloud ramps, each ordered night -> sunlit.
ROSS = palette('200f26 4f1427 932033 d63531 f65736 ff9053 151426 2f2437 55404a 926156 da9974 ffdaac 602539 b7453e ffaa71 fff0ce')
SB = palette('26192e 592c32 955034 d28234 f6b53f ffe88a 131629 272941 47475e 797b88 bcbab4 f3f0db 655466 9f989c e6dfc6 fffff3')


def paint_planet(ross):
    # First draw a flat map of the visible hemisphere. Coastlines and rifts are pixel paths.
    tile = Image.new('L', (64, 64), 0 if ross else 1)
    d = ImageDraw.Draw(tile)
    if ross:
        # Broken northern continent and the long hooked peninsula.
        d.polygon([(0,0),(46,0),(39,9),(32,10),(34,13),(30,15),(33,17),(28,17),(26,20),(19,19),(15,23),(17,26),(11,26),(12,31),(8,33),(4,29),(0,32)],1)
        d.polygon([(61,10),(50,15),(53,18),(44,19),(42,22),(45,25),(40,28),(35,27),(33,31),(36,33),(41,31),(46,34),(44,37),(39,40),(40,44),(37,46),(38,51),(42,48),(45,42),(51,42),(54,37),(63,35)],1)
        d.polygon([(3,39),(10,37),(14,39),(14,42),(22,43),(26,46),(23,49),(18,48),(18,51),(21,52),(20,58),(9,57)],1)
        d.polygon([(27,64),(28,58),(37,57),(45,52),(51,53),(56,50),(64,60)],1)
        d.line([(9,13),(20,13),(22,15),(27,15),(28,17)],0)
        d.line([(51,23),(46,27),(47,30),(42,30)],0)
        islands = [(17,30,19),(19,32,23),(21,33,24),(23,35,26),(27,37,28),(29,40,30),(26,23,28),(35,17,37),(30,21,31),(10,35,12),(31,52,33)]
        clouds = [(13,9,25),(20,8,31),(22,10,28),(30,7,38),(10,13,17),(7,17,12),(6,20,9),(19,25,24),(22,24,33),(29,23,37),(35,21,40),(24,26,26),(7,43,10),(10,44,16),(16,45,27),(21,46,24),(28,44,32),(33,43,35),(49,31,54),(53,30,56),(55,29,58),(41,53,47),(46,52,49),(27,54,33)]
    else:
        # The broad royal-water basin cuts the silver surface into jagged shelves.
        d.polygon([(12,0),(13,11),(19,14),(16,17),(21,21),(26,21),(31,28),(26,29),(19,27),(14,30),(13,35),(5,41),(6,45),(16,41),(18,36),(27,35),(29,32),(36,35),(38,42),(35,45),(37,49),(45,56),(46,64),(55,64),(50,51),(43,47),(45,44),(42,40),(47,38),(49,33),(44,30),(39,31),(34,26),(39,21),(35,20),(32,23),(26,18),(22,12),(23,4)],0)
        d.polygon([(63,7),(48,15),(46,21),(49,24),(54,22),(54,27),(59,31),(64,27)],0)
        d.polygon([(9,54),(14,49),(23,48),(27,52),(25,56),(18,55),(19,58),(13,59)],0)
        d.line([(25,29),(22,33),(22,43),(27,46),(27,52)],0)
        d.line([(43,38),(54,41),(56,46),(63,48)],0)
        d.line([(31,24),(33,16),(38,13),(39,7)],0)
        islands = [(18,16,20),(21,18,22),(31,30,33),(32,31,34),(40,36,41),(40,38,43),(13,38,14),(21,51,23),(48,20,51),(51,19,53),(39,45,40)]
        clouds = [(10,13,17),(15,12,23),(19,11,29),(24,10,32),(29,9,35),(37,9,43),(5,23,11),(9,22,16),(15,21,20),(19,22,25),(24,22,30),(28,23,34),(31,24,41),(37,23,44),(43,22,48),(47,21,53),(10,41,17),(14,40,23),(18,39,30),(28,38,32),(32,37,34),(35,37,38),(37,36,47),(46,35,51),(51,34,55),(22,53,33),(30,52,38),(36,51,40)]
    for x,y,end in islands:
        d.line((x,y,end,y),1)
    for x,y,end in clouds:
        d.line((x,y,end,y),2)
    colors = ROSS if ross else SB
    out = Image.new('RGBA',(64,64))
    p = ImageDraw.Draw(out)
    for y in range(64):
        for x in range(64):
            u, v = (x-31.5)/29.5, (y-31.5)/29.5
            r2 = u*u+v*v
            if r2 > 1:
                continue
            # Stepped terminator and a little ordered dithering on the twilight line.
            light = 0.51*(1-r2)**0.5 - 0.70*u - 0.49*v
            shade = max(0,min(5,int(2.25 + 3.25*light + (0.23 if (x+y)%2 else -0.23))))
            kind = tile.getpixel((x,y))
            if kind==1 and tile.getpixel((x-1,y-1))==0:
                shade=min(5,shade+1)
            if kind==0 and tile.getpixel((x,y-1))==1:
                shade=max(0,shade-1)
            c = colors[12+min(3,max(0,shade-2))] if kind==2 else colors[kind*6+shade]
            if r2 > .93:
                c = colors[15 if light>.4 else 14 if light>.04 else 13 if light>-.36 else 12]
            p.point((x,y),c)
    if ross:
        # A white impact scar in the LCL, and its separated southern fragments.
        p.line([(9,30),(12,30),(13,29),(22,29),(23,30),(26,30)],colors[14])
        p.line([(14,29),(21,29)],colors[15]); p.line([(18,26),(18,34)],colors[15])
        p.point((18,36),colors[14]);p.point((28,30),colors[15])
    else:
        for x,y in [(12,26),(34,12),(28,42),(45,27),(19,17),(40,31),(14,46)]:
            p.line((x-1,y,x+1,y),colors[15]); p.line((x,y-1,x,y+1),colors[15])
    return out


def symbol(rows,colors):
    im=Image.new('RGBA',(16,16))
    for y,row in enumerate(rows.strip().splitlines()):
        assert len(row)==16
        for x,c in enumerate(row):
            if c!='.':
                ImageDraw.Draw(im).point((x,y),colors[int(c,16)])
    return im


ant = symbol('''
......ffff......
....ff5bbbef....
...fb55bbabbe...
..fbba55aabbad..
.fbfbbb55aab59d.
.fbbabbb45a558d.
ebaafffffed9899c
eba555a45aa9988c
eaa4a55a3448887c
d955aa999338877c
.d89999dd83887c.
.c89de98883277c.
..c8832777127c..
...c87777777c...
....cc7777cc....
......cccc......
''',SB)
ross = symbol('''
......ffff......
....ffbb55ef....
...fbbba5555e...
..fb5aa55554ae..
.f5aa55544aaaae.
.ea5555ee4a994d.
e5555e444449933d
e5fffeff4439333d
e4444e433339833d
e4aaa4333398832d
.d4999ee339832d.
.d339933328822d.
..d3333222212c..
...d32222111c...
....cd1111cc....
......cccc......
''',ROSS)


def hole(small):
    # The map is a separate silhouette, not a filtered reduction of the sky texture.
    c=palette('080611 381628 732331 ad392b dc5829 f58234 ffb54c ffdb83 fff2c9 fffff0')
    if small:
        return symbol('''
................
................
................
......3553......
.....698864.....
....69000053....
..3590000005....
6889800000043...
.459998876655543
...356777665543.
....27000063....
.....476663.....
......2332......
................
................
................
''', c)
    else:
        im=Image.new('RGBA',(192,96))
        d=ImageDraw.Draw(im)
        # Nested contours of the lensed far side. Thin foreground streaks cross the shadow.
        for i,box in enumerate([(54,6,136,88),(57,9,133,85),(61,13,129,81),(63,15,127,79),(66,18,124,76),(68,20,122,74),(70,22,120,72),(71,23,119,71)]):
            d.ellipse(box,c[[1,2,3,4,6,4,8,0][i]])
        for k,col in enumerate([1,2,3,4,6,7]):
            d.line([(3+k*6,38),(24+k*4,34+k),(47,34+k),(55+k,31+k),(64+k,21+k),(75,13+k),(86,10+k),(103,10+k),(117,16+k),(125,23+k),(135,41+k),(146,48+k),(178-k*4,55+k),(188-k*5,60)],c[col],2)
        d.polygon([(2,37),(24,37),(49,40),(77,51),(109,56),(140,59),(189,59),(176,65),(151,68),(124,68),(87,63),(39,54),(14,46)],c[2]);
        for i,col in enumerate([5,7,9,7,5,6,3,5,4,3]):
            d.line([(4+i*3,37+i),(29+i*2,39+i),(55,44+i),(80,51+i),(111,56+i),(139,58+i),(166-i*2,59+i),(187-i*3,59+i//2)],c[col]);
        d.line([(27,40),(45,43),(64,48),(79,52),(93,54)],c[9],2)
        d.line([(47,36),(56,34),(66,24),(77,17),(84,15)],c[9],2)
    return im


icons=[hole(True),ant,ross]
plates=[hole(False),paint_planet(False),paint_planet(True)]
for name,icon,plate in zip(['S_antimonia','antimonia','ross123b'],icons,plates):
    icon.save(MAP/(name+'.png'))
    # Keep the separate sky plates square; they are never substituted into the map.
    square=Image.new('RGBA',(plate.width,plate.width))
    square.paste(plate,(0,(plate.width-plate.height)//2))
    square.save(SKY/(name.lower()+'.png'))

# Keep the original opaque cube faces. Extend only the corners of the two map sprites.
def dimension_face(icon, colors, corners):
    face = icon.copy()
    pen = ImageDraw.Draw(face)
    for y, row in enumerate(corners):
        for x, color in enumerate(row):
            if face.getpixel((x, y))[3] == 0:
                pen.point((x, y), colors[int(color, 16)])
    assert face.getchannel('A').getextrema() == (255, 255)
    return face


faces = {
    'Aa': dimension_face(ant, SB, [
        'bb55bb....bbaa99', 'b555........aa99', 'bb5..........a98', 'bb............98',
        'b..............8', 'a..............8', '', '', '', '',
        '9..............7', '9..............7', '89............77', '888..........776',
        '8788........7776', '877788....777666']),
    'R3': dimension_face(ross, ROSS, [
        '55bb55....554433', '555b........4433', '554..........433', '55............33',
        '5..............3', '5..............3', '', '', '', '',
        '4..............2', '3..............2', '33............21', '332..........211',
        '3222........1110', '222211....111000']),
}
for key, face in faces.items():
    for domain in ('123technology', 'gtneioreplugin'):
        for side in ('front', 'back', 'top', 'bottom', 'left', 'right'):
            face.save(ROOT.parents[1] / domain / 'textures/blocks' / f'{key}_{side}.png')

sheet=Image.new('RGB',(1200,610),'#090d18')
d=ImageDraw.Draw(sheet)
font=ImageFont.load_default(size=21)
for i,(title,icon,plate) in enumerate(zip(['01    SB  /  BLACK HOLE','02    ANTIMONIA','03    ROSS 123b'],icons,plates)):
    x=200+400*i
    d.text((x,45),title,font=font,anchor='mm',fill='#ffddaa')
    d.line((x-159,82,x+159,82),'#354052')
    for center,im,scale in [(173,icon,9 if i==0 else 6),(419,plate,2 if i==0 else 5)]:
        im=im.resize((im.width*scale,im.height*scale),Image.Resampling.NEAREST)
        sheet.paste(im,(x-im.width//2,center-im.height//2),im)
sheet.save(OUT/'atlas.png')

# Schematic at the same world time as the projection check. Rotate the chart so the
# observer is below the star; angle differences and the 1:3 ratio are unchanged.
from math import cos, sin

chart = Image.new('RGB', (1200, 800), '#090d18')
d = ImageDraw.Draw(chart)
center = (600, 400)
for radius in (120, 360):
    d.ellipse((600-radius, 400-radius, 600+radius, 400+radius), outline='#475064', width=2)
    for a in range(0,360,15):
        t = a * 3.14159265 / 180
        x, y = 600+radius*sin(t), 400+radius*cos(t)
        d.line((x, y, x+5*sin(t), y+5*cos(t)), '#8894a5', 2)
delta = 1820.5 / 200 * (1/2.8619934 - 1/1.8619934)
outer = (round(600+360*sin(delta)), round(400+360*cos(delta)))
d.line((600,520,*outer), '#813c3b', 2)
d.line((600,520,600,400), '#ad733f', 2)
for icon, (x, y), size in zip(icons, [center,(600,520),outer], [160,48,48]):
    stamp = icon.resize((size,size), Image.Resampling.NEAREST)
    chart.paste(stamp, (x-size//2,y-size//2), stamp)
for x,y,name,info,tint in [(735,356,'SB / BLACK HOLE','00    SYSTEM CENTRE','#ffc077'),(735,516,'ANTIMONIA','01    ORBIT  0.50','#ffdfa1'),(44,264,'ROSS 123b','02    ORBIT  1.50','#ff927b')]:
    d.text((x,y),name,font=ImageFont.load_default(size=25),fill=tint)
    d.text((x,y+36),info,font=ImageFont.load_default(size=16),fill='#adb8ce')
d.text((43,40),'Sb  /  123',font=ImageFont.load_default(size=32),fill='#fff2d8')
d.text((43,88),'ORBITAL CHART',font=ImageFont.load_default(size=16),fill='#98a5c2')
d.text((1150,755),'RADII  1 : 3    /    ICONS NOT TO SCALE',anchor='ra',font=ImageFont.load_default(size=15),fill='#98a5c2')
chart.save(OUT/'orbits.png')
