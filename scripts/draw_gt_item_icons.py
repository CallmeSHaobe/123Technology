"""Hand-drawn 32x32 item sprites; no source images are sampled or resized.

Every glyph character is one pixel. The exporter only adds transparent padding
and encodes the finished canvas. The optional preview repeats pixels at 4x.
"""

import argparse
import json
from pathlib import Path
import struct
import zlib

ROOT = Path(__file__).resolve().parents[1]
ITEMS = ROOT / 'src/main/resources/assets/123technology/textures/items'


def palette(entries):
    return {'.': b'\0' * 4, **{key: bytes.fromhex(rgb + 'FF') for key, rgb in (pair.split(':') for pair in entries.split())}}


BRAIN = palette('o:793240 d:9e3d50 m:c34e62 p:da6676 h:ed8691 l:f6a5aa s:bd9ca3 t:e8c6ce B:1834a5 b:4163ec R:bd202d r:f34447')
METAL = palette('o:101820 d:243241 s:354858 m:486073 a:647b8b h:8298a6 l:a7b9c0 k:15202f g:6a9d3c y:aac96b c:1c6577 b:2294a5 t:3eccce w:8ff5ee p:504576 v:725cb0 V:9b78e1 W:d9c3ff')
CORE = palette('o:14112a d:252042 s:39315c m:555087 g:7283ab a:9baccc h:bccce7 p:422b87 v:613bc2 V:9864f1 W:d3abff b:3569d1 c:64c0f5 w:b9eaff k:090b1a')
RICE = palette('o:633a2c d:9c532c s:bc7438 m:dc9347 a:efb565 h:ffd389 l:ffe6ae w:fff2cf r:d97538')
PEACH = palette('o:ae5d25 d:d57927 m:ee982b a:f8b432 h:ffca4a l:ffdc68 g:637d32 s:879d3b t:b5b149 b:8c6536')

