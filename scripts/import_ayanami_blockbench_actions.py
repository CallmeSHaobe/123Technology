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


def extract(model):
    clips = {}
    for animation in model.get('animations', []):
        name = animation['name'].removeprefix('animation.')
        if name not in CLIPS:
            continue
        duration = CLIPS[name]
        if name in clips or abs(animation['length'] * 20 - duration) > 1e-5:
            raise ValueError(f'{name}: expected a unique clip of {duration} ticks')
        clip = clips[name] = {'duration': duration, 'tracks': {}}
        for animator in animation['animators'].values():
            bone = animator['name']
            channels = {}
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
                if channel == 'position':
                    values = [value / 16 for value in values]
                channels.setdefault(channel, []).append([tick, *values])
            for channel, frames in channels.items():
                frames.sort(key=lambda frame: frame[0])
                if frames[0] != [0, 0, 0, 0] or frames[-1] != [duration, 0, 0, 0] or any(
                    a[0] >= b[0] for a, b in zip(frames, frames[1:])
                ):
                    raise ValueError(f'{name}/{bone}: each channel must begin and end neutral')
                target = clip['tracks'] if channel == 'rotation' else clip.setdefault('translations', {})
                target[bone] = frames
    if set(clips) != set(CLIPS):
        raise ValueError(f'Missing clips: {set(CLIPS) - set(clips)}')
    return clips


def format_clip(clip):
    lines = ['{', f'  "duration": {clip["duration"]},']
    sections = [key for key in ('tracks', 'translations') if key in clip]
    for index, key in enumerate(sections):
        lines.append(f'  "{key}": {{')
        tracks = []
        for bone, frames in clip[key].items():
            clean = [[int(v) if v == int(v) else v for v in frame] for frame in frames]
            tracks.append(f'    {json.dumps(bone)}: {json.dumps(clean)}')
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
    clips = extract(model)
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
    # The game eases each segment with smoothstep; mirror that easing in Blockbench when editing the project.
    json.loads(current)
    RIG.write_bytes(current.encode('utf-8'))


if __name__ == '__main__':
    main()
