"""Bake only the two PX40 expression meshes and their private texture (Blender 5.3).

blender -b generate/ayanami/Ayanami-PX40-Compact.blend --python-exit-code 1 --python scripts/export_ayanami_expression.py
Append -- --check to compare the checked-in assets without writing. Never save the source scene.
"""
import gzip
import io
from pathlib import Path
import struct
import sys
import zlib

import bpy
import numpy as np

DEST = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/123technology/models'
# Tick 0 and tick 43 are rest. Omit the closing blink/nod at the end of the reply.
SPEECH = range(49, 91)
SCALE = 2_000_000  # half-micron signed deltas preserve thin lip bands


def game(points):
    # Local to the head: no camera, neck motion, or second rotation in Quiet.
    return points[:, [0, 2, 1]] * (-1., 1., 1.)


def srgb(color):
    c = np.clip(color, 0, 1)
    return np.rint(255 * np.where(c <= .0031308, c * 12.92, 1.055 * c ** (1 / 2.4) - .055)).astype('u1')


def png(rgb):
    def chunk(tag, data):
        return struct.pack('>I', len(data)) + tag + data + struct.pack('>I', zlib.crc32(tag + data))

    raw = b''.join(b'\0' + row.tobytes() for row in rgb)
    return (b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', 128, 128, 8, 2, 0, 0, 0))
            + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b''))


