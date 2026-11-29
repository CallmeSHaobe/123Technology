"""Render hand-drawn GT-style 16x16 mode overlays. No external assets or dependencies.

Each character is exactly one pixel: . transparent, X yellow, + dark gold,
@ highlight, and - inactive (unlit metal). The GT widget draws the button base.
"""

import argparse
from pathlib import Path
import struct
import zlib


# Use the midtone, shadow and upper midtone from GT's stock mode overlays.
# Reserve the darkest tone for unlit details; omit GT's brightest highlight.
PALETTE = {
    '.': bytes((0, 0, 0, 0)),
    'X': bytes((202, 202, 40, 255)),      # #CACA28
    '+': bytes((177, 177, 27, 255)),      # #B1B11B
    '@': bytes((235, 235, 19, 255)),      # #EBEB13
    '-': bytes((126, 126, 53, 255)),      # #7E7E35
}

# Horizontal separators are implicit in the string rows. Each image has its own silhouette.
GLYPHS = {
    'mega9_0': '''
....XXX....
.....X.....
...XXXXX...
.....X.....
.XX..X..XX.
.X..XXX..X.
..+@@@@@+..
.+XXXXXXX+.
.+XXXXXXX+.
..+++++++..
''',
    'mega9_1': '''
.....X.....
....XXX....
...X@XXX...
...XXXXX...
....+++....
...........
..XX...XX..
...X+++X...
...X@@XX...
....XXX....
''',
    'mega9_2': '''
.X.........
..X......X.
...X.X..X..
....@...X..
..XX@XXXX..
..X@@@@@X..
XXX@+++@XXX
..X@@@@@X..
..XXXXXXX..
...X.X.X...
''',
    'mega9_3': '''
...XXXXX...
..X+...+X..
.X+..X..+X.
.X..XX...X.
.X.XXXXX.X.
.X...XX..X.
.X+..X..+X.
..X+...+X..
...XXXXX...
.....X.....
''',
    'mega9_4': '''
..XX.......
.X@@X......
.X@@X...XX.
..XXX..X@@X
....X.XX@@X
.....X..XX.
....XX.....
...XX......
..X@@X.....
..X@@X.....
...XX......
''',
    'steam9_0': '''
.....X..X..
....X..X...
.....X..X..
....X..X...
...........
.XXXXXXXX+.
.X@@@@@@X+.
.+XXXXXXX+.
....X+.....
....X+.....
..XXXXX++..
''',
    'steam9_1': '''
........X..
.......XXX.
......X@XX.
.......++..
.X.........
.X+..X+..X.
..XXXXXXXX.
..X+X+X+X..
...XXXXX...
....+++....
''',
    'steam9_2': '''
....XXX....
...X...X...
.X......XX.
.XX.....X..
XXX..X.....
...X.@.X...
.....X..XXX
..X.....XX.
.XX......X.
...X...X...
....XXX....
''',
    'laoba_0': '''
...XXXXX...
....X+X....
....X+X....
....X+X....
...X...X...
...X.X.X...
..X@XXX@X..
..X@+XX@X..
.X@@@@@@@X.
..XXXXXXX..
''',
    'laoba_1': '''
.....X.....
...XXXXX...
..X@@@@@X..
XXX.....XXX
..X.XXX.X..
..X..X..X..
..X.XXX.X..
XXX.....XXX
..X+++++X..
...XXXXX...
.....X.....
''',
    'isa_forge_0': '''
.......XX..
......XXXX.
.......++X.
...........
XXX@@@@@XXX
.XX@@@@XXX.
..+XXXXX+..
....XXX....
...XXXXX...
..XXXXXXX..
''',
    'isa_forge_1': '''
.........X.
........XXX
.........X.
.XXXX......
.X@@XX..XX.
.XXXXXXX@@X
....X@@XXXX
.....XXX@@X
......XXXX.
...X...X...
.XXXXX.....
''',
    'nq_refine_0': '''
...XXXXX...
..X@@@@@X..
..XXXXXXX..
..X.....X..
..X..X..X..
..X.XXX.X..
..X..+..X..
..X.....X..
..XXXXXXX..
...+++++...
''',
    'nq_refine_1': '''
..X.....X..
.XXX...XXX.
..X.....X..
...........
.XXXXXXXXX.
.X@X@X@X@X.
.+XXXXXXX+.
.X@X@X@X@X.
.XXXXXXXXX.
..+++++++..
''',
    'large_bin_0': '''
....XXX....
..XXXXXXX..
.XXXXXXXXX.
...........
..XXXXXXX..
..XX.X.XX..
..XX.X.XX..
...X.X.X...
...XXXXX...
....+++....
''',
    'large_bin_1': '''
....XXX....
...XX.XX...
..XX...XXX.
...X...XXX.
........X..
.X.......X.
XXX.....XX.
XXX...XXX..
..XX...X...
...XXXXX...
''',
    'large_bin_2': '''
.....X.....
..X..X..X..
...X.X.X...
....X@X....
.XXX@@@XXX.
....X@X....
...X.X.X...
..X..X..X..
.....X.....
''',
    'large_bin_3': '''
.....X.....
.....X.....
....XXX....
.....X.....
..XXX@XXX..
..X@@X@@X..
..XXX@XXX..
.....X.....
....XXX....
.....X.....
.....X.....
''',
    'eio_0': '''
........X..
.......XXX.
......XX@XX
.X...XX@@X.
.XX.XX@XX..
..XXX+X....
..+XXX.....
.XX++XX....
.X.....X...
...........
''',
    'eio_1': '''
..XXXXXXX..
..X.X.X.X..
..X.X.X.X..
..XXXXX.X..
..X..X..X..
..X.XX..X..
..X..XXXX..
..X.X.XX+..
..XXXX+.XX.
.......XXX.
''',
    'beeyonds_0': '''
....XXX....
...X@@@X...
..X@@@@@X..
..X+XXX+X..
..XXXXXXX..
...X@@@X...
...X@@@X...
....XXX....
''',
    'beeyonds_1': '''
.XXXX......
.X..X...X..
.X..X.XXXX.
.X..X.XXXXX
.X..X.XXXX.
.X..X...X..
.XXXX......
....XXXXX..
''',
    'wireless_0': '''
.....X.X...
.....X.X...
.....X.X...
....XXXXX..
....X@@@X..
....X@@@X..
.....XXX...
......X....
......X....
...XXXX....
...X.......
''',
    'wireless_1': '''
...XXXXX...
.XX.....XX.
X..XXXXX..X
..X.....X..
.X..XXX..X.
...X...X...
.....@.....
.....X.....
.....X.....
...XXXXX...
''',
    'void_input_0': '''
....XXX....
...X@@@X...
....X@X....
....X@X....
...X@@@X...
..X@@X@@X..
..X@XXX@X..
..X@@X@@X..
...XXXXX...
''',
    'void_input_1': '''
..XXXXXXX..
..X..X..X..
..X..X..X..
..XXXXXXX..
..X.....X..
..X.@@@.X..
..X.@@@.X..
..X.....X..
..XXXXXXX..
''',
    'deepseiko_0': '''
....XXX....
...X.X.X...
...XXXXX...
.XXX.X.X...
.X...X.....
.X..XXX....
...X+++X...
..XXXXXXX..
.XXXXXXXXX.
.X.X.X.X.X.
''',
    'deepseiko_1': '''
.....X.....
..XX.X.XX..
.X..XXX..X.
..XX.@.XX..
...X@@@X...
...X@@@X...
..XX.@.XX..
.X..XXX..X.
..XX.X.XX..
.....X.....
''',
    'sanctum_0': '''
.....X.....
....X@X....
...X@@@X...
..X@@@@@X..
...X@@@X...
....X@X....
.....X.....
..X..X..X..
...XXXXX...
....+++....
''',
    'sun_0': '''
.XXXXXXXXX.
.X@@X...XX.
.X@+XX..XX.
.X@@XX...X.
.X..X.XX.X.
.X.XX..X.X.
.X.X..XX.X.
.X.X...X.X.
.XXXXXXXXX.
''',
    'sun_1': '''
..X.X.X.X..
..X.X.X.X..
.XXXXXXXXX.
.X@@@@@@@X.
.X@X+++X@X.
.X@XXXXX@X.
.X@@@@@@@X.
.XXXXXXXXX.
..X.X.X.X..
..X.X.X.X..
''',
    'sun_2': '''
....XXX....
..XX@@@XX..
.X@X@X@X@X.
.X@@@@@@@@X
X@X@X@X@X@X
X@@@@@@@@@X
X@X@X@X@X@X
.X@@@@@@@X.
..XXX+XXX..
....XXX....
''',
    'sun_3': '''
.XXX...XXX.
.X@X...X@X.
.XXX...XXX.
..X.....X..
..X..X..X..
...XX@XX...
.....X.....
...XXXXX...
...X@@@X...
...XXXXX...
''',
    'sanctum_1': '''
.......X...
......X@X..
.....X@@@X.
..X...X@X..
.X@X...X...
X@@@X......
.X@X..X....
..X..XXX...
......X....
''',
}


