#!/usr/bin/env python3
"""Bake Ayanami's layered Blockbench model to the Forge 1.7.10 mesh, atlas, blink panels and animation rig."""

import argparse
import base64
import binascii
import io
import json
import math
from pathlib import Path
import struct
import zlib

from ayanami_fingers import fit, relaxed_hands
from import_ayanami_blockbench_actions import GAME_BLOCKS_PER_BB_UNIT, extract, format_clip, layer_bindings

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / 'generate/ayanami/Ayanami-MC-layers.bbmodel'
DEST = ROOT / 'src/main/resources/assets/123technology/models'
ATLAS = 'ayanamiTexture.png'
MATERIAL = 'ayanami'
ZERO = (0., 0., 0.)
# Forge animation binds these exact element names, not the repeated outliner group name `bone`.
REQUIRED_MESHES = {
    'torso', 'skirt', 'bow', 'neck', 'head', 'upper_eyelids', 'right_lashes', 'left_lashes',
    'right_eye', 'left_eye', 'right_arm', 'left_arm', 'right_forearm', 'left_forearm',
    'right_upper_leg', 'right_calf', 'right_shoe', 'left_upper_leg', 'left_calf', 'left_shoe',
}


def need(condition, message):
    if not condition:
        raise ValueError(message)


def unique_object(pairs):
    result = {}
    for key, value in pairs:
        need(key not in result, f'Duplicate JSON key: {key}')
        result[key] = value
    return result


def vector(value, size, label):
    need(isinstance(value, (list, tuple)) and len(value) == size and all(
        type(x) in (int, float) and math.isfinite(x) for x in value
    ), f'{label}: expected {size} finite numbers')
    return tuple(value)


def add(a, b):
    return tuple(i + j for i, j in zip(a, b))


def subtract(a, b):
    return tuple(i - j for i, j in zip(a, b))


def dot(a, b):
    return sum(i * j for i, j in zip(a, b))


def cross(a, b):
    return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


class Transform:
    """One Blockbench node: an absolute authored pivot, but rotation relative to its parent."""

    def __init__(self, node, label):
        self.origin = vector(node.get('origin', ZERO), 3, label + ' origin')
        angles = vector(node.get('rotation', ZERO), 3, label + ' rotation')
        self.axes = tuple((math.cos(math.radians(a)), math.sin(math.radians(a))) for a in angles)

    def rotate(self, coords):
        # Blockbench's ZYX Euler takes local X first, then Y, then Z (Rz @ Ry @ Rx).
        x, y, z = coords
        (cx, sx), (cy, sy), (cz, sz) = self.axes
        y, z = y * cx - z * sx, y * sx + z * cx
        x, z = x * cy + z * sy, z * cy - x * sy
        return x * cz - y * sz, x * sz + y * cz, z

    def around_origin(self, coords):
        return add(self.origin, self.rotate(subtract(coords, self.origin)))


def outliner_paths(model, elements):
    declared = {item['uuid']: item for item in model.get('groups', [])}
    need(len(declared) == len(model.get('groups', [])), 'Duplicate declared groups')

    def walk(children, ancestors):
        need(isinstance(children, list), 'Outliner children must be an array')
        for child in children:
            if isinstance(child, str):
                need(child in elements and child not in paths, 'Unknown or duplicate outliner mesh: ' + child)
                paths[child] = ancestors
            else:
                key = child['uuid']
                group = declared[key] if declared else child
                label = f'Group {group["name"]} ({key})'
                need(key not in elements and key not in group_ids, f'{label}: duplicate UUID')
                need(group.get('export', True) is True and group.get('visibility', True) is True,
                     f'{label}: hidden/non-exported groups are not supported')
                need(not group.get('reset') and 'scale' not in group, f'{label}: unsupported transformation')
                group_ids.add(key)
                walk(child['children'], (Transform(group, label), *ancestors))

    paths, group_ids = {}, set()
    walk(model['outliner'], ())
    need(paths.keys() == elements.keys(), f'Meshes missing from outliner: {sorted(elements.keys() - paths.keys())}')
    need(not declared or group_ids == declared.keys(), "Unlinked group declaration")
    return paths


