#!/usr/bin/env python3
"""Draws the mod's logo from scratch, 64 pixels wide and saved eight times larger. Needs Pillow.

  python3 tools/draw_logo.py [FILE]     FILE defaults to src/main/resources/dawnglass_logo.png

Dawn in a desert. A pane that slept in the snow stands in the sand, with the winter still inside it, and snow at its foot.
"""
import sys
from PIL import Image
from draw_textures import COPPER, ROOT, colour

SIZE, SCALE = 64, 8
SKY = (('3b4a8c', 7), ('5a5aa2', 6), ('8268ac', 6), ('b578a6', 6), ('e08f92', 6), ('f6b080', 7), ('fdd08a', 8), ('ffe9ae', 18))
WINTER_SKY = (('5487cb', 8), ('6f9fdc', 7), ('92bdeb', 6), ('bcdaf6', 19))
# How far down the snow inside the glass begins, column by column.
WINTER_GROUND = [29] * 2 + [30] * 3 + [31] * 5 + [30] * 3 + [29] * 4 + [28] * 5 + [27] * 5 + [28] * 3 + [29] * 3 + [30] * 7


def dot(im, x, y, shade):
    if 0 <= x < im.width and 0 <= y < im.height:
        im.putpixel((x, y), (colour(shade) if isinstance(shade, str) else shade)[:3])


def block(im, x, y, w, h, shade):
    for j in range(h):
        for i in range(w):
            dot(im, x + i, y + j, shade)


def bands(im, rows):
    y = 0
    for shade, height in rows:
        block(im, 0, y, im.width, height, shade)
        y += height


def sun(im, cx, cy, r):
    for j in range(-r, r + 1):
        for i in range(-r, r + 1):
            if i * i + j * j <= r * r + r * 0.6:
                dot(im, cx + i, cy + j, 'fffbe0' if i * i + j * j <= (r * 0.62) ** 2 else 'ffe08a')


def peak(im, cx, top, base, slope, snowline):
    for y in range(top, base):
        half = int((y - top) * slope) + 1
        for x in range(cx - half, cx + half):
            lit = x < cx - (y // 3) % 2 + (y - top) // 5
            snow = y < snowline + (0, 1, 3, 2, 0, 2, 3, 1)[x % 8]
            dot(im, x, y, ('ffffff' if lit else 'c4e0fb') if snow else ('86aede' if lit else '6d97cd'))


def spruce(im, x, base, height):
    for j in range(height):
        up = height - 1 - j
        half = 1 + up // 4 + up % 4 // 2
        y = base - j - 2
        for i in range(1 - half, half):
            dot(im, x + i, y, '4f9a83' if i < 0 and -i >= half - 2 else '2f7568' if i <= 0 else '1f5653')
        if up % 4 == 0 and up < height - 2 or up == 0:
            block(im, x + 1 - half, y, max(1, 2 * half - 2), 1, 'f4fbff')
    block(im, x, base - 1, 1, 2, '5a3a2a')


def winter(size):
    im = Image.new('RGB', (size, size))
    bands(im, WINTER_SKY)
    peak(im, 14, 9, 33, 0.95, 19)
    peak(im, 28, 16, 33, 0.8, 22)
    for x, top in enumerate(WINTER_GROUND):
        block(im, x, top, 1, size - top, 'eef7ff')
        dot(im, x, top, 'ffffff')
        shade = top + 6 + (2 if x > 18 else 0) - (1 if x % 16 > 9 else 0)
        block(im, x, shade, 1, size - shade, 'd2e6f8')
    spruce(im, 7, 35, 15)
    spruce(im, 30, 35, 21)
    # Two strokes of light across the glass, a step towards white.
    for left, width in ((size * 7 // 10, 4), (size * 7 // 10 + 7, 2)):
        for y in range(size):
            for x in range(left - y, left - y + width):
                if 0 <= x < size:
                    dot(im, x, y, tuple(v + (255 - v) * 28 // 100 for v in im.getpixel((x, y))))
    return im


def sash(im, x, y, n):
    lit, dark = (1, 2, 2, 4), (6, 4, 3, 2)
    for t in range(4):
        far = n - 1 - t
        block(im, x + t, y + t, n - 2 * t, 1, COPPER[lit[t]])
        block(im, x + t, y + t, 1, n - 2 * t, COPPER[lit[t]])
        block(im, x + t, y + far, n - 2 * t, 1, COPPER[dark[t]])
        block(im, x + far, y + t, 1, n - 2 * t, COPPER[dark[t]])
    for cx in (x, x + n - 4):
        for cy in (y, y + n - 4):
            block(im, cx, cy, 4, 4, COPPER[2])
            block(im, cx, cy, 4, 1, COPPER[0])
            block(im, cx, cy, 1, 4, COPPER[0])
            block(im, cx, cy + 3, 4, 1, COPPER[5])
            block(im, cx + 3, cy, 1, 4, COPPER[5])


def cactus(im, x, base, height):
    for i, shade in enumerate(('7fc07a', '4f9d63', '3f8658', '2f6b4f')):
        block(im, x + i, base - height + 1, 1, height, shade)
    block(im, x + 1, base - height, 2, 1, '7fc07a')
    block(im, x - 3, base - height + 5, 2, 5, '4f9d63')
    block(im, x - 3, base - height + 5, 1, 5, '7fc07a')
    block(im, x - 3, base - height + 9, 3, 2, '3f8658')
    block(im, x + 5, base - height + 3, 2, 6, '3f8658')
    block(im, x + 4, base - height + 8, 3, 2, '2f6b4f')


def logo():
    im = Image.new('RGB', (SIZE, SIZE))
    bands(im, SKY)
    sun(im, 57, 38, 9)
    for x in range(SIZE):
        height = int(21 - abs(x - 62) * 0.12)
        block(im, x, SIZE - height, 1, height, 'dca25c')
        block(im, x, SIZE - height, 1, 4, 'e9b36e')
        dot(im, x, SIZE - height, 'fbd9a0')
    cactus(im, 55, 50, 17)
    im.paste(winter(40), (7, 9))
    sash(im, 3, 5, 48)
    for x in range(SIZE):
        top = (53, 52, 51, 51, 51, 51, 52, 52)[x // 8]
        block(im, x, top, 1, SIZE - top, 'c98a4e')
        dot(im, x, top, 'e9b36e')
    for y, (left, right) in enumerate(((50, 57), (50, 60), (49, 61), (48, 60)), 52):
        block(im, left, y, right - left, 1, 'a4693f')
    block(im, 44, 59, 16, 1, 'dca25c')
    block(im, 2, 61, 8, 1, 'dca25c')
    for y, (left, right) in enumerate(((8, 46), (6, 49), (5, 51), (5, 52), (7, 51), (10, 47), (17, 38)), 52):
        block(im, left, y, right - left, 1, 'ffffff' if y < 54 else 'eef7ff' if y < 56 else 'c4e0fb')
    block(im, 14, 54, 9, 1, 'd2e6f8')
    block(im, 30, 55, 10, 1, 'd2e6f8')
    return im


if __name__ == '__main__':
    out = sys.argv[1] if len(sys.argv) > 1 else ROOT / 'src/main/resources/dawnglass_logo.png'
    logo().resize((SIZE * SCALE, SIZE * SCALE), Image.NEAREST).save(out, optimize=True)
