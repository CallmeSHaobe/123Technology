"""Draw the map-only Black Moon and a nearest-neighbour Ross / Moon proof."""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
MAP = ROOT / 'src/main/resources/assets/123technology/textures/gui/celestialbodies/antimonia'
PREVIEW = ROOT / 'build/reports/ross123b/black-moon-preview.png'

# The blood-red sky band passes behind the opaque disc, not across it.
COLORS = {
    '.': '00000000', 's': 'bf09054c', 'h': 'bf09059c', 'r': 'cd100aff',
    'R': 'ff1b0eff', 'f': 'ff6435ff', 'b': '030000ff', 'e': '270309ff',
}
ROWS = (
    '......ssss......',
    '....shRRRRhs....',
    '...sRReeeeRRs...',
    '..sRebbbbbber...',
    '.sRebbbbbbbberh.',
    '.hRbbbbbbbbbbrh.',
    'sRebbbbbbbbbbers',
    'rRbbbbbbbbbbbbRr',
    'hRbbbbbbbbbbbbRh',
    'sRebbbbbbbbbbers',
    '.hRbbbbbbbbbbrh.',
    '.sRebbbbbbbberh.',
    '..sRebbbbbber...',
    '...sRfeeeeRrs...',
    '....shRRRrhs....',
    '......ssss......',
)


def main():
    assert len(ROWS) == 16 and all(len(row) == 16 for row in ROWS)
    icon = Image.frombytes('RGBA', (16, 16), bytes.fromhex(''.join(COLORS[p] for row in ROWS for p in row)))
    icon.save(MAP / 'black_moon.png')
    preview = Image.new('RGBA', (608, 320), '#090d18')
    with Image.open(MAP / 'ross123b.png') as planet:
        for x, image in ((32, planet.convert('RGBA')), (320, icon)):
            preview.alpha_composite(image.resize((256, 256), Image.Resampling.NEAREST), (x, 32))
    PREVIEW.parent.mkdir(parents=True, exist_ok=True)
    preview.save(PREVIEW)
    print(PREVIEW)


if __name__ == '__main__':
    main()
