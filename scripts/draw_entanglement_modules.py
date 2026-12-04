"""Hand-drawn 32 px entanglement modules. Run with --gif PATH for a paired loop."""

import argparse
import json
from pathlib import Path

from draw_gt_item_icons import ITEMS, canvas, palette, png
from gt_item_animation import Clip, clone, paint, rgba


# Reference satellite: four glass wings, a vertical silver mast and an
# iridescent socket. Pixel layers assemble the four wings without resampling.
CLOUD_PAL = palette('o:191826 d:303245 s:474b67 m:656985 a:9095af h:c3cbdf w:f1f2fb b:536490 f:7289af e:aabeda c:9ae1e9 t:b1f2ee v:805ebd p:c189e4 l:e7b5f6 g:a88758 y:e9d5a1')
PANEL = """
...oooooooooo
..oheehweeho
..ohbcbevpfo
.owbctbevpbo
.ohctbfevbho
oheehwehheho
ohbpvbefcbo
owbpvbehcbo
ohpvbfecbho
oheehwehho.
.ooooooooo.
""".split()
MAST = """
...ooooo...
..owwwhho..
..ohahamo..
.oyhamahyo.
.ogmdsdmgo.
.oymdvdmyo.
.ogmdldmgo.
..omdldmo..
...odpdo...
..oaspsao..
.oahwwwhamo
.ohahhhahmo
.omhmmmahmo
..ommpmmo..
.ohodpodoho
.ohaopoaamo
""".split()
CLOUD_SOCKET = """
...odddo...
..oawhhao..
.oawccbhao.
.ohctvbpmho
.ohcppvfaho
.oapplvfmho
.ohplwcfaao
.oawpccmho.
..oahhhao..
...ooooo...
""".split()
CLOUD_BRIDGE = """
.oooooooooooooooooooooooooooooo.
.ohmaymdohahodvodohahodmyamho..
.ogmaymdohmpvvvlvvvpmhodmaymgo.
.ogmagmdohmpvdvpdvpdmhodmagmgo.
.ohmammdohahodvodohahodmmamho..
.oooooooooooooooooooooooooooooo.
""".split()


def cloud_pixels():
    frame = [[CLOUD_PAL['.']] * 32 for _ in range(32)]

    def stamp(rows, x, y, flip_x=False, flip_y=False, swap=False, width=None):
        for dy, row in enumerate(rows):
            for dx, key in enumerate(row):
                if key == '.':
                    continue
                if swap:
                    key = key.translate(str.maketrans('ctvp', 'vpct'))
                xx = x + (width - 1 - dx if flip_x else dx)
                yy = y + (len(rows) - 1 - dy if flip_y else dy)
                assert 0 <= xx < 32 and 0 <= yy < 32, (xx, yy)
                frame[yy][xx] = CLOUD_PAL[key]

    stamp(CLOUD_BRIDGE, 0, 13)
    stamp(MAST, 10, 0)
    stamp(MAST, 10, 16, flip_y=True)
    for left, right in ((True, False), (False, True)):
        stamp(PANEL, 0 if left else 19, 6, flip_x=right, swap=right, width=13)
        stamp(PANEL, 0 if left else 19, 15, flip_x=right, flip_y=True, swap=left, width=13)
    stamp(CLOUD_SOCKET, 10, 11)
    return frame


# Reference receiver: two floating crystal plates around a luminous spindle.
RX_PAL = palette('o:22163c d:332152 s:48477f m:5e5a9e v:7874bc g:9391ca h:b9b9e8 w:f3efff c:8fd3ee t:baeaf9 p:a36edc l:d1a6f3 y:f1caff L:7d87c5 R:524478 A:9ea4d9 B:AA84cf D:382c58 Q:51377e E:8153bc F:c281ee G:f0bdf9')
# Left half of the top face, from the back point to the near point.
# The near edge is bright; the two extruded faces below it are not mirrored.
RX_PLATE = """
h
hgvt
hgvmvc
hgvmssvc
hgvmsdsmvc
hgvmsssdsmvc
wwhtgvvmsmmvc
hwwhtcgvvmmvt
hwwhtcgvvmvp
hwwhtcgvvp
hwwhtcgv
hwwhy
wwy
y
""".split()
RX_RIM = ((5, 10), (4, 10), (3, 11), (2, 11), (1, 12), (1, 13), (1, 14),
          (2, 15), (3, 15), (4, 16), (5, 16), (6, 17), (7, 17), (8, 18),
          (9, 18), (10, 18), (11, 17), (12, 17), (13, 16), (14, 16), (15, 16))
RX_FAR = ((11, 15), (10, 16), (9, 16), (8, 17), (7, 17), (6, 18), (5, 18),
          (4, 19), (3, 19), (2, 20), (2, 21), (3, 22), (4, 22), (5, 23))


