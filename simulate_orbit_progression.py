#!/usr/bin/env python3
"""Simulate Orbit Tap level, sequence-length, tile-count, and unlock progression.

The tile-count rules are extracted from HomeStage.kt so the simulation stays tied
to the real implementation instead of duplicating constants blindly.
"""

from __future__ import annotations

import argparse
import html
import json
import random
import re
import sys
from pathlib import Path

PROJECT_ROOT = Path(__file__).resolve().parent
SOURCE_FILE = PROJECT_ROOT / "app" / "src" / "main" / "java" / "com" / "example" / "orbittap" / "content" / "HomeStage.kt"

EXPANSION_LABELS = {
    10: "+3 left-orbit tiles",
    13: "+3 right-orbit tiles",
    16: "+3 top-orbit tiles",
    19: "+3 bottom-orbit tiles",
    22: "+3 outer-left-orbit tiles",
    25: "+3 outer-right-orbit tiles",
    28: "+3 outer-top-orbit tiles",
    30: "+3 final bottom-orbit tiles",
}


def extract_tile_rules() -> tuple[int, list[tuple[int, int]]]:
    source = SOURCE_FILE.read_text(encoding="utf-8")
    match = re.search(
        r"private\s+fun\s+tileCountForLevel\s*\([^)]*\)\s*:\s*Int\s*=\s*when\s*\{(?P<body>.*?)\n\}",
        source,
        flags=re.DOTALL,
    )
    if not match:
        raise RuntimeError("Could not find tileCountForLevel in HomeStage.kt")

    body = match.group("body")
    rules = [(int(level), int(count)) for level, count in re.findall(r"level\s*>=\s*(\d+)\s*->\s*(\d+)", body)]
    base_match = re.search(r"else\s*->\s*(\d+)", body)
    if not base_match:
        raise RuntimeError("Could not find the base tile count in tileCountForLevel")
    return int(base_match.group(1)), sorted(rules)


def tile_count_for_level(level: int, base_count: int, rules: list[tuple[int, int]]) -> int:
    count = base_count
    for threshold, threshold_count in rules:
        if level >= threshold:
            count = threshold_count
    return count


def random_pattern(length: int, tile_count: int, rng: random.Random, avoid_first: int = -1) -> list[int]:
    result: list[int] = []
    for position in range(length):
        tile = rng.randrange(tile_count)
        guard = 0
        while guard < 30 and (
            (position == 0 and tile == avoid_first)
            or (position >= 2 and result[position - 1] == tile and result[position - 2] == tile)
        ):
            tile = rng.randrange(tile_count)
            guard += 1
        result.append(tile)
    return result


def flash_ms(level: int) -> int:
    return max(680 - level * 24, 290)


def gap_ms(level: int) -> int:
    return max(180 - level * 4, 110)


def simulate(levels: int, seed: int) -> list[dict[str, object]]:
    base_count, rules = extract_tile_rules()
    rng = random.Random(seed)
    rows: list[dict[str, object]] = []
    previous_first = -1
    previous_tiles = 0

    for level in range(1, levels + 1):
        tile_count = tile_count_for_level(level, base_count, rules)
        sequence = random_pattern(level, tile_count, rng, previous_first)
        previous_first = sequence[0] if sequence else -1
        event = ""
        if tile_count != previous_tiles:
            event = EXPANSION_LABELS.get(level, "core 3x3 grid" if level == 1 else "tile count changed")
        rows.append(
            {
                "level": level,
                "taps": level,
                "tile_count": tile_count,
                "sequence": sequence,
                "flash_ms": flash_ms(level),
                "gap_ms": gap_ms(level),
                "event": event,
                "sequence_preview": " ".join(str(tile + 1) for tile in sequence[:18]) + (" ..." if len(sequence) > 18 else ""),
            }
        )
        previous_tiles = tile_count
    return rows


def validate(rows: list[dict[str, object]]) -> list[str]:
    errors: list[str] = []
    previous_tiles = 0
    for row in rows:
        level = int(row["level"])
        sequence = list(row["sequence"])
        tile_count = int(row["tile_count"])
        if len(sequence) != level:
            errors.append(f"level {level}: expected {level} taps, got {len(sequence)}")
        if tile_count < previous_tiles:
            errors.append(f"level {level}: tile count decreased from {previous_tiles} to {tile_count}")
        if sequence and (min(sequence) < 0 or max(sequence) >= tile_count):
            errors.append(f"level {level}: sequence references a tile outside the active tile count")
        for index in range(2, len(sequence)):
            if sequence[index] == sequence[index - 1] == sequence[index - 2]:
                errors.append(f"level {level}: sequence contains three immediate repeats at position {index + 1}")
                break
        previous_tiles = tile_count
    return errors


def tile_button(index: int, active_count: int) -> str:
    color_classes = ["c0", "c1", "c2", "c3", "c4", "c5"]
    return f'<div class="tile {color_classes[index % len(color_classes)]}">{index + 1}</div>'


def layout_html(level: int, tile_count: int) -> str:
    core = "".join(tile_button(index, tile_count) for index in range(9))
    left = "".join(tile_button(index, tile_count) for index in range(9, 12)) if tile_count >= 12 else ""
    right = "".join(tile_button(index, tile_count) for index in range(12, 15)) if tile_count >= 15 else ""
    top = "".join(tile_button(index, tile_count) for index in range(15, 18)) if tile_count >= 18 else ""
    bottom = "".join(tile_button(index, tile_count) for index in range(18, 21)) if tile_count >= 21 else ""
    return f"""
      <div class="orbit-layout">
        <div class="orbit-row top">{top}</div>
        <div class="orbit-middle">
          <div class="orbit-column">{left}</div>
          <div class="core-grid">{core}</div>
          <div class="orbit-column">{right}</div>
        </div>
        <div class="orbit-row bottom">{bottom}</div>
      </div>
    """


def write_html(rows: list[dict[str, object]], output_file: Path) -> None:
    milestones = [1, 9, 10, 13, 16, 19, 22, 25, 28, 30, 31]
    cards = []
    by_level = {int(row["level"]): row for row in rows}
    for level in milestones:
        row = by_level.get(level)
        if not row:
            continue
        tile_count = int(row["tile_count"])
        event = str(row["event"]) or ("maximum visible orbit" if level > 19 else "same orbit")
        cards.append(
            f"""
            <section class="card">
              <h2>Level {level}</h2>
              <p><strong>{level} taps</strong> · <strong>{tile_count} tiles</strong> · {html.escape(event)}</p>
              {layout_html(level, tile_count)}
              <p class="sequence">Pattern preview: {html.escape(str(row['sequence_preview']))}</p>
            </section>
            """
        )

    table_rows = "".join(
        "<tr>"
        f"<td>{row['level']}</td><td>{row['taps']}</td><td>{row['tile_count']}</td>"
        f"<td>{row['flash_ms']}ms</td><td>{row['gap_ms']}ms</td><td>{html.escape(str(row['event']))}</td>"
        "</tr>"
        for row in rows
    )

    document = f"""<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>Orbit Tap progression simulation</title>
<style>
body {{ margin: 0; padding: 28px; font-family: Inter, Segoe UI, Arial, sans-serif; background: #17264f; color: #f8fcff; }}
h1 {{ margin: 0 0 8px; }}
.note {{ max-width: 980px; line-height: 1.45; color: #dbeafe; }}
.grid {{ display: grid; grid-template-columns: repeat(auto-fit, minmax(360px, 1fr)); gap: 20px; margin: 24px 0; }}
.card {{ background: linear-gradient(160deg, #45c7f2, #8d72e8); border: 2px solid rgba(255,255,255,.45); border-radius: 24px; padding: 18px; box-shadow: 0 14px 40px rgba(0,0,0,.28); }}
.card h2 {{ margin: 0; }}
.sequence {{ font-size: 13px; color: #eff6ff; word-break: break-word; }}
.orbit-layout {{ display: flex; flex-direction: column; align-items: center; gap: 8px; margin: 15px 0; }}
.orbit-middle {{ display: flex; align-items: center; justify-content: center; gap: 10px; }}
.orbit-row, .orbit-column {{ display: flex; gap: 7px; min-height: 8px; }}
.orbit-column {{ flex-direction: column; }}
.core-grid {{ display: grid; grid-template-columns: repeat(3, 54px); gap: 7px; }}
.tile {{ width: 54px; height: 38px; border-radius: 15px; display: flex; align-items: center; justify-content: center; color: white; font-weight: 800; box-shadow: inset 0 -4px 0 rgba(0,0,0,.13); }}
.orbit-column .tile {{ width: 38px; height: 40px; font-size: 12px; }}
.orbit-row .tile {{ width: 54px; height: 28px; font-size: 12px; }}
.c0 {{ background: #54bfe8; }} .c1 {{ background: #55d6b0; }} .c2 {{ background: #9a88f2; }}
.c3 {{ background: #f48ab8; }} .c4 {{ background: #f59b72; }} .c5 {{ background: #e85dd8; }}
table {{ width: 100%; border-collapse: collapse; background: rgba(255,255,255,.08); border-radius: 18px; overflow: hidden; }}
th, td {{ padding: 8px 10px; border-bottom: 1px solid rgba(255,255,255,.14); text-align: left; }}
th {{ background: rgba(255,255,255,.16); }}
</style>
</head>
<body>
<h1>Orbit Tap progression simulation</h1>
<p class="note">This visualization is generated from the tile-count rules found in <code>HomeStage.kt</code>. Levels and pattern length continue indefinitely. In the current implementation the visible tile count expands to 33 and then remains capped for readability; after that, difficulty continues through longer patterns and faster playback.</p>
<div class="grid">{''.join(cards)}</div>
<h2>Full simulated table</h2>
<table><thead><tr><th>Level</th><th>Taps</th><th>Tiles</th><th>Flash</th><th>Gap</th><th>Event</th></tr></thead><tbody>{table_rows}</tbody></table>
</body>
</html>"""
    output_file.write_text(document, encoding="utf-8")


def print_table(rows: list[dict[str, object]], max_rows: int) -> None:
    print(f"{'Level':>5} {'Taps':>5} {'Tiles':>6} {'Flash':>7} {'Gap':>6}  Event")
    print("-" * 78)
    for row in rows[:max_rows]:
        print(
            f"{row['level']:>5} {row['taps']:>5} {row['tile_count']:>6} "
            f"{str(row['flash_ms']) + 'ms':>7} {str(row['gap_ms']) + 'ms':>6}  {row['event']}"
        )
    if len(rows) > max_rows:
        print(f"... {len(rows) - max_rows} more rows omitted; use --print-rows {len(rows)} to show all")


def main() -> int:
    parser = argparse.ArgumentParser(description="Simulate Orbit Tap progression using rules extracted from HomeStage.kt")
    parser.add_argument("--levels", type=int, default=30, help="number of levels to simulate")
    parser.add_argument("--seed", type=int, default=7, help="deterministic random seed")
    parser.add_argument("--print-rows", type=int, default=30, help="rows to print in the console table")
    parser.add_argument("--out-dir", type=Path, default=PROJECT_ROOT / "simulation-output", help="output directory")
    args = parser.parse_args()

    if args.levels < 1:
        print("--levels must be at least 1", file=sys.stderr)
        return 2

    rows = simulate(args.levels, args.seed)
    errors = validate(rows)
    args.out_dir.mkdir(parents=True, exist_ok=True)

    json_file = args.out_dir / "orbit-progression.json"
    html_file = args.out_dir / "orbit-progression.html"
    json_file.write_text(json.dumps(rows, indent=2), encoding="utf-8")
    write_html(rows, html_file)

    print_table(rows, max(0, args.print_rows))
    print()
    print(f"JSON evidence: {json_file}")
    print(f"Visual HTML:   {html_file}")

    final_tiles = int(rows[-1]["tile_count"])
    expansion_levels = sorted(EXPANSION_LABELS)
    highest_unlock = expansion_levels[-1]
    print()
    print("Simulation result:")
    print(f"  Levels simulated: 1..{args.levels}")
    print(f"  Pattern length at final level: {args.levels} taps")
    print(f"  Tile count at final level: {final_tiles}")
    print(f"  Last tile-expansion milestone: level {highest_unlock}")
    if args.levels > highest_unlock and final_tiles == 33:
        print("  CONCLUSION: levels/pattern lengths are infinite, but visible tiles currently cap at 33.")
        print("  After level 30, difficulty increases through longer sequences and faster playback rather than more tiles.")

    if errors:
        print()
        print("Validation errors:")
        for error in errors:
            print(f"  ERROR: {error}")
        return 1

    print("  Validation: all sequence lengths, tile references, monotonic tile counts, and repeat limits passed.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
