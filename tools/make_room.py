"""Writes the empty room the game tests run in: a stone floor and air above."""
import gzip, pathlib, struct
W, H, D, DATA_VERSION = 11, 8, 11, 5023
def name(s): b = s.encode(); return struct.pack(">H", len(b)) + b
def ints(values): return struct.pack(">bi", 3, len(values)) + b"".join(struct.pack(">i", v) for v in values)
def tag(kind, key, payload): return bytes([kind]) + name(key) + payload
blocks = b"".join(tag(9, "pos", ints([x, y, z])) + tag(3, "state", struct.pack(">i", 1 if y == 0 else 0)) + b"\0"
                  for y in range(H) for x in range(W) for z in range(D))
palette = b"".join(tag(8, "id", name(b)) + b"\0" for b in ("minecraft:air", "minecraft:stone"))
body = (tag(9, "size", ints([W, H, D])) + tag(9, "entities", struct.pack(">bi", 0, 0))
        + tag(9, "blocks", struct.pack(">bi", 10, W * H * D) + blocks)
        + tag(9, "palette", struct.pack(">bi", 10, 2) + palette)
        + tag(3, "DataVersion", struct.pack(">i", DATA_VERSION)))
out = pathlib.Path(__file__).resolve().parent.parent / "src/gametest/resources/data/weatherglass/structure/room.nbt"
out.write_bytes(gzip.compress(b"\x0a" + name("") + body + b"\0", mtime=0))
