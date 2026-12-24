#!/usr/bin/env python3
"""Draws every texture of the mod from scratch. Needs Pillow.

  python3 tools/draw_textures.py [OUT]     OUT defaults to src/main/resources/assets/dawnglass/textures

A dawnglass is a copper sash around one sheet of glass. The front is polished copper and carries the climate at full
strength; the back has weathered to verdigris and shows a paler version of it, mirrored. A casement is the same pane with
verdigris hinges and a handle. A trimmed pane has no picture, only a quiet sheet that runs on into the next one.
"""
import pathlib, sys
from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT / 'src/main/resources/assets/dawnglass/textures'


def colour(code, alpha=255):
    return tuple(int(code[i:i + 2], 16) for i in (0, 2, 4)) + (alpha,)


# Light to dark.
COPPER = [colour(c) for c in ('ffd9ac', 'f6b080', 'e08e5e', 'c56f4a', 'a4563b', '813f31', '5e2d2b')]
VERDIGRIS = [colour(c) for c in ('b4ead0', '86cfb0', '62b196', '4b937e', '3a7669', '2d5c57', '234648')]

# Letters: '.' is the bare sheet, 'a' the lightest mark, then darker. The number is how solid the glass is there.
GLASS = {
    'clear': {'.': ('cfeaf2', 44), 'a': ('ffffff', 205), 'b': ('e6f7fb', 140), 'c': ('b4d8e4', 85)},
    'cold': {'.': ('5c8ccd', 170), 'a': ('ffffff', 248), 'b': ('e3f3ff', 238), 'c': ('c4e0fb', 222), 'd': ('9cc3ef', 205),
             'e': ('7aa6df', 190)},
    'wet': {'.': ('4c9a90', 118), 'a': ('ecfff6', 250), 'b': ('8fdcca', 235), 'c': ('62bcae', 225), 'd': ('3b8c86', 215),
            'e': ('27686c', 225), 'g': ('66ada2', 165)},
    'dry': {'a': ('fff0c2', 225), 'b': ('fadc97', 200), 'c': ('efc576', 180), 'd': ('dcaa5a', 190), 'e': ('b97e3d', 220),
            'f': ('8c5229', 240)},
    'kilned': {'a': ('ffefb0', 245), 'b': ('ffc657', 240), 'c': ('f7922f', 235), 'd': ('dc5c22', 230), 'e': ('b23d22', 222),
               'f': ('8c2d24', 214), 'g': ('6e2423', 206)},
    'salted': {'a': ('f6fcff', 250), 'b': ('cfe5f3', 240), 'c': ('98c0de', 230), 'd': ('5f92c6', 220), 'e': ('3c6cab', 215),
               'f': ('2b5494', 208), 'g': ('214382', 202)},
    'hushed': {'a': ('b8fff0', 250), 'b': ('3fdcd2', 240), 'c': ('239aa3', 232), 'd': ('3b7f88', 190), 'e': ('2f6a75', 190),
               'g': ('1f4955', 222), 'h': ('193c49', 236)},
    'stilled': {'b': ('efd9f4', 240), 'c': ('d0a6e6', 230), 'd': ('a976cd', 220), 'e': ('8755b0', 208), 'f': ('6e4699', 202),
                'g': ('5a3986', 202), 'x': ('f3eeb6', 245), 'y': ('d9d18f', 240), 'z': ('b0a46c', 238)},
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
    'kilned': """
        ggggfggggggg
        gggffggggggg
        gggfefggggfg
        ggffeefggffg
        gffeedffgfef
        gfeeddeffeef
        feddcddeeedd
        fedcccdeeddd
        eddcbccdedcd
        edccbbcdddcc
        dccbbbccdcbc
        ccbbabbcccbb""",
    'salted': """
        gggggggggggg
        ggggffffgggg
        gggfbbbbfggg
        ggfbaabbbfgg
        gfebabccabfg
        gfdbbdffcbgg
        fecbceggfcgg
        fdbbdefgggff
        ecbcddeffeed
        dbbcdddeedcd
        cbcddddddcce
        dddeeddddeee""",
    'hushed': """
        eeebaeeeeeee
        eebbceeeeeee
        eeccdeeeeeee
        eeccdeeeeeee
        eeccdeeeeaee
        eeeccdeebbce
        eeeeccdeccde
        eegghcchccge
        egghhhhhhhgg
        gghhbchhhhhg
        ghhhhhhhbbhh
        hhhhhhhhchhh""",
    'stilled': """
        ggbbgggggggg
        gcbbcggggbbg
        gdccdgggcbbc
        ggedggggdccd
        ggeeggggfedg
        gggedgggeegg
        gggeeddeefgg
        ggggfeedfggg
        gggggedfgggg
        gggggedfgggg
        zyxxyedyxxyz
        zzyyyyzyyyzz""",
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
    'kilned': """
        gggfgggggg
        ggfegggggg
        ggfeefggfg
        gfeedffgfe
        ffedcdffee
        feddcdeeed
        edccbcdedd
        edcbbbcddc
        dcbbabccbc
        ccbaabbcbb""",
    'salted': """
        gggggggggg
        gggbbbbggg
        ggbaabbbgg
        gebabccabg
        gdbbdffcbg
        fcbceggfgg
        ebbdefggfe
        cbcddeeedd
        bccddddccd
        dddeeddeee""",
    'hushed': """
        eebaeeeeee
        ebbceeeeee
        eccdeeeeee
        eccdeeeaee
        eeccdebbce
        eeeccdccde
        eegghcchge
        egghhhhhhg
        gghbchhhhh
        ghhhhhbbhh""",
    'stilled': """
        gbbggggggg
        cbbcgggbbg
        dccdggcbbc
        gedgggdccd
        geeggggedg
        ggedggeegg
        gggeedefgg
        ggggedfggg
        yxxyedyxxy
        zyyyyzyyyz""",
}


