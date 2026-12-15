"""Export the PX30A F104 rest mesh, blink overlay, packed atlas and Forge rig.

Blender 5.3: blender -b <project copy> --python-exit-code 1 --python scripts/export_ayanami_px.py [-- --check]
No modifiers, timeline tracks or shape keys are changed. build_groups is also the sampling
contract for the vertex cache: source indices always refer to evaluated Blender meshes.
"""
import argparse
from collections import defaultdict
from dataclasses import dataclass
import json
from pathlib import Path
import struct
import sys
import zlib

import bpy
import numpy as np

ROOT = Path(__file__).resolve().parents[1]
DEST = ROOT / 'src/main/resources/assets/123technology/models'
SOURCE = ROOT / 'generate/ayanami/Ayanami-MC-layers.bbmodel'
PREFIX = 'PX30A • '
HEAD = frozenset(('head', 'upper_eyelids', 'right_lashes', 'left_lashes', 'right_eye', 'left_eye'))
GROUPS = ('torso', 'skirt', 'bow', 'neck', 'hair_back', 'head', 'upper_eyelids',
          'right_lashes', 'left_lashes', 'right_eye', 'left_eye', 'right_arm', 'right_forearm',
          'left_arm', 'left_forearm', 'right_upper_leg', 'right_calf', 'right_shoe',
          'left_upper_leg', 'left_calf', 'left_shoe')
# Texel locations measured from the bottom left, just like Blender's image buffer.
IMAGES = {'Ayanami • refined face atlas': (12, 16, 256, 256),
          'F23 • Crown streams 256': (292, 16, 256, 256),
          'PX24A • Knee atlas | patella + crease': (576, 16, 96, 64),
          'PX24A • 石榴红 20px': (704, 16, 20, 20)}
COLORS = ('PX13 • Porcelain', 'PX13 • Lashes', 'PX13 • Porcelain white',
          'PX13 • Lower rim', 'PX4 • Brow', 'PX6 • lip contour')
SIZE = (1024, 512)


@dataclass
class Group:
    pos: np.ndarray  # Nx3 world metres (Blender)
    tri: np.ndarray  # Mx3 zero-based indices into pos
    uv: np.ndarray   # Mx3x2 OBJ UV; Forge reads (u, 1-v)
    sources: list    # [(full scene object name, evaluated vertex index), ...]
    normal: np.ndarray  # Mx3x3 Blender corner normals


def to_game(pos):
    return np.asarray(pos)[..., [0, 2, 1]] * (-1., 1., 1.)


def read_array(collection, attr, width, dtype=np.float32):
    data = np.empty((len(collection), width), dtype=dtype)
    collection.foreach_get(attr, data.ravel())
    return data


def unit(a):
    return a / np.maximum(np.linalg.norm(a, axis=-1, keepdims=True), 1e-25)


def cross(p):
    return np.cross(p[:, 1] - p[:, 0], p[:, 2] - p[:, 0])


def solid_uv(name):
    return np.array([592 + 48 * COLORS.index(name), 144]) / SIZE


def atlas_uv(mesh, loops, tri, materials):
    out = np.full((*tri.shape, 2), np.nan, dtype=np.float64)
    for index in np.unique(materials):
        mat = mesh.materials[index]
        mask = materials == index
        if mat.name in COLORS:
            out[mask] = solid_uv(mat.name)
        elif mat.name.startswith('PX30A • Neck'):
            shade = read_array(mesh.attributes['Jaw_falloff'].data, 'value', 1).ravel()
            out[mask, :, 0] = (576.5 + 255 * shade[tri[mask]]) / SIZE[0]
            out[mask, :, 1] = 208 / SIZE[1]
        else:
            # Hair roots use the crown UV transfer. Keep the artist's original texture
            # at the tips instead of resampling those tiny highlights into solid colours.
            for n in mat.node_tree.nodes:
                if n.type != 'TEX_IMAGE':
                    continue
                use = mask
                uv = mesh.uv_layers.active
                blend = mesh.attributes.get('root_blend')
                if blend is not None:
                    roots = read_array(blend.data, 'value', 1).ravel()[tri].mean(axis=1) >= .5
                    transfer = n.inputs['Vector'].is_linked
                    use = mask & (roots == transfer)
                    if transfer:
                        uv = mesh.uv_layers['Flow transfer']
                x, y, w, h = IMAGES[n.image.name]
                coords = read_array(uv.data, 'uv', 2)[loops[use]]
                out[use] = ((x, y) + np.clip(coords, 0, 1) * (w, h)) / SIZE
    if not np.isfinite(out).all():
        raise ValueError(f'Unsupported material or non-finite UV: {mesh.name}')
    return out


