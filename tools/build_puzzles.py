#!/usr/bin/env python3
"""Build ARC-Abba puzzle assets from the official ARC-AGI-1 and ARC-AGI-2 repos.

Usage:
    python3 tools/build_puzzles.py <ARC-AGI-master dir> <ARC-AGI-2-main dir> <out assets dir>

Produces one compact JSON file per world plus an index. Grids are encoded as
rows of digit strings joined by '|', e.g. [[0,1],[2,3]] -> "01|23".

Worlds (duplicates removed by task id and by content hash, first occurrence wins):
  1. ARC-1 Training     2. ARC-1 Evaluation
  3. ARC-2 Training     4. ARC-2 Evaluation
Within each world puzzles are sorted by an estimated difficulty score.
The score is a heuristic: ARC publishes no official per-task difficulty.
"""
import hashlib
import json
import math
import os
import sys


def enc(grid):
    return "|".join("".join(str(c) for c in row) for row in grid)


def content_hash(task):
    payload = json.dumps(
        {"train": task["train"], "test": task["test"]}, sort_keys=True
    ).encode()
    return hashlib.sha256(payload).hexdigest()


def difficulty(task):
    """Higher = harder. Combines size, colours, shape change and edit density."""
    pairs = task["train"] + task["test"]
    out_cells = max(len(p["output"]) * len(p["output"][0]) for p in pairs)
    colours = len({c for p in pairs for g in (p["input"], p["output"]) for r in g for c in r})
    shape_change = sum(
        1
        for p in pairs
        if (len(p["input"]), len(p["input"][0])) != (len(p["output"]), len(p["output"][0]))
    ) / len(pairs)
    densities = []
    for p in pairs:
        i, o = p["input"], p["output"]
        if len(i) == len(o) and len(i[0]) == len(o[0]):
            total = len(o) * len(o[0])
            changed = sum(1 for r in range(len(o)) for c in range(len(o[0])) if i[r][c] != o[r][c])
            densities.append(changed / total)
    density = sum(densities) / len(densities) if densities else 0.6
    tests = len(task["test"])
    return round(
        1.6 * math.log2(out_cells)
        + 0.45 * colours
        + 2.2 * shape_change
        + 3.0 * density
        + 0.8 * (tests - 1)
        + 0.15 * len(task["train"]),
        3,
    )


# ---- World 0 ("Basics"): tasks whose rule is one simple, nameable idea, found by checking every pair.
def _flip_h(g): return [r[::-1] for r in g]
def _flip_v(g): return g[::-1]
def _rot(g): return [list(r) for r in zip(*g[::-1])]
def _transpose(g): return [list(r) for r in zip(*g)]


def _scaled(g, k): return [[c for c in r for _ in range(k)] for r in g for _ in range(k)]
def _tiled(g, a, b): return [r * b for r in g] * a


def tutorial_family(task):
    pairs = [(p["input"], p["output"]) for p in task["train"] + task["test"]]
    def every(f): return all(f(i) == o for i, o in pairs)
    if any(i == o for i, o in pairs):
        return None
    if every(_flip_h) or every(_flip_v):
        return "mirror"
    r1 = _rot
    if every(r1) or every(lambda g: r1(r1(g))) or every(lambda g: r1(r1(r1(g)))) or every(_transpose):
        return "rotate"
    for k in (2, 3, 4):
        if every(lambda g: _scaled(g, k)):
            return "scale"
    for a, b in ((1, 2), (2, 1), (2, 2), (1, 3), (3, 1), (3, 3)):
        if every(lambda g: _tiled(g, a, b)):
            return "tile"
    for f in (lambda g: [r + r[::-1] for r in g], lambda g: [r[::-1] + r for r in g],
              lambda g: g + g[::-1], lambda g: g[::-1] + g):
        if every(f):
            return "reflect"
    if all(len(i) == len(o) and len(i[0]) == len(o[0]) for i, o in pairs):
        m = {}
        ok = True
        for i, o in pairs:
            for ri, ro in zip(i, o):
                for a, b in zip(ri, ro):
                    if m.setdefault(a, b) != b:
                        ok = False
        if ok and any(a != b for a, b in m.items()):
            return "recolor"
    return None


TUTORIAL_ORDER = ["recolor", "mirror", "rotate", "scale", "tile", "reflect"]
TUTORIAL_PER_FAMILY = 3


def load_dir(path):
    tasks = []
    for name in sorted(os.listdir(path)):
        if name.endswith(".json"):
            with open(os.path.join(path, name)) as f:
                tasks.append((name[:-5], json.load(f)))
    return tasks


def main():
    arc1, arc2, out = sys.argv[1:4]
    # pick the tutorial set: the easiest few tasks of each simple family
    fam = {}
    for tid, task in load_dir(os.path.join(arc1, "data/training")):
        f = tutorial_family(task)
        if f:
            fam.setdefault(f, []).append((difficulty(task), tid))
    tutorial = {}
    for f in TUTORIAL_ORDER:
        for _, tid in sorted(fam.get(f, []))[:TUTORIAL_PER_FAMILY]:
            tutorial[tid] = f
    print("tutorial families:", {f: len(v) for f, v in fam.items()}, "->", len(tutorial), "puzzles")
    sources = [
        ("w0", "Basics", "First steps", os.path.join(arc1, "data/training")),
        ("w1", "ARC-1 Training", "Warm-up grounds", os.path.join(arc1, "data/training")),
        ("w2", "ARC-1 Evaluation", "The proving halls", os.path.join(arc1, "data/evaluation")),
        ("w3", "ARC-2 Training", "Deep patterns", os.path.join(arc2, "data/training")),
        ("w4", "ARC-2 Evaluation", "The summit", os.path.join(arc2, "data/evaluation")),
    ]
    seen_ids, seen_hashes = set(), set()
    os.makedirs(out, exist_ok=True)
    index = {"version": 1, "worlds": []}
    for wid, title, subtitle, path in sources:
        puzzles = []
        for tid, task in load_dir(path):
            if wid == "w0" and tid not in tutorial:
                continue
            h = content_hash(task)
            if tid in seen_ids or h in seen_hashes:
                continue
            seen_ids.add(tid)
            seen_hashes.add(h)
            puzzles.append(
                {
                    "id": tid,
                    **({"f": tutorial[tid]} if wid == "w0" else {}),
                    "d": difficulty(task),
                    "train": [[enc(p["input"]), enc(p["output"])] for p in task["train"]],
                    "test": [[enc(p["input"]), enc(p["output"])] for p in task["test"]],
                }
            )
        if wid == "w0":
            puzzles.sort(key=lambda p: (TUTORIAL_ORDER.index(p["f"]), p["d"], p["id"]))
        else:
            puzzles.sort(key=lambda p: (p["d"], p["id"]))
        with open(os.path.join(out, f"{wid}.json"), "w") as f:
            json.dump({"world": wid, "puzzles": puzzles}, f, separators=(",", ":"))
        index["worlds"].append(
            {"id": wid, "title": title, "subtitle": subtitle, "count": len(puzzles)}
        )
        print(f"{wid} {title}: {len(puzzles)} puzzles")
    with open(os.path.join(out, "index.json"), "w") as f:
        json.dump(index, f, indent=1)
    print("total", sum(w["count"] for w in index["worlds"]))


if __name__ == "__main__":
    main()
