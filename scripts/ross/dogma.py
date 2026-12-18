"""Compile the command floor and hangar. Run from the repository root."""
import gzip
from pathlib import Path

import numpy as np

# x is relative to -224. Zero preserves rock; '-' explicitly excavates it.
grid = np.zeros((160, 272, 56), dtype=np.uint8)


def box(x, X, z, Z, y, Y, material):
    assert -64 <= x <= X <= 95 and -32 <= z <= Z <= 239 and 192 <= y <= Y <= 247
    grid[x+64:X+65, z+32:Z+33, y-192:Y-191] = ord(material)


def put(x, z, y, material):
    box(x, x, z, z, y, y, material)


def hall(start, end, ruined):
    box(-36, 36, start, end, 219, 247, 'W')
    box(-35, 35, start+1, end-1, 220, 246, '-')
    for z in range(start+5, end-2, 10):
        for side in (-1, 1):
            x = 34*side
            box(x-1, x+1, z, z+1, 220, 246, 'A')
            for i in range(5):
                box(x-side*(i+1), x-side*(i+1), z, z+1, 241+i, 246, 'D')
        box(-29, 29, z, z+1, 246, 246, 'D')
        for x in (-20, 0, 20):
            box(x-3, x+3, z, z, 245, 245, 'L')
    for side in (-1, 1):
        for y in (224, 240, 242):
            box(32*side, 32*side, start+1, end-1, y, y, 'L')
    for x in range(-30, 31, 10):
        box(x, x, start+1, end-1, 219, 219, 'D')
        for z in range(start+4, end, 8):
            put(x, z, 219, 'L')
    if ruined:
        for x in range(-23, -12):
            for z in range(39, 50):
                if (x+18)**2+(z-44)**2 < 22:
                    put(x, z, 247, 'X')
                    if (x*z)%5 == 1:
                        box(x, x, z, z, 220, 220+(x+z)%3, 'X')
        for x in (-21, -17, -14):
            box(x, x, 44, 44, 239+x%4, 246, 'B')
            box(x, x, 45, 45, 241+x%3, 246, 'R')


def display(z, ruined):
    # Screen right is west when looking south from the active bridge.
    box(-22, 22, z, z, 222, 244, 'd')
    for x in range(-21, 22):
        for h in range(-10, 11):
            a = abs(x)
            mat = 'k'
            if ruined:
                if (x+7)**2+(h-2)**2 < 26 or abs(2*h-x-4) < 2 or x > 13:
                    mat = 'f'
                elif abs(x*x+h*h-49) < 6 or x*h == 0:
                    mat = 'g'
            elif 1 <= h <= 9 and a <= min(7, h+2):
                mat = 'b'
            elif -9 <= h <= 1 and max(3, h+9) <= a <= 19:
                mat = 'c' if x > 0 else 'a'
            elif h == -6 and a < 3 or h == 0 and 4 <= a <= 8 or abs(h) == 10:
                mat = 'y'
            put(x, z, 233+h, mat)
    if not ruined:
        for number, x, y in ((1,-12,229), (2,0,238), (3,12,229)):
            digit(x, z, y, number, 'k')


