"""Shared south hangars. X is relative to the bay axis; Z and Y are absolute."""
import numpy as np

# Red inlay sampled from the supplied reference, as seen looking south.
EMBLEM = (
    '..............................#####.........................',
    '...........................######..###......................',
    '.........................###.#.......###....................',
    '........................#####.......#####...................',
    '.......................#.####......##...##..................',
    '......................###.##.......#.....##.................',
    '.....................####................###................',
    '....................######................###...............',
    '....................######.................##...............',
    '...................########......#.......#####..............',
    '...................########.......##...#######..............',
    '###..###.#######.##....##.##...###############.....####.##.#',
    '.##...#..##....#..######.#.....################............#',
    '.#.#..#..##.......###..#..#...#################.###.######.#',
    '.#.#..#..######...#.###...#...#################............#',
    '.#..#.#..##.......####.....#.##############.###............#',
    '.#..#.#..##.......##.##....#.##############.###.####.#####.#',
    '.#...##..##....#..##..##....##############...#.............#',
    '##...##..#######.###...##...#############...####.###.#####.#',
    '...................#............#.....###....#..............',
    '....................#.......#####.....###...................',
    '..........................########...#####..................',
    '........................##########...#####..................',
    '.......................############.#######.................',
    '.......................############.######..................',
    '........................#####....##.#####...................',
    '.........................##....#######......................',
    '...........................#..##.#####......................',
    '...............................#.##.........................',
    '................................#...........................',
    '................................#...........................',
    '................................##..........................',
    '................................##..........................',
    '.................................#..........................',
)
DIGITS = ('75557', '26227', '71747')
COLORS = 'ycm'


def painter(data, origin):
    x0, z0, y0 = origin

    def box(x, X, z, Z, y, Y, key):
        assert x0 <= x <= X < x0+data.shape[0], (x, X)
        assert z0 <= z <= Z < z0+data.shape[1], (z, Z)
        assert y0 <= y <= Y < y0+data.shape[2], (y, Y)
        data[x-x0:X-x0+1, z-z0:Z-z0+1, y-y0:Y-y0+1] = ord(key)
    return box


def number(box, x, z, y, scale, index=None):
    # Shared panels encode one visibility bit per bay. Corridor signs are fixed.
    for row in range(5):
        for col in range(7):
            mask = 0
            for i, digit in enumerate(DIGITS):
                bits = (int(DIGITS[0][row]) << 4) | int(digit[row])
                if bits & (64 >> col):
                    mask |= 1 << i
            key = str(mask) if index is None else (COLORS[index] if mask & (1 << index) else 'k')
            a, b = x+(3-col)*scale, y+(4-row)*scale
            box(a, a+scale-1, z, z, b, b+scale-1, key)


def link():
    data = np.zeros((384, 16, 56), dtype=np.uint8)
    box = painter(data, (-192, 192, 131))
    for y in (132, 180):
        box(-177, 177, 195, 205, y-1, y+6, 'W')
        box(-176, 176, 196, 204, y, y+5, '-')
        box(-176, 176, 196, 204, y-1, y-1, 'P')
        box(156, 164, 192, 195, y-1, y+6, 'W')
        box(157, 163, 192, 195, y, y+5, '-')
        box(159, 161, 192, 200, y-1, y-1, 'J')
        box(-160, 0, 200, 200, y-1, y-1, 'y')
        box(0, 160, 200, 200, y-1, y-1, 'p')
        for index, x in enumerate((-160, 0, 160)):
            box(x-3, x+3, 205, 207, y-1, y+4, 'U')
            box(x-2, x+2, 205, 207, y, y+3, '-')
            box(x-1, x+1, 200, 207, y-1, y-1, COLORS[index])
            for dx in (-8, 8):
                number(box, x+dx, 205, y+1, 1, index)
        for x in range(-168, 169, 8):
            box(x, x, 198, 202, y+6, y+6, 'L')
            for z in (196, 204):
                if (z == 196 and x == 160) or (z == 204 and abs(x-round(x/160)*160) <= 8):
                    continue
                box(x, x, z, z, y, y+5, 'A')
                box(x, x, z, z, y+1, y+1, 'L')
        for x in range(-152, 155, 16):
            for i in range(-2, 3):
                box(x+abs(i), x+abs(i), 200+i, 200+i, y-1, y-1, 'L')
    return data