def simplify(pos, tri, target, locked=None):
    """Batch endpoint quadric contractions. No interpolated points or proximity remap.

    Representatives stay on the original deforming surface and are valid source indices
    for every frame. Protect open boundaries and reject normal reversals. The input
    triangle index follows surviving faces so their corner data can be sampled directly.
    """
    n = len(pos)
    ids = np.arange(len(tri))
    if n <= target:
        return tri, ids
    p = pos[tri]
    normal = unit(cross(p))
    plane = np.column_stack((normal, -(normal * p[:, 0]).sum(1)))
    quadrics = np.zeros((n, 4, 4))
    for col in tri.T:
        np.add.at(quadrics, col, plane[:, :, None] * plane[:, None, :])
    ph = np.column_stack((pos, np.ones(n)))
    active = n
    rejected = np.empty(0, dtype=np.int64)
    for _ in range(80):
        # Sort by scalar edge id, not hash iteration or Blender's evaluated object order.
        a, b = tri.ravel(), tri[:, [1, 2, 0]].ravel()
        keys, counts = np.unique(np.minimum(a, b).astype(np.int64) * n + np.maximum(a, b), return_counts=True)
        a, b = keys // n, keys % n
        edge = np.column_stack((a, b))
        cost = np.empty_like(edge, dtype=float)
        border = np.zeros(n, bool)
        border[edge[counts != 2]] = True
        for k, (src, dst) in enumerate(((a, b), (b, a))):
            v = ph[dst]
            cost[:, k] = np.einsum('ij,ijk,ik->i', v, quadrics[src], v)
            cost[border[src] & ~border[dst], k] = np.inf
        length2 = ((pos[a] - pos[b]) ** 2).sum(1)
        rank = cost.min(1) + length2 * .003
        rank[border[a] & border[b] & (counts != 1)] = np.inf
        rank[np.isin(keys, rejected)] = np.inf
        # Deterministically break ties on regular grids.
        rank *= 1 + (keys * 123457 % 7919) * 1e-11
        if locked is not None:
            rank[locked[a] | locked[b]] = np.inf
        # On smoothly graded grids a single local minimum can block an entire row.
        # Collect several independent waves, preserving deterministic edge priority.
        order = np.argsort(rank, kind='stable')
        order = order[np.isfinite(rank[order])][:active]
        chosen = []
        for _ in range(6):
            idx = np.arange(len(order))
            best = np.full(n, len(order), dtype=int)
            np.minimum.at(best, a[order], idx)
            np.minimum.at(best, b[order], idx)
            wave = order[(best[a[order]] == idx) & (best[b[order]] == idx)]
            chosen.append(wave)
            free = np.ones(n, bool)
            free[edge[wave]] = False
            order = order[free[a[order]] & free[b[order]]]
            if not len(order):
                break
        choices = np.concatenate(chosen)
        choices = choices[np.argsort(rank[choices], kind='stable')][:active - target]
        if not len(choices):
            break
        direction = cost[choices].argmin(1)
        src, dst = edge[choices, direction], edge[choices, 1 - direction]
        remap = np.arange(n, dtype=np.int32)
        remap[src] = dst
        # Never permit a discarded triangle to flip a surviving neighbour.
        while True:
            new = remap[tri]
            keep = (new[:, 0] != new[:, 1]) & (new[:, 0] != new[:, 2]) & (new[:, 1] != new[:, 2])
            bad = keep & (new != tri).any(1) & ((unit(cross(pos[new])) * normal[ids]).sum(1) < .23)
            if not bad.any():
                break
            remap[tri[bad]] = tri[bad]
        accepted = remap[src] != src
        rejected = np.concatenate((rejected, keys[choices[~accepted]]))
        active -= int(accepted.sum())
        np.add.at(quadrics, dst[accepted], quadrics[src[accepted]])
        tri, ids = new[keep], ids[keep]
        if active <= target:
            break
    return tri, ids