def crystal_canvas():
    rows = [['.'] * 32 for _ in range(32)]
    # Thin back loops are stamped before the crystals to make the overlap read.
    for path, mid in ((RX_RIM, 'p'), (RX_FAR, 'v')):
        for i, (x, y) in enumerate(path):
            for xx in (x, 31 - x):
                rows[y][xx] = mid
                rows[y + 1][xx] = 'd'
            if i % 4 == 2:
                rows[y][x] = rows[y][31 - x] = 'l'
    def slab(y0, lower=False):
        right_tones = str.maketrans('ctvgms', 'lpvmsd')
        cold_tones = str.maketrans('vmpy', 'gvct')
        tiles = []
        for j, half in enumerate(RX_PLATE):
            right = half.translate(right_tones)[::-1]
            art = half + right
            if lower:
                art = art.translate(cold_tones)[::-1]
            if 1 <= j <= 10:
                # Reflections sit on the faces, not in a straight line with the shaft.
                mid = len(half)
                art = art[:mid - 1] + ('vm' if lower else 'ms') + art[mid + 1:]
            tiles.append((j + y0, (32 - len(art)) // 2, art))
        # Paint the volume first, then cap it with the top face. The right
        # wall is in shadow, and a thin lavender bevel catches the edge.
        for drop in (3, 2, 1):
            for y, x0, art in tiles:
                for x in range(x0, x0 + len(art)):
                    shade = ('L' if x < 16 else 'D') if drop == 3 else ('A' if x < 16 else 'R')
                    if drop == 1 and x >= 16:
                        shade = 'B'
                    rows[y + drop][x] = shade
        for y, x0, art in tiles:
            rows[y][x0:x0 + len(art)] = list(art)
        return {(x, y + drop) for y, x0, art in tiles
                for x in range(x0, x0 + len(art)) for drop in range(4)}

    slab(15, lower=True)
    # The bottom socket is on the lower plate's top face, not its near edge.
    for y, art in enumerate(('sooss.', 'oQEEQo', 'sQQQQs', '.ssss.'), 20):
        for x, key in enumerate(art, 13):
            if key != '.':
                rows[y][x] = key
    # The spindle rises from that socket. Its upper end is intentionally
    # overdrawn by the upper plate and its underside, including on lit frames.
    for y in range(9, 22):
        rows[y][14:18] = list('QFGE' if y < 20 else 'QEFE')
    # Foreground ribbon, then the upper plate blocks both ribbon and spindle
    # wherever their projections overlap the near face of the solid plate.
    for i, (x, y) in enumerate(RX_RIM[6:]):
        for xx in (x, 31 - x):
            if i < 6:
                rows[y + 1][xx] = 'D'
            rows[y][xx] = 'w' if i == 3 else 'y' if i % 3 == 1 else 'l'
    upper_pixels = slab(0)
    shaft = [(x, y) for y, row in enumerate(rows) for x, key in enumerate(row) if key in 'EFG']
    return [[RX_PAL[c] for c in line] for line in rows], shaft, upper_pixels


# List traces in transmission order. Head/tail colors are written only onto
# these deliberately plotted pixels; the transparent silhouette never moves.
OUT_LINE = [((11, 15), (20, 16)), ((10, 15), (21, 16)), ((9, 15), (22, 16)), ((8, 15), (23, 16)),
            ((7, 14), (24, 17)), ((6, 13), (25, 18)), ((5, 12), (26, 19)), ((4, 11), (27, 20)),
            ((5, 10), (26, 21)), ((6, 9), (25, 22)), ((7, 8), (24, 23)), ((8, 7), (23, 24))]
# Pulses travel around opposite sides of the outer loop and meet at the joint.
IN_LINE = [((1, 13), (30, 13)), ((2, 15), (29, 15)), ((4, 16), (27, 16)),
           ((6, 17), (25, 17)), ((8, 18), (23, 18)), ((10, 18), (21, 18)),
           ((12, 17), (19, 17))]


def only_inside(frame, rgb, points):
    for x, y in points:
        assert frame[y][x][3], (x, y, 'light falls outside the housing')
    paint(frame, rgb, points)


def paths(frame, route, head, shades):
    for offset, color in enumerate(shades):
        index = head - offset
        if 0 <= index < len(route):
            only_inside(frame, color, route[index])


def poetic_cloud():
    idle = cloud_pixels()
    seeded = clone(idle)
    only_inside(seeded, 'cfa2f5', [(15, 5), (15, 7), (15, 9), (15, 22), (15, 24), (15, 26)])
    weave = clone(seeded)
    only_inside(weave, 'e7b5f6', [(15, 6), (15, 8), (15, 10), (15, 21), (15, 23), (15, 25)])
    flare = clone(weave)
    only_inside(flare, 'dafbfc', [(14, 14), (15, 15), (16, 16), (17, 17)])
    only_inside(flare, 'f1cbfb', [(15, 14), (16, 15), (17, 16)])
    frames = [idle, seeded, weave, flare]
    for head in (1, 3, 5, 7, 9, 11, 13):
        frame = clone(weave if head < 7 else seeded)
        paths(frame, OUT_LINE, head, ('e6ddff', 'c497ec', 'a07ad5', '805ebd'))
        if head >= 7:
            offsets = [((5, 9), (26, 9), (5, 22), (26, 22)), ((4, 10), (27, 10), (4, 21), (27, 21)),
                       ((3, 11), (28, 11), (3, 20), (28, 20)), ((2, 12), (29, 12), (2, 19), (29, 19))]
            only_inside(frame, 'a6e6f5', offsets[(head - 7) // 2])
        frames.append(frame)
    return Clip(frames, [(0, 8), (1, 5), (2, 5), (3, 4), *((i, 4) for i in range(4, 11)), (1, 3), (0, 7)])


def terminal():
    idle, shaft, upper = crystal_canvas()
    route = IN_LINE + [tuple(shaft[:2])]
    frames = [idle]
    for head in range(1, len(route)):
        frame = clone(idle)
        paths(frame, route, head, ('ecd6ff', 'bb91f3', '7954ba'))
        frames.append(frame)
    caught = clone(idle)
    only_inside(caught, 'e1a6fa', shaft)
    only_inside(caught, 'f7e7ff', [(x, y) for x, y in shaft if x == 16])
    lock = clone(idle)
    only_inside(lock, 'b588e0', [(x, y) for x, y in shaft if y >= 20])
    frames.extend((caught, lock))
    assert all(frame[y][x] == idle[y][x] for frame in frames for x, y in upper)
    return Clip(frames, [(0, 29), *((i, 3) for i in range(1, 8)), (8, 4), (9, 3), (0, 3)])


def gif(path, clips):
    from PIL import Image, ImageDraw

    # Nearest-neighbor enlargement is for the GIF presentation only.
    scale = 5
    backdrop = Image.new('RGB', (400, 219), '#151b2a')
    draw = ImageDraw.Draw(backdrop)
    for i, (label, accent) in enumerate((('CLOUD  /  TX', '#c3a5eb'), ('TERMINAL  /  RX', '#c9a4f2'))):
        x = 14 + i * 193
        draw.rounded_rectangle((x, 10, x + 178, 207), radius=6, fill='#202839', outline='#394458')
        draw.text((x + 10, 21), label, fill=accent)
        draw.line((x + 10, 40, x + 168, 40), fill='#394458')
        for gy in range(32):
            for gx in range(32):
                if (gx // 4 + gy // 4) % 2:
                    xx, yy = x + 9 + gx * scale, 42 + gy * scale
                    draw.rectangle((xx, yy, xx + scale - 1, yy + scale - 1), fill='#242d40')
    frames = []
    for tick in range(clips[0].ticks):
        frame = backdrop.copy()
        for i, clip in enumerate(clips):
            icon = Image.frombytes('RGBA', (32, 32), b''.join(c for row in clip.at(tick) for c in row))
            icon = icon.resize((32 * scale, 32 * scale), Image.Resampling.NEAREST)
            frame.paste(icon, (23 + i * 193, 42), icon)
        frames.append(frame)
    path.parent.mkdir(parents=True, exist_ok=True)
    frames[0].save(path, save_all=True, append_images=frames[1:], duration=50, loop=0, optimize=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--gif', type=Path)
    parser.add_argument('--receiver-only', action='store_true', help='Keep the first module files untouched.')
    parser.add_argument('--cloud-only', action='store_true', help='Keep the receiver files untouched.')
    opts = parser.parse_args()
    if opts.cloud_only and opts.receiver_only:
        parser.error('choose only one export filter')
    clips = (poetic_cloud(), terminal())
    assert clips[0].ticks == clips[1].ticks == 60
    for number, clip in zip((30, 31), clips):
        if (opts.receiver_only and number == 30) or (opts.cloud_only and number == 31):
            continue
        path = ITEMS / 'MetaItem' / f'{number}.png'
        png(path, [row for frame in clip.frames for row in frame])
        meta = {'animation': {'frametime': 1, 'frames': [{'index': i, 'time': ticks} for i, ticks in clip.timeline]}}
        path.with_suffix('.png.mcmeta').write_bytes((json.dumps(meta, indent=2) + '\n').encode('utf-8'))
    if opts.gif:
        gif(opts.gif, clips)


if __name__ == '__main__':
    main()
