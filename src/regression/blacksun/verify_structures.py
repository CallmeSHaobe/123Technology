"""Read-only Black Sun resource checks. Add --workspace PATH to compare against all eight GTStructure projects."""

import argparse
from collections import deque
from dataclasses import dataclass
import gzip
import hashlib
import itertools
import json
from pathlib import Path
import struct


ASSETS = Path(__file__).resolve().parents[2] / "main/resources/assets/123technology"
SHAPES = ASSETS / "structures/ote/blacksun"
PROJECTS = (
    "恒星深层物质虹吸阵列/日冕升级样机-等离子导管/三塔精修",
    "超稳定反物质增殖阵列/开式四极金色导光板",
    "奇点收束式拉格朗日湮灭核心/三臂镂空",
    "真空极化再生器/阶梯冷凝机组精修",
)
# Palette IDs are local to GTStructure, not Minecraft block metadata.
PALETTE = dict(zip("ABCDEFGHIJKLMNOPQRSTUVWX", (1, 2, 4, 6, 17, 18, 19, 20, 21, 31, 32,
                                               33, 34, 35, 36, 38, 41, 42, 43, 45, 47, 48, 49, 50)))
# Heliocast is new to the runtime structure and has no ID in the original projects.
HELIOCAST = "gt.foundrycasings:7"
PALETTE.update(E=19, G=HELIOCAST, a=19, b=21, c=31)
CONTROLLERS = ((0, 3, 10, 30), (0, 5, 41, 37), (0, 5, 48, 44), (0, 6, 6, 46))
LOCKERS = {(x + dx, 11, z) for x, z in ((-30, -19), (39, -6), (-29, 31)) for dx in (-4, 0, 4)}
VALVES = {(x, 9, 36) for x in (19, 22, 25)}


@dataclass(frozen=True)
class Shape:
    kind: int
    name: str
    size: tuple
    quantity: int
    revision: int

    @property
    def project(self):
        tier = "" if self.kind == 1 else self.name[-3:]
        return Path(PROJECTS[self.kind]) / tier


SHAPE_LIST = (
    Shape(0, "SiphonUMV", (21, 41, 21), 3825, 26),
    Shape(0, "SiphonUXV", (53, 41, 21), 7395, 27),
    Shape(1, "Breeder", (67, 92, 75), 42263, 6),
    Shape(2, "AnnihilatorUMV", (115, 59, 97), 36877, 4),
    Shape(2, "AnnihilatorUXV", (115, 59, 97), 39688, 5),
    Shape(2, "AnnihilatorMAX", (115, 59, 97), 42645, 21),
    Shape(3, "RegeneratorUMV", (65, 41, 23), 6865, 450),
    Shape(3, "RegeneratorUXV", (65, 41, 23), 6865, 3),
)


def require(ok, message):
    if not ok:
        raise ValueError(message)


def expected_panel(kind):
    _, cy, z, _ = CONTROLLERS[kind]
    half = (2, 1, 2, 1)[kind]
    top = cy if kind in (0, 2) else cy + 1
    panel = {}
    for x in range(-half, half + 1):
        for y in range(cy - 1, top + 1):
            if x or y != cy:
                panel[x, y, z] = "abcc"[kind]
    return panel


