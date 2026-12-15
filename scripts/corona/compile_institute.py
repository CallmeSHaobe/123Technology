"""Slice the two approved Institute VII MCEdit files into one palette and 224 column-local patches.
Run with Python 3.11+ and the directory containing both schematic files. No world or GUI is used.
"""
import gzip
import math
import struct
import sys
from io import BytesIO
from pathlib import Path


def schematic(file):
    # The two files are MCEdit Alpha schematics produced by 第七研究所/kit.py.
    stream = BytesIO(gzip.decompress(file.read_bytes()))

    def number(fmt):
        return struct.unpack(">" + fmt, stream.read(struct.calcsize(">" + fmt)))[0]

    def string():
        return stream.read(number("H")).decode("utf8")

    def read(kind):
        if kind == 2:
            return number("h")
        if kind == 3:
            return number("i")
        if kind == 7:
            return stream.read(number("i"))
        if kind == 8:
            return string()
        if kind == 9:
            typ = number("B")
            return [read(typ) for _ in range(number("i"))]
        if kind == 10:
            result = {}
            while tag := number("B"):
                key = string()
                result[key] = read(tag)
            return result
        raise ValueError("Unsupported NBT tag", kind)

    if number("B") != 10 or string() != "Schematic":
        raise ValueError(file)
    data = read(10)
    if (data["Width"], data["Height"], data["Length"]) != (256, 101, 224):
        raise ValueError("Expected refined 256x101x224 project")
    if data["TileEntities"] or data["Entities"] or "AddBlocks" in data:
        raise ValueError("Only the static vanilla reference pair is supported")
    names = {i: name for name, i in data["SchematicaMapping"].items()}
    return data["Blocks"], data["Data"], names


def split_stairs(damaged):
    """Local coordinates from kit.py. The east staircase is rubble after the breach."""
    patch = {}
    for side in ((-1,) if damaged else (-1, 1)):
        def put(x, y, z, block, meta=0):
            index = ((y + 44) * 224 + z + 112) * 256 + 128 + side * x
            patch[index] = block, meta

        # Both runs in the drawing used z=53..55. Remove their treads, underpinnings
        # and outside stringers first, leaving the landings and nearby debris intact.
        for flight in range(4):
            for step in range(7):
                x = 20 - step if flight % 2 else 14 + step
                y = flight * 7 + step + 1
                for z in range(53, 57):
                    put(x, y, z, 0)
                if y > 1:
                    put(x, y - 1, 54, 0)
                    put(x, y - 1, 56, 0)
                put(x, y + 1, 56, 0)
        for x in range(14, 17):
            for y in (15, 28):
                put(x, y, 52, 0)  # bars through the inner flight

        # Outbound on the street side, inbound beside the drum. Vanilla stair
        # metadata 0/1 rises east/west. The mirrored soffit uses the opposite face.
        for flight in range(4):
            inbound = flight % 2
            direction = -1 if inbound else 1
            face = int(direction * side < 0)
            rail = 51 if inbound else 56
            for step in range(7):
                x = (20 if inbound else 14) + direction * step
                y = flight * 7 + step + 1
                for z in ((52, 53) if inbound else (54, 55)):
                    put(x, y, z, 109, face)
                    if step:
                        put(x, y - 1, z, 109, 5 - face)
                    elif flight:
                        put(x, y - 1, z, 43)
                put(x, y, rail, 159, 15)
                put(x, y + 1, rail, 101)
                put(x, y - 1, rail, 109, 5 - face)

        # Keep two free lanes at both turns. Move the pier toward the drum and
        # the landing lamps onto the railing. Open the two upper gallery doors.
        for y in range(1, 4):
            put(13, y, 54, 0)
        for y in range(1, 21):
            put(21, y, 51, 42)
            put(21, y, 52, 43 if y == 7 else 0)
        for y in (8, 22):
            put(21, y, 55, 0)
            put(21, y, 56, 89)
        for floor in (14, 28):
            for z in range(49, 54):
                for y in range(floor + 1, floor + 4):
                    put(13, y, z, 0)
        put(14, 31, 52, 0)  # eave above the last riser
        put(13, 28, 48, 109, 2)  # gallery at +27, upper landing at +28
    return patch


def compile_pair(source):
    a, am, an = schematic(source / "收容中.schematic")
    b, bm, bn = schematic(source / "事故后.schematic")
    mapping = {("minecraft:air", 0): 0}
    chunks = BytesIO()

    def write_chunk(slot):
        cz, cx = divmod(slot, 16)
        fixed, changes = [], []
        for x in range(16):
            for z in range(16):
                xx, zz = cx * 16 + x, cz * 16 + z
                for y in range(101):
                    i = (y * 224 + zz) * 256 + xx
                    if not a[i] and not b[i]:
                        continue
                    left = (an[a[i]], am[i])
                    right = (bn[b[i]], bm[i])
                    if (xx, y, zz) == (123, 47, 145):
                        left = ("123technology:corona_relay", 0)
                    u = mapping.setdefault(left, len(mapping))
                    v = mapping.setdefault(right, len(mapping))
                    addr = (x << 12) | (z << 8) | y
                    if u == v:
                        fixed.append((addr, u))
                    else:
                        # Containment failure spreads out from the well. Give the tick budget
                        # time to drain the last debris before the three minute endpoint.
                        distance = math.dist((xx, y, zz), (128, 48, 112))
                        scatter = (i * 2654435761 & 0xffffffff) / 2**32
                        tick = min(3480, int(900 + distance * 13 + scatter * 650))
                        changes.append((tick, addr, u, v))
        chunks.write(struct.pack(">HH", len(fixed), len(changes)))
        for addr, u in fixed:
            chunks.write(struct.pack(">HB", addr, u))
        for change in sorted(changes):
            chunks.write(struct.pack(">HHBB", *change))

    # Encode the exact original pair first. Already generated sites, including a
    # partially processed accident, keep their old coordinates and cursor order.
    for slot in range(224):
        write_chunk(slot)
    slots = set()
    a, am, b, bm = map(bytearray, (a, am, b, bm))
    for ids, meta, damaged in ((a, am, False), (b, bm, True)):
        for index, (block, value) in split_stairs(damaged).items():
            ids[index], meta[index] = block, value
            slots.add((index // 256 % 224 // 16) * 16 + index % 256 // 16)
    chunks.write(bytes([len(slots)]))
    for slot in sorted(slots):
        chunks.write(bytes([slot]))
        write_chunk(slot)

    result = BytesIO()
    result.write(b"VII2")
    result.write(struct.pack(">B", len(mapping)))
    for name, meta in mapping:
        encoded = name.encode("ascii")
        result.write(struct.pack(">H", len(encoded)) + encoded + bytes([meta]))
    result.write(chunks.getvalue())
    dst = Path(__file__).resolve().parents[2] / "src/main/resources/assets/123technology/corona"
    dst.mkdir(parents=True, exist_ok=True)
    (dst / "institute.bin.gz").write_bytes(gzip.compress(result.getvalue(), mtime=0))


if __name__ == "__main__":
    compile_pair(Path(sys.argv[1]))