def digit(x, z, y, number, mat):
    bits = ('010110010010111', '111001111100111', '111001111001111')[number-1]
    for i, bit in enumerate(bits):
        if bit == '1':
            put(x+1-i%3, z, y+2-i//3, mat)


walk = {}


def deck(x, X, z, Z, y, mat='P'):
    box(x, X, z, Z, y, y, mat)
    for a in range(x, X+1):
        for c in range(z, Z+1):
            walk[a, c] = y


def bridge(start, direction, ruined):
    for d in range(26):
        z = start+direction*d
        width = 16-max(0, d-20)
        y = 231-3*(d >= 8)-3*(d >= 17)
        for x in range(-width, width+1):
            a = abs(x)
            level = y
            mat = 'Q' if a == width-1 else 'P'
            for lip in (8, 17):
                if 7 <= a <= 9 and lip <= d < lip+3:
                    level = y+3-(d-lip)
                    mat = 'N' if direction == 1 else 'T'
            box(x, x, z, z, 221+a//5, level-1, 'U' if a % 5 else 'D')
            deck(x, x, z, z, level, mat)
            if a == width:
                put(x, z, level-1, 'p')
            if d in (8, 17) and not 7 <= a <= 9:
                put(x, z-direction, y+4, 'B')
            if d in (5, 14, 23) and a <= d//8+3:
                put(x, z, y+1, 'F' if ruined else 'I')
                if not ruined:
                    put(x, z, y+2, 'g' if x % 3 else 'L')
                    if x % 3 == 0:
                        put(x, z-2, y+1, 'N')  # High back north, seat faces the south display.
    for x in (-6, 6):
        box(x-1, x+1, start-2, start+2, 220, 225, 'A')
    deck(-3, 3, min(start, start-direction*5), max(start, start-direction*5), 231)


def magi(x, z, number):
    vote = 'R' if number == 3 else 'V'
    box(x-4, x+4, z-7, z+7, 220, 223, 'U')
    box(x-3, x+3, z-6, z+6, 220, 222, '-')
    box(x-4, x+4, z-7, z+7, 224, 224, 'r')
    for dx in range(-4, 5):
        put(x+dx, z+dx, 224, 'K')
    for side in (-1, 1):
        a = x+side*4
        box(a, a, z-5, z+5, 221, 221, 'E')
        box(a, a, z-6, z-6, 220, 222, vote)
        box(x+side*3, x+side*3, z-4, z+4, 220, 221, 'I')
        box(x+side*2, x+side*2, z-7, z-7, 220, 222, 'D')
        put(x+side*2, z-7, 223, 'L')
    for i in range(number):
        put(x+1-i, z-7, 223, vote)
    put(x, z-7, 220, 'o')
    put(x, z-7, 221, 't')
    put(x, z, 223, 'L')
    box(x-2, x+2, z+4, z+4, 220, 222, 'D')
    put(x, z+4, 221, 'M')
    for dz in range(8, 14):
        if number != 3 or dz != 10:
            put(x, z+dz, 219, 'C')


def compile_floor():
    hall(12, 79, True)
    hall(128, 195, False)
    display(15, True)
    display(192, False)
    box(-36, 36, 80, 127, 219, 247, 'W')
    box(-35, 35, 79, 128, 220, 246, '-')
    box(-35, 35, 79, 128, 219, 219, 'J')
    for x in range(-30, 31, 10):
        box(x, x, 80, 127, 246, 246, 'L')
    # Central dais, with the three housings visible together from the north.
    for y, top, w in ((220, 224, 6), (225, 232, 5), (233, 240, 3)):
        box(-w, w, 96-w, 96+w, y, top, 'U')
        box(-w, w, 96-w, 96+w, y+1, y+1, 'p')
    box(-3, 3, 93, 99, 240, 240, 'p')
    for side in (-1, 1):
        box(-3, 3, 96+side*3, 96+side*3, 235, 235, 'L')
        box(5*side, 5*side, 92, 100, 233, 233, 'p')
        box(5*side, 5*side, 101, 101, 225, 232, 'Q')
        box(4*side, 4*side, 102, 102, 225, 232, 'Q')
        put(4*side, 102, 231, 'L')
        box(6*side, 6*side, 92, 100, 225, 225, 'L')
    box(-3, 3, 101, 101, 232, 232, 'G')
    for i, (x, z) in enumerate(((-16,96), (0,112), (16,96)), 1):
        magi(x, z, i)
        for side in (-1, 1):
            box(x+6*side, x+6*side, z-7, z+8, 219, 219, 'p')
    # Preserve the existing transit hub and shaft spur elevations.
    box(36, 80, 27, 37, 239, 246, 'S')
    box(30, 80, 28, 36, 240, 245, '-')
    for x in range(36, 81, 4):
        box(x, x, 29, 35, 246, 246, 'L')
    deck(22, 36, 26, 38, 239)
    for i in range(8):
        deck(23, 27, 39+i, 39+i, 239-i, 'N')
    deck(23, 27, 47, 69, 231)
    for z in (70, 138):
        deck(-27, 27, z-2, z+2, 231)
    bridge(65, -1, True)
    bridge(143, 1, False)
    for side in (-1, 1):
        x = side*25
        deck(x-2, x+2, 70, 138, 231)
        for z in range(74, 137, 6):
            put(x, z, 231, 'L')
        a = side*30
        deck(min(x,a)-1, max(x,a)+1, 81, 85, 231)
        for i in range(12):
            deck(a-1, a+1, 86+i, 86+i, 231-i, 'N')
    box(36, 62, 148, 156, 231, 239, 'W')
    box(30, 61, 149, 155, 232, 238, '-')
    for x in range(36, 62, 5):
        put(x, 152, 239, 'L')
    deck(23, 27, 138, 154, 231)
    deck(23, 61, 150, 154, 231)
    for (x, z), y in walk.items():
        if abs(x) == 30 and z == 97 or x == 36 and 28 <= z <= 36:
            continue
        if any(walk.get((x+dx, z+dz), -1) < y-1 for dx, dz in ((1,0),(-1,0),(0,1),(0,-1))):
            put(x, z, y+1, 'B')
    box(61, 62, 150, 154, 232, 236, '-')
    # Inlaid identity bands. Stop outside each north door, clear of the vote lamps.
    for x, colour in ((-2, 'a'), (0, 'b'), (2, 'c')):
        box(x, x, 136, 143, 231, 231, colour)
        # Offset the middle band by one to preserve the aisle light and existing data cable.
        floor_x = x if x else 1
        box(floor_x, floor_x, 122, 136, 219, 219, colour)
    for side, colour in ((-1, 'a'), (1, 'c')):
        edge = side * 22
        box(min(edge, side*2), max(edge, side*2), 122, 122, 219, 219, colour)
        box(edge, edge, 87, 121, 219, 219, colour)
        box(min(edge, side*16), max(edge, side*16), 87, 87, 219, 219, colour)
    # BALTHASAR's route goes around its enclosure, not through its floor.
    box(1, 6, 121, 121, 219, 219, 'b')
    box(6, 6, 103, 120, 219, 219, 'b')
    box(0, 5, 103, 103, 219, 219, 'b')


def write_floor(name, data):
    x, z, height = data.shape
    chunks = data.reshape(x//16, 16, z//16, 16, height).transpose(0, 2, 1, 3, 4)
    dest = Path('src/main/resources/assets/123technology/structures/ross123b') / (name + '.bin.gz')
    dest.parent.mkdir(parents=True, exist_ok=True)
    dest.write_bytes(gzip.compress(name.upper().encode('ascii') + chunks.tobytes(), mtime=0))
    print(dest, dest.stat().st_size, 'bytes')


if __name__ == '__main__':
    import hangar
    import bay01
    compile_floor()
    assert np.count_nonzero(grid == ord('M')) == 3
    write_floor('cd01', grid)
    write_floor('cd02', hangar.compile_hangar())
    write_floor('link', bay01.link())
    write_floor('bay1', bay01.compile_bay())
