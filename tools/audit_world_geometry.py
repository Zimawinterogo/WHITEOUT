#!/usr/bin/env python3
"""Read-only dry-run audit helper for WHITEOUT 10-cycle world geometry (post near 8321 73 8414).
Never modifies the world in place. Always point --world to a backup copy."""
import argparse, json, pathlib, sys

POST_BASE = (8321, 73, 8414)
STRIDE = 384

STORY_POINTS = [
    ("rod", 1, 1, 8409.5, 72.05, 8382.5),
    ("exchange_box", 2, 10, 8304.5, 73.38, 8310.83),
    ("supper_cups", 2, 2, 8316.17, 73.08, 8306.12),
    ("field_log", 3, 3, 8387.4, 73.28, 8420.96),
    ("worker_coat", 3, 3, 8356.5, 73.38, 8432.5),
    ("chessboard", 4, 10, 8408.5, 73.02, 8382.7),
    ("camp", 4, 4, 8331.5, 71.34, 8270.5),
    ("phone_fixed", 5, 5, 8719.5, 74.0, 8774.5),
    ("hard_hat", 5, 5, 8333.5, 74.26, 8395.6),
    ("signal_hook", 6, 6, 8328.5, 74.26, 8395.5),
    ("boot_pair_a", 6, 6, 8287.5, 74.16, 8345.97),
    ("boot_pair_b", 6, 6, 8292.93, 73.36, 8343.5),
    ("cup_or_book_a", 7, 7, 8305.5, 72.92, 8304.5),
    ("glass_shard", 8, 8, 8329.16, 74.18, 8388.9),
    ("hearth_lantern", 9, 9, 8290.5, 75.45, 8339.7),
    ("still_candle", 10, 10, 8331.5, 71.45, 8270.5),
]

def plot_coords(x, y, z, cycle, fixed=False):
    if fixed:
        return (x, y, z)
    return (x + ((cycle - 1) % 3) * STRIDE, y, z + ((cycle - 1) // 3) * STRIDE)

def region_for(x, z):
    return (int(x) >> 9, int(z) >> 9)

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--world", help="Path to backup Minecraft world folder")
    ap.add_argument("--out", default="geometry_dry_run_report.json")
    args = ap.parse_args()

    world_dir = pathlib.Path(args.world) if args.world else None
    reg_dir = world_dir / "region" if world_dir else None

    posts = []
    for c in range(1, 11):
        px, py, pz = plot_coords(*POST_BASE, c)
        rx, rz = region_for(px, pz)
        rfile = f"r.{rx}.{rz}.mca"
        exists = (reg_dir / rfile).exists() if reg_dir else None
        posts.append({"cycle": c, "post": [px, py, pz], "region": rfile, "region_present": exists})

    events = []
    for eid, cmin, cmax, bx, by, bz in STORY_POINTS:
        fixed = eid == "phone_fixed"
        for c in range(cmin, cmax + 1):
            wx, wy, wz = plot_coords(bx, by, bz, c, fixed=fixed)
            rx, rz = region_for(wx, wz)
            rfile = f"r.{rx}.{rz}.mca"
            exists = (reg_dir / rfile).exists() if reg_dir else None
            events.append({"id": eid, "cycle": c, "coords": [wx, wy, wz], "region": rfile, "region_present": exists})

    report = {
        "mode": "dry-run-readonly",
        "world_checked": str(world_dir) if world_dir else None,
        "post_locations": posts,
        "story_events": events,
    }
    pathlib.Path(args.out).write_text(json.dumps(report, indent=2), encoding="utf-8")
    print(f"Wrote {args.out}: {len(posts)} post locations, {len(events)} event coordinates (no world changes made).")

if __name__ == "__main__":
    main()