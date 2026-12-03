#!/usr/bin/env python3
"""Generate the ARC-Abba Console levels (original, procedurally generated with a fixed seed).

Each game's rules here mirror app/.../core/console/Games.kt exactly. Every candidate level is solved by
breadth-first search; levels are picked so the minimum move count (par) rises across the 12 levels.
The Kotlin tests re-solve every level with the app's own rules and assert the same par.

Usage: python3 tools/console_levels.py > app/src/main/java/com/gumygam/arcabba/core/console/Levels.kt
"""
import random
import sys
from collections import deque

DIRS = [(-1, 0), (1, 0), (0, -1), (0, 1)]  # up, down, left, right (same order as Kotlin Dir)
COLOUR_LETTER = {2: "a", 1: "b", 3: "c", 4: "d"}
N_LEVELS = 12


def bfs(start, succ, won, cap=2_000_000):
    if won(start):
        return 0
    seen = {start}
    frontier = [start]
    depth = 0
    while frontier:
        depth += 1
        nxt = []
        for s in frontier:
            for n in succ(s):
                if n in seen:
                    continue
                if won(n):
                    return depth
                seen.add(n)
                nxt.append(n)
                if len(seen) > cap:
                    return None
        frontier = nxt
    return None


def inside(p, rows, cols):
    return 0 <= p[0] < rows and 0 <= p[1] < cols


def add(p, d):
    return (p[0] + d[0], p[1] + d[1])


# ================================================================ Keys
def keys_rules(rows, cols, walls, keys, doors, exit_):
    def succ(s):
        p, held, taken, opened = s
        out = []
        for d in DIRS:
            n = add(p, d)
            if not inside(n, rows, cols) or n in walls:
                continue
            h, o, t = list(held), opened, taken
            if n in doors and n not in opened:
                if doors[n] not in h:
                    continue
                h.remove(doors[n])
                o = opened | {n}
            if n in keys and n not in taken:
                h.append(keys[n])
                t = taken | {n}
            out.append((n, tuple(sorted(h)), t, o))
        return out
    return succ, (lambda s: s[0] == exit_)


def maze(rng, h, w):
    rows, cols = 2 * h + 1, 2 * w + 1
    walls = {(r, c) for r in range(rows) for c in range(cols)}
    start = (1, 1)
    walls.discard(start)
    stack = [start]
    while stack:
        r, c = stack[-1]
        opts = [(r + 2 * dr, c + 2 * dc, dr, dc) for dr, dc in DIRS
                if 0 < r + 2 * dr < rows - 1 and 0 < c + 2 * dc < cols - 1 and (r + 2 * dr, c + 2 * dc) in walls]
        if not opts:
            stack.pop()
            continue
        nr, nc, dr, dc = rng.choice(opts)
        walls.discard((r + dr, c + dc))
        walls.discard((nr, nc))
        stack.append((nr, nc))
    return rows, cols, walls


def dist_map(rows, cols, walls, src, block=frozenset()):
    dist = {src: 0}
    q = deque([src])
    while q:
        p = q.popleft()
        for d in DIRS:
            n = add(p, d)
            if inside(n, rows, cols) and n not in walls and n not in block and n not in dist:
                dist[n] = dist[p] + 1
                q.append(n)
    return dist


