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


def load_dir(path):
    tasks = []
    for name in sorted(os.listdir(path)):
        if name.endswith(".json"):
            with open(os.path.join(path, name)) as f:
                tasks.append((name[:-5], json.load(f)))
    return tasks


def main():
    arc1, arc2, out = sys.argv[1:4]
    sources = [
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
            h = content_hash(task)
            if tid in seen_ids or h in seen_hashes:
                continue
            seen_ids.add(tid)
            seen_hashes.add(h)
            puzzles.append(
                {
                    "id": tid,
                    "d": difficulty(task),
                    "train": [[enc(p["input"]), enc(p["output"])] for p in task["train"]],
                    "test": [[enc(p["input"]), enc(p["output"])] for p in task["test"]],
                }
            )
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