SPRITES = {
    'BrainsHuman.png': (BRAIN, '''
.........ooooooo...........
......ooodhhhlhpooo........
....oohhlhpphhpphhpoo......
...ohhplpphhpmlhhhphpo.....
..ohplhpmmhphmpmphpmhpo....
.ohplhpmhplpphhphmmhphpo...
.ohhpppphppmphmhhhlpmhhpo..
ophmhhmpphphhppmhhphhpmhpo.
ohhpphphlphmpphphmpmphhhpo.
opmhlphhmhplhpmhmhhphpphmpo
opmmhhpphpphmpphmhlphmhmppo
oppphmhmhpphpmhpphphpmmppmo
odmphmppmmhphhhmmpphmhpppdo
.oddmmpphphmpmmphhppmmpmmdo
...ooodmmhmmmppmmppmmddmdo.
......oodmmppmmppmmddmmdo..
.........oodmdmmmddmmmdo...
...........oooddmmmddoo....
..............odddddo......
...............oddmo.......
................odmo.......
................odpo.......
.................oo........
'''),
    'ComputeCenterD99.png': (METAL, '''
............oooo............
.........ooomaaaooo.........
......ooommaahahaaaooo......
...ooommaahahaaaaaaaaooo....
.oommaahahaaaaaaaaaaaaaaoo..
.ohhmmaaaaaaaaaaaaaaaahhho..
.omahhmmaaaaaaaaaaaahhhhmo..
.ommmmahhhmmaaaaahhhhmmsmo..
.omssmmmsaahhmmhhmmmmmssmo..
.omsssssmmmmoohmmmmmmsssmo..
.omskkssssmsoohmmmmmssssmo..
.omskkkkssmsoohmmmssssssmo..
.omskkgkkkmsoohmmsssssssmo..
.omskskgykmsoohmssssssdsmo..
.omskskskkmsoohmssssdddsmo..
.omskskskkmsoohmssssdkdsmo..
.omskskskkmsoohmsssdkadsmo..
.omskskskkmsoohmssdkakdsmo..
.omskskskkmsoohmssdkksdsmo..
.omskskskkmsoohmsddkddssmo..
.omskskskkmsoohmsddsddssmo..
.omdkskskkmsoohmssdsssssmo..
.omddkskskmsoohmssssssmsmo..
.oomddksssmsoohmsssssmmsmo..
...oomdddmssoohmssmmmsmoo...
.....oomdddsoohmsmmmsmoo....
.......oomdsoohmmmsmoo......
.........oomoohmsmoo........
...........ooohmoo..........
.............ooo............
'''),
    'ComputeCenterD199.png': (METAL, '''
..............oooo..........
..........oooossasooo.......
.......ooossmmasasmssooo....
....ooosmmmaaasmssasssssoo..
..oosmmmahasmssassssmmmsmso.
.oahaaaahssaaasasssmmsmmsho.
.oamhhaaaaassaassmmsmmmhmo.
.omsskshhhaaaasmmsmmhhhmso.
.omskkksskshhahhmmhhhmssso.
.omstbbkksskssoohhmmssdsso.
.omskttbbkkksoohmssssddsso.
.omskkkttbbksoohmsssdsdsso.
.omstbkkkttksoohmsssdsdsso.
.omskttbbkkksoohmsssdsdsso.
.omskkkttbbksoohmsssdsdsso.
.omskbbkkttksoohmsssdsdsso.
.omskctbbkkksoohmsssdsdsso.
.omskcwbcttksoohmsssdsdsso.
.omskcbbcktksoohmsssdsdsso.
.omskcbkcttksoohmsssdsdsso.
.omskcbkctbksoohmsssdsdsso.
.omskcbtctbksoohmsssdsdsso.
.omskcbcctbksoohmsssdsmsso.
.omskbttctbksoohmsssdsmsso.
.oomskkbttbksoohmsssmmmsso.
...oomskkbtksoohmssmmmssoo.
.....oomskkbsoohmsmmmsmoo..
.......oomsksoohmmmsmoo....
.........oomsoohmsmoo......
...........ooohooo.........
..............oo...........
'''),
    'ComputeCenterD999.png': (METAL, '''
..............ooo.............
...........oooaasooo..........
........ooomaahaaammooo.......
.....ooommaahahaaaaasmmmoo....
.....oahmmaaaaahaasssmmsho....
.....omdshhmmamsmmmmmhhmso....
.....omsddshhhmmhhhhhmdsso....
...ooomspsddshhmmdsmmddssooo..
.oomaamspppsddsoohmmdsdssoamo.
.oahmamsdpvpsdsoohmsdsmssohmo.
.omshhmsddpvvppoohmsdsmssohmo.
.omsdmmssddppvVoohmsdsmssohmo.
.omsdsmmmssdpVWoohmsdsmssohmo.
.omsdsddmmhppVVvVvmmddmssohmo.
.omsdspddmmcpVWVWvmmmsmssohmo.
.omsdspvdpptVVwvVvmmmssssohmo.
.omsdspvdpbctWVvVvmmhmmssahmo.
.omsdsdpdpbctWVvvvhhhmmssmhmo.
.omsdsmddpbbctVpvhmhmmssmshmo.
.omsdsmddpbbbcpvvhhmmssmmshmo.
.omsdsmdmmmmpvvhmmhssmmssmhmo.
.omsddmddmmhpphmmhssmmsssmhmo.
.oomsddmddmmmhmmhssmmsdssmhoo.
...oomsddmddmmmhssmmssdsmoo...
.....oomsddmddmhsmmsdsmoo.....
.......oomsddmdhsmsdsoo.......
.........oomsddhsdsoo.........
...........oomshmoo...........
.............oooo.............
'''),
    'SpacetimeCoolingCore.png': (CORE, '''
....oooooooooooooooooooooo....
...omgmgmmmmgmgmgmmmmgmgmdo...
..omaddddddddgagddddddddddmo..
.omgdsddddvvVVwVVvvddddsdgmao.
.ogdddddvvVpbbVbbpVvvddddddgo.
.ogdsddvVppbbcccbbppVvdddsdgo.
.omddddVvpbbccwwccbbpvVddddmo.
.omdddVvpbbccWVWVccbbpvVdddmo.
.ogddvVpbccWvpppvWccbpVvdddgo.
.ogddVvbcwWvpkkkpvWwcbvVdddgo.
.omdvVpbccVvkkkkkvVccbpVvddmo.
.omdVvbcwWvpkkkkkpvWwcbvVddmo.
.ogvWcbccVvpkkpkkpvVccbcWvdgo.
.oaVWwbccVvkkpvkkvVccbwwWVvao.
.ogvVcccwWvpkkpkkpvWwcccVvdgo.
.ogdVbcwccVvkkkkkvVccwcbVddgo.
.omdvVpbccWvpkkkpvWccbpVvddmo.
.omddvVpbccWvpppvWccbpVvdddmo.
.ogdddVvpbbccWVWVccbbpvVdddgo.
.ogddddVvpbbccwwccbbpvVddddgo.
.omdsddvVppbbcccbbppVvdddsdmo.
.omdddddvvVpbbVbbpVvvddddddmo.
.ogdsdddddvvVVwVVvvdddddsdgdo.
..omaddddddddgagdddddddddmmo..
...omgmgmmmmgmgmgmmmmgmgmdo...
....oooooooooooooooooooooo....
'''),
    'RiceSingularity.png': (RICE, '''
.............ooo.............
............owhlo............
...........owlwwao...........
..........owwlwllao..........
.........owwlwwlhlmo.........
........owlwllwllhhmo........
.......owwlwwalwwlhlso.......
......owwlwhwllwwlhllmo......
.....owlwlhahwlalwlhhhao.....
....owwlwhwwlhwllwhllhlmo....
...owwlwhawllwhawllwhhlhmo...
..owlwlhwllhwllhwhwllwhhlso..
.owlwlhwhwlahwllhwhllhwlhhmo.
.owllhwwlwhwllhawllhhwllhlmo.
ollwhawllhwwhhwllhhwhllhhmlmo
oalhwwhhwllahwlhawllhlwlhhlso
odlhawllhlwhlhwllhlwlhaaalhso
.odahhllhawlhlhwhhlwlhaahlmo.
..ordlhhhahwlhlwalhhalhahso..
...orrdahhalhwlhlhallhhmso...
.....orrdslhhahhalhahlmdo....
.......orrdsmahlalaamdo......
.........oorrrdmaaado........
............ooooooo..........
'''),
    'YellowPeach.png': (PEACH, '''
.........ssssss......ss......
....ssssstttttsg...sstg......
..sstttttssssttsg.sttg.......
..gttssssggggsstsgstg........
...gggggg...gggssgtg.........
.......oooooooggbsgooooo.....
.....oodmaaahhaabsahaamdoo...
....odmaahllllhahmaaaahaamdo..
...ommaahlllllhaahaaaaahaamdo.
..ommaahllllllhahaaaaaahaamdo.
..ommaahlllllhaahaaaaaahamdo.
.ommaaaahlllaaaahaaaaaahammdo
.ommaaaahahaaaaahaaaaaahamddo
.ommaaaaaaaaaaaahaaaaahammddo
.ommaaaaaaaaaaaahaaaaahamdddo
.ommaaaaaaaaaaaaahaaahammmddo
.ommaaaaaaaaaaaaahaaahammdddo
..ommaaaaaaaaaaaaahahammmddo.
..ommaaaaaaaaaaaaahahammmddo.
...ommaaaaaaaaaaaahhammmmdo..
....ommaaaaaaaaaahahmmmddo...
.....ommaaaaaaaaahammmddo....
......ommaaaaaaaammmmddo.....
.......oommaaaaammmmdoo......
.........oommaammmdoo........
...........oodddoo...........
.............ooo.............
'''),
    'MetaItem/25.png': (BRAIN, '''
............ooooooo............
.........ooohhlhlhpooo.........
......ooohhlpphhlpphhpooo......
....oophhlphhppmhhphpphhpoo....
...ohhplphmhhphlhmhhmhmhhppo...
..ohplhhphhplhhpmhhmhlpphmpoo..
.ohplhpmhhmhhmhhphpmhhmphhhpo..
.ohhpphhpphpphphhmhhppphhpphpo.
ophmhhmpphlhhppmhhphhpmhhpmpo.
ohhpphphlphmphphmpmphhhpmhmhpo.
opmhlphhmhplhpmhmhhphpphpmhmppo
opmmhhpphpphmpmhmhlphmhppmhmppo
oppphmhmhpphpmhpphphpmmppmhmppo
odmphmppmmhphhhmmppmhmhmpmpppdo
.odmmpmmhphmpmmphhppmmpmmddmdo.
...ooddmmhmmmppmmppmmddmmddo...
.....ooddmmmmppmdmmmddmmdo.....
.......oodddmmmddmmmddoo.......
.........ooodddmmdddotsso......
............osssttttttso.......
............obtbtsbrtRRo.......
...........obBotbtrrRrrRo......
...........obBobbtrrRorRo......
..........obBoobBorrRorRo......
..........oBo.obBroRrRrRo......
..........oo..obBrRrRoRo.......
.............obBo.rRrRoo.......
.............oBo..oRrRo........
.............oo....oRo.........
....................oo.........
'''),
}