def read_atlas(model):
    textures = model['textures']
    need(len(textures) == 1, 'Minecraft binds exactly one Ayanami atlas')
    texture = textures[0]
    need(texture['name'] == 'Ayanami_MC.png' and texture['id'] == '0', f'Expected the embedded {ATLAS} at texture index 0')
    need(not texture.get('layers_enabled') and texture.get('render_mode') == 'default'
         and texture.get('frame_time') == 1, 'Expected a single static atlas')
    prefix = 'data:image/png;base64,'
    source = texture['source']
    need(source.startswith(prefix), 'Expected embedded PNG bytes, not an external path')
    png = base64.b64decode(source[len(prefix):], validate=True)
    need(png.startswith(b'\x89PNG\r\n\x1a\n'), 'Bad PNG signature')
    offset = 8
    data = False
    seen = set()
    while offset + 12 <= len(png):
        length, kind = struct.unpack_from('>I4s', png, offset)
        end = offset + 8 + length
        need(end + 4 <= len(png) and zlib.crc32(png[offset + 4:end]) == struct.unpack_from('>I', png, end)[0],
             'Truncated PNG chunk or CRC mismatch')
        if offset == 8:
            need(kind == b'IHDR' and length == 13, 'Missing PNG header')
            width, height, depth, colour, _, _, _ = struct.unpack_from('>IIBBBBB', png, offset + 8)
            need(depth == 8 and colour == 6, 'Expected the original 8-bit RGBA atlas (do not flatten alpha)')
            need((width, height) == (texture['width'], texture['height']), 'PNG metadata disagrees with its dimensions')
        seen.add(kind)
        if kind == b'IDAT':
            data = True
        if kind == b'IEND':
            need(length == 0 and end + 4 == len(png) and data, 'Invalid PNG end')
            break
        offset = end + 4
    need(b'IEND' in seen, 'Unterminated atlas PNG')
    uv_size = (texture['uv_width'], texture['uv_height'])
    need(uv_size == (model['resolution']['width'], model['resolution']['height']) == (256, 256),
         'Expected matching per-texture/project UV resolution of 256 by 256')
    return png, uv_size, texture['uuid']


def sorted_vertices(keys, vertices):
    # Blockbench MeshFace sorts a four-corner set by testing which side of a candidate diagonal
    # each remaining point falls on. Keep that split and winding exactly (important for lash cubes).
    a, b, c, d = (vertices[key] for key in keys)

    def opposite_sides(base1, base2, top, check):
        direction = subtract(base2, base1)
        length2 = dot(direction, direction)
        if not length2:
            return False
        fraction = dot(subtract(top, base1), direction) / length2
        nearest = add(base1, tuple(fraction * component for component in direction))
        return dot(subtract(nearest, top), subtract(check, base2)) > 0

    if opposite_sides(b, c, a, d):
        return [keys[i] for i in (2, 0, 1, 3)]
    if opposite_sides(a, b, c, d):
        return [keys[i] for i in (0, 2, 1, 3)]
    return keys


def numbers(values):
    # Forge 1.7.10's loader expects plain decimals, not scientific notation.
    strings = (f'{x:.12f}'.rstrip('0').rstrip('.') for x in values)
    return ' '.join('0' if literal == '-0' else literal for literal in strings)


# Actual skin swatches in the layered atlas; eye white, lash, lip and hair colors are not substitutes.
SKIN_SWATCHES = {(255, 235, 219), (254, 197, 193), (247, 216, 205), (249, 230, 214),
                 (241, 212, 197), (237, 184, 182), (245, 191, 188), (229, 200, 187)}


def smooth_band(a, b, x):
    t = min(1., max(0., (x - a) / (b - a)))
    return t * t * (3. - 2. * t)


