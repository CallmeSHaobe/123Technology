"""Pixel animation keyframes for the 32x32 item sprites.

Moving pixels are translated on integer coordinates, lit with palette swaps,
or painted as explicit character/coordinate maps. No filtered transforms.
"""

from dataclasses import dataclass


def rgba(rgb):
    return bytes.fromhex(rgb + 'ff')


CLEAR = b'\0' * 4


@dataclass
class Clip:
    frames: list
    timeline: list  # (frame index, duration in Minecraft ticks)

    @property
    def ticks(self):
        return sum(duration for _, duration in self.timeline)

    def at(self, tick):
        tick %= self.ticks
        for index, duration in self.timeline:
            if tick < duration:
                return self.frames[index]
            tick -= duration
        raise AssertionError('empty clip')


def clone(frame):
    return [row[:] for row in frame]


def paint(frame, rgb, points):
    for x, y in points:
        frame[y][x] = rgba(rgb)


def recolor(frame, swaps, area=(0, 0, 32, 32)):
    out = clone(frame)
    colors = {rgba(before): rgba(after) for before, after in swaps.items()}
    x0, y0, x1, y1 = area
    for y in range(y0, y1):
        for x in range(x0, x1):
            color = frame[y][x]
            out[y][x] = colors.get(color, color)
    return out


def shift_rows(frame, first, last, dx, dy):
    out = clone(frame)
    for y in range(first, last):
        out[y] = [CLEAR] * 32
    for y in range(first, last):
        for x, color in enumerate(frame[y]):
            xx, yy = x + dx, y + dy
            if 0 <= xx < 32 and 0 <= yy < 32 and color[3]:
                out[yy][xx] = color
    return out


def heart(base):
    # One pixel of lift through the crown and one pixel of expansion at each cheek.
    swell = shift_rows(base, 4, 9, 0, -1)
    swell[8] = base[8][:]  # bridge crown to the fixed lower brain
    for y in range(9, 19):
        marks = [x for x, color in enumerate(base[y]) if color[3]]
        l, r = marks[0], marks[-1]
        if l > 0:
            swell[y][l - 1] = base[y][l]
            swell[y][l] = base[y][l + 1]
        if r < 31:
            swell[y][r + 1] = base[y][r]
            swell[y][r] = base[y][r - 1]
    flush = recolor(swell, {'da6676': 'df6c7a', 'ed8691': 'f18e99', 'f6a5aa': 'ffadb1'})
    return Clip([base, swell, flush], [(0, 17), (1, 2), (2, 3), (1, 2), (0, 4), (1, 2), (2, 2), (1, 2), (0, 6)])


def charged_brain(base):
    # The tissue jerks, but the red and blue terminals stay planted.
    left = shift_rows(base, 1, 19, -1, 0)
    right = shift_rows(base, 1, 19, 1, 0)
    up = shift_rows(base, 1, 19, 0, -1)
    up[18] = base[18][:]
    blue = recolor(left, {'1834a5': '2854d9', '4163ec': '76b6ff'}, (0, 20, 32, 27))
    red = recolor(right, {'bd202d': 'f93348', 'f34447': 'ff846a'}, (0, 23, 32, 32))
    paint(blue, '5598ff', [(11, 19), (12, 20), (10, 21), (11, 21), (9, 22), (9, 23)])
    paint(blue, 'd1f1ff', [(12, 20), (10, 21), (9, 22)])
    paint(red, 'ff6653', [(21, 24), (24, 24), (25, 23), (26, 23), (27, 22), (26, 24), (27, 25)])
    paint(red, 'ffcc9f', [(24, 24), (26, 23), (27, 25)])
    surge = recolor(up, {'1834a5': '4668e9', '4163ec': '9ad0ff', 'bd202d': 'ee3a4e', 'f34447': 'ff9d82'}, (0, 20, 32, 32))
    paint(surge, 'a287ff', [(13, 22), (14, 22), (15, 23), (16, 23), (17, 22), (18, 22)])
    paint(surge, 'fff3ff', [(14, 22), (15, 23), (17, 22)])
    return Clip([base, left, blue, right, red, surge], [(0, 16), (1, 2), (2, 2), (0, 3), (3, 2), (4, 2), (5, 2), (1, 2), (2, 2), (0, 7)])


def d99(base):
    dark = recolor(base, {'6a9d3c': '3d5639', 'aac96b': '52664a'})
    active = clone(base)
    paint(active, '79a748', [(8, 13), (9, 14), (10, 14)])
    paint(active, 'd1ed91', [(9, 14)])
    blink = clone(active)
    paint(blink, '9abe62', [(8, 13), (10, 14), (10, 15)])
    paint(blink, 'e1f5b5', [(9, 14), (10, 14)])
    return Clip([base, dark, active, blink], [(0, 19), (1, 5), (2, 3), (3, 2), (2, 3), (0, 8)])


