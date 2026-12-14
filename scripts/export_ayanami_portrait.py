"""Export just the PX40 neutral head and four hair meshes (not eyes, mouth or neck).

blender -b --factory-startup --disable-autoexec generate/ayanami/Ayanami-PX40-Compact.blend \
    --python-exit-code 1 --python scripts/export_ayanami_portrait.py [-- --check]

AP40: two consecutive blocks (rigid, then back hair). Each is a big-endian i32
triangle count and 3 * count corners of >8f: UV, split normal, world position.
The PNG and the stored UVs both start at the top left. No OBJ-style V flip on load.
"""
import argparse
import gzip
import io
from pathlib import Path
import struct
import sys
import zlib

import bpy
import numpy as np


DEST = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/123technology/models'
HEAD = '40 | head'
HAIR = ('40 | Hair • Underlay', '40 | Hair • Mantle', '40 | Hair • Fringe', '40 | Hair • Temple + cascade')
SIZE = (1024, 512)
# Top-left texels. Keep a full 256x256 tile for each painted image, with a
# continuation to the right of Mantle for triangles crossing the repeat seam.
STRANDS = '36 | Blue hour • 256px'
MANTLE = '36 | Mantle • 256px'
# Offset 7 keeps the cascade's seam at source x=112 on the same texel when
# quantizing interpolated triangle UVs to float32. Use nearest sampling in game.
TILES = {STRANDS: (7, 'EXTEND'), MANTLE: (304, 'REPEAT')}
FACE_X = 720
TOP = 128
PAD = 7


def array(items, prop, width, dtype=np.float32):
    data = np.empty((len(items), width), dtype=dtype)
    items.foreach_get(prop, data.ravel())
    return data


def srgb(linear):
    x = np.clip(linear, 0, 1)
    return np.rint(255 * np.where(x <= .0031308, 12.92 * x, 1.055 * x ** (1 / 2.4) - .055)).astype(np.uint8)


def skin(mesh, atlas):
    # This POINT attribute is linear RGB. Its colour manifold is almost planar:
    # use red and green as affine coordinates and fit blue in linear light. This
    # also interpolates inside a triangle, unlike interpolating palette indices.
    attr = mesh.color_attributes['37 • Porcelain / facial warmth']
    if attr.domain != 'POINT' or attr.data_type != 'FLOAT_COLOR':
        raise ValueError('PX40 skin requires per-vertex linear colours')
    colors = array(attr.data, 'color', 4).astype(np.float64)[:, :3]
    low = colors[:, :2].min(axis=0)
    span = np.ptp(colors[:, :2], axis=0)
    coords = (colors[:, :2] - low) / span
    plane = np.column_stack((coords, np.ones(len(coords))))
    a, b, c = np.linalg.lstsq(plane, colors[:, 2], rcond=None)[0]
    y, x = np.indices((256, 256)) / 255.
    lut = srgb(np.stack((low[0] + span[0] * x, low[1] + span[1] * y, a * x + b * y + c), axis=2))
    u, v = np.rint(coords * 255).astype(int).T
    error = np.abs(lut[v, u].astype(int) - srgb(colors)).max()
    if error > 1:
        raise ValueError(f'Skin no longer fits the two-dimensional palette: {error} sRGB levels')
    atlas[TOP-PAD:TOP+256+PAD, FACE_X-PAD:FACE_X+256+PAD] = np.pad(lut, ((PAD, PAD), (PAD, PAD), (0, 0)), 'edge')
    print(f'  skin: {len(colors)} vertex colours, max nearest-texel error {error}/255')
    return ((FACE_X + .5, TOP + .5) + coords * 255) / SIZE


def hair_tiles(atlas):
    for name, (left, extension) in TILES.items():
        image = bpy.data.images[name]
        if (not image.packed_file or image.is_float or image.colorspace_settings.name != 'sRGB'
                or tuple(image.size) != (256, 256)):
            raise ValueError(f'Expected a packed byte sRGB hair texture: {name}')
        # Blender byte-image buffers are ALREADY encoded, unlike FLOAT_COLOR.
        # Reverse the row order once; never apply a second sRGB transfer here.
        pixels = np.empty(256 * 256 * 4, np.float32)
        image.pixels.foreach_get(pixels)
        rgba = np.rint(pixels.reshape(256, 256, 4)[::-1] * 255).astype(np.uint8)
        if not np.all(rgba[:, :, 3] == 255):
            raise ValueError(f'Unexpected transparency: {name}')
        repeat = extension == 'REPEAT'
        right = PAD + (128 if repeat else 0)
        padded = np.pad(rgba[:, :, :3], ((PAD, PAD), (PAD, right), (0, 0)), 'wrap' if repeat else 'edge')
        atlas[TOP-PAD:TOP+256+PAD, left-PAD:left+256+right] = padded


def hair_uv(mesh, loops):
    nodes = mesh.materials[0].node_tree.nodes
    tex, = (n for n in nodes if n.type == 'TEX_IMAGE')
    source = tex.inputs['Vector'].links[0].from_node
    left, extension = TILES[tex.image.name]
    if source.type != 'UVMAP' or tex.extension != extension:
        raise ValueError(f'Unexpected hair UV graph: {mesh.name}')
    uv = array(mesh.uv_layers[source.uv_map].data, 'uv', 2).astype(np.float64)[loops]
    # Do not use modulo or clamp individual corners: interpolation across a seam
    # would then sample unrelated strands. The physical gutters implement both modes.
    uv[..., 1] = 1 - uv[..., 1]
    px = uv * 256
    limit = (384 if extension == 'REPEAT' else 256, 256)
    if np.any(px < -PAD + 1) or np.any(px > np.array(limit) + PAD - 1):
        raise ValueError(f'Hair UV outside padded tile: {mesh.name}')
    out = (((left, TOP) + px) / SIZE).astype(np.float32).astype(np.float64)
    # Test texel addresses after the AP40 float32 round trip, including seams.
    for src, dst in ((uv, out), (uv.mean(axis=1), out.mean(axis=1))):
        expected = np.floor(src * 256)
        actual = np.floor(dst * SIZE) - (left, TOP)
        if not np.array_equal(actual, expected):
            raise ValueError(f'Texel address changed at a corner or centroid: {mesh.name}')
    return out


