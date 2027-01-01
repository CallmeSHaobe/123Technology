"""Build a local, offline GuideNH reader. Run with --live to follow source edits."""
import base64
import gzip
import io
import json
import os
import sys
import time
import webbrowser
import zipfile
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
ASSETS = ROOT / 'src/main/resources/assets/123technology'
GUIDE = ASSETS / 'guidenh'
SHAPE = ASSETS / 'structures/ote/OTEMicrocosmCabinet_shapeMain.shape.gz'
BLOCKS = ASSETS / 'textures/blocks'
OUTPUT = ROOT / 'build/guidenh/GuideNH.html'
PRISM = Path(os.getenv('APPDATA', '')) / 'PrismLauncher'
MC = PRISM / 'libraries/com/mojang/minecraft/1.7.10/minecraft-1.7.10-client.jar'
MODS = PRISM / 'instances/290dev/.minecraft/mods'
LOCAL_TEXTURES = {'~': 'microcosm/idle', 'side': 'microcosm/shell',
                  '@': 'microcosm/control/0', '*': 'solar/crystal_lightguide'}
GT_TEXTURES = {'Y': 'EM_OUTER_SPACETIME_REINFORCED_EOH_CASING',
               'Z': 'EM_INNER_SPACETIME_REINFORCED_EOH_CASING',
               'y': 'WhiteDwarfMatter/block1', 'z': 'INFINITY_COOLED_CASING',
               'bus': 'OVERLAY_DATA_ACCESS', 'input': 'OVERLAY_ME_INPUT_FLUID_HATCH',
               'items': 'OVERLAY_ME_HATCH', 'fluid': 'OVERLAY_ME_FLUID_HATCH'}


def uri(data, mime='image/png'):
    return 'data:' + mime + ';base64,' + base64.b64encode(data).decode()


def game_font(text):
    """Convert only the glyphs used here to a local font, with the game's pixel advances."""
    if not MC.exists():
        return ''
    try:
        from PIL import Image
        from fontTools.fontBuilder import FontBuilder
        from fontTools.pens.ttGlyphPen import TTGlyphPen
    except ImportError:
        return ''
    cmap, glyphs, metrics = {}, {}, {}
    pages = {}
    with zipfile.ZipFile(MC) as jar:
        sizes = jar.read('assets/minecraft/font/glyph_sizes.bin')
        for code in sorted({0, *range(32, 127), *map(ord, text)}):
            if code >= 65536 or (code >= 127 and not sizes[code]):
                continue
            name = f'u{code:04x}' if code else '.notdef'
            pen = TTGlyphPen(None)
            scale = 2 if code < 127 else 1
            page = 'ascii' if scale == 2 else f'unicode_page_{code >> 8:02x}'
            if page not in pages:
                path = f'assets/minecraft/textures/font/{page}.png'
                if path not in jar.namelist():
                    continue
                pages[page] = Image.open(io.BytesIO(jar.read(path))).convert('RGBA').getchannel('A')
            width = 16 // scale
            x, y = code % 16 * width, (code >> 4) % 16 * width
            tile = pages[page].crop((x, y, x + width, y + width))
            bounds = tile.getbbox() if code > 32 else None
            advance = 8
            if bounds:
                left = 0 if scale == 2 else sizes[code] >> 4
                advance = (bounds[2] - left) * scale + 2
                for row in range(width):
                    start = None
                    for col in range(width + 1):
                        if col < width and tile.getpixel((col, row)) > 80:
                            if start is None:
                                start = col
                        elif start is not None:
                            a, b = (start-left)*scale*64, (col-left)*scale*64
                            top = (14-row*scale)*64
                            pen.moveTo((a, top))
                            pen.lineTo((b, top))
                            pen.lineTo((b, top-scale*64))
                            pen.lineTo((a, top-scale*64))
                            pen.closePath()
                            start = None
            if code:
                cmap[code] = name
            glyphs[name] = pen.glyph()
            metrics[name] = (advance * 64, 0)
    fb = FontBuilder(1024, isTTF=True)
    fb.setupGlyphOrder(list(glyphs))
    fb.setupCharacterMap(cmap)
    fb.setupGlyf(glyphs)
    fb.setupHorizontalMetrics(metrics)
    fb.setupHorizontalHeader(ascent=896, descent=-128)
    fb.setupNameTable({'familyName': 'Local Guide Preview', 'styleName': 'Regular'})
    fb.setupOS2(sTypoAscender=896, sTypoDescender=-128, usWinAscent=896, usWinDescent=128)
    fb.setupPost()
    buffer = io.BytesIO()
    fb.save(buffer)
    return uri(buffer.getvalue(), 'font/ttf')


