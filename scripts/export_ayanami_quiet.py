"""Bake the three Quiet studies with Blender 5.3, not the editor's current pose.

blender -b generate/ayanami/Ayanami-PX33A-Quiet.blend --python-exit-code 1 --python scripts/export_ayanami_quiet.py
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
ACTIONS = ('hug_knees', 'look_at_palm', 'turn_to_sound')
HEAD = {'head', 'upper_eyelids', 'left_lashes', 'right_lashes', 'left_eye', 'right_eye'}
C = Matrix(((-1, 0, 0, 0), (0, 0, 1, 0), (0, 1, 0, 0), (0, 0, 0, 1)))
SCALE = 16384


def export_px(scene):
    """Sample a single topology from the same vertex map and atlas as the OBJ."""
    sys.dont_write_bytecode = True
    sys.path.insert(0, str(Path(__file__).resolve().parent))
    import export_ayanami_px as px

    assert scene.render.fps / scene.render.fps_base == 20
    rig = scene.objects[px.PREFIX + 'Rig']
    starts = (0, 100, 200)
    assert scene.frame_end == 299
    assert [strip.frame_start for strip in rig.animation_data.nla_tracks[0].strips] == sorted(starts)
    scene.frame_set(104)
    groups = px.build_groups(scene)
    body = {name: group for name, group in groups.items() if name not in px.HEAD}
    out = io.BytesIO()
    out.write(b'AQ01')
    out.write(struct.pack('>BB', len(body), len(ACTIONS)))
    refs = []
    for name, group in body.items():
        label = name.encode('ascii')
        out.write(struct.pack('>H', len(label)) + label)
        out.write(struct.pack('>HH', len(group.pos), len(group.tri)))
        for tri, uv in zip(group.tri, group.uv):
            for index, (u, v) in zip(tri, uv):
                out.write(struct.pack('>Hff', len(refs) + int(index), u, 1 - v))
        refs.extend(group.sources)
    # Gather each evaluated object only once, even for sleeves and legs spanning groups.
    mapping = {}
    for dst, (name, src) in enumerate(refs):
        mapping.setdefault(name, []).append((dst, src))
    mapping = {scene.objects[name]: np.array(pairs).T for name, pairs in mapping.items()}
    head_pos = dict(zip(groups['head'].sources, groups['head'].pos))
    seam = np.array([i for i, ref in enumerate(refs) if ref in head_pos], dtype=int)
    seam_base = np.array([head_pos[refs[i]] for i in seam])
    assert len(seam) > 0 and len(refs) < 65536
    eyes = ('right_eye', 'left_eye')
    rest = {eye: groups[eye].pos.mean(0) for eye in eyes}
    print('PX33A Quiet:', len(refs), 'body vertices,', len(seam), 'shared hairline vertices', flush=True)
    coords = np.empty((len(refs), 3), dtype=np.float64)
    for action, start in zip(ACTIONS, starts):
        label = action.encode('ascii')
        out.write(struct.pack('>H', len(label)) + label + struct.pack('>H', 100))
        previous = np.zeros_like(coords, dtype=np.int32)
        peak = 0
        for tick in range(100):
            scene.frame_set(start + tick)
            deps = bpy.context.evaluated_depsgraph_get()
            head = rig.pose.bones['head'].matrix @ rig.data.bones['head'].matrix_local.inverted()
            game = C @ head @ C
            pose = [x for row in list(game)[:3] for x in row]
            for eye in eyes:
                obj = scene.objects[px.PREFIX + eye].evaluated_get(deps)
                center = px.read_array(obj.data.vertices, 'co', 3).astype(float).mean(0)
                local = np.array(head.inverted() @ obj.matrix_world)
                pose.extend(px.to_game(local[:3, :3] @ center + local[:3, 3] - rest[eye]))
            assert max(map(abs, pose[12:])) < .01, (action, tick, pose)
            out.write(struct.pack('>18f', *pose))
            for obj, (dst, src) in mapping.items():
                ev = obj.evaluated_get(deps)
                mat = np.array(ev.matrix_world)
                coords[dst] = px.read_array(ev.data.vertices, 'co', 3)[src] @ mat[:3, :3].T + mat[:3, 3]
            # The crown is shared with the static head. Keep both sides of its split coincident.
            h = np.array(head)
            coords[seam] = seam_base @ h[:3, :3].T + h[:3, 3]
            values = np.rint(px.to_game(coords) * SCALE)
            assert np.isfinite(values).all() and np.abs(values).max() < 32768, (action, tick)
            current = values.astype(np.int32)
            if not tick:
                first = current
            else:
                peak = max(peak, np.abs(current - previous).max())
            out.write((current - previous).astype('>i2').tobytes())
            previous = current
        jump = np.abs(previous - first)
        if peak > .075 * SCALE or jump.max() > .005 * SCALE:
            raise ValueError(f'{action}: excessive motion or loop gap ({peak}, {jump.max()})')
        print(action, 'largest step / loop gap (mm)', round(peak * 1000 / SCALE, 3),
              round(jump.max() * 1000 / SCALE, 3), refs[jump.max(axis=1).argmax()], flush=True)
    return out.getvalue()


def export():
    scene = bpy.context.scene
    if 'PX33A' in scene.name:
        return export_px(scene)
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
    for start, name in zip((0, 200, 300), ACTIONS):  # Archived scene: skip its retired second strip.
        if name == 'look_at_palm':
            for dst, src in zip(cuffs['Sleeve 200'].data, cuffs['Sleeve 202'].data):
                dst.co = src.co
            meshes['torso'].data.shape_keys.update_tag()
        label = name.encode('ascii')
        out.write(struct.pack('>H', len(label)) + label + struct.pack('>H', 100))
        previous = np.zeros((count, 3), dtype=np.int32)
        for tick in range(100):
            # A shared NLA boundary belongs to the preceding strip at exactly 0.0.
            scene.frame_set(start + tick, subframe=.001 if start and not tick else 0.0)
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
    if 'PX33A' not in bpy.context.scene.name and '--check' not in sys.argv:
        raise RuntimeError('Open the PX33A Quiet scene to publish the current game cache, not a legacy project.')
    data = export()
    if '--check' in sys.argv:
        if gzip.decompress(OUTPUT.read_bytes()) != data:
            raise RuntimeError('Stale Quiet animation data')
    else:
        OUTPUT.write_bytes(gzip.compress(data, compresslevel=7, mtime=0))
    print('Quiet: 3 x 100 ticks,', OUTPUT.stat().st_size, 'bytes')
