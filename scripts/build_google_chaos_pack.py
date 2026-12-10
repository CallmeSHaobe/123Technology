#!/usr/bin/env python3
"""Build the optional Minecraft 1.7.10 Google-chaos language resource pack."""

import argparse
import json
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile, ZipInfo

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / 'resourcepacks/google-chaos'
ASSET_NAME = '123Technology-Google-Chaos-ResourcePack.zip'


def build(output_dir):
    meta = SOURCE / 'pack.mcmeta'
    metadata = json.loads(meta.read_text(encoding='utf-8'))
    if metadata['pack']['pack_format'] != 1 or 'zh_XS' not in metadata['language']:
        raise ValueError('Expected Minecraft 1.7.10 pack metadata with zh_XS')

    assets = SOURCE / 'assets'
    langs = sorted(assets.glob('*/lang/zh_XS.lang'))
    expected = {
        '123technology', 'minecraft', 'ic2', 'thaumcraft', 'twilightforest', 'tinker',
        'infernalmobs', 'nei', 'serverutilities', 'etfuturum', 'biomesoplenty', 'gtnhcommunitymod',
    }
    missing = expected - {p.parent.parent.name for p in langs}
    if missing:
        raise ValueError(f'Missing zh_XS locales: {sorted(missing)}')
    locales = [*langs, assets / 'ic2/lang/zh_XS.properties']
    files = {p.relative_to(SOURCE).as_posix(): p.read_bytes() for p in [meta, SOURCE / 'pack.png', *locales]}
    for path in locales:
        text = files[path.relative_to(SOURCE).as_posix()].decode('utf-8')
        if not any('=' in line and not line.startswith('#') for line in text.splitlines()):
            raise ValueError(f'Empty locale: {path.relative_to(SOURCE)}')

    output_dir.mkdir(parents=True, exist_ok=True)
    output = output_dir / ASSET_NAME
    with ZipFile(output, 'w') as archive:
        for name, data in sorted(files.items()):
            entry = ZipInfo(name)
            entry.create_system = 3
            entry.external_attr = 0o100644 << 16
            archive.writestr(entry, data, compress_type=ZIP_DEFLATED, compresslevel=9)
    print(output)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--output-dir', type=Path, default=ROOT / 'libs')
    build(parser.parse_args().output_dir)
