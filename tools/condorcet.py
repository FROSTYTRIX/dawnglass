"""Condorcet count of council/ballots. A pair is only counted on ballots that rank both pitches."""
import re, pathlib, itertools
ROOT = pathlib.Path(__file__).resolve().parent.parent / "council"
NAMES = ["Long Shadows", "One Camp Ahead", "Weatherglass", "Not Now", "Tall Tales", "Heartwood", "Slow Water", "Strandline"]
ballots = {}
for f in sorted((ROOT / "ballots").glob("*.md")):
    order = []
    for line in f.read_text().splitlines():
        m = re.match(r"\s*(\d+)[.)]\s*(.*)", line)
        if m:
            found = sorted((m[2].find(n), n) for n in NAMES if n in m[2])
            order.append(found[0][1])
    assert len(order) == len(set(order)), f
    ballots[f.stem] = order
    print(f"{f.stem}: {' > '.join(order)}")
def prefer(a, b):
    return sum(1 for o in ballots.values() if a in o and b in o and o.index(a) < o.index(b))
print()
stats = {}
for a in NAMES:
    row = {b: (prefer(a, b), prefer(b, a)) for b in NAMES if b != a}
    stats[a] = (sum(x > y for x, y in row.values()), max(y - x for x, y in row.values()))
    print(f"{a}: " + ", ".join(f"{b} {x}-{y}" for b, (x, y) in row.items()))
print()
for a, (w, d) in sorted(stats.items(), key=lambda s: (-s[1][0], s[1][1])):
    firsts = [v for v, o in ballots.items() if o[0] == a]
    print(f"{a}: {w} wins of 7, worst defeat margin {max(d, 0)}, first on {firsts}")
