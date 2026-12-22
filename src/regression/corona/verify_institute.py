"""Read-only asset check. Optionally pass the directory containing the approved schematic pair."""
import gzip
import hashlib
import struct
import sys
from collections import Counter
from io import BytesIO
from pathlib import Path

from compile_institute import schematic, split_stairs

ROOT = Path(__file__).resolve().parents[2] / "main/resources/assets/123technology"
RELAY = ("123technology:corona_gate", 4)
CELLS = 256 * 224 * 101
CORE = (47 * 224 + 145) * 256 + 123
# The uncompressed VII1 file includes both the positions and the exact old per-chunk cursor order.
LEGACY = "d1c5d9dd6dceed22d92c04895624be603623403a1c25b27f4de9e7e9a62af4c0"


def check_stairs(grid, states, side):
    def cell(x, y, z):
        return states[grid[((y + 44) * 224 + z + 112) * 256 + 128 + side * x]]

    def walk(x, y, z, face=None):
        block, meta = cell(x, y, z)
        if face is None:
            assert block in ("minecraft:double_stone_slab", "minecraft:stained_hardened_clay",
                             "minecraft:wool", "minecraft:stonebrick"), (side, x, y, z, block)
        else:
            assert (block, meta) == ("minecraft:stone_brick_stairs", face), (side, x, y, z, block, meta)
        for h in range(y + 1, y + 4):
            assert cell(x, h, z) == ("minecraft:air", 0), (side, x, h, z, cell(x, h, z))

    # Follow the street approach and both lanes up to the top, including the switchbacks.
    for z in range(56, 62):
        walk(13, 0, z)
    for floor in (0, 14):
        for z in (54, 55):
            walk(13, floor, z)
            for i in range(7):
                walk(14 + i, floor + 1 + i, z, int(side < 0))
        for z in range(52, 56):
            walk(21, floor + 7, z)
        for z in (52, 53):
            for i in range(7):
                walk(20 - i, floor + 8 + i, z, int(side > 0))
        for z in range(45, 56):
            if floor == 14 and z <= 48:
                walk(13, 27 if z < 48 else 28, z, 2 if z == 48 else None)
            else:
                walk(13, floor + 14, z)


def check(source):
    raw = gzip.decompress((ROOT / "corona/institute.bin.gz").read_bytes())
    stream = BytesIO(raw)

    def read(fmt):
        return struct.unpack(">" + fmt, stream.read(struct.calcsize(">" + fmt)))

    assert stream.read(4) == b"VII2"
    states = []
    for _ in range(read("B")[0]):
        name = stream.read(read("H")[0]).decode("ascii")
        states.append((name, read("B")[0]))
    assert states[0] == ("minecraft:air", 0)
    assert all(state == RELAY or state[0].startswith("minecraft:") for state in states)
    assert all(0 <= meta < 16 for _, meta in states)
    before = bytearray(CELLS)
    after = bytearray(CELLS)

    def restore(part):
        ticks = []
        fixed, changed = read("HH")
        seen = set()
        last = 0
        for cell in range(fixed + changed):
            if cell < fixed:
                addr, a = read("HB")
                b = a
                assert a != 0
            else:
                time, packed = read("HI")
                addr, a, b = packed >> 16, packed >> 8 & 255, packed & 255
                assert 900 <= time <= 3480 and time >= last and a != b
                last = time
                ticks.append(time)
            assert a < len(states) and b < len(states)
            assert addr not in seen and addr & 255 < 101
            seen.add(addr)
            x = (part % 16) * 16 + (addr >> 12)
            z = (part // 16) * 16 + ((addr >> 8) & 15)
            index = ((addr & 255) * 224 + z) * 256 + x
            before[index], after[index] = a, b
        return ticks

    schedule = [restore(part) for part in range(224)]
    assert hashlib.sha256(b"VII1" + raw[4:stream.tell()]).hexdigest() == LEGACY
    assert sum(map(len, schedule)) == 92049
    assert read("B")[0] == 4
    for part in range(166, 170):
        assert read("B")[0] == part
        # A replacement is a complete part. Positions removed by the redesign become air.
        for y in range(101):
            for z in range(160, 176):
                i = (y * 224 + z) * 256 + part % 16 * 16
                before[i:i + 16] = after[i:i + 16] = bytes(16)
        schedule[part] = restore(part)
    assert stream.read() == b""
    times = Counter(tick for ticks in schedule for tick in ticks)
    for grid, side in ((before, -1), (before, 1), (after, -1)):
        check_stairs(grid, states, side)
    print("Legacy cursors preserved; 12 flights, both lanes, turns and gallery access verified")
    relay = states.index(RELAY)
    assert before.count(relay) == 1 and before[CORE] == relay
    assert after.count(relay) == 0 and after[CORE] == 0
    if source:
        for file, restored in [("收容中.schematic", before), ("事故后.schematic", after)]:
            ids, meta, names = schematic(source / file)
            ids, meta = bytearray(ids), bytearray(meta)
            for i, (block, value) in split_stairs(restored is after).items():
                ids[i], meta[i] = block, value
            by_name = {name: i for i, name in names.items()}
            by_name[RELAY[0]] = 57  # The schematic uses a diamond block as the relay marker.
            table = bytes(by_name.get(name, 255) for name, _ in states).ljust(256, b"\0")
            meta_table = bytes(0 if state == RELAY else state[1] for state in states).ljust(256, b"\0")
            assert restored.translate(table) == ids, file
            assert restored.translate(meta_table) == meta, file
            print(file, "verified", len(ids), "cells including metadata")
    queued = 0
    peak = 0
    for tick in range(3601):
        queued = max(0, queued + times[tick] - 128)
        peak = max(peak, queued)
    assert queued == 0
    print(len(states), "palette entries,", len(times), "active ticks,", sum(times.values()),
          "changes; peak backlog at ideal 128/tick:", peak)
    for group, names in [("blocks", ("gate", "active", "return_gate", "relay")), ("items", ("core", "locator"))]:
        for name in names:
            file = ROOT / "textures" / group / "corona" / (name + ".png")
            image = file.read_bytes()
            size = 16 if group == "blocks" else 32
            assert image[:8] == b"\x89PNG\r\n\x1a\n" and struct.unpack(">II", image[16:24]) == (size, size), file


if __name__ == "__main__":
    check(Path(sys.argv[1]) if len(sys.argv) > 1 else None)
