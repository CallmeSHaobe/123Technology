"""Bake the four Quiet studies with Blender 5.3, not the editor's current pose.

blender -b generate/ayanami/Ayanami-Quiet-v7.blend --python-exit-code 1 --python scripts/export_ayanami_quiet.py
Add -- --check to compare without writing. No changes are saved to the .blend.
"""
import gzip
import io
import struct
import sys
from pathlib import Path

import bpy
import numpy as np
from mathutils import Matrix

OUTPUT = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/123technology/models/AyanamiQuiet.bin.gz'
ACTIONS = ('hug_knees', 'hands_behind_back', 'look_at_palm', 'turn_to_sound')
HEAD = {'head', 'upper_eyelids', 'left_lashes', 'right_lashes', 'left_eye', 'right_eye'}
C = Matrix(((-1, 0, 0, 0), (0, 0, 1, 0), (0, 1, 0, 0), (0, 0, 0, 1)))
SCALE = 16384


def export():
    scene = bpy.context.scene
    assert scene.name == 'Ayanami • Quiet' and scene.render.fps / scene.render.fps_base == 20
    rig = scene.objects['Quiet • Rig']
    assert [s.frame_start for s in rig.animation_data.nla_tracks[0].strips] == [0, 100, 200, 300]
    meshes = {o.name.removeprefix('Quiet • '): o for o in scene.objects if o.type == 'MESH'}
    assert HEAD <= meshes.keys() and len(meshes) == 20
    # Reuse the game's head, pupils and lids, including its blink overlay and custom face normals.
    body = [meshes[k] for k in sorted(meshes.keys() - HEAD)]
    out = io.BytesIO()
    out.write(b'AQ01')
    out.write(struct.pack('>BB', len(body), len(ACTIONS)))
    count = 0
    for obj in body:
        mesh = obj.data
        mesh.calc_loop_triangles()
        label = obj.name.removeprefix('Quiet • ').replace(' ', '_').encode('ascii')
        out.write(struct.pack('>H', len(label)) + label)
        out.write(struct.pack('>HH', len(mesh.vertices), len(mesh.loop_triangles)))
        for tri in mesh.loop_triangles:
            for li in tri.loops:
                u, v = mesh.uv_layers.active.data[li].uv
                # Forge OBJ flips V on import. C is a proper rotation, so winding is unchanged.
                out.write(struct.pack('>Hff', count + mesh.loops[li].vertex_index, u, 1 - v))
        count += len(mesh.vertices)
    # Frame 200 is shared: the outgoing wrist study owns the cuff key, while the palm
    # loop must start with its own neutral sleeves. Patch only the in-memory export copy.
    cuffs = meshes['torso'].data.shape_keys.key_blocks
    deps = bpy.context.evaluated_depsgraph_get()
    for index, name in enumerate(ACTIONS):
        if name == 'look_at_palm':
            for dst, src in zip(cuffs['Sleeve 200'].data, cuffs['Sleeve 202'].data):
                dst.co = src.co
            meshes['torso'].data.shape_keys.update_tag()
        label = name.encode('ascii')
        out.write(struct.pack('>H', len(label)) + label + struct.pack('>H', 100))
        previous = np.zeros((count, 3), dtype=np.int32)
        for tick in range(100):
            # A shared NLA boundary belongs to the preceding strip at exactly 0.0.
            scene.frame_set(index * 100 + tick, subframe=.001 if index and not tick else 0.0)
            head = rig.pose.bones['head'].matrix @ rig.data.bones['head'].matrix_local.inverted()
            game = C @ head @ C
            # Row-major affine matrix followed by the two pupil offsets in head space.
            pose = [x for row in list(game)[:3] for x in row]
            for eye in ('right_eye', 'left_eye'):
                obj = meshes[eye]
                evaluated = obj.evaluated_get(deps)
                offset = head.inverted() @ evaluated.data.vertices[0].co - obj.data.vertices[0].co
                pose.extend(C.to_3x3() @ offset)
            assert max(map(abs, pose[12:])) < .02, (name, tick, pose)
            out.write(struct.pack('>18f', *pose))
            pos = np.empty((count, 3), dtype=np.float32)
            start = 0
            for obj in body:
                current = obj.evaluated_get(deps)
                vertices = current.data.vertices
                assert len(vertices) == len(obj.data.vertices), (obj.name, len(vertices))
                section = pos[start:start + len(vertices)]
                vertices.foreach_get('co', section.reshape(-1))
                matrix = np.array(current.matrix_world)
                section[:] = section @ matrix[:3, :3].T + matrix[:3, 3]
                start += len(vertices)
            coords = np.rint(pos[:, [0, 2, 1]] * [-SCALE, SCALE, SCALE])
            assert np.isfinite(coords).all() and np.max(np.abs(coords)) < 32768
            # Delta encoding keeps stationary garments/legs cheap. Java adds modulo 2^16.
            current = coords.astype(np.int32)
            out.write((current - previous).astype('>i2').tobytes())
            previous = current
    return out.getvalue()


if __name__ == '__main__':
    data = export()
    if '--check' in sys.argv:
        if gzip.decompress(OUTPUT.read_bytes()) != data:
            raise RuntimeError('Stale Quiet animation data')
    else:
        OUTPUT.write_bytes(gzip.compress(data, compresslevel=7, mtime=0))
    print('Quiet: 4 x 100 ticks,', OUTPUT.stat().st_size, 'bytes')
