#!/usr/bin/env python3
"""Draws every texture of the mod from scratch. Needs Pillow.

  python3 tools/draw_textures.py [OUT]     OUT defaults to src/main/resources/assets/weatherglass/textures

A weatherglass is a copper sash around one sheet of glass. The front is polished copper and carries the climate at full
strength; the back has weathered to verdigris and shows a paler version of it, mirrored.
"""
import pathlib, sys
from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT / 'src/main/resources/assets/weatherglass/textures'


def colour(code, alpha=255):
    return tuple(int(code[i:i + 2], 16) for i in (0, 2, 4)) + (alpha,)


# Light to dark.
COPPER = [colour(c) for c in ('ffd9ac', 'f6b080', 'e08e5e', 'c56f4a', 'a4563b', '813f31', '5e2d2b')]
VERDIGRIS = [colour(c) for c in ('b4ead0', '86cfb0', '62b196', '4b937e', '3a7669', '2d5c57', '234648')]

# Letters: '.' is the bare sheet, 'a' the lightest mark, then darker. The number is how solid the glass is there.
GLASS = {
    'clear': {'.': ('cfeaf2', 44), 'a': ('ffffff', 205), 'b': ('e6f7fb', 140), 'c': ('b4d8e4', 85)},
    'cold': {'.': ('94baea', 135), 'a': ('ffffff', 248), 'b': ('e3f3ff', 238), 'c': ('c4e0fb', 222), 'd': ('a3c9f1', 195),
             'e': ('7fa9df', 170)},
    'wet': {'.': ('4c9a90', 118), 'a': ('ecfff6', 250), 'b': ('8fdcca', 235), 'c': ('62bcae', 225), 'd': ('3b8c86', 215),
            'e': ('27686c', 225), 'g': ('66ada2', 165)},
    'dry': {'a': ('fff0c2', 225), 'b': ('fadc97', 200), 'c': ('efc576', 180), 'd': ('dcaa5a', 190), 'e': ('b97e3d', 220),
            'f': ('8c5229', 240)},
}

# Twelve by twelve, the glass inside the sash.
MARKS = {
    'clear': """
        ......bb...b
        .....bb...bb
        ....bb...bb.
        ...ab...bb..
        ..ab...bb...
        .ab...bb....
        ab...bb.....
        b...bb.....c
        ...bb.....cc
        ..bb.....cc.
        .bb.....cc..
        bb.....cc...""",
    'cold': """
        e.....edccba
        ........dccb
        .......b.edc
        .....b.ba.ed
        ...b.bdabb.e
        .b.b.bac....
        .b.bdabbbb..
        .b.bac......
        dbdabbbbb...
        dbac......ee
        cabbbbbbb.ed
        accccdddeedc""",
    'wet': """
        ..g.........
        ..g.....g...
        ..g.....c...
        ..c....cbd..
        .cbd..cabbd.
        cabbd.cbbcde
        cabbde.dcde.
        cbbcde..ee..
        dccdde......
        .deee...cc..
        .......cabd.
        ........dde.""",
    'dry': """
        aabbfabbbbcc
        abbcffbbcccf
        bbccdfcccdff
        bcccdffcdffb
        ccddffbffdab
        ddffffabbbbc
        fffbbfabbccc
        abbbcffbcccd
        abbcccfcccdd
        bbcccdffcddf
        bcccddeffdff
        cccdddefffcc""",
}


# The same marks redrawn ten by ten, for the icon.
ICON_MARKS = {
    'clear': """
        .....bb..b
        ....bb..bb
        ...ab..bb.
        ..ab..bb..
        .ab..bb...
        ab..bb....
        b..bb....c
        ..bb....cc
        .bb....cc.
        bb....cc..""",
    'cold': """
        ....edccba
        .......dcb
        .....b.edc
        ...b.ba.ed
        .b.bdabb.e
        .b.bac....
        .bdabbbb..
        dbac.....e
        cabbbbb.ed
        acccddeedc""",
    'wet': """
        ..g....g..
        ..g....c..
        ..c...cad.
        .cbd.cabbd
        cabbdcbbde
        cabbd.dde.
        cbcde.....
        dcdde..cc.
        .dee..cabd
        .......dde""",
    'dry': """
        abbfabbbcc
        bbcffbbccf
        bccdfccdff
        ccddfcdffb
        dfffffffab
        ffbbfabbbc
        abbcffbccd
        bbcccfccdd
        bcccdffcdf
        ccdddefffc""",
}


def marks(table, climate):
    rows = table[climate].split()
    assert len({len(rows), *map(len, rows)}) == 1, climate
    return rows


def sheet(climate, rows, fade=1.0):
    im = Image.new('RGBA', (len(rows[0]), len(rows)))
    for y, row in enumerate(rows):
        for x, letter in enumerate(row):
            code, alpha = GLASS[climate][letter]
            im.putpixel((x, y), colour(code, round(alpha * fade)))
    return im


def sash(size, metal, bolts):
    """A frame two pixels wide: lit on its top and left, shaded where it steps down to the glass."""
    im = Image.new('RGBA', (size, size))
    last = size - 1
    for i in range(size):
        im.putpixel((i, 1), metal[3])
        im.putpixel((1, i), metal[3])
        im.putpixel((i, last - 1), metal[2])
        im.putpixel((last - 1, i), metal[2])
    for i in range(size):
        im.putpixel((i, last), metal[5])
        im.putpixel((last, i), metal[5])
        im.putpixel((i, 0), metal[1])
        im.putpixel((0, i), metal[1])
    if bolts:
        for x, y, lit in ((0, 0, 0), (last - 1, 0, 1), (0, last - 1, 1), (last - 1, last - 1, 2)):
            for dx, dy, shade in ((0, 0, lit), (1, 0, lit + 1), (0, 1, lit + 1), (1, 1, lit + 4)):
                im.putpixel((x + dx, y + dy), metal[shade])
    return im


def front(climate):
    im = sash(16, COPPER, True)
    im.paste(sheet(climate, marks(MARKS, climate)), (2, 2))
    return im


def back(climate):
    im = sash(16, VERDIGRIS, False)
    im.paste(sheet(climate, [row[::-1] for row in marks(MARKS, climate)], 0.72), (2, 2))
    return im


def edge(upright):
    """The two pixels of thickness: polished towards the front, weathered towards the back. The model uses two columns of
    the upright one and two rows of the level one."""
    im = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            across, along = (x, y) if upright else (y, x)
            metal = VERDIGRIS if across % 2 else COPPER
            shade = (2 if along < 5 else 3 if along < 12 else 4) if upright else (1 if along < 6 else 2)
            im.putpixel((x, y), metal[shade])
    return im


def icon(climate):
    """The front again, on a pane two pixels smaller each way, with a darker lower right edge."""
    pane = sash(14, COPPER, True)
    for i in range(2, 12):
        pane.putpixel((i, 13), COPPER[6])
        pane.putpixel((13, i), COPPER[6])
    pane.paste(sheet(climate, marks(ICON_MARKS, climate)), (2, 2))
    im = Image.new('RGBA', (16, 16))
    im.paste(pane, (1, 1))
    return im


def save(im, name):
    path = OUT / f'{name}.png'
    path.parent.mkdir(parents=True, exist_ok=True)
    im.save(path)


if __name__ == '__main__':
    for climate in GLASS:
        save(front(climate), f'block/weatherglass_{climate}')
        save(back(climate), f'block/weatherglass_{climate}_back')
        save(icon(climate), f'item/weatherglass_{climate}')
    save(edge(True), 'block/weatherglass_post')
    save(edge(False), 'block/weatherglass_rail')
