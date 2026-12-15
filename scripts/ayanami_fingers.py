"""Fit the V7 relaxed hands to the legacy OBJ elbow hinges, without a second texture or renderer."""
import gzip
import struct


def fit(points, right):
    # Match the old elbow ring at its hinge, gradually fitting the V7 forearm
    # to the original palm socket. Keep the sculpted curl below the knuckles.
    sign = 1 if right else -1
    result = []
    for x, y, z in points:
        t = max(0., min(1., (1.19554 - y) / .355))
        x = sign * x - .0301 - .0239 * t
        z += -.0006 + .039 * t
        # Broaden the metacarpals at the grip without inflating the fingertips.
        fullness = max(0., 1 - abs(y - .835) / .042)
        x += .35 * fullness * (x - .269)
        if y > 1.16:
            x = .20528 + (x - .20528) * 1.2
            z = .0179 + (z - .0179) * 1.2
            y = 1.196066844
        result.append((sign * x, y, z))
    return result


def relaxed_hands(cache):
    # The first frame of turn_to_sound is an open, relaxed pose. Its positions are
    # absolute (the delta predictor is reset per clip), in the same axes as Forge.
    with gzip.open(cache, 'rb') as stream:
        def read(fmt):
            return struct.unpack('>' + fmt, stream.read(struct.calcsize('>' + fmt)))

        def label():
            return stream.read(read('H')[0]).decode('ascii')

        magic, parts, clips = read('4sBB')
        if magic != b'AQ01':
            raise ValueError('Unsupported Quiet cache, re-export the Blender studies')
        count = 0
        hands = {}
        for _ in range(parts):
            name = label()
            size, triangles = read('HH')
            raw = stream.read(triangles * 30)
            if name.endswith('_forearm'):
                if size != 392 or triangles != 740:
                    raise ValueError('The V7 wrist topology changed')
                corners = [(i - count, u, 1 - v) for i, u, v in struct.iter_unpack('>Hff', raw)]
                hands[name] = (count, corners)
            count += size
        for _ in range(clips):
            action = label()
            ticks, = read('H')
            if action == 'turn_to_sound':
                stream.read(18 * 4)
                points = [tuple(a / 16384 for a in p) for p in struct.iter_unpack('>hhh', stream.read(count * 6))]
                return {name: (points[start:start + 392], corners) for name, (start, corners) in hands.items()}
            stream.seek((18 * 4 + count * 6) * ticks, 1)
    raise ValueError('Missing relaxed hand pose')