def gen_keys(rng, li):
    h = 3 + li // 3
    w = 3 + (li + 1) // 3
    n_doors = 1 + li // 3
    rows, cols, walls = maze(rng, h, w)
    for _ in range(li // 2):  # a few loops in later levels
        r, c = rng.randrange(1, rows - 1), rng.randrange(1, cols - 1)
        if (r, c) in walls and ((r % 2) != (c % 2)):
            walls.discard((r, c))
    start = (1, 1)
    dist = dist_map(rows, cols, walls, start)
    exit_ = max(dist, key=dist.get)
    # main path start -> exit
    path = [exit_]
    while path[-1] != start:
        p = path[-1]
        path.append(min((add(p, d) for d in DIRS if add(p, d) in dist), key=dist.get))
    path.reverse()
    cand = path[2:-1]
    if len(cand) < n_doors * 2:
        return None
    idx = sorted(rng.sample(range(len(cand)), n_doors))
    door_cells = [cand[i] for i in idx]
    colours = rng.sample([2, 1, 3, 4], n_doors)
    doors = dict(zip(door_cells, colours))
    keys = {}
    for i, dc in enumerate(door_cells):
        region = dist_map(rows, cols, walls, start, block=frozenset(door_cells[i:]))
        spots = [p for p in region if p not in keys and p != start and p not in doors and p not in path]
        if not spots:
            spots = [p for p in region if p not in keys and p != start and p not in doors]
        if not spots:
            return None
        # prefer far-off dead ends so the key is a detour
        far = sorted(spots, key=lambda p: -region[p])[: max(1, len(spots) // 3)]
        keys[rng.choice(far)] = colours[i]
    if li >= 6:  # a decoy key of a colour that opens a later door, placed early: wrong order wastes it
        region = dist_map(rows, cols, walls, start, block=frozenset(door_cells))
        spots = [p for p in region if p not in keys and p != start]
        if spots and n_doors >= 2:
            keys[rng.choice(spots)] = colours[-1]
    # keys must be needed
    if exit_ in dist_map(rows, cols, walls, start, block=frozenset(doors)):
        return None
    succ, won = keys_rules(rows, cols, walls, keys, doors, exit_)
    par = bfs((start, (), frozenset(), frozenset()), succ, won)
    if par is None:
        return None
    grid = [["." if (r, c) not in walls else "#" for c in range(cols)] for r in range(rows)]
    for p, col in keys.items():
        grid[p[0]][p[1]] = COLOUR_LETTER[col]
    for p, col in doors.items():
        grid[p[0]][p[1]] = COLOUR_LETTER[col].upper()
    grid[start[0]][start[1]] = "P"
    grid[exit_[0]][exit_[1]] = "E"
    return ["".join(r) for r in grid], par, []


# ================================================================ Sorter
def sorter_rules(rows, cols, walls, pads):
    def free(q):
        return inside(q, rows, cols) and q not in walls

    def succ(s):
        p, blocks = s
        bd = dict(blocks)
        out = []
        for d in DIRS:
            n = add(p, d)
            if not free(n):
                continue
            if n in bd:
                b2 = add(n, d)
                if not free(b2) or b2 in bd:
                    continue
                nb = dict(bd)
                col = nb.pop(n)
                nb[b2] = col
                out.append((n, tuple(sorted(nb.items()))))
            else:
                out.append((n, blocks))
        return out

    def won(s):
        bd = dict(s[1])
        return all(bd.get(p) == c for p, c in pads.items())
    return succ, won


def gen_sorter(rng, li):
    n_blocks = [1, 1, 2, 2, 2, 2, 3, 2, 3, 3, 3, 3][li]
    size = [5, 5, 5, 6, 6, 6, 6, 7, 7, 7, 7, 7][li]
    rows = cols = size + 2
    walls = {(r, c) for r in range(rows) for c in range(cols) if r in (0, rows - 1) or c in (0, cols - 1)}
    inner = [(r, c) for r in range(1, rows - 1) for c in range(1, cols - 1)]
    for p in rng.sample(inner, rng.randint(1, 2 + li // 2)):
        walls.add(p)
    free = [p for p in inner if p not in walls]
    if len(free) < n_blocks * 2 + 2:
        return None
    pad_cells = rng.sample(free, n_blocks)
    colours = rng.sample([2, 1, 3, 4], n_blocks)
    pads = dict(zip(pad_cells, colours))
    blocks = dict(pads)
    player = rng.choice([p for p in free if p not in blocks])
    if len(dist_map(rows, cols, walls, player)) != len(free):
        return None  # disconnected room
    # reverse play: walk and pull blocks away from the pads
    for _ in range(rng.randint(40, 160)):
        d = rng.choice(DIRS)
        n = add(player, d)
        if not inside(n, rows, cols) or n in walls or n in blocks:
            continue
        behind = (player[0] - d[0], player[1] - d[1])
        if behind in blocks and rng.random() < 0.7:
            blocks[player] = blocks.pop(behind)
        player = n
    if player in pads or any(p in pads for p in blocks):
        return None  # one character per cell in the map: nothing may start on a pad (it would hide the pad)
    succ, won = sorter_rules(rows, cols, walls, pads)
    par = bfs((player, tuple(sorted(blocks.items()))), succ, won, cap=1_500_000)
    if par is None:
        return None
    grid = [["#" if (r, c) in walls else "." for c in range(cols)] for r in range(rows)]
    for p, col in pads.items():
        grid[p[0]][p[1]] = COLOUR_LETTER[col].upper()
    for p, col in blocks.items():
        grid[p[0]][p[1]] = COLOUR_LETTER[col]
    grid[player[0]][player[1]] = "P"
    return ["".join(r) for r in grid], par, []


# ================================================================ Trail
def trail_rules(rows, cols, walls, pads, target):
    def succ(s):
        p, brush, painted = s
        pd = dict(painted)
        out = []
        for d in DIRS:
            n = add(p, d)
            if not inside(n, rows, cols) or n in walls:
                continue
            if n in pads:
                out.append((n, pads[n], painted))
                continue
            if n in pd or target.get(n) != brush:  # wet paint; and prune paint that can never match
                continue
            pd2 = dict(pd)
            pd2[n] = brush
            out.append((n, brush, tuple(sorted(pd2.items()))))
        return out

    def won(s):
        return dict(s[2]) == target
    return succ, won


def gen_trail(rng, li):
    rows = [4, 4, 5, 5, 5, 6, 6, 6, 6, 7, 7, 7][li]
    cols = [4, 5, 5, 5, 6, 6, 6, 7, 7, 7, 7, 8][li]
    length = [5, 7, 9, 10, 12, 13, 15, 16, 18, 19, 21, 23][li]
    n_colours = [1, 1, 1, 2, 2, 2, 2, 3, 2, 3, 3, 3][li]
    colours = rng.sample([2, 1, 3, 4], n_colours)
    start = (rng.randrange(rows), rng.randrange(cols))
    walk = [start]
    used = {start}
    pads = {}
    brush = colours[0]
    paint = {start: brush}
    switch_at = sorted(rng.sample(range(2, length - 2), n_colours - 1)) if n_colours > 1 else []
    ci = 0
    steps = 1
    while steps < length:
        p = walk[-1]
        if switch_at and steps == switch_at[0]:
            switch_at.pop(0)
            opts = [add(p, d) for d in DIRS if inside(add(p, d), rows, cols) and add(p, d) not in used]
            if not opts:
                return None
            pad = rng.choice(opts)
            ci += 1
            brush = colours[ci]
            pads[pad] = brush
            used.add(pad)
            walk.append(pad)
            continue
        opts = [add(p, d) for d in DIRS if inside(add(p, d), rows, cols) and add(p, d) not in used]
        if not opts:
            return None
        n = rng.choice(opts)
        used.add(n)
        walk.append(n)
        paint[n] = brush
        steps += 1
    walls = set()
    for _ in range(li // 3):
        q = (rng.randrange(rows), rng.randrange(cols))
        if q not in used:
            walls.add(q)
    succ, won = trail_rules(rows, cols, walls, pads, paint)
    par = bfs((start, paint[start], ((start, paint[start]),)), succ, won)
    if par is None:
        return None
    board = [["#" if (r, c) in walls else "." for c in range(cols)] for r in range(rows)]
    for p, col in pads.items():
        board[p[0]][p[1]] = str(col)
    board[start[0]][start[1]] = "P"
    tgt = [[str(paint[(r, c)]) if (r, c) in paint else "." for c in range(cols)] for r in range(rows)]
    return ["".join(r) for r in board], par, ["".join(r) for r in tgt]


# ================================================================ Twins
def twins_rules(rows, cols, walls, gp, gq):
    def step(p, d):
        n = add(p, d)
        return p if (not inside(n, rows, cols) or n in walls) else n

    def succ(s):
        p, q = s
        out = []
        for d in DIRS:
            md = (d[0], -d[1])
            np_, nq = step(p, d), step(q, md)
            if (np_, nq) != (p, q):
                out.append((np_, nq))
        return out
    return succ, (lambda s: s == (gp, gq))


def gen_twins(rng, li):
    rows = [5, 5, 6, 6, 7, 7, 7, 8, 8, 9, 9, 9][li]
    cols = [5, 6, 6, 7, 7, 7, 8, 8, 9, 9, 9, 9][li]
    dens = 0.12 + 0.012 * li
    walls = {(r, c) for r in range(rows) for c in range(cols) if rng.random() < dens}
    free = [(r, c) for r in range(rows) for c in range(cols) if (r, c) not in walls]
    if len(free) < 6:
        return None
    p, q, gp, gq = rng.sample(free, 4)
    succ, won = twins_rules(rows, cols, walls, gp, gq)
    par = bfs((p, q), succ, won)
    if par is None:
        return None
    single = dist_map(rows, cols, walls, p).get(gp)
    if single is None or par <= single + 1:  # the twin must matter
        return None
    grid = [["#" if (r, c) in walls else "." for c in range(cols)] for r in range(rows)]
    for pos, ch in ((gp, "G"), (gq, "H"), (p, "P"), (q, "Q")):
        grid[pos[0]][pos[1]] = ch
    return ["".join(r) for r in grid], par, []


# ================================================================ Gridlock
def gridlock_rules(rows, cols, lens, horiz):
    def cells(i, head):
        return [(head[0], head[1] + k) if horiz[i] else (head[0] + k, head[1]) for k in range(lens[i])]

    def succ(heads):
        occ = {}
        for i, h in enumerate(heads):
            for c in cells(i, h):
                occ[c] = i
        out = []
        for i, h in enumerate(heads):
            for d in (((0, -1), (0, 1)) if horiz[i] else ((-1, 0), (1, 0))):
                nh = add(h, d)
                ok = all(inside(c, rows, cols) and occ.get(c, i) == i for c in cells(i, nh))
                if ok:
                    out.append(heads[:i] + (nh,) + heads[i + 1:])
        return out
    return succ, (lambda heads: heads[0][1] + lens[0] == cols)


def gen_gridlock(rng, li):
    rows = cols = 6
    red_row = 2
    n_cars = rng.randint(5 + li // 3, 8 + li // 2)
    occ = set()
    lens, horiz, heads = [2], [True], [(red_row, rng.randint(0, 2))]
    occ |= {(red_row, heads[0][1]), (red_row, heads[0][1] + 1)}
    tries = 0
    while len(heads) < n_cars + 1 and tries < 300:
        tries += 1
        ln = 3 if rng.random() < 0.3 else 2
        hz = rng.random() < 0.45
        if hz and 0:
            pass
        r = rng.randrange(rows - (0 if hz else ln - 1))
        c = rng.randrange(cols - (ln - 1 if hz else 0))
        if hz and r == red_row:
            continue  # nothing horizontal shares the red car's row (it could never pass)
        cs = [(r, c + k) if hz else (r + k, c) for k in range(ln)]
        if any(x in occ for x in cs):
            continue
        occ |= set(cs)
        lens.append(ln)
        horiz.append(hz)
        heads.append((r, c))
    succ, won = gridlock_rules(rows, cols, lens, horiz)
    par = bfs(tuple(heads), succ, won)
    if par is None or par < 3:
        return None
    grid = [["."] * cols for _ in range(rows)]
    letters = "R" + "ABCDEFGHIJKLMNOPQSTUVWXYZ"
    for i, h in enumerate(heads):
        for k in range(lens[i]):
            r, c = (h[0], h[1] + k) if horiz[i] else (h[0] + k, h[1])
            grid[r][c] = letters[i]
    return ["".join(r) for r in grid], par, []


# ================================================================ selection
def pick(gen, bands, seed, attempts=4000):
    """For each level i, keep generating until par lands in bands[i] (lo, hi)."""
    rng = random.Random(seed)
    levels = []
    for i, (lo, hi) in enumerate(bands):
        best = None
        for _ in range(attempts):
            res = gen(rng, i)
            if res is None:
                continue
            if lo <= res[1] <= hi:
                best = res
                break
            if best is None or abs(res[1] - (lo + hi) / 2) < abs(best[1] - (lo + hi) / 2):
                best = res
        if best is None:
            sys.exit(f"no level for {gen.__name__} #{i}")
        levels.append(best)
        print(f"{gen.__name__} {i + 1:2d}: par {best[1]:3d} (band {lo}-{hi})", file=sys.stderr)
    return levels


BANDS = {
    "keys": [(10, 16), (14, 20), (18, 26), (22, 32), (26, 38), (30, 44), (36, 52), (40, 58), (46, 66), (52, 74), (58, 84), (64, 96)],
    "sorter": [(4, 8), (8, 14), (8, 14), (12, 20), (16, 26), (20, 32), (20, 32), (24, 40), (28, 46), (32, 52), (36, 60), (40, 70)],
    "trail": [(4, 4), (6, 6), (8, 8), (10, 11), (12, 13), (13, 15), (15, 17), (17, 19), (19, 21), (20, 23), (22, 25), (24, 28)],
    "twins": [(5, 8), (7, 10), (8, 12), (10, 14), (11, 16), (12, 18), (14, 20), (15, 22), (16, 24), (18, 26), (20, 30), (22, 34)],
    "gridlock": [(4, 6), (6, 8), (8, 10), (9, 12), (11, 14), (13, 16), (15, 19), (17, 22), (19, 25), (22, 28), (24, 32), (27, 40)],
}
GENS = {"keys": gen_keys, "sorter": gen_sorter, "trail": gen_trail, "twins": gen_twins, "gridlock": gen_gridlock}


def kotlin_strings(lines):
    return "listOf(" + ", ".join('"' + l + '"' for l in lines) + ")"


def main():
    out = ["package com.gumygam.arcabba.core.console", "",
           "// GENERATED by tools/console_levels.py (fixed seeds). Do not edit by hand: change the generator and rerun.",
           "// Every level is original and was solved by breadth-first search; par = fewest moves. ConsoleLevelsTest",
           "// re-solves each one with the app's own rules.", "",
           "internal object Levels {"]
    for seed, name in enumerate(["keys", "sorter", "trail", "twins", "gridlock"], start=11):
        levels = pick(GENS[name], BANDS[name], seed)
        levels.sort(key=lambda lv: (lv[1], sum(len(r) for r in lv[0])))  # easiest first: par, then board size
        out.append(f"    val {name}: List<Level> = listOf(")
        for m, par, tgt in levels:
            t = f", target = {kotlin_strings(tgt)}" if tgt else ""
            out.append(f"        Level({kotlin_strings(m)}, par = {par}{t}),")
        out.append("    )")
    out.append("}")
    print("\n".join(out))


if __name__ == "__main__":
    main()