def d199(base):
    # Scan across the illuminated traces; the rack is unchanged.
    ladder = {'1c6577': '2b8797', '2294a5': '45c9cd', '3eccce': '9cf4eb', '8ff5ee': 'd6fff6'}
    sweep = [recolor(base, ladder, (0, y, 17, y + 5)) for y in (9, 12, 15, 18, 21, 23)]
    standby = recolor(base, {'1c6577': '235260', '2294a5': '227380', '3eccce': '30aaa9', '8ff5ee': '57c7bc'})
    return Clip([base, standby, *sweep], [(0, 5), (1, 6), *((i, 3) for i in range(2, 8)), (0, 11)])


def d999(base):
    dull = recolor(base, {'725cb0': '59469c', '9b78e1': '7d59c3', 'd9c3ff': 'b48ae4'})
    gather = recolor(base, {'504576': '644b99', '725cb0': '9571dc', '9b78e1': 'bb9af5', 'd9c3ff': 'ebd9ff'})
    flare = recolor(gather, {'2294a5': '4dbdd2', '3eccce': '70e4f6', '8ff5ee': 'd0fcff'})
    paint(flare, 'b78ff8', [(15, 11), (18, 14), (12, 16), (17, 18), (16, 20), (11, 20)])
    paint(flare, 'fcf0ff', [(15, 13), (16, 15), (14, 16), (15, 17)])
    trail = recolor(gather, {'644b99': '7164a9', '9571dc': '8b72c8', '2294a5': '3ba7c1'}, (10, 17, 22, 21))
    return Clip([base, dull, gather, flare, trail], [(0, 6), (1, 10), (0, 5), (2, 5), (3, 3), (4, 5), (2, 3), (0, 3)])


# Ice starts below the ring, spreads to the bottom corners, then creeps up
# the housing. Each tier is cumulative until the frost starts to recede.
FROST = [
    ((11, 25), (12, 26), (13, 26), (14, 27), (15, 27), (16, 27), (17, 26), (18, 26), (19, 25), (20, 26)),
    ((5, 24), (4, 25), (5, 25), (6, 25), (5, 26), (6, 26), (7, 26), (8, 27), (9, 27), (10, 27), (21, 27), (22, 26), (23, 26), (24, 25), (25, 25), (26, 24), (27, 25), (26, 26), (25, 27)),
    ((3, 14), (4, 15), (3, 16), (4, 16), (3, 17), (4, 18), (3, 19), (3, 21), (4, 22), (5, 22), (28, 14), (29, 15), (28, 16), (27, 17), (28, 18), (28, 19), (27, 20), (27, 21), (26, 22), (28, 22)),
    ((5, 6), (6, 5), (7, 5), (8, 5), (9, 6), (8, 7), (10, 5), (12, 5), (19, 5), (21, 5), (22, 5), (23, 6), (24, 5), (25, 5), (26, 6), (27, 7), (5, 8), (25, 8)),
]


def cooling(base):
    frames = [base]
    icy = {'422b87': '354b91', '613bc2': '4565ca', '9864f1': '7d9aee', 'd3abff': 'c2daff', '64c0f5': '99e4fd'}
    for level in range(1, len(FROST) + 1):
        frame = recolor(base, icy, (4, 26 - level * 5, 28, 25))
        for tier in FROST[:level]:
            paint(frame, '5279a9', tier)
            paint(frame, '8fbce6', tier[::2])
            paint(frame, 'c4eaff', tier[2::5])
        frames.append(frame)
    crystals = clone(frames[-1])
    paint(crystals, '78aed7', [(1, 11), (1, 12), (0, 12), (2, 12), (1, 13), (30, 19), (29, 20), (30, 20), (31, 20), (30, 21), (22, 29)])
    paint(crystals, 'd7f5ff', [(1, 12), (30, 20), (22, 28)])
    frames.append(crystals)
    return Clip(frames, [(0, 10), (1, 6), (2, 6), (3, 7), (4, 8), (5, 11), (4, 6), (3, 6), (2, 6), (1, 7), (0, 7)])