def gallery(flank):
    for floor in range(131, 180, 8):
        flank(54, 61, 211, 392, floor, floor, 'P')
        # Match NervMachineSite.hangar. Leave the inner walkway and both faces clear.
        offset = 16 * (((floor - 131) // 8) % 4)
        for z in (238 + offset, 318 + offset):
            flank(58, 60, z, z, floor+1, floor+1, 'u')
            flank(58, 60, z+1, z+1, floor, floor, 'y')
        flank(54, 54, 211, 392, floor-1, floor-1, 'p')
        flank(54, 54, 211, 392, floor+1, floor+1, 'B')
        flank(54, 61, 211, 211, floor+1, floor+1, 'B')
        flank(54, 61, 392, 392, floor+1, floor+1, 'B')
        for z in range(212, 391, 8):
            flank(54, 54, z, z+2, floor, floor, 'L')
            flank(60, 60, z, z, floor, floor, 'L')
        # Parallel flights share a footprint. Return to the next flight via the gallery.
        for start, edge in ((238, 238), (251, 255)):
            if (floor == 131 and start == 251) or (floor == 179 and start == 238):
                continue
            flank(49, 54, start, start+4, floor, floor, 'P')
            flank(54, 54, start, start+4, floor+1, floor+1, '-')
            flank(49, 49, start, start+4, floor+1, floor+1, 'B')
            flank(49, 54, edge, edge, floor+1, floor+1, 'B')
        if floor == 179:
            continue
        for i in range(8):
            z = 243+i
            flank(50, 52, z, z, floor+i, floor+i, 'T')
            for a in (49, 53):
                flank(a, a, z, z, floor+i, floor+i+1, 'B')


def shoulder(flank):
    # Outboard spine, two telescoping stages and a segmented inner pad.
    for z in (288, 326):
        flank(46, 53, z, z+9, 128, 193, 'A')
        flank(46, 47, z, z+9, 128, 193, 'P')
        flank(45, 45, z+2, z+7, 155, 189, 'E')
        for y in range(132, 193, 8):
            flank(46, 53, z, z+9, y, y+1, 'H')
            flank(46, 53, z, z+9, y+2, y+2, 'L')
    for y in (130, 144, 158):
        flank(41, 53, 291, 332, y, y+7, 'D')
        for z in (292, 315):
            flank(38, 48, z, z+16, y+1, y+6, 'P')
            flank(35, 39, z+2, z+14, y+2, y+5, 'U')
            flank(39, 41, z, z+16, y+1, y+6, 'H')
        flank(32, 35, 295, 328, y, y+7, 'A')
        flank(32, 32, 297, 326, y+1, y+6, 'E')
        flank(32, 35, 294, 294, y, y+7, 'p')
        flank(32, 35, 293, 293, y+2, y+3, 'L')
    flank(33, 35, 299, 324, 128, 165, 'D')
    for z in (297, 325):
        flank(33, 34, z, z+1, 166, 192, 'B')
        flank(33, 50, z, z+1, 192, 194, 'P')


def overhead(box):
    for side in (-1, 1):
        for i in range(53):
            z, y = 340+i, 156+round(i*34/52)
            x = side*34
            box(x-2, x+2, z, z, y, y+4, 'P')
            box(x-1, x+1, z, z, y, y, 'L' if i%6 < 2 else 'U')
            if i%8 == 0:
                box(x-3, x+3, z, z+1, y+4, y+5, 'H')
                box(x, x, z, z, y+6, 204, 'A')
    for z in range(224, 396, 16):
        box(-61, 60, z, z+2, 198, 205, 'A')
        box(-61, 60, z, z+2, 197, 198, 'P')
        for x in range(-52, 53, 16):
            box(x, x+6, z, z+1, 196, 196, 'L')
    box(-52, 51, 268, 274, 188, 193, 'A')
    box(-52, 51, 267, 267, 189, 190, 'H')
    # Park the spreader on the north overhang, clear of the east access tube.
    box(32, 48, 262, 274, 186, 194, 'D')
    for x in (34, 46):
        box(x, x, 263, 264, 178, 185, 'B')
    box(33, 47, 262, 265, 176, 178, 'H')


def observation(box):
    # Enclosed, level crossing between the two seventh-floor galleries.
    box(-55, 54, 268, 274, 179, 185, 'P')
    box(-55, 54, 269, 273, 180, 184, '-')
    for z in (268, 274):
        box(-55, 54, z, z, 180, 183, 'i')
        box(-55, 54, z, z, 179, 179, 'p')
        for x in (-55, -47, -39, -31, -23, 23, 31, 39, 47, 54):
            box(x, x, z, z, 179, 187, 'A')
            box(x, x, z, z, 178, 178, 'L')
            box(x, x, 270, 272, 185, 185, 'L')
    # Keep the central sightlines clear both down to the bridge and across the pool.
    box(-13, 13, 264, 278, 179, 187, 'U')
    box(-12, 12, 265, 277, 180, 186, '-')
    box(-13, 13, 269, 273, 180, 184, '-')
    box(-13, 13, 269, 273, 179, 179, 'J')
    for z, inward in ((264, 1), (278, -1)):
        box(-12, 12, z, z, 180, 185, 'i')
        box(-13, 13, z, z, 186, 186, 'A')
        box(-13, 13, z, z, 178, 178, 'p')
        box(-5, 5, z, z, 178, 178, '-')
        box(-5, 5, min(z, z+2*inward), max(z, z+2*inward), 179, 179, 'i')
        for x in (-13, -7, 7, 13):
            box(x, x, z, z, 178, 187, 'A')
            box(x, x, z, z, 179, 179, 'L')
        for x in (-10, 10):
            box(x-1, x+1, z+2*inward, z+2*inward, 180, 180, 'I')
            box(x-1, x+1, z+2*inward, z+2*inward, 181, 181, 'G')
    # One replaceable base, leaving the glass readout and both adjacent consoles intact.
    box(10, 10, 266, 266, 180, 180, 'u')
    for x in (-12, -6, 6, 12):
        box(x, x, 265, 277, 187, 187, 'L')
    for x in (-13, 13):
        for z in (266, 275):
            box(x, x, z, z+1, 178, 190, 'A')
            box(x, x, z, z+1, 185, 186, 'H')


def entrance(box):
    for y in (132, 180):
        box(-60, 59, 214, 222, y-1, y-1, 'P')
        for z in (214, 222):
            box(-55, 54, z, z, y, y, 'B')
        for x in range(-52, 53, 8):
            box(x, x, 218, 218, y-1, y-1, 'L')
        for x in (-55, 54):
            box(x, x, 215, 221, y, y, '-')
        box(-2, 2, 208, 214, y, y+3, '-')
        box(-2, 2, 208, 214, y-1, y-1, 'J')
    # Follow the bay colour out around either side, then turn in under the beam.
    box(-58, 57, 218, 218, 179, 179, 'p')
    box(-58, 57, 271, 271, 179, 179, 'p')
    for x in (-58, 57):
        box(x, x, 218, 271, 179, 179, 'p')
        for z in range(222, 271, 8):
            box(x, x, z, z, 179, 179, 'L')
    box(-3, 3, 208, 213, 131, 136, 'U')
    box(-2, 2, 208, 213, 132, 135, '-')
    box(-2, 2, 211, 211, 136, 136, 'L')
    box(-3, 3, 222, 251, 131, 131, 'P')
    # Keep the waterline visible from the setback quarantine window.
    box(-1, 1, 246, 251, 131, 131, 'i')
    box(-2, 2, 222, 222, 132, 132, '-')
    for x in (-3, 3):
        box(x, x, 222, 251, 132, 132, 'B')
        box(x, x, 222, 251, 130, 130, 'p')
        for z in range(223, 251, 5):
            box(x, x, z, z, 131, 131, 'L')
    box(-2, 2, 251, 251, 132, 133, 'i')
    # Only the sealed bay has a glazed bulkhead at the bridge threshold.
    box(-3, 3, 223, 223, 132, 136, '!')
    box(-2, 2, 223, 223, 132, 135, '?')
    box(-3, -3, 223, 223, 132, 132, 'B')
    box(3, 3, 223, 223, 132, 132, 'B')


def gate(box):
    box(-33, 32, 389, 397, 128, 187, 'U')
    for row, line in enumerate(EMBLEM):
        assert len(line) == 60
        for col, bit in enumerate(line):
            if bit == '#':
                box(29-col, 29-col, 389, 389, 169-row, 169-row, 'm')
    for y in (129, 174, 184):
        box(-33, 32, 388, 388, y, y+1, 'P')
        for x in range(-30, 31, 8):
            box(x, x+3, 388, 388, y, y, 'L')
    for x in (-43, 42):
        box(x-9, x+9, 390, 397, 128, 187, 'A')
        box(x-8, x+8, 388, 389, 137, 150, 'k')
        number(box, x-1, 388, 139, 2)
        for y in range(154, 185, 6):
            box(x-7, x+7, 389, 389, y, y+1, 'P')
        # Lake transport chevrons on 02 only, below the number panels.
        for dx in range(-5, 6):
            box(x+dx, x+dx, 389, 389, 134-abs(dx), 135-abs(dx), '>')


def service_equipment(flank):
    # Each pair of keys is visible in only one bay. Use only previously empty space.
    # 00: capped isolation lines on either side of the sealed bridge.
    flank(6, 53, 225, 225, 134, 134, 'h')
    flank(53, 53, 225, 225, 131, 133, 'h')
    flank(6, 7, 224, 226, 133, 135, 'j')
    flank(12, 14, 224, 226, 133, 135, 'h')
    flank(13, 13, 225, 225, 136, 137, 'h')
    flank(12, 14, 225, 225, 138, 138, 'j')
    # 01: two returns from each shoulder manifold and a hanging, unplugged coupling.
    flank(39, 46, 285, 287, 150, 156, 'n')
    for x in (41, 44):
        flank(x, x, 284, 284, 147, 160, 'q')
        for y in (147, 160):
            flank(x, x, 285, 287, y, y, 'q')
    flank(35, 38, 286, 286, 152, 152, 'n')
    flank(35, 35, 286, 286, 146, 151, 'n')
    flank(34, 36, 285, 287, 144, 145, 'q')
    # 02: rail brake, winch and broken line running up towards the closed transport gate.
    flank(37, 42, 340, 344, 156, 161, 's')
    flank(38, 41, 339, 339, 157, 160, 'v')
    flank(37, 43, 359, 363, 168, 174, 's')
    flank(38, 42, 358, 358, 169, 173, 'v')
    for i in range(5, 49):
        if i not in (33, 34, 35):
            y = 158 + round(i*34/52)
            flank(40, 40, 340+i, 340+i, y, y+1, 's')


def compile_bay():
    data = np.zeros((128, 192, 144), dtype=np.uint8)
    box = painter(data, (-64, 208, 64))
    box(-64, 63, 208, 399, 64, 67, 'S')
    box(-64, 63, 208, 399, 127, 207, 'W')
    box(-62, 61, 210, 397, 128, 205, '-')
    box(-50, 49, 230, 377, 68, 127, 'D')
    box(-48, 47, 232, 375, 68, 127, 'w')
    for side in (-1, 1):
        def flank(a, b, z, Z, y, Y, key):
            lo, hi = (a, b) if side==1 else (-b-1, -a-1)
            box(lo, hi, z, Z, y, Y, key)

        for z in range(215, 394, 16):
            flank(60, 61, z, z+2, 128, 205, 'A')
            flank(60, 60, z+1, z+1, 128, 193, 'L')
            if 232 <= z+1 <= 375:
                flank(48, 48, z+1, z+1, 68, 127, 'L')
        flank(48, 49, 230, 377, 127, 127, 'H')
        flank(48, 52, 211, 396, 191, 194, 'P')
        gallery(flank)
        shoulder(flank)
        service_equipment(flank)
        flank(33, 35, 388, 397, 128, 189, 'A')
        for y in range(129, 190, 8):
            if not 137 <= y <= 150:
                flank(34, 35, 387, 387, y, y+3, 'L')
    gate(box)
    overhead(box)
    observation(box)
    entrance(box)
    assert np.count_nonzero(data == ord('u')) == 1 + 2 * 7 * 2 * 3
    return data