def canvas(colors, art):
    lines = art.strip().splitlines()
    width = max(map(len, lines))
    assert width <= 32 and len(lines) <= 32, (width, len(lines))
    x, y = (32 - width) // 2, (32 - len(lines)) // 2
    rows = [('.' * x + line).ljust(32, '.') for line in lines]
    rows = ['.' * 32] * y + rows + ['.' * 32] * (32 - y - len(rows))
    return [[colors[c] for c in line] for line in rows]


def png(path, rows):
    def chunk(tag, data):
        return struct.pack('>I', len(data)) + tag + data + struct.pack('>I', zlib.crc32(tag + data))

    ihdr = struct.pack('>2I5B', len(rows[0]), len(rows), 8, 6, 0, 0, 0)
    data = zlib.compress(b''.join(b'\0' + b''.join(row) for row in rows), 9)
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', ihdr) + chunk(b'IDAT', data) + chunk(b'IEND', b''))


def preview(path, sprites):
    scale, gap = 4, 12
    span = 32 * scale + gap * 2
    rows = [[bytes.fromhex('373940ff')] * (span * 4) for _ in range(span * 2)]
    for i, sprite in enumerate(sprites):
        x0, y0 = i % 4 * span + gap, i // 4 * span + gap
        for y, line in enumerate(sprite):
            for x, color in enumerate(line):
                rgb = color if color[3] else bytes.fromhex('777982ff' if (x // 4 + y // 4) % 2 else '81838bff')
                for row in rows[y0 + y * scale:y0 + (y + 1) * scale]:
                    row[x0 + x * scale:x0 + (x + 1) * scale] = [rgb] * scale
    png(path, rows)


def main():
    from gt_item_animation import animations, animated_preview

    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--preview', type=Path)
    parser.add_argument('--animation-preview', type=Path)
    args = parser.parse_args()
    sprites = {name: canvas(*art) for name, art in SPRITES.items()}
    clips = animations(sprites, canvas)
    for name, sprite in sprites.items():
        path = ITEMS / name
        if name not in clips:
            if not path.exists():
                png(path, sprite)
            continue
        clip = clips[name]
        png(path, [row for frame in clip.frames for row in frame])
        # Minecraft 1.7.10 reads vertically stacked square frames from the atlas.
        # Explicit durations hold the readable poses without tweening pixels.
        meta = {'animation': {'frametime': 1, 'frames': [
            {'index': index, 'time': ticks} for index, ticks in clip.timeline
        ]}}
        path.with_suffix('.png.mcmeta').write_bytes((json.dumps(meta, indent=2) + '\n').encode('utf-8'))
    if args.preview:
        preview(args.preview, list(sprites.values()))
    if args.animation_preview:
        animated_preview(args.animation_preview, sprites, clips)
    print(f'Rendered {len(clips)} animated 32x32 item textures and preserved the static peach.')


if __name__ == '__main__':
    main()
