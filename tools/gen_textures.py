"""Packs six book pages and uniform pixel-art previews, plus a soft glow.

Run: python tools/gen_textures.py   (writes into src/main/resources/assets/cinematic_beginning/textures/gui)
Deterministic: same output every run.

Pages are 80x128 with one consistent logical 40x64 grid: each paper/ink/art pixel is a solid 2x2 texel cell.
Art sources are native 32x24 with at most 24 colours, enlarged exactly 2x into the illustration rectangle.
Pages are painted
into the vanilla book texture at run time (BookTextures), so the book itself stays whatever the resource pack makes
it. Pictures follow the vanilla paintings: small, painterly, a few dithered shades.
"""
import os
import random
from PIL import Image, ImageDraw

OUT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'cinematic_beginning', 'textures', 'gui')
os.makedirs(OUT, exist_ok=True)

# vanilla book page colours
PAGE, LINE, DARK = (244, 233, 191), (223, 211, 166), (196, 183, 139)
INK, INK_SOFT, RED = (61, 43, 31), (112, 88, 64), (168, 58, 44)


def mix(a, b, k):
    return tuple(int(a[i] + (b[i] - a[i]) * k) for i in range(3))


def page(seed):
    """A blank page: cream with faint fibres, slightly darker at the edges like the vanilla page."""
    r = random.Random(seed)
    im = Image.new('RGBA', (40, 64), PAGE + (255,))
    px = im.load()
    for y in range(64):
        for x in range(40):
            c = PAGE
            if r.random() < 0.03:  # sparse fibres: more read as wear and noise
                c = LINE
            d = min(x, 39 - x, y, 63 - y)
            if d == 0:
                c = DARK
            elif d == 1 and r.random() < 0.5:
                c = LINE
            px[x, y] = c + (255,)
    return im


def text_lines(im, x0, y0, x1, rows, seed, colour=None, gap=4):
    """Lines of writing, the way the vanilla book page shows them: broken strokes of a darker tone."""
    r = random.Random(seed)
    d = ImageDraw.Draw(im)
    for i in range(rows):
        y = y0 + i * gap
        x = x0 + (2 if i == 0 else 0)
        end = x1 - r.randrange(4, 14) if i == rows - 1 else x1 - r.randrange(0, 3)
        while x < end:
            w = r.randrange(2, 6)
            d.line([(x, y), (min(x + w, end), y)], fill=colour or (DARK if r.random() < 0.7 else LINE))
            x += w + r.randrange(1, 3)


def dither(px, x, y, a, b, k, r):
    """a blended toward b by k, with the noisy grain of the vanilla paintings."""
    k = min(1, max(0, k + (r.random() - 0.5) * 0.35))
    px[x, y] = mix(a, b, k) + (255,)


def frame(im, x0, y0, w, h):
    d = ImageDraw.Draw(im)
    d.rectangle([x0 - 1, y0 - 1, x0 + w, y0 + h], outline=(92, 64, 40))


def painting(name):
    """Pack the canonical pixel raster verbatim; never resize or average the artwork."""
    source = os.path.join(os.path.dirname(__file__), 'artwork', name + '-source.png')
    with Image.open(source) as im:
        if im.size != (32, 24):
            raise ValueError(f'{source}: pixel-art source must be exactly 32x24, got {im.size}')
        art = im.convert('RGBA')
        if art.getextrema()[3] != (255, 255) or art.getcolors(24) is None:
            raise ValueError(f'{source}: expected an opaque raster with at most 24 flat palette colours')
        # An integer enlargement for reviewing the actual texels, identical to the packed art.
        art.resize((768, 576), Image.Resampling.NEAREST).save(
            os.path.join(os.path.dirname(source), name + '-preview.png'))
        # Every logical art pixel occupies an indivisible 2x2 texel cell on the book page.
        return art.resize((64, 48), Image.Resampling.NEAREST)


def book_page_world():
    im = page(1)
    pic = painting("world")
    frame(im, 4, 5, 32, 24)
    # no writing: the story of this world is not written yet, only its picture (the camera flies into it)
    im = im.resize((80, 128), Image.Resampling.NEAREST)
    im.paste(pic, (8, 10))
    return im