# The rice is redrawn at each collapse stage; scattered grains trace the
# accretion disk before the grain pile vanishes behind the dark center.
RICE_KEYFRAMES = [
    '''
..............w.............
.............owo............
............olhwo...........
...........olwhlho..........
..........owlwlwwho.........
.........olwllhllwho........
........olwlwhwlwwlho.......
.......olwlhwllwlhwllo......
......olwlhwlhohwlwwlho.....
.....olwlwhwokkolwhwlho....
...w.olwlhwlokKkolwlwhhho...
.....olwllwokKKkolwlhwlho...
...olwlhhwlokKkoohwlwlhho...
..olhwlwhwllokoolhlwhwlhao..
..olhlwhlwhwlooohwllwlhlho..
..olwhwlhhlwllhwlwhwlhalho..
...odahhwlwhlhllhhwlhalho...
....oddahlhhwllhhwhalhso....
.....oorrdahhalhahhamsso....
.......oorrrdsahaamddoo.....
.........ooooooooooo.....a..
''',
    '''
...........h............
..........wh............
..........awa...........
.........olhwo.......w.
........olwhlo..........
......oolwlkolo.........
.....olwhokKKolo........
....owllkokKKKkolo......
...olwlokKKKKKkolo.....h
...owhkokKKKKkolo.......
...olwlokKKkollho.......
..olwhlolkowllho........
.h.ohlwhlwlwlhao........
...odahhwhhlhaoo........
....ordahahladoo........
.....orrrdaddoo.........
.......oooooo.......a...
''',
    '''
......w..................
.................h.......
..........a..............
.........aokoo...........
........aoKkkol.......w..
.......aoKKKKkol.........
......aoKKKKKKkol........
....waokKKKKKKKkola......
...haolkKKKKKKKkola......
....aholkkKKKKkolha......
.....ahlolkkkollah.......
......hahlwolaha.........
........ahlaha...........
...a.........a...........
.........................
''',
    '''
........................
.................w......
...........rh...........
.........rhlho..........
........holkkoh.........
......rholkKKkoh........
...hraholkKKKKkolrh.....
..wahholkKKKKKKkolahr...
...raholkKKKKKKkolhha...
......rholkKKKkolha.....
........rholkollah......
..........rhhllar.......
.............hr.........
......a.................
........................
''',
    '''
........................
......w.................
..........ar............
.........ahlo...........
........hollkoh.........
......rholkKKkoh........
...raholkKKKKKkolra.....
..rahholkKKKKKKkolahr...
...waholkKKKKKKkolhha...
......aholkKKKkolhr.....
........rholkollha......
..........ahhllah.......
.............ra.........
...................a....
........................
''',
]


def rice(base, canvas):
    colors = {'.': CLEAR, **{k: rgba(v) for k, v in {
        'o': '633a2c', 'd': '9c532c', 's': 'bc7438', 'm': 'dc9347', 'a': 'efb565',
        'h': 'ffd389', 'l': 'ffe6ae', 'w': 'fff2cf', 'r': 'd97538', 'k': '201524', 'K': '090811',
    }.items()}}
    frames = [base, *(canvas(colors, art.replace(' ', '')) for art in RICE_KEYFRAMES)]
    return Clip(frames, [(0, 14), (1, 7), (2, 7), (3, 6), (4, 8), (5, 7), (4, 5), (3, 6), (2, 6), (1, 6), (0, 8)])


def animations(sprites, canvas):
    return {
        'BrainsHuman.png': heart(sprites['BrainsHuman.png']),
        'ComputeCenterD99.png': d99(sprites['ComputeCenterD99.png']),
        'ComputeCenterD199.png': d199(sprites['ComputeCenterD199.png']),
        'ComputeCenterD999.png': d999(sprites['ComputeCenterD999.png']),
        'SpacetimeCoolingCore.png': cooling(sprites['SpacetimeCoolingCore.png']),
        'RiceSingularity.png': rice(sprites['RiceSingularity.png'], canvas),
        'MetaItem/25.png': charged_brain(sprites['MetaItem/25.png']),
    }


def animated_preview(path, sprites, clips):
    # Pillow is optional; only the preview depends on it, not the game PNGs.
    from math import lcm
    from PIL import Image

    scale, gap = 3, 7
    size = scale * 32
    span = size + 2 * gap
    board = Image.new('RGB', (span * 4, span * 2), '#373940')
    tile = Image.new('RGB', (32, 32))
    tile.putdata([(119, 121, 130) if (x // 4 + y // 4) % 2 else (129, 131, 139) for y in range(32) for x in range(32)])
    frames = {}
    for name, sprite in sprites.items():
        art = clips[name].frames if name in clips else [sprite]
        frames[name] = []
        for frame in art:
            icon = Image.frombytes('RGBA', (32, 32), b''.join(color for row in frame for color in row))
            bg = tile.copy()
            bg.paste(icon, mask=icon.getchannel('A'))
            frames[name].append(bg.resize((size, size), Image.Resampling.NEAREST))

    output = []
    for tick in range(lcm(*(clip.ticks for clip in clips.values()))):
        scene = board.copy()
        for i, (name, rendered) in enumerate(frames.items()):
            clip = clips.get(name)
            index = clip.frames.index(clip.at(tick)) if clip else 0
            scene.paste(rendered[index], (i % 4 * span + gap, i // 4 * span + gap))
        output.append(scene)
    path.parent.mkdir(parents=True, exist_ok=True)
    output[0].save(path, save_all=True, append_images=output[1:], duration=50, loop=0, optimize=True)
