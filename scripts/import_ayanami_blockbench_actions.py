"""Sync the two interaction clips from a Blockbench Generic Model export to Minecraft's Ayanami rig."""
import argparse
import json
import math
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
RIG = ROOT / 'src/main/resources/assets/123technology/models/Ayanami.rig.json'
CLIPS = {'inspect_machine': 68, 'examine_item': 52}
AXES = ('x', 'y', 'z')
# Bake the NPC's original body scale into all game-space lengths (not angles, UVs or time).
GAME_BLOCKS_PER_BB_UNIT = 1.15 / 16


def layer_bindings(model):
    """Resolve duplicated 'bone' labels by UUID and the unique mesh attached to each group."""
    elements = {e['uuid']: e['name'] for e in model['elements']}
    aliases = {'right_upper_leg': 'right_leg', 'left_upper_leg': 'left_leg',
               'right_forearm': 'right_elbow', 'left_forearm': 'left_elbow',
               'right_calf': 'right_shin', 'left_calf': 'left_shin'}
    drivers = {'torso', 'head', 'right_eye', 'left_eye', 'right_arm', 'left_arm', *aliases}
    result = {}

    def walk(children, parent):
        for group in children:
            if isinstance(group, str):
                continue
            direct = [elements[c] for c in group['children'] if isinstance(c, str) and elements[c] in drivers]
            if not direct and not group['children'] and parent == 'right_arm':
                direct = ['right_hand']  # Empty item socket, not a mesh.
            if len(direct) > 1:
                raise ValueError(f'Ambiguous driving meshes: {direct}')
            bone = aliases.get(direct[0], direct[0]) if direct else None
            if bone:
                if bone in result.values():
                    raise ValueError(f'Duplicate driving group for {bone}')
                result[group['uuid']] = bone
            walk(group['children'], bone)
    walk(model['outliner'], None)
    return result


def extract(model, expected=CLIPS, binding=None):
    clips = {}
    for animation in model.get('animations', []):
        name = animation['name'].removeprefix('animation.')
        if name not in expected:
            continue
        duration = expected[name]
        if name in clips or abs(animation['length'] * 20 - duration) > 1e-5:
            raise ValueError(f'{name}: expected a unique clip of {duration} ticks')
        clip = clips[name] = {'duration': duration, 'tracks': {}}
        modes = {key['interpolation'] for animator in animation['animators'].values()
                 for key in animator.get('keyframes', [])}
        if binding is not None:
            if modes == {'linear'}:
                clip['linear'] = True
            elif modes - {'bezier'}:
                raise ValueError(f'{name}: unsupported mixed interpolation {modes}')
        for uid, animator in animation['animators'].items():
            if not animator.get('keyframes'):
                continue
            bone = binding[uid] if binding is not None else animator['name']
            channels = {}
            if binding is not None and modes == {'bezier'}:
                # Smoothstep exactly represents flat handles at one third of the segment duration.
                keys = animator['keyframes']
                for channel in {key['channel'] for key in keys}:
                    ordered = sorted((k for k in keys if k['channel'] == channel), key=lambda k: k['time'])
                    for a, b in zip(ordered, ordered[1:]):
                        third = (b['time'] - a['time']) / 3
                        if (any(abs(x) > 1e-5 for x in a['bezier_right_value'] + b['bezier_left_value'])
                            or any(abs(x - third) > 1e-5 for x in a['bezier_right_time'])
                            or any(abs(x + third) > 1e-5 for x in b['bezier_left_time'])):
                            raise ValueError(f'{name}/{bone}: unsupported Bezier handles')
            for key in animator.get('keyframes', []):
                channel = key['channel']
                time = key['time'] * 20
                tick = round(time)
                points = key['data_points']
                if channel not in ('rotation', 'position') or len(points) != 1 or abs(tick - time) > 1e-5:
                    raise ValueError(f'{name}/{bone}: use 20 FPS numeric position or rotation keys')
                values = [float(points[0][axis]) for axis in AXES]
                if not all(map(math.isfinite, values)):
                    raise ValueError(f'{name}/{bone}: key values must be finite')
                if binding is not None and channel == 'rotation':
                    # Blockbench generic animation rotations invert X/Y relative to the baked OBJ.
                    values = [-values[0], -values[1], values[2]]
                if channel == 'position':
                    values = [value * GAME_BLOCKS_PER_BB_UNIT for value in values]
                channels.setdefault(channel, []).append([tick, *values])
            for channel, frames in channels.items():
                frames.sort(key=lambda frame: frame[0])
                if frames[0] != [0, 0, 0, 0] or frames[-1] != [duration, 0, 0, 0] or any(
                    a[0] >= b[0] for a, b in zip(frames, frames[1:])
                ):
                    raise ValueError(f'{name}/{bone}: each channel must begin and end neutral')
                target = clip['tracks'] if channel == 'rotation' else clip.setdefault('translations', {})
                if bone in target:
                    raise ValueError(f'{name}: multiple {channel} tracks target {bone}')
                target[bone] = frames
    if set(clips) != set(expected):
        raise ValueError(f'Missing clips: {set(expected) - set(clips)}')
    return clips


def format_clip(clip):
    lines = ['{', f'  "duration": {clip["duration"]},']
    if clip.get('linear'):
        lines.append('  "linear": true,')
    sections = [key for key in ('tracks', 'translations') if key in clip]
    for index, key in enumerate(sections):
        lines.append(f'  "{key}": {{')
        tracks = []
        for bone, frames in clip[key].items():
            clean = [[int(v) if v == int(v) else v for v in frame] for frame in frames]
            tracks.append(f'    {json.dumps(bone)}: {json.dumps(clean)}')
        if tracks:
            lines.append(',\n'.join(tracks))
        lines.append('  },' if index + 1 < len(sections) else '  }')
    return '\n'.join([*lines, '}'])


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('blockbench_project', type=Path)
    args = parser.parse_args()
    model = json.loads(args.blockbench_project.read_text(encoding='utf-8-sig'))
    current = RIG.read_text(encoding='utf-8')
    decoder = json.JSONDecoder()
    rig = decoder.decode(current)
    layered = any(e['name'] == 'right_upper_leg' for e in model['elements'])
    clips = extract(model, binding=layer_bindings(model) if layered else None)
    bones = {bone['name'] for bone in rig['bones']}
    for name, clip in clips.items():
        if (clip['tracks'].keys() | clip.get('translations', {}).keys()) - bones:
            raise ValueError(f'{name}: contains unknown bones')
    # Keep authored formatting and all unrelated clips unchanged. Locate JSON values, not brace patterns.
    for name, clip in clips.items():
        value = '\n    '.join(format_clip(clip).splitlines())
        if name in rig['clips']:
            start = re.search(r'"' + name + r'"\s*:\s*(?=\{)', current).end()
            _, end = decoder.raw_decode(current, start)
            current = current[:start] + value + current[end:]
        else:
            start = re.search(r'"clips"\s*:\s*(?=\{)', current).end()
            _, end = decoder.raw_decode(current, start)
            closing = current.rfind('\n', start, end)
            current = current[:closing] + ',\n    ' + json.dumps(name) + ': ' + value + current[closing:]
    # Validate the splice before replacing the runtime resource.
    json.loads(current)
    RIG.write_bytes(current.encode('utf-8'))


if __name__ == '__main__':
    main()