def atlas(eyes, lips):
    # Upper 128x64: one opaque projected ruby on a padded sclera, sampled by both apertures.
    # Lower half: 16x16 solid swatches (ink, rim, eyebrows, crease, then seven lip layers).
    eye = eyes.data
    mats = list(eye.materials)
    centers = []
    for mat in mats[:2]:
        nodes = mat.node_tree.nodes
        center = next(n for n in nodes if n.type == 'VECT_MATH' and n.operation == 'SUBTRACT')
        gain = next(n for n in nodes if n.type == 'VECT_MATH' and n.operation == 'MULTIPLY_ADD')
        image = next(n for n in nodes if n.type == 'TEX_IMAGE').image
        assert tuple(image.size) == (32, 36) and image.name.startswith('37 | Ruby')
        assert tuple(gain.inputs[2].default_value[:2]) == (.5, .5)
        cx, _, cy = center.inputs[1].default_value
        sx, sy, _ = gain.inputs[1].default_value
        centers.append((-cx, cy, sx * 32 / 128, sy * 36 / 128))
    assert centers[0][0] < 0 < centers[1][0] and centers[0][1:] == centers[1][1:]
    assert abs(centers[0][0] + centers[1][0]) < 1e-6
    rgb = np.zeros((128, 128, 3), dtype='u1')
    # Read the authored lower-to-upper veil along a central column. PNG and game V run down.
    tint = eye.color_attributes['37 • Sclera / upper veil']
    rows = np.array([v.color[:3] for v in list(tint.data)[102:108]])
    heights = [v.co.z for v in list(eye.vertices)[102:108]]
    samples = cy + (31.5 - np.arange(64)) / (36 * sy)
    rgb[:64] = srgb(np.stack([np.interp(samples, heights, c) for c in rows.T], axis=1))[:, None, :]
    # The packed sRGB byte image already has display values. Do not gamma-encode it again.
    ruby = np.array(image.pixels[:]).reshape(36, 32, 4)[::-1]
    alpha = ruby[:, :, 3:]
    patch = rgb[14:50, 48:80]
    patch[:] = np.rint(255 * ruby[:, :, :3] * alpha + patch * (1 - alpha))
    for index, mat in enumerate(mats[2:] + list(lips.data.materials)):
        bsdf = next(n for n in mat.node_tree.nodes if n.type == 'BSDF_PRINCIPLED')
        x, y = 16 * (index % 8), 64 + 16 * (index // 8)
        rgb[y:y + 16, x:x + 16] = srgb(np.array(bsdf.inputs['Base Color'].default_value[:3]))
    return png(rgb), centers[1]


def geometry(obj, deps):
    mesh = obj.evaluated_get(deps).data
    points = np.empty((len(mesh.vertices), 3), np.float32)
    mesh.vertices.foreach_get('co', points.ravel())
    return game(points)


def skin(head, xyz):
    # Use the supporting surface normal, not the nearly vertical wall of a collapsed lip/eyelid.
    distance, normals = [], []
    for x, y, z in xyz:
        ok, p, n, _ = head.ray_cast((-x, -.4, y), (0, 1, 0))
        assert ok and n.y < 0
        distance.append(p.y - z)
        normals.append(n[:])
    return np.array(distance), game(np.array(normals))


def export(scene):
    assert bpy.app.background and scene.name.startswith('PX40') and scene.render.fps == 20
    eyes, lips, head = (scene.objects['40 | ' + suffix] for suffix in ('Eyes', 'Mouth • Diction', 'head'))
    assert lips.modifiers[0].type == 'SHRINKWRAP' and lips.modifiers[0].target == head
    scene.frame_set(1)
    deps = bpy.context.evaluated_depsgraph_get()
    assert all(np.allclose(obj.matrix_world, np.eye(4), atol=1e-6) for obj in (eyes, lips, head))
    assert len(eyes.data.materials) == 6 and len(lips.data.materials) == 7
    image, projection = atlas(eyes, lips)
    rest = np.vstack([geometry(obj, deps) for obj in (eyes, lips)])
    eye_count = len(eyes.data.vertices)
    triangles = []
    for obj, offset, palette in ((eyes, 0, 0), (lips, eye_count, 6)):
        for tri in obj.data.loop_triangles:
            triangles.append((tri.material_index + palette, *(v + offset for v in tri.vertices)))
    assert (eye_count, len(rest), len(triangles)) == (1182, 1743, 2524)
    tri = np.array(triangles)
    for mat, sign in ((0, -1), (1, 1)):
        assert (sign * rest[tri[tri[:, 0] == mat, 1:], 0] > 0).all()
    gap, normals = skin(head.evaluated_get(deps), rest)
    assert gap.min() > .0003 and np.allclose(np.linalg.norm(normals, axis=1), 1, atol=1e-5)
    scene.frame_set(28)  # Both Blink channels at 1; the crease intentionally tucks under the face.
    keys = eyes.data.shape_keys.key_blocks
    assert keys['Blink.L'].value == keys['Blink.R'].value == 1
    closed = geometry(eyes, deps)
    visible = np.unique(tri[tri[:, 0] < 5, 1:])
    # AX01 is big-endian: counts, projection, indexed faces, rest, normal, blink target, speech deltas.
    out = io.BytesIO()
    out.write(struct.pack('>4s4H4f', b'AX01', eye_count, len(rest), len(triangles), len(SPEECH) + 2, *projection))
    for face in triangles:
        out.write(struct.pack('>B3H', *face))
    for block in (rest, normals, closed):
        out.write(block.astype('>f4').tobytes())
    min_gap = float('inf')
    for frame in SPEECH:
        scene.frame_set(frame)
        # The runtime supplies its own blink. Keep the clip's articulation, lids and brows only.
        keys['Blink.L'].value = keys['Blink.R'].value = 0
        bpy.context.view_layer.update()
        pose = np.vstack([geometry(obj, deps) for obj in (eyes, lips)])
        delta = np.rint((pose - rest) * SCALE)
        assert np.isfinite(delta).all() and np.max(np.abs(delta)) < 32768
        pose = rest + delta / SCALE
        # Use evaluated lips, including the projection modifier, on the exact PX40 face.
        gap, _ = skin(head.evaluated_get(deps), pose)
        assert np.max(np.abs(gap[eye_count:] - .00042)) < .000002, frame
        for closure in (0, .5, 1):
            mixed = pose.copy()
            mixed[:eye_count] += closure * (closed - mixed[:eye_count])
            p = mixed[tri[:, 1:]]
            assert (np.cross(p[:, 1] - p[:, 0], p[:, 2] - p[:, 0])[:, 2] < 0).all(), frame
            distances, _ = skin(head.evaluated_get(deps), mixed[visible])
            min_gap = min(min_gap, distances.min())
        out.write(delta.astype('>i2').tobytes())
    assert min_gap > .0003, min_gap
    print(f'AX01: {len(rest)} vertices, {len(triangles)} triangles; min exposed eye gap {1000*min_gap:.3f} mm')
    return out.getvalue(), image


if __name__ == '__main__':
    args = sys.argv[sys.argv.index('--') + 1:] if '--' in sys.argv else []
    assert args in ([], ['--check'])
    data, texture = export(bpy.context.scene)
    binary = DEST / 'AyanamiExpression.bin.gz'
    png_path = DEST / 'ayanamiExpression.png'
    if args:
        if gzip.decompress(binary.read_bytes()) != data or png_path.read_bytes() != texture:
            raise ValueError('Stale PX40 expression mesh or atlas')
        print('Verified AX01 and atlas')
    else:
        binary.write_bytes(gzip.compress(data, compresslevel=9, mtime=0))
        png_path.write_bytes(texture)
        print('Wrote', binary.name, binary.stat().st_size, 'bytes and', png_path.name, len(texture), 'bytes')