def reduce_shoe(pos, tri):
    """Thin the mirrored PX shoe rings without moving sole contacts or crossing painted stripes."""
    if len(pos) != 26 * 32 or len(tri) != 1660:
        raise ValueError('Shoe topology changed; review the ring layout before exporting')
    row, col = np.indices((26, 32))
    side = np.minimum(col, 32 - col)

    def nearest(values, samples):
        samples = np.asarray(samples)
        return samples[np.abs(values[..., None] - samples).argmin(-1)]

    # Keep the complete tread and inner cap. Use finer spacing around the toe than
    # around the ankle, retaining the colour boundaries at columns 6 and 9.
    sole = nearest(side, [0, 1, 2, 3, 4, 6, 9, 11, 13, 14, 16])
    upper = nearest(side, [0, 1, 2, 3, 4, 6, 7, 9, 11, 12, 13, 14, 16])
    collar = nearest(side, [0, 1, 3, 5, 7, 9, 11, 12, 13, 14, 16])
    step = np.where(row < 8, sole, np.where(row < 19, upper, collar))
    column = np.where(col > 16, 32 - step, step) % 32
    column[[0, 25]] = col[[0, 25]]
    # The heel and sides don't need the front panel's closely spaced instep rows.
    ring = row.copy()
    ring[14] = 13
    ring[23] = 22
    heel = (row > 8) & (row < 19) & (side > 9)
    ring[heel] = nearest(row[heel], [8, 13, 18])
    band = (row > 8) & (row < 17) & (side > 6) & (side < 9)
    ring[band] = nearest(row[band], [8, 12, 15, 17])
    mapped = (ring * 32 + column).ravel()[tri]
    keep = (mapped != np.roll(mapped, 1, axis=1)).all(axis=1)
    reduced = mapped[keep]
    if (cross(pos[reduced]) * cross(pos[tri[keep]])).sum(axis=1).min() <= 0:
        raise ValueError('Folded shoe panel')
    return reduced, np.flatnonzero(keep)