def read_shape(spec, grids):
    name = spec.name
    cx, cy, cz, controller = CONTROLLERS[spec.kind]
    if name == "RegeneratorUXV":
        grid = dict(grids["RegeneratorUMV"])
        (core,) = [pos for pos, value in grid.items() if value == PALETTE["U"]]
        grid[core] = PALETTE["V"]
        return grid
    shape = json.loads(gzip.decompress((SHAPES / (name + ".shape.gz")).read_bytes()))
    require(shape and all(shape) and all(row == row.rstrip() for layer in shape for row in layer), name + " padding")
    occupied = {(a, b, c): symbol for c, layer in enumerate(shape) for b, row in enumerate(layer)
                for a, symbol in enumerate(row) if symbol != " "}
    (a0, b0, c0), = [pos for pos, symbol in occupied.items() if symbol == "~"]
    grid, panel = {}, {}
    for (a, b, c), symbol in occupied.items():
        pos = (cx + a - a0, cy + b0 - b, cz + c0 - c)
        grid[pos] = controller if symbol == "~" else PALETTE[symbol]
        if symbol.islower():
            panel[pos] = symbol
    parent = {"SiphonUXV": "SiphonUMV", "AnnihilatorUXV": "AnnihilatorUMV",
              "AnnihilatorMAX": "AnnihilatorUXV"}.get(name)
    if parent:
        require(not panel, name + " duplicated ports")
        base = grids[parent]
        require(grid.keys() & base.keys() == {(cx, cy, cz)}, name + " overrides base")
        grid.update(base)
    else:
        require(panel == expected_panel(spec.kind), f"{name} panel {panel}")
    require(len(grid) == spec.quantity, f"{name} size {len(grid)}")
    require(tuple(max(axis)-min(axis)+1 for axis in zip(*grid)) == spec.size, name + " wrong extents")
    require(min(y for _, y, _ in grid) == 0, name + " wrong origin")
    # Check the combined blueprint so MAX must retain every UXV locker.
    for symbol, expected in (("W", LOCKERS if name in ("AnnihilatorUXV", "AnnihilatorMAX") else set()),
                             ("X", VALVES if name == "AnnihilatorMAX" else set())):
        actual = {pos for pos, value in grid.items() if value == PALETTE[symbol]}
        require(actual == expected, f"{name} incorrect {symbol} positions: {actual ^ expected}")
    if spec.kind == 0:
        counts = tuple(list(grid.values()).count(m) for m in (17, 19, HELIOCAST))
        require(counts == ((0, 226, 0) if parent is None else (0, 364, 8)), f"{name} casings {counts}")
    if spec.kind == 2:
        require(all(grid.get((x, y, 48)) == PALETTE["J"] for y in (3, 6) for x in (-1, 0, 1)),
                name + " incorrect fixed casings above or below the ports")
    if spec.kind == 3:
        require(all(grid.get((x, y, 6)) == PALETTE["J"] for x in (-2, 2) for y in (5, 6, 7)),
                name + " incorrect fixed casings beside the ports")
    print(f"{name:17}  {len(grid):5} cells  {len(expected_panel(spec.kind))} ports  origin {(a0, b0, c0)}")
    return grid


def read_project(spec, workspace):
    directory = workspace / spec.project
    project = json.loads((directory / "project.json").read_text(encoding="utf-8-sig"))
    require(project["revision"] == spec.revision, f"{directory} revision changed")
    grid = {}
    for layer in project["layers"]:
        for edit in layer["edits"]:
            if "grid" in edit:
                sha = edit["grid"]
                compressed = (directory / "layers" / (sha + ".layer.gz")).read_bytes()
                require(hashlib.sha256(compressed).hexdigest() == sha, f"{directory} corrupt layer")
                records = struct.iter_unpack(">iiii", gzip.decompress(compressed)[12:])
            else:
                ranges = [range(a, b + 1) for a, b in zip(edit["min"], edit["max"])]
                records = ((*pos, edit["material"]) for pos in itertools.product(*ranges))
            for x, y, z, material in records:
                if material:
                    grid[x, y, z] = material
                else:
                    grid.pop((x, y, z), None)
    # The refitted annihilator and regenerator have the same manual layer across tiers.
    # Compare each project directly, without copying changes between tiers during the check.
    if spec.kind == 0:
        grid = {p: {17: 19, 19: HELIOCAST}.get(m, m) for p, m in grid.items()}
    return grid


def enclosed(old, added):
    # One cell of padding around the old bounding box. Six-neighbour reachability, not player collision.
    limits = [(min(axis) - 1, max(axis) + 1) for axis in zip(*old)]
    (x0, x1), (y0, y1), (z0, z1) = limits
    width = x1 - x0 + 1
    stride = width * (y1 - y0 + 1)
    cells = bytearray(stride * (z1 - z0 + 1))

    def index(x, y, z):
        return x - x0 + (y - y0) * width + (z - z0) * stride

    for p in old:
        cells[index(*p)] = 1
    # Row and plane wrap only join points in the padding, already mutually reachable.
    queue = deque([0])
    cells[0] = 2
    offsets = (1, -1, width, -width, stride, -stride)
    while queue:
        cur = queue.popleft()
        for delta in offsets:
            other = cur + delta
            if 0 <= other < len(cells) and cells[other] == 0:
                cells[other] = 2
                queue.append(other)
    return sum(cells[index(x, y, z)] == 0 for x, y, z in added
               if x0 <= x <= x1 and y0 <= y <= y1 and z0 <= z <= z1)


