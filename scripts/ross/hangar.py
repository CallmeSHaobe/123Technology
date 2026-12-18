"""CD-02 and the upper shaft. Coordinates here are absolute, endpoints inclusive."""
import numpy as np

grid = np.zeros((128, 80, 110), dtype=np.uint8)
LEVELS = (232, 196, 180, 132)


def box(x, X, z, Z, y, Y, key):
    assert -176 <= x <= X <= -49 and 112 <= z <= Z <= 191 and 130 <= y <= Y <= 239
    grid[x+176:X+177, z-112:Z-111, y-130:Y-129] = ord(key)


def corridor(left, right, feet):
    box(left, right, 147, 157, feet-1, feet+7, 'W')
    box(left, right, 148, 156, feet, feet+6, '-')
    box(left, right, 148, 156, feet-1, feet-1, 'P')
    for z in (149, 155):
        box(left, right, z, z, feet-1, feet-1, 'Q')
    for x in range(left+2, right-1, 7):
        box(x, x, 150, 154, feet+7, feet+7, 'L')


def shaft():
    # The core stops at the lowest commissioned landing, with no open drop below.
    for dx in range(-32, 33):
        for dz in range(-32, 33):
            r2 = dx*dx+dz*dz
            if r2 > 32**2:
                continue
            x, z = -96+dx, 152+dz
            box(x, x, z, z, 130, 239, 'W')
            if r2 >= 31**2:
                if min(abs(dx), abs(dz)) in (10, 11):
                    box(x, x, z, z, 132, 238, 'L')
                continue
            box(x, x, z, z, 132, 238, '-')
            if r2 < 23**2:
                continue
            for y in LEVELS:
                box(x, x, z, z, y-1, y-1, 'H' if r2 < 26**2 else 'P')
                if r2 < 25**2:
                    box(x, x, z, z, y, y+1, 'B')
    for side in (-1, 1):
        a, b = -96+35*side, -96+41*side
        lo, hi = sorted((a, b))
        for high, low in zip(LEVELS, LEVELS[1:]):
            n = (high-low)//2
            mid = high-n
            # Enclosed opposing flights. Both ends open onto the same side of the ring.
            for i in range(n):
                for x, z, y, step in ((a,145-i,high-1-i,'T'), (b,146-n+i,mid-1-i,'N')):
                    box(x-2, x+2, z, z, y, y+5, 'W')
                    box(x-1, x+1, z, z, y, y, step)
                    box(x-1, x+1, z, z, y+1, y+4, '-')
                    if i % 5 == 0:
                        box(x, x, z, z, y+5, y+5, 'L')
            box(lo-1, hi+1, 142-n, 145-n, mid-1, mid+5, 'P')
            box(lo-1, hi+1, 142-n, 145-n, mid, mid+4, '-')
            box(lo, hi, 143-n, 143-n, mid+5, mid+5, 'L')
        for y in LEVELS:
            ends = sorted((-96+30*side, -96+44*side))
            corridor(*ends, y)
            for x in (a, b):
                if x == a and y == 132 or x == b and y == 232:
                    box(x-1, x+1, 147, 147, y, y+3, 'H')
                    continue
                box(x-1, x+1, 146, 147, y-1, y-1, 'P')
                box(x-1, x+1, 146, 147, y, y+4, '-')
    corridor(-161, -141, 232)
    for y in (132, 180):
        # Open only the outer wall of the south landing. Preserve the inner railing.
        box(-100, -92, 182, 191, y-1, y+6, 'W')
        box(-99, -93, 182, 191, y, y+5, '-')
        box(-99, -93, 182, 191, y-1, y-1, 'P')
        box(-98, -94, 186, 186, y+6, y+6, 'L')
        box(-97, -95, 182, 191, y-1, y-1, 'J')


def compile_hangar():
    shaft()
    return grid