def game(xyz):
    # Determinant +1: the Y/Z exchange and X reflection cancel.
    return xyz[..., [0, 2, 1]] * (-1., 1., 1.)


def unit(vec):
    length = np.linalg.norm(vec, axis=-1, keepdims=True)
    if not np.all(length > 1e-12):
        raise ValueError('Degenerate triangle or zero normal')
    return vec / length


def corners(obj, atlas):
    mesh = obj.data
    if obj.type != 'MESH' or obj.hide_render or len(mesh.materials) != 1:
        raise ValueError(f'Unexpected portrait object: {obj.name}')
    mesh.calc_loop_triangles()
    matrix = np.array(obj.matrix_world)
    transform = matrix[:3, :3]
    vertices = game(array(mesh.vertices, 'co', 3) @ transform.T + matrix[:3, 3])
    loops = array(mesh.loop_triangles, 'loops', 3, np.int32)
    if np.linalg.det(transform) < 0:
        loops = loops[:, [0, 2, 1]]
    tri = array(mesh.loops, 'vertex_index', 1, np.int32).ravel()[loops]
    points = vertices[tri]
    normals = unit(game(array(mesh.corner_normals, 'vector', 3)[loops] @ np.linalg.inv(transform)))
    # PX40's transferred smoothing normals sometimes cross the tangent plane at
    # a decimated tip. Keep the mesh's coherent winding and each split normal's
    # tangent direction; move only those offending corners into the face hemisphere.
    flat = unit(np.cross(points[:, 1] - points[:, 0], points[:, 2] - points[:, 0]))[:, None, :]
    dot = np.sum(normals * flat, axis=2, keepdims=True)
    normals = unit(normals + np.where(dot <= 0, .001 - dot, 0) * flat)
    if obj.name == HEAD:
        uv = skin(mesh, atlas)[tri]
        back = np.zeros(len(tri), dtype=bool)
    else:
        uv = hair_uv(mesh, loops)
        back = points[:, :, 1].min(axis=1) < 1.64
    data = np.concatenate((uv, normals, points), axis=2).astype('>f4')
    if not np.isfinite(data).all() or np.any(uv < 0) or np.any(uv > 1):
        raise ValueError(f'Non-finite corner or invalid UV: {obj.name}')
    print(f'  {obj.name}: {len(tri)} triangles, {back.sum()} back, {(dot <= 0).sum()} corrected corners')
    return data[~back], data[back]


def portrait(scene):
    scene.frame_set(1, subframe=0.)  # Neutral F104 stance, before the animated gaze and head turn.
    deps = bpy.context.evaluated_depsgraph_get()
    if {obj.name for obj in scene.objects if obj.name.startswith('40 | Hair')} != set(HAIR):
        raise ValueError('Expected exactly the four PX40 hair groups')
    atlas = np.zeros((SIZE[1], SIZE[0], 3), dtype=np.uint8)
    hair_tiles(atlas)
    parts = [corners(scene.objects[name].evaluated_get(deps), atlas) for name in (HEAD, *HAIR)]
    out = io.BytesIO()
    with gzip.GzipFile(filename='', fileobj=out, mode='wb', compresslevel=9, mtime=0) as gz:
        gz.write(b'AP40')
        for label, pieces in zip(('rigid', 'back'), zip(*parts)):
            block = np.concatenate(pieces, axis=0, dtype='>f4')
            gz.write(struct.pack('>i', len(block)))
            gz.write(block.tobytes())
            print(f'  {label}: {len(block)} triangles')
    return out.getvalue(), png(atlas)


def png(rgb):
    def chunk(tag, payload):
        return struct.pack('>I', len(payload)) + tag + payload + struct.pack('>I', zlib.crc32(tag + payload))

    header = struct.pack('>IIBBBBB', *SIZE, 8, 2, 0, 0, 0)
    rows = b''.join(b'\0' + row.tobytes() for row in rgb)
    return (b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', header) + chunk(b'sRGB', b'\0')
            + chunk(b'IDAT', zlib.compress(rows, 9)) + chunk(b'IEND', b''))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check', action='store_true', help='Rebuild in memory and compare both outputs byte for byte')
    args = parser.parse_args(sys.argv[sys.argv.index('--') + 1:] if '--' in sys.argv else [])
    if not bpy.app.background or bpy.app.version[:2] != (5, 3):
        raise RuntimeError('Use Blender 5.3 in background mode on Ayanami-PX40-Compact.blend')
    data, image = portrait(bpy.context.scene)
    outputs = {DEST / 'AyanamiPortrait.bin.gz': data, DEST / 'ayanamiPortrait.png': image}
    if args.check:
        stale = [p.name for p, content in outputs.items() if not p.is_file() or p.read_bytes() != content]
        if stale:
            raise ValueError('Missing or stale AP40 assets: ' + ', '.join(stale))
    else:
        DEST.mkdir(parents=True, exist_ok=True)
        for path, content in outputs.items():
            path.write_bytes(content)
    print('AP40', 'checked' if args.check else 'exported', {p.name: len(b) for p, b in outputs.items()})


if __name__ == '__main__':
    main()