def version():
    files = [SHAPE, HERE/'reader.html', HERE/'scene.js',
             *(ASSETS/'lang'/f'{lang}.lang' for lang in ('zh_CN', 'en_US')),
             *(BLOCKS/(path+'.png') for path in LOCAL_TEXTURES.values()),
             *(f for f in GUIDE.rglob('*') if f.is_file())]
    return str(hash(tuple((f, f.stat().st_mtime_ns) for f in sorted(files))))


def build(stamp):
    texts, names = {}, {}
    for lang, tag in [('zh', 'zh_CN'), ('en', 'en_US')]:
        root = GUIDE/('_'+tag.lower())
        texts[lang] = {p.relative_to(root).as_posix(): p.read_text('utf-8') for p in root.rglob('*.md')}
        lines = (ASSETS/'lang'/(tag+'.lang')).read_text('utf-8').splitlines()
        labels = dict(s.split('=', 1) for s in lines if '=' in s)
        names[lang] = [labels[key] for key in ('ote.tn.mcc', 'ote.tn.mcc.bus', 'ote.tn.mcc.input',
                                              'tile.microcosmControl.name')]
    images = {p.relative_to(GUIDE).as_posix(): uri(p.read_bytes()) for p in (GUIDE/'assets').rglob('*.png')}
    textures = {key: uri((BLOCKS/(path+'.png')).read_bytes()) for key, path in LOCAL_TEXTURES.items()}
    gt = next(MODS.glob('gregtech-*.jar'), None)
    if gt:
        with zipfile.ZipFile(gt) as jar:
            for key, suffix in GT_TEXTURES.items():
                path = next((k for k in jar.namelist() if '/textures/blocks/' in k and k.endswith('/'+suffix+'.png')), None)
                if path:
                    textures[key] = uri(jar.read(path))
    data = dict(texts=texts, names=names, images=images, textures=textures,
                shape=json.loads(gzip.decompress(SHAPE.read_bytes())), stamp=stamp)
    html = (HERE/'reader.html').read_text('utf-8').replace('/*SCENE*/', (HERE/'scene.js').read_text('utf-8'))
    font = game_font(html + str(texts) + str(names))
    html = html.replace('/*FONT*/', '@font-face{font-family:Game;src:url('+font+')}' if font else '')
    html = html.replace('/*DATA*/', json.dumps(data, ensure_ascii=False).replace('<', r'\u003c'))
    OUTPUT.parent.mkdir(exist_ok=True, parents=True)
    OUTPUT.write_text(html, encoding='utf-8')
    return html.encode('utf-8')


class Reader(BaseHTTPRequestHandler):
    def do_GET(self):
        if self.path not in ('/', '/version'):
            self.send_error(404)
            return
        self.server.last_read = time.monotonic()
        try:
            stamp = version()
            if stamp != self.server.stamp:
                self.server.html = build(stamp)
                self.server.stamp = stamp
        except (ValueError, OSError) as error:
            print(error)
        data = self.server.html if self.path == '/' else self.server.stamp.encode()
        self.send_response(200)
        self.send_header('Content-Type', ('text/html' if self.path == '/' else 'text/plain')+'; charset=utf-8')
        self.send_header('Cache-Control', 'no-store')
        self.send_header('Content-Length', str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def log_message(self, *args):
        pass


if __name__ == '__main__':
    current = version()
    contents = build(current)
    print(OUTPUT)
    if '--live' in sys.argv:
        with HTTPServer(('127.0.0.1', 0), Reader) as server:
            server.html, server.stamp = contents, current
            server.last_read, server.timeout = time.monotonic(), 2
            url = f'http://127.0.0.1:{server.server_port}/'
            print(url, flush=True)
            if '--no-browser' not in sys.argv:
                webbrowser.open(url)
            while time.monotonic() - server.last_read < 180:
                server.handle_request()