def unit(v):
    length = math.sqrt(dot(v, v))
    return tuple(x / length for x in v)


def skin_normal(points, uv, atlas):
    """Rest-space lighting direction for one skin primitive; None keeps its geometric normal."""
    x, y, z = mean(points)  # Head-local authored units. The same field spans both halves of every quad.
    if not (-.35 < y < 2.6 and z < -.12):
        return None
    u, v = mean(uv)
    r, g, b, alpha = atlas.getpixel((math.floor(u + 1e-8) % atlas.width, math.floor(v + 1e-8) % atlas.height))
    # Cheek/lip paint may vary within the dedicated face island. Never generalize this color
    # range to the full atlas: non-island legacy faces must hit an exact skin swatch.
    warm_face = (192 <= u < 256 and 16 <= v < 64 and r >= 208 and 155 <= g <= r - 7
                 and 10 <= r - b and -4 <= g - b <= 48)
    if not alpha or (not warm_face and (r, g, b) not in SKIN_SWATCHES):
        return None
    a, b, c = points[:3]
    geom = unit(cross(subtract(b, a), subtract(c, a)))
    if geom[2] >= 0:
        return None
    # Smooth convex cheek envelope plus a shallow Gaussian nose ridge. Its derivative points
    # away from the bridge without switching direction abruptly on the centreline.
    ridge = math.exp(-((x / .42) ** 2 + ((y - .94) / .70) ** 2))
    target = unit((.115 * x + .24 * x * ridge, .075 * (y - .82) + .08 * (y - .94) * ridge, -1.))
    # Preserve an underside at the jaw and fade into genuine silhouette/back-facing normals.
    front = smooth_band(.70, 1.34, -z)
    t = (.64 + .29 * front) * smooth_band(.12, .77, -z) * smooth_band(0., .39, -geom[2])
    return unit(tuple(g + t * (f - g) for g, f in zip(geom, target)))


def convert(model):
    need(model['meta']['format_version'] == '5.0' and model['meta']['model_format'] == 'free',
         'Expected the layered Blockbench 5.0 Generic Model with separate group declarations')
    png, (uv_width, uv_height), texture_uuid = read_atlas(model)
    try:
        from PIL import Image
    except ImportError as error:
        raise ValueError('Install Pillow to export the face lighting mask: python -m pip install Pillow') from error
    with Image.open(io.BytesIO(png)) as image:
        atlas = image.convert('RGBA')
    elements = {mesh['uuid']: mesh for mesh in model['elements']}
    need(len(elements) == len(model['elements']), 'Duplicate mesh UUID')
    names = {mesh['name'] for mesh in elements.values()}
    need(names == REQUIRED_MESHES and len(names) == len(elements),
         f'Unexpected or missing mesh names: {sorted(names ^ REQUIRED_MESHES)} (duplicates also forbidden)')
    paths = outliner_paths(model, elements)
    lines = ['# Generated from the Ayanami Blockbench model by scripts/export_ayanami_blockbench_mesh.py',
             'mtllib Ayanami.mtl']
    hands = relaxed_hands(DEST / 'AyanamiQuiet.bin.gz')
    need(set(hands) == {'right_forearm', 'left_forearm'}, 'Both relaxed hands are required')
    stats, geometry = {}, {}
    vertex_count = texcoord_count = face_count = 0
    for key, mesh in elements.items():
        name = mesh['name']
        need(mesh['type'] == 'mesh' and mesh.get('export', True) is True and mesh.get('visibility', True) is True,
             f'{name}: expected an export-visible mesh')
        need('scale' not in mesh and mesh.get('render_order', 'default') == 'default',
             f'{name}: unsupported scale or render order')
        lines.append(f'g {name}')
        vertices = {k: vector(v, 3, f'{name}/{k}') for k, v in mesh['vertices'].items()}
        need(bool(vertices) and bool(mesh['faces']), f'{name}: empty mesh')
        transform = Transform(mesh, name)
        world = {}
        indices = {}
        for vkey, coords in vertices.items():
            point = add(transform.origin, transform.rotate(coords))
            for ancestor in paths[key]:
                point = ancestor.around_origin(point)
            # Vertex positions stay in authored units for triangulation and socket/eye fitting.
            world[vkey] = point
        # Keep the original control cage for the legacy held-item socket, never draw it.
        geometry[name] = list(world.values())
        if name in hands:
            points, corners = hands[name]
            vertices = world = {i: tuple(x / GAME_BLOCKS_PER_BB_UNIT for x in p)
                                for i, p in enumerate(fit(points, name == 'right_forearm'))}
            triangles = {}
            for i in range(0, len(corners), 3):
                tri = corners[i:i + 3]
                triangles[i] = {'vertices': [v for v, _, _ in tri], 'texture': 0,
                                'uv': {v: (u * uv_width, (1 - t) * uv_height) for v, u, t in tri}}
            mesh = {'faces': triangles}
        for vkey, point in world.items():
            lines.append('v ' + numbers(x * GAME_BLOCKS_PER_BB_UNIT for x in point))
            vertex_count += 1
            indices[vkey] = vertex_count
        face_lines = []
        # The new bow includes a concave quad; GL_QUADS has undefined results for it.
        triangulate = name == 'bow' or any(len(face['vertices']) == 3 for face in mesh['faces'].values())
        for fkey, face in mesh['faces'].items():
            label = f'{name}/{fkey}'
            corner_keys = face['vertices']
            # Forge accepts one draw mode per group. Split quads only in groups that contain triangles.
            need(len(corner_keys) == len(set(corner_keys)) and len(corner_keys) in (3, 4)
                 and set(corner_keys) <= vertices.keys(), f'{label}: expected a triangle or quad')
            need(set(face['uv']) == set(corner_keys), f'{label}: missing/extraneous UV corners')
            texture = face['texture']
            need((type(texture) is int and texture == 0) or texture == texture_uuid, f'{label}: wrong atlas')
            ordered = sorted_vertices(corner_keys, vertices) if len(corner_keys) == 4 else corner_keys
            if len(ordered) == 4:
                a, b, c, d = (world[i] for i in ordered)
                if dot(cross(subtract(b, a), subtract(c, a)), cross(subtract(c, a), subtract(d, a))) <= 0:
                    # A concave panel (ribbon or hair) needs the internal diagonal.
                    ordered = [*ordered[1:], ordered[0]]
            parts = (ordered[:3], (ordered[0], *ordered[2:])) if triangulate and len(ordered) == 4 else (ordered,)
            for part in parts:
                a, b, c = (world[i] for i in part[:3])
                normal = cross(subtract(b, a), subtract(c, a))
                norm = math.sqrt(dot(normal, normal))
                need(norm > 1e-12, f'{label}: degenerate face')
                if len(part) == 4:
                    other = cross(subtract(c, a), subtract(world[part[3]], a))
                    need(dot(normal, other) > 0, f'{label}: inverted quadrilateral')
                lighting = tuple(x / norm for x in normal)
                if name == 'head':
                    local = skin_normal([vertices[i] for i in part], [face['uv'][i] for i in part], atlas)
                    if local is not None:
                        lighting = transform.rotate(local)
                        for ancestor in paths[key]:
                            lighting = ancestor.rotate(lighting)
                lines.append('vn ' + numbers(lighting))
                face_count += 1
                refs = []
                for vkey in part:
                    u, v = vector(face['uv'][vkey], 2, label + ' UV')
                    # Legacy head faces use V=-0.015625 (atlas y=260); keep that affine overhang.
                    need(0 <= u <= uv_width and 0 <= v <= uv_height + (4 if name == 'head' else 0),
                         f'{label}: UV exceeds the atlas/legacy edge allowance')
                    lines.append('vt ' + numbers((u / uv_width, 1 - v / uv_height)))
                    texcoord_count += 1
                    refs.append(f'{indices[vkey]}/{texcoord_count}/{face_count}')
                face_lines.append('f ' + ' '.join(refs))
        lines.append(f'usemtl {MATERIAL}')
        lines.extend(face_lines)
        stats[name] = len(vertices), len(face_lines)
    material = f'# Generated alongside Ayanami.obj\nnewmtl {MATERIAL}\nmap_Kd {ATLAS}\n'
    return {'Ayanami.obj': ('\n'.join(lines) + '\n').encode('ascii'),
            'Ayanami.mtl': material.encode('ascii'), ATLAS: png,
            'Ayanami.rig.json': build_rig(model, geometry), 'AyanamiBlink.obj': blink_obj(geometry)}, stats


def mean(points):
    return [sum(values) / len(points) for values in zip(*points)]


def build_rig(model, geometry):
    binding = layer_bindings(model)
    groups = {g['uuid']: g for g in model['groups']}
    origins = {bone: groups[uid]['origin'] for uid, bone in binding.items()}
    bones = []

    def joint(name, pivot, meshes, parent=None, **extra):
        bone = {'name': name}
        if parent:
            bone['parent'] = parent
        bones.append(dict(bone, pivot=[round(x * GAME_BLOCKS_PER_BB_UNIT, 10) for x in pivot], **extra, meshes=meshes))

    joint('torso', origins['torso'], ['torso', 'skirt', 'bow', 'neck'])
    joint('head', origins['head'], ['head', 'upper_eyelids', 'right_lashes', 'left_lashes'], 'torso')
    for side in ('right', 'left'):
        eye = side + '_eye'
        pts = geometry[eye]
        n = cross(subtract(pts[1], pts[0]), subtract(pts[2], pts[0]))
        # Lateral/downward travel are lengths; the third component is a dimensionless plane slope.
        travel = [.096 * GAME_BLOCKS_PER_BB_UNIT, .016 * GAME_BLOCKS_PER_BB_UNIT, round(-n[1] / n[2], 8)]
        joint(eye, mean(pts), [eye], 'head', pupilTravel=travel,
              pupilHorizontalSlope=round(-n[0] / n[2], 8), pupilUpTravel=0)
    for side in ('right', 'left'):
        arm, elbow, forearm = (side + s for s in ('_arm', '_elbow', '_forearm'))
        joint(arm, origins[arm], [arm], 'torso')
        joint(elbow, origins[elbow], [forearm], arm)
        if side == 'right':
            # Center of the four front-facing fingertip/palm corners, not the empty group's [0,0,0].
            palm = sorted(geometry[forearm], key=lambda v: v[1])[:8]
            joint('right_hand', mean(sorted(palm, key=lambda v: v[2])[:4]), [], elbow)
    for side in ('right', 'left'):
        leg, thigh, shin, calf, shoe = (side + s for s in ('_leg', '_upper_leg', '_shin', '_calf', '_shoe'))
        joint(leg, origins[leg], [thigh], 'torso')
        joint(shin, origins[shin], [calf, shoe], leg)

    durations = {'standing': 80, 'nod': 76, 'look_around': 116, 'wave': 104, 'awakening': 84,
                 'strike': 10, 'thrust': 14, 'inspect_machine': 68, 'examine_item': 52}
    clips = extract(model, durations, binding)
    # Both forearms are authored hinges. Never synthesize the old reversed off-hand bend.
    for elbow in ('left_elbow', 'right_elbow'):
        if elbow not in clips['awakening']['tracks']:
            raise ValueError(f'awakening: missing {elbow} track')
    body = ',\n'.join('    ' + json.dumps(b) for b in bones)
    actions = ',\n'.join('    ' + json.dumps(name) + ': ' + '\n    '.join(format_clip(clip).splitlines())
                         for name, clip in clips.items())
    return ('{\n  "bones": [\n' + body + '\n  ],\n  "clips": {\n' + actions + '\n  }\n}\n').encode('ascii')