# The fittings of a casement, seen from the front. Digits are shades of verdigris. The icon has a shorter plate.
HINGE = '01 13 46'
PLATE = '01 12 12 13 24 46'
LEVER = '0012 4566'
ICON_PLATE = '01 12 13 24 46'

# Trimmed glass: the sheet, the light caught in it, and how solid both are. One small step apart, so a big window stays quiet.
QUIET = {
    'clear': ('cfeaf2', 'dff3f9', 44),
    'cold': ('6493d1', '6f9cd7', 170),
    'wet': ('4c9a90', '55a298', 118),
    'dry': ('dcaa5a', 'e2b366', 190),
    'kilned': ('702624', '7a2b26', 206),
    'salted': ('234585', '294d8e', 202),
    'hushed': ('1c424f', '214957', 225),
    'stilled': ('5b3b87', '63428f', 202),
}

# Two strokes of light on each sheet, a long and a short one, and where they start. They wrap round the edges, so the sheet
# tiles, and none runs from edge to edge, so no line repeats across a window.
LONG = '.......## ......### .....###. ....###.. ...###... ..###.... .###..... ###...... ##.......'
SHORT = '....## ...### ..###. .###.. .##...'
LONG_THIN = '.......#. ......#.# .....#.#. ....#.#.. ...#.#... ..#.#.... .#.#..... #.#...... .#.......'
SHORT_THIN = '....#. ...#.# ..#.#. .#.#.. ..#...'
DRIFT = '......#### ...######. .######... ####......'
SHORT_DRIFT = '...### .####. ###...'
STROKES = {
    'clear': ((1, 2, LONG_THIN), (10, 11, SHORT_THIN)),
    'cold': ((0, 1, LONG), (10, 9, SHORT)),
    'wet': ((4, 3, '..# .## .## .## .## ### ### ##. ##.'), (1, 13, '.# ## ## ## #.')),
    'dry': ((1, 2, DRIFT), (9, 10, SHORT_DRIFT)),
    'kilned': ((5, 1, '...# ..## ..## .##. .##. ###. ##.. ##.. #...'), (0, 9, '..# .## ##. ##. #..')),
    'salted': ((3, 4, '...#####... .#########. ###.....###'), (12, 12, '..##.. ######')),
    'hushed': ((6, 3, LONG), (14, 13, SHORT)),
    'stilled': ((3, 5, DRIFT), (11, 14, SHORT_DRIFT)),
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
    im.paste(sheet(climate, [row[::-1] for row in marks(MARKS, climate)], 0.85), (2, 2))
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


def put(im, x, y, rows):
    for dy, row in enumerate(rows.split()):
        for dx, shade in enumerate(row):
            im.putpixel((x + dx, y + dy), VERDIGRIS[int(shade)])


def fittings():
    """Hinges and plate where they sit on the front. The lever crosses the glass, so it has its own place in the middle."""
    im = Image.new('RGBA', (16, 16))
    put(im, 0, 3, HINGE)
    put(im, 0, 10, HINGE)
    put(im, 14, 5, PLATE)
    put(im, 6, 7, LEVER)
    return im


def icon_fittings():
    im = Image.new('RGBA', (16, 16))
    put(im, 1, 3, HINGE)
    put(im, 1, 10, HINGE)
    put(im, 13, 5, ICON_PLATE)
    put(im, 10, 6, LEVER)
    return im


def quiet(climate, fade=1.0, mirrored=False):
    ground, light, alpha = QUIET[climate]
    im = Image.new('RGBA', (16, 16), colour(ground, round(alpha * fade)))
    for left, top, rows in STROKES[climate]:
        for dy, row in enumerate(rows.split()):
            for dx, letter in enumerate(row):
                if letter == '#':
                    x = (left + dx) % 16
                    im.putpixel((15 - x if mirrored else x, (top + dy) % 16), colour(light, round(alpha * fade)))
    return im


def save(im, name):
    path = OUT / f'{name}.png'
    path.parent.mkdir(parents=True, exist_ok=True)
    im.save(path)


if __name__ == '__main__':
    for climate in GLASS:
        save(front(climate), f'block/dawnglass_{climate}')
        save(back(climate), f'block/dawnglass_{climate}_back')
        save(icon(climate), f'item/dawnglass_{climate}')
        save(quiet(climate), f'block/dawnglass_{climate}_trimmed')
        save(quiet(climate, 0.85, True), f'block/dawnglass_{climate}_trimmed_back')
    save(edge(True), 'block/dawnglass_post')
    save(edge(False), 'block/dawnglass_rail')
    save(sash(16, COPPER, True), 'block/dawnglass_frame')
    save(sash(16, VERDIGRIS, False), 'block/dawnglass_frame_back')
    save(fittings(), 'block/casement_fittings')
    save(icon_fittings(), 'item/casement_fittings')