def book_page_hero():
    im = page(2)
    pic = painting("hero")
    frame(im, 4, 5, 32, 24)
    d = ImageDraw.Draw(im)
    d.rectangle([4, 33, 9, 38], fill=RED)  # a drop cap
    d.rectangle([6, 35, 7, 36], fill=(236, 190, 70))
    text_lines(im, 11, 34, 36, 2, 22)
    text_lines(im, 4, 42, 36, 5, 23)
    im = im.resize((80, 128), Image.Resampling.NEAREST)
    im.paste(pic, (8, 10))
    return im


def book_page_art(name, seed):
    im = page(seed)
    frame(im, 4, 5, 32, 24)
    text_lines(im, 4, 34, 36, 7, seed + 20)
    im = im.resize((80, 128), Image.Resampling.NEAREST)
    im.paste(painting(name), (8, 10))
    return im


def save_page(name, im):
    # Enforce the same logical pixel size across art, paper, frame and writing.
    if im.size != (80, 128):
        raise ValueError(f'{name}: page must be 80x128')
    grid = im.resize((40, 64), Image.Resampling.NEAREST).resize(im.size, Image.Resampling.NEAREST)
    if grid.tobytes() != im.tobytes():
        raise ValueError(f'{name}: page contains a split 2x2 logical pixel')
    im.save(os.path.join(OUT, 'page_' + name + '.png'))


def glyph_lines(im, x0, y0, x1, rows, seed, colour):
    """Lines of an unknown script: little hooked marks like the enchanting table's letters."""
    r = random.Random(seed)
    px = im.load()
    shapes = [[(0, 0), (0, 1), (1, 1)], [(0, 0), (1, 0), (1, 1)], [(0, 1), (1, 0)], [(0, 0), (0, 1)], [(0, 0), (1, 1)], [(1, 0), (1, 1), (0, 1)]]
    for i in range(rows):
        y = y0 + i * 4
        x = x0
        end = x1 - r.randrange(0, 8)
        while x < end - 1:
            for dx, dy in r.choice(shapes):
                px[x + dx, y + dy] = colour + (255,)
            x += 3 if r.random() < 0.8 else 5






def glow():
    """A soft round light, white, for warm light pools."""
    s = 64
    im = Image.new('RGBA', (s, s))
    px = im.load()
    for y in range(s):
        for x in range(s):
            d = ((x - s / 2 + 0.5) ** 2 + (y - s / 2 + 0.5) ** 2) ** 0.5 / (s / 2)
            a = max(0.0, 1 - d) ** 2
            px[x, y] = (255, 255, 255, int(a * 255))
    return im


save_page('world', book_page_world())
save_page('hero', book_page_hero())
for seed, name in enumerate(('forest', 'village', 'cave', 'coast'), start=3):
    save_page(name, book_page_art(name, seed))
preview = Image.new('RGB', (768, 576))
for i, name in enumerate(('forest', 'village', 'cave', 'coast')):
    with Image.open(os.path.join(os.path.dirname(__file__), 'artwork', name + '-source.png')) as art:
        preview.paste(art.convert('RGB').resize((384, 288), Image.Resampling.NEAREST), (i % 2 * 384, i // 2 * 288))
preview.save(os.path.join(os.path.dirname(__file__), 'artwork', 'sequence-preview.png'))
all_pages = Image.new('RGB', (768, 384))
for i, name in enumerate(('forest', 'village', 'cave', 'coast', 'hero', 'world')):
    with Image.open(os.path.join(os.path.dirname(__file__), 'artwork', name + '-source.png')) as art:
        all_pages.paste(art.convert('RGB').resize((256, 192), Image.Resampling.NEAREST), (i % 3 * 256, i // 3 * 192))
all_pages.save(os.path.join(os.path.dirname(__file__), 'artwork', 'all-pages-preview.png'))
glow().save(os.path.join(OUT, 'glow.png'))
print('textures written to', os.path.abspath(OUT))