def pixels(art):
    rows = art.split()
    width = max(map(len, rows))
    assert width <= 12 and len(rows) <= 12
    # Normalize the visible glyph, not the hand-drawn grid's invisible padding.
    rows = [row.ljust(width, '.') for row in rows]
    marks = [(x, y) for y, row in enumerate(rows) for x, c in enumerate(row) if c != '.']
    x0, x1 = min(x for x, _ in marks), max(x for x, _ in marks) + 1
    y0, y1 = min(y for _, y in marks), max(y for _, y in marks) + 1
    w, h = x1 - x0, y1 - y0
    # Most stock GT overlays occupy about 12–14 of the 16 texture pixels.
    target = 13
    dw, dh = round(w * target / max(w, h)), round(h * target / max(w, h))
    left, top = (16 - dw + 1) // 2, (16 - dh + 1) // 2
    canvas = ['.' * 16] * 16
    for y in range(dh):
        source = rows[y0 + (2 * y + 1) * h // (2 * dh)]
        row = ''.join(source[x0 + (2 * x + 1) * w // (2 * dw)] for x in range(dw))
        canvas[top + y] = ('.' * left + row).ljust(16, '.')
    return [b''.join(PALETTE[c] for c in row) for row in canvas]


def png(path, width, height, rows):
    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data))

    header = struct.pack('>IIBBBBB', width, height, 8, 6, 0, 0, 0)
    compressed = zlib.compress(b''.join(b'\0' + row for row in rows), level=9)
    path.write_bytes(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', header) + chunk(b'IDAT', compressed) + chunk(b'IEND', b''))


def preview(path, sprites):
    # Draw a neutral bevel behind each otherwise transparent sprite to preview it at game scale.
    scale, cell, cols = 5, 22, 6
    width = cols * cell
    height = ((len(sprites) + cols - 1) // cols) * cell
    canvas = [[bytes((68, 70, 75, 255))] * width for _ in range(height)]
    for i, sprite in enumerate(sprites):
        x, y = (i % cols) * cell + 2, (i // cols) * cell + 2
        for dy in range(18):
            for dx in range(18):
                if (dx in (0, 17)) and (dy in (0, 17)):
                    continue
                tone = 210 if dx == 0 or dy == 0 else (85 if dx == 17 or dy == 17 else 135)
                canvas[y + dy][x + dx] = bytes((tone, tone, tone, 255))
        for sy, row in enumerate(sprite):
            for sx in range(16):
                rgba = row[sx * 4:sx * 4 + 4]
                if rgba[-1]:
                    canvas[y + sy + 1][x + sx + 1] = rgba
    rows = [b''.join(pixel * scale for pixel in line) for line in canvas]
    path.parent.mkdir(parents=True, exist_ok=True)
    png(path, width * scale, height * scale, [line for line in rows for _ in range(scale)])


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--preview', type=Path, help='Optional enlarged PNG contact sheet')
    args = parser.parse_args()
    root = Path(__file__).resolve().parents[1]
    out = root / 'src/main/resources/assets/123technology/textures/gui/modes'
    out.mkdir(parents=True, exist_ok=True)
    sprites = []
    for name, art in GLYPHS.items():
        sprite = pixels(art)
        png(out / f'{name}.png', 16, 16, sprite)
        sprites.append(sprite)
    if args.preview:
        preview(args.preview, sprites)
    print(f'Rendered {len(sprites)} hand-drawn mode overlays.')


if __name__ == '__main__':
    main()
