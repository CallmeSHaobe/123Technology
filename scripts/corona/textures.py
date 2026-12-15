"""Draw the Corona Gate family in a 32px grid. Only standard library is needed."""
import math
import struct
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/123technology/textures"
N = 32
DARK = "101520"
STEEL = "39536B"
LIGHT = "7795AC"
RIM = "B7CCCF"
GOLD = "DA7925"
AMBER = "FFBF47"
WHITE = "FFFAC7"
CYAN = "5DEBDE"


def frame(x, y):
    m = max(abs(x), abs(y))
    n = min(abs(x), abs(y))
    if m > 15:
        return DARK
    if m > 14 or m + n > 22:
        if m - n < 3 and 11 < n < 13:
            return GOLD
        if m + n < 23 or n < 2:
            return DARK
        return LIGHT if x + y < 0 else STEEL
    if n < 1:
        return GOLD if m < 13 else DARK
    return "192535" if (x + y) % 4 else "1F3044"


def pixel(name, x, y):
    d = math.hypot(x, y)
    a = math.atan2(y, x)
    v = abs(math.sin(a * 4))
    if name == "core":
        u, w = abs(x), abs(y)
        if u + w > 15 or u > 10:
            return None
        if u + w > 13 or u > 8:
            return DARK
        if u + w > 11 or u > 7:
            return RIM if x < 0 else STEEL
        if u + w > 9:
            return GOLD
        if u + w > 7:
            return DARK
        return WHITE if u + w < 4 else AMBER if x < y else GOLD
    if name == "locator":
        if y < -10 and abs(x) < 4:
            return RIM if abs(x) > 2 else STEEL
        if d > 14:
            return None
        if d > 13:
            return DARK
        if d > 11:
            return RIM if y < 0 else STEEL
        if d > 10:
            return GOLD
        if d < 2:
            return WHITE
        if abs(x + y * .45) + abs(y) / 3 < 3:
            return AMBER if y < 0 else LIGHT
        if d > 8 and abs(math.sin(8 * a)) < .38:
            return CYAN
        return "245361" if d < 7 else DARK
    active = name != "gate"
    cold = name == "return_gate"
    glow = CYAN if cold else AMBER
    band = "209FA8" if cold else GOLD
    if d > 12:
        return frame(x, y)
    if d > 11:
        return DARK
    if d > 8:
        if v < .22:
            return WHITE if active else GOLD
        if d > 10:
            return RIM if y < 0 else LIGHT
        if d > 9:
            return band if active else STEEL
        return glow if active else LIGHT
    if name == "relay":
        r = abs(x) + abs(y) * .65
        if r < 2:
            return WHITE
        if r < 4:
            return AMBER
        if r < 5:
            return GOLD
        return DARK
    if d > 7:
        return DARK
    if not active:
        return STEEL if abs(d - 5) < .55 else "182030"
    if cold and (abs(abs(x) - y - 2) < 1.25 or abs(x) < 1 and y > -2):
        return WHITE
    if cold:
        return "10516A"
    if d < 2.5:
        return WHITE
    if d < 4:
        return glow
    return band if abs(math.sin(3 * a + d)) < .42 else "52233B"


def chunk(kind, raw):
    return struct.pack(">I", len(raw)) + kind + raw + struct.pack(">I", zlib.crc32(kind + raw))


for group, names in [("blocks", ("gate", "active", "return_gate", "relay")), ("items", ("core", "locator"))]:
    folder = ROOT / group / "corona"
    folder.mkdir(parents=True, exist_ok=True)
    for name in names:
        rows = bytearray()
        for y in range(N):
            rows.append(0)
            for x in range(N):
                value = pixel(name, x - 15.5, y - 15.5)
                rows.extend(bytes.fromhex(value + "FF") if value else bytes(4))
        data = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", N, N, 8, 6, 0, 0, 0))
        data += chunk(b"IDAT", zlib.compress(rows, 9)) + chunk(b"IEND", b"")
        (folder / (name + ".png")).write_bytes(data)
