"""Compare dedicated-server benchmark logs from matched workloads."""
import argparse
import re
import statistics
from pathlib import Path


def summarize(path, skip):
    rows = []
    joins = []
    for line in path.read_text(encoding="utf-8", errors="replace").splitlines():
        if "DC_WINDOW " in line:
            row = dict(re.findall(r"(\w+)=(-?\d+(?:\.\d+)?)", line.split("DC_WINDOW ", 1)[1]))
            values = {key: float(value) for key, value in row.items()}
            if values["seconds"] <= 0:
                raise ValueError("Invalid benchmark window duration")
            for key in ("rx", "tx"):
                values[key + "Bytes/s"] = values[key + "Bytes"] / values["seconds"]
            rows.append(values)
        elif "DC_JOIN_MS " in line:
            joins.append(float(line.split("DC_JOIN_MS ", 1)[1].split()[0]))
    rows = rows[skip:]
    if not rows:
        raise ValueError(f"No measured windows after warm-up in {path}")
    result = {}
    for key in ("players", "tps", "mspt", "cpuCores", "heapBytes", "rssBytes", "rxBytes/s", "txBytes/s"):
        series = [row[key] for row in rows if row.get(key, -1) >= 0]
        result[key] = statistics.median(series) if series else None
    result["joinMs"] = statistics.median(joins) if joins else None
    return len(rows), result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("baseline", type=Path)
    parser.add_argument("candidate", type=Path)
    parser.add_argument("--skip-windows", type=int, default=3)
    args = parser.parse_args()
    if args.skip_windows < 0:
        parser.error("Warm-up must be nonnegative")
    (count_a, a), (count_b, b) = [summarize(path, args.skip_windows) for path in (args.baseline, args.candidate)]
    print(f"Median of measured windows ({count_a} baseline, {count_b} candidate); joins use all successful connections.")
    print(f"{'metric':<16}{'baseline':>15}{'candidate':>15}")
    for key in a:
        values = ["n/a" if value is None else f"{value:.3f}" for value in (a[key], b[key])]
        print(f"{key:<16}{values[0]:>15}{values[1]:>15}")


if __name__ == "__main__":
    main()