def check_upgrades(grids):
    for old_name, new_name, count, sealed in (
        ("SiphonUMV", "SiphonUXV", 3570, 0),
        ("AnnihilatorUMV", "AnnihilatorUXV", 2811, 56),
        ("AnnihilatorUXV", "AnnihilatorMAX", 2957, 244),
    ):
        old, new = grids[old_name], grids[new_name]
        require(old.items() <= new.items(), new_name + " removed or changed old cells")
        added = new.keys() - old.keys()
        require(len(added) == count, new_name + " incorrect upgrade size")
        require(enclosed(old, added) == sealed, new_name + " incorrect sealed count")
        print(f"{old_name} -> {new_name}  +{count}  enclosed {sealed}")
    before, after = grids["RegeneratorUMV"], grids["RegeneratorUXV"]
    require(before.items() - after.items() == {((0, 20, 4), 47)}, "wrong UMV core")
    require(after.items() - before.items() == {((0, 20, 4), 48)}, "wrong UXV core")
    print("RegeneratorUMV -> RegeneratorUXV  swapped one core at (0, 20, 4)")


def check_hints():
    machines = (("sdmsa", 5, 5, 3), ("saba", 6, 8, 4), ("sclac", 4, 8, 0), ("vpr", 4, 3, 0))
    prefixes = tuple(f"ote.{group}.{code}" for code, *_ in machines for group in ("tn", "tm", "cm"))
    for language in ("en_US", "zh_CN"):
        keys = set()
        for line in (ASSETS / "lang" / (language + ".lang")).read_text(encoding="utf8").splitlines():
            if not line.startswith(("oth.blacksun.", "oth.hint.blacksun.", *prefixes)):
                continue
            key, _, value = line.partition("=")
            require(key not in keys and value.strip(), f"{language}: duplicate or empty {key}")
            keys.add(key)
        required = {"ote.cm.sdmsa.build", "ote.cm.sdmsa.input", "ote.cm.saba.missing_core", "ote.cm.sclac.seed_bus",
                    "ote.tm.sdmsa.mode"}
        required.update("oth.hint.blacksun." + suffix for suffix in
                        ("wireless", "tier_lock", "ports", "build", "debug", "input", "output"))
        required.update("oth.blacksun." + suffix for suffix in ("gui.report", "gui.apply", "gui.close", "effects", "on", "off"))
        required.update(f"ote.tm.sdmsa.mode.{i}.hint" for i in range(3))
        # The two languages wrap the same information differently. The builder stops at the first gap.
        for code, hint_count, settings, modes in machines:
            required.update((f"ote.tn.{code}", f"ote.tn.{code}.short"))
            required.update(f"ote.tm.{code}.setting.{n}" for n in range(1, settings + 1))
            required.update(f"ote.tm.{code}.mode.{n}" for n in range(modes))
            for prefix, minimum in ((f"ote.tm.{code}.", 3), (f"ote.cm.{code}.", hint_count)):
                lines = {int(k[len(prefix):]) for k in keys if k.startswith(prefix) and k[len(prefix):].isdigit()}
                require(len(lines) >= minimum and lines == set(range(len(lines))),
                        f"{language}: missing or discontinuous lines under {prefix}")
        require(not required - keys, f"{language}: missing {sorted(required - keys)}")
        print(f"{language}  Black Sun machine names, tooltips, build hints, modes and settings OK")


def check_silent():
    sounds = json.loads((ASSETS / "sounds.json").read_text(encoding="utf8"))
    require(not any(key.startswith("machines.blacksun.") for key in sounds), "Unexpected audio event")
    require(not any((ASSETS / "sounds/blacksun").glob("*.ogg")), "Unexpected audio file")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--workspace", type=Path, help="Directory containing the four original GTStructure projects")
    args = parser.parse_args()
    grids = {}
    for spec in SHAPE_LIST:
        grid = grids[spec.name] = read_shape(spec, grids)
        if args.workspace:
            reference = read_project(spec, args.workspace)
            if reference != grid:
                diff = reference.items() ^ grid.items()
                raise ValueError(f"{spec.name} differs from the project: {len(diff)} entries, e.g. {next(iter(diff))}")
    if args.workspace:
        print("All 8 project grids match after the siphon casing replacements.")
    check_upgrades(grids)
    check_hints()
    check_silent()


if __name__ == "__main__":
    main()