def reduce_mesh(mesh, name, pos, tri):
    if name.endswith('_shoe'):
        return reduce_shoe(pos, tri)
    # These thin patches are regular Bezier grids. Subsample along each parameter
    # independently so the tiny lash tips and lip contours cannot disappear.
    patches = {'upper_eyelids': [(0, 81, 7, 4, 3), (567, 81, 7, 4, 3)],
               'lip seam': [(0, 51, 7, 3, 3)]}
    if name.endswith('_lashes'):
        patches[name] = [(k, 93, 7, 3, 3) for k in (0, 771)]
    if name.endswith(' Sclera'):
        patches[name] = [(0, 93, 19, 4, 3)]
    if name.endswith(' Rim'):
        patches[name] = [(0, 93, 7, 4, 6)]
    if name in patches:
        ids = np.arange(len(pos), dtype=np.int32)
        for start, rows, cols, dr, dc in patches[name]:
            i, j = np.indices((rows, cols))
            i = np.minimum(rows - 1, ((i + dr // 2) // dr) * dr)
            j = np.minimum(cols - 1, ((j + dc // 2) // dc) * dc)
            ids[start:start + rows * cols] = (start + i * cols + j).ravel()
        new = ids[tri]
        valid = (new[:, 0] != new[:, 1]) & (new[:, 0] != new[:, 2]) & (new[:, 1] != new[:, 2])
        return new[valid], np.flatnonzero(valid)
    if name == 'torso':
        vi = read_array(mesh.loops, 'vertex_index', 1, np.int32).ravel()
        uv = read_array(mesh.uv_layers.active.data, 'uv', 2)
        low, high = np.full((len(pos), 2), np.inf), np.full((len(pos), 2), -np.inf)
        np.minimum.at(low, vi, uv)
        np.maximum.at(high, vi, uv)
        locked = (high - low > .00001).any(axis=1)
        locked[:367] = True
        locked[4665:] = True
        return simplify(pos, tri, 2500, locked)
    reduced, ids = simplify(pos, tri, budget(name, len(pos)))
    # A collapsed tetrahedral sliver can leave two opposing triangles occupying
    # the same plane. Discard both sides of the resulting zero-volume pocket.
    if len(reduced) != len(tri):
        _, inverse, count = np.unique(np.sort(reduced, axis=1), axis=0, return_inverse=True, return_counts=True)
        keep = count[inverse.ravel()] == 1
        reduced, ids = reduced[keep], ids[keep]
    return reduced, ids


def budget(name, count):
    if name == 'head':
        return 2100
    if name == 'neck':
        return 480
    if '后枕' in name:
        return 1100
    if '贴耳' in name:
        return 175
    if '颧侧内扣' in name or '下颌收尖' in name:
        return 160
    return count


def partition(obj, name, pos, tri):
    points = pos[tri]
    x, _, z = points.mean(axis=1).T
    if obj.get('Layer'):
        if '主发面' in name:
            return np.where(points[:, :, 2].min(axis=1) < 1.684, 'hair_back', 'head')
        return np.full(len(tri), 'hair_back' if obj.get('Drape') or '后枕' in name else 'head')
    if name == 'torso':
        sleeve = (((tri >= 239) & (tri < 367)) | (tri >= 4665)).all(axis=1)
        return np.where(sleeve, np.where(x < 0, 'right_arm', 'left_arm'), 'torso')
    if name == 'Legs + hip lining':
        limb = np.where(z < .614, '_calf', '_upper_leg')
        labels = np.char.add(np.where(x < 0, 'right', 'left'), limb)
        return np.where(z > .9371, 'torso', labels)
    return np.full(len(tri), 'head' if name.endswith((' Sclera', ' Rim', 'lip seam')) else name.replace(' ', '_'))


def build_groups(scene):
    """Return {OBJ group: Group} in serialization order. Caller selects the F104 scene."""
    assert scene == bpy.context.scene and scene.frame_current == 104 and scene.frame_subframe == 0
    deps = bpy.context.evaluated_depsgraph_get()
    parts = defaultdict(list)
    for obj in sorted(scene.objects, key=lambda item: item.name):
        if obj.type != 'MESH' or obj.hide_render:
            continue
        name = obj.name.removeprefix(PREFIX)
        ev = obj.evaluated_get(deps)
        mesh = ev.data
        matrix = np.array(ev.matrix_world)
        pos = read_array(mesh.vertices, 'co', 3) @ matrix[:3, :3].T + matrix[:3, 3]
        mesh.calc_loop_triangles()
        original = read_array(mesh.loop_triangles, 'vertices', 3, np.int32)
        tri, ids = reduce_mesh(mesh, name, pos, original)
        loops = read_array(mesh.loop_triangles, 'loops', 3, np.int32)[ids]
        materials = read_array(mesh.loop_triangles, 'material_index', 1, np.int32).ravel()[ids]
        shoe = name.endswith('_shoe')
        if shoe:
            # A whole shoe face samples one swatch. Fetching UVs from arbitrary adjacent
            # corners would interpolate across unrelated atlas regions at the stripes.
            swatches = read_array(mesh.uv_layers.active.data, 'uv', 2)[loops]
            if not (swatches == swatches[:, :1]).all():
                raise ValueError('Expected constant UV per shoe panel')
        elif len(tri) != len(original):
            # Re-read surviving vertex normals/UVs, not those of the discarded endpoint.
            pick = np.empty(len(pos), dtype=np.int32)
            pick[read_array(mesh.loops, 'vertex_index', 1, np.int32).ravel()] = np.arange(len(mesh.loops))
            changed = tri != original[ids]
            loops[changed] = pick[tri[changed]]
        uv = atlas_uv(mesh, loops, tri, materials)
        normals = read_array(mesh.corner_normals, 'vector', 3)[loops]
        normals = unit(normals @ np.linalg.inv(matrix[:3, :3]))
        flat = cross(pos[tri])
        if shoe:
            normals[:] = unit(flat)[:, None, :]
        valid = np.linalg.norm(flat, axis=1) > 1e-12
        invalid = np.linalg.norm(normals, axis=2) < .5
        normals[invalid] = np.broadcast_to(unit(flat)[:, None, :], normals.shape)[invalid]
        labels = partition(obj, name, pos, tri)
        for label in np.unique(labels):
            mask = valid & (labels == label)
            indices, local = np.unique(tri[mask], return_inverse=True)
            parts[str(label)].append(Group(pos[indices], local.reshape(-1, 3), uv[mask],
                                           [(obj.name, int(i)) for i in indices], normals[mask]))
    assert set(parts) == set(GROUPS), set(parts) ^ set(GROUPS)
    result = {}
    for label in GROUPS:
        pieces = parts[label]
        offsets = np.cumsum([0] + [len(p.pos) for p in pieces[:-1]])
        result[label] = Group(np.vstack([p.pos for p in pieces]),
                              np.vstack([p.tri + i for p, i in zip(pieces, offsets)]).astype(np.int32),
                              np.round(np.vstack([p.uv for p in pieces]), 9),
                              [ref for p in pieces for ref in p.sources],
                              np.vstack([p.normal for p in pieces]))
    return result


def rgba(color):
    linear = np.array(color[:3])
    srgb = np.where(linear <= .0031308, 12.92 * linear, 1.055 * linear ** (1 / 2.4) - .055)
    return np.rint(np.append(srgb, 1) * 255).astype(np.uint8)


def atlas(scene):
    w, h = SIZE
    buf = np.zeros((h, w, 4), dtype=np.uint8)
    for name, (x, y, width, height) in IMAGES.items():
        image = bpy.data.images[name]
        assert tuple(image.size) == (width, height) and not image.is_float
        data = np.empty(width * height * 4, dtype=np.float32)
        image.pixels.foreach_get(data)
        pixels = np.rint(data.reshape(height, width, 4) * 255).astype(np.uint8)
        buf[y-8:y+height+8, x-8:x+width+8] = np.pad(pixels, ((8, 8), (8, 8), (0, 0)), 'edge')
    for name in COLORS:
        x, y = np.rint(solid_uv(name) * SIZE).astype(int)
        shader = next(n for n in bpy.data.materials[name].node_tree.nodes if n.type == 'BSDF_PRINCIPLED')
        buf[y-16:y+16, x-16:x+16] = rgba(shader.inputs['Base Color'].default_value)
    nodes = scene.objects[PREFIX + 'neck'].data.materials[0].node_tree.nodes
    ramp = next(n for n in nodes if n.type == 'VALTORGB').color_ramp
    mix = next(n for n in nodes if n.type == 'MIX_RGB').inputs[0].default_value
    base = (buf[16 + 195, 12 + 45, :3] / 255 + .055) / 1.055
    for x in range(256):
        tint = np.array(ramp.evaluate(x / 255))[:3]
        buf[192:224, 576+x] = rgba(base ** 2.4 * (1 + mix * (tint - 1)))

    def chunk(tag, data):
        return struct.pack('>I', len(data)) + tag + data + struct.pack('>I', zlib.crc32(tag + data))

    rows = b''.join(b'\0' + row.tobytes() for row in buf[::-1])
    header = struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0)
    return (b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', header) + chunk(b'IDAT', zlib.compress(rows, 9))
            + chunk(b'IEND', b''))


def blink(groups):
    # Vertical strips follow each eye's curved front envelope. The hinge line is
    # horizontal, so animated closure only needs Y scaling about the upper edge.
    from mathutils.bvhtree import BVHTree
    head = groups['head']
    skin = np.array([n == PREFIX + 'head' for n, _ in head.sources])
    selected = skin[head.tri].all(axis=1)
    face = BVHTree.FromPolygons(to_game(head.pos), head.tri[selected], all_triangles=True)
    skin_normals = to_game(head.normal[selected]).mean(axis=1)
    panels = {}
    for stroke, name in enumerate(('blink_lids', 'blink_lashes')):
        pts, faces, normals = [], [], []
        for side, sign in (('right', 1), ('left', -1)):
            lashes = to_game(groups[side + '_lashes'].pos)
            sclera = to_game(groups['head'].pos[[n in (PREFIX + side + ' Sclera', PREFIX + side + ' Rim')
                                                  for n, _ in groups['head'].sources]])
            eye = np.vstack((lashes, sclera, to_game(groups[side + '_eye'].pos)))
            distance = eye[:, 0] * sign
            xs = np.linspace(distance.min() - .0015, distance.max() + .0015, 33)
            # The closest surface varies nonlinearly across the large anime eye.
            depth = np.min(eye[:, 2] + 1.2 * np.abs(distance[:, None] - xs).T, axis=1)
            depth = np.convolve(np.pad(depth, 2, mode='edge'), [.1, .2, .4, .2, .1], mode='valid')
            depth -= .0035 + .0006 * stroke
            if not stroke:
                xs = np.r_[xs[0] - .004, xs, xs[-1] + .003]
                depth = np.pad(depth, 1, mode='edge')
            for j, (x, z) in enumerate(zip(xs, depth)):
                t = j / (len(xs) - 1)
                arc = 1.6927 + .005 * (2 * t - 1) ** 2
                heights = ((arc, arc + .0038 * (4*t*(1-t)) ** .45 + .00025) if stroke
                           else (1.682, 1.6875, 1.698, 1.710, 1.721, 1.7262, 1.730))
                for k, y in enumerate(heights):
                    hit, _, face_id, _ = face.ray_cast((sign*x, y, -.3), (0, 0, 1))
                    if hit is None:  # Beyond the outer lash the outline can turn behind the temple.
                        hit, _, face_id, _ = face.find_nearest((sign*x, y, z))
                    # Bury the outer loop just under the skin rather than leaving a
                    # floating rectangular patch. Reuse the face's painted lighting.
                    edge = not stroke and (j in (0, len(xs)-1) or k in (0, len(heights)-1))
                    pts.append((sign*x, y, hit.z + .00025 if edge else min(z, hit.z - .0003)))
                    normals.append(skin_normals[face_id])
                    if j and k:
                        i = len(pts) - 1
                        a = i - len(heights)
                        for f in ((a-1, a, i-1), (i-1, a, i)):
                            faces.append(f if sign == 1 else f[::-1])
        p = np.array(pts)
        tri = np.array(faces, dtype=np.int32)
        normals = np.array(normals)
        uv = np.broadcast_to(solid_uv(COLORS[stroke]), (*tri.shape, 2))
        panels[name] = Group(to_game(p), tri, uv, [], to_game(unit(normals)[tri]))
    return panels


def obj_bytes(groups):
    lines = ['# Generated by scripts/export_ayanami_px.py | F104', 'mtllib Ayanami.mtl']
    vertex = texcoord = normal = 1
    for name, part in groups.items():
        p = to_game(part.pos)
        assert np.isfinite(p).all() and np.isfinite(part.uv).all() and (part.uv >= 0).all() and (part.uv <= 1).all()
        assert np.allclose(np.linalg.norm(part.normal, axis=2), 1, atol=1e-5)
        assert np.linalg.norm(cross(p[part.tri]), axis=1).min() > 1e-12, name
        lines.append('g ' + name)
        lines.extend('v %.9f %.9f %.9f' % tuple(row) for row in p)
        uv, u = np.unique(part.uv.reshape(-1, 2), axis=0, return_inverse=True)
        ns, n = np.unique(np.round(to_game(part.normal).reshape(-1, 3), 7), axis=0, return_inverse=True)
        lines.extend('vt %.9f %.9f' % tuple(row) for row in uv)
        lines.extend('vn %.7f %.7f %.7f' % tuple(row) for row in ns)
        lines.append('usemtl ayanami')
        refs = np.column_stack((part.tri.ravel() + vertex, u.ravel() + texcoord, n.ravel() + normal))
        lines.extend('f %d/%d/%d %d/%d/%d %d/%d/%d' % tuple(row) for row in refs.reshape(-1, 9))
        vertex += len(p)
        texcoord += len(uv)
        normal += len(ns)
    return ('\n'.join(lines) + '\n').encode('ascii')


def rig_bytes(scene, groups):
    # The authoring model, not a previous generated .rig.json, owns the nine clips.
    from import_ayanami_blockbench_actions import extract, format_clip, layer_bindings
    model = json.loads(SOURCE.read_text(encoding='utf-8-sig'))
    durations = {'standing': 80, 'nod': 76, 'look_around': 116, 'wave': 104, 'awakening': 84,
                 'strike': 10, 'thrust': 14, 'inspect_machine': 68, 'examine_item': 52}
    clips = extract(model, durations, layer_bindings(model))
    rig = scene.objects[PREFIX + 'Rig']
    bones = []

    def joint(name, parent, meshes, bone=None):
        info = {'name': name}
        if parent:
            info['parent'] = parent
        if name.endswith('_eye'):
            p = to_game(groups[name].pos)
            horizontal, vertical, _ = np.linalg.lstsq(np.column_stack((p[:, :2], np.ones(len(p)))), p[:, 2], rcond=None)[0]
            pivot = p.mean(0)
            info.update(pupilTravel=[.0052, .00115, round(float(vertical), 8)],
                        pupilHorizontalSlope=round(float(horizontal), 8), pupilUpTravel=.0005)
        else:
            pivot = to_game(rig.matrix_world @ rig.pose.bones[bone or name].head)
        info.update(pivot=[round(float(v), 9) for v in pivot], meshes=meshes)
        bones.append(info)

    joint('torso', None, ['torso', 'skirt', 'bow', 'neck', 'hair_back'])
    joint('head', 'torso', ['head', 'upper_eyelids', 'right_lashes', 'left_lashes'])
    for side in ('right', 'left'):
        joint(side + '_eye', 'head', [side + '_eye'])
    for side in ('right', 'left'):
        joint(side + '_arm', 'torso', [side + '_arm'])
        joint(side + '_elbow', side + '_arm', [side + '_forearm'])
        if side == 'right':
            joint('right_hand', 'right_elbow', [])
    for side in ('right', 'left'):
        joint(side + '_leg', 'torso', [side + '_upper_leg'], side + '_thigh')
        joint(side + '_shin', side + '_leg', [side + '_calf', side + '_shoe'])
    assert sorted(n for b in bones for n in b['meshes']) == sorted(groups)
    body = ',\n'.join('    ' + json.dumps(b) for b in bones)
    actions = ',\n'.join('    ' + json.dumps(name) + ': ' + '\n    '.join(format_clip(clip).splitlines())
                          for name, clip in clips.items())
    return ('{\n  "bones": [\n' + body + '\n  ],\n  "clips": {\n' + actions + '\n  }\n}\n').encode('ascii')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check', action='store_true')
    parser.add_argument('--output-dir', type=Path, default=DEST)
    args = parser.parse_args(sys.argv[sys.argv.index('--') + 1:] if '--' in sys.argv else [])
    if not bpy.app.background or bpy.app.version[:2] != (5, 3):
        raise RuntimeError('Use background Blender 5.3 on a project copy')
    scene = bpy.context.scene
    scene.frame_set(104)
    groups = build_groups(scene)
    outputs = {'Ayanami.obj': obj_bytes(groups), 'AyanamiBlink.obj': obj_bytes(blink(groups)),
               'Ayanami.mtl': b'# Generated alongside Ayanami.obj\nnewmtl ayanami\nmap_Kd ayanamiTexture.png\n',
               'ayanamiTexture.png': atlas(scene), 'Ayanami.rig.json': rig_bytes(scene, groups)}
    if args.check:
        stale = []
        for name, data in outputs.items():
            path = args.output_dir / name
            current = path.read_bytes() if path.is_file() else b''
            if not name.endswith('.png'):
                current = current.replace(b'\r\n', b'\n')
            if current != data:
                stale.append(name)
        if stale:
            raise ValueError('Stale PX game assets: ' + ', '.join(stale))
    else:
        args.output_dir.mkdir(parents=True, exist_ok=True)
        for name, data in outputs.items():
            (args.output_dir / name).write_bytes(data)
    print('PX F104:', 'checked' if args.check else 'exported', len(groups), 'groups,',
          sum(len(g.pos) for g in groups.values()), 'vertices,', sum(len(g.tri) for g in groups.values()), 'triangles')


if __name__ == '__main__':
    sys.dont_write_bytecode = True
    sys.path.insert(0, str(ROOT / 'scripts'))
    main()