def blink_obj(geometry):
    # Cover the baked eye whites as well as the gaze layer. Extend the lash footprint by a
    # fraction of a Blockbench unit to avoid white seams; sit just ahead of both lashes.
    lashes = [geometry[side + '_lashes'] for side in ('right', 'left')]
    pupils = geometry['right_eye'] + geometry['left_eye']
    top = max(v[1] for pts in lashes for v in pts) + .025
    bottom = min(v[1] for v in pupils) - .16
    front = min(v[2] for pts in lashes for v in pts) - .025
    pts = geometry['right_eye']
    n = cross(subtract(pts[1], pts[0]), subtract(pts[2], pts[0]))
    slope = -n[1] / n[2]
    lines = ['# Generated blink panels from the layer model. Both lids retract along the pupil plane.']
    index = 0
    for stroke in (False, True):
        lines.append('g blink_' + ('lashes' if stroke else 'lids'))
        for pts in lashes:
            low, high = min(v[0] for v in pts), max(v[0] for v in pts)
            if stroke:
                low, high = low + .06, high - .06
                y0, y1 = bottom + .095, bottom + .152
            else:
                low, high = low - .10, high + .10
                y0, y1 = bottom, top
            for x, y in ((high, y0), (low, y0), (low, y1), (high, y1)):
                point = (x, y, front + (y - top) * slope - (.01 if stroke else 0))
                lines.append('v ' + numbers(v * GAME_BLOCKS_PER_BB_UNIT for v in point))
        if not stroke:
            # Solid skin and lash texels in the shipped layered atlas (sample texel centers).
            lines += ['vt 0.826171875 0.791015625', 'vt 0.525390625 0.962890625',
                      'vn ' + numbers((0, slope / math.hypot(1, slope), -1 / math.hypot(1, slope)))]
        for _ in lashes:
            lines.append('f ' + ' '.join(f'{index + i}/{2 if stroke else 1}/1' for i in range(1, 5)))
            index += 4
    return ('\n'.join(lines) + '\n').encode('ascii')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source', type=Path, default=SOURCE, help='Path to the authoritative .bbmodel')
    parser.add_argument('--output-dir', type=Path, default=DEST, help='Destination for the game meshes, material, atlas and rig')
    parser.add_argument('--check', action='store_true', help='Verify outputs match without writing')
    args = parser.parse_args()
    if args.output_dir.resolve() == DEST.resolve():
        parser.error('The game now uses PX meshes. Run scripts/export_ayanami_px.py in Blender 5.3 '
                     'or use --output-dir <archive directory> for the legacy Blockbench model.')
    try:
        model = json.loads(args.source.read_bytes(), object_pairs_hook=unique_object)
        outputs, stats = convert(model)
        if args.check:
            mismatches = []
            for name, wanted in outputs.items():
                file = args.output_dir / name
                actual = file.read_bytes() if file.is_file() else None
                if actual is not None and name != ATLAS:
                    actual = actual.replace(b'\r\n', b'\n')  # Git can use CRLF for text on Windows.
                if actual != wanted:
                    mismatches.append(name)
            need(not mismatches, f'Out of date: {", ".join(mismatches)}')
        else:
            for name, content in outputs.items():
                out = args.output_dir / name
                need(out.resolve() != args.source.resolve(), 'Refusing to overwrite the source model')
                out.write_bytes(content)
    except (OSError, ValueError, TypeError, KeyError, OverflowError, binascii.Error) as error:
        parser.exit(1, f'Ayanami export: {error}\n')
    vertices, faces = (sum(count) for count in zip(*stats.values()))
    print(f'Ayanami: {len(stats)} mesh groups, {vertices} vertices, {faces} faces, one RGBA atlas')


if __name__ == '__main__':
    main()
