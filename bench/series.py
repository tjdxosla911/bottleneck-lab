#!/usr/bin/env python3
"""Turn k6 raw JSON output (--out json=...) into a compact 1-second time series for the monitor charts.

Usage: series.py <raw.json> <out.json> <lab> <variant> <users>
Per second: max heap, max DB waiting, avg/max latency of the "other screen" (by request start), and per-second /
cumulative counts of the business counters (orders, sold out, errors, downloads).
"""
import json
import sys
from collections import defaultdict
from datetime import datetime

GAUGES_MAX = {"jvm_heap_used_mb": "heapMb", "db_waiting": "dbWaiting"}
LATENCY = {"probe_ms": "screenMs", "page_ms": "screenMs"}
COUNTERS = {"ordered": "ordered", "sold_out": "soldOut", "order_error": "orderError",
            "download_ok": "downloadOk", "download_fail": "downloadFail",
            "probe_fail": "screenFail", "page_fail": "screenFail"}


def ts(s):
    # 2026-12-17T14:42:07.123456789+00:00 or ...Z -> microsecond precision
    s = s.replace("Z", "+00:00")
    head, _, tz = s.partition("+")
    if "." in head:
        a, frac = head.split(".")
        head = a + "." + frac[:6].ljust(6, "0")
    return datetime.fromisoformat(head + "+" + tz).timestamp()


def main(raw, out, lab, variant, users):
    points = []
    with open(raw) as f:
        for line in f:
            d = json.loads(line)
            if d.get("type") != "Point":
                continue
            m = d["metric"]
            if m in GAUGES_MAX or m in LATENCY or m in COUNTERS:
                t, v = ts(d["data"]["time"]), d["data"]["value"]
                if m in LATENCY:
                    # k6 stamps a request when it ENDS. Bucket latency by when the user clicked,
                    # so a stall shows as "everyone who arrived here waited N seconds", not as a gap.
                    t -= v / 1000.0
                points.append((t, m, v))
    if not points:
        sys.exit("no points")
    t0 = min(p[0] for p in points)
    buckets = defaultdict(lambda: defaultdict(list))
    for t, m, v in points:
        buckets[int(t - t0)][m].append(v)
    last = max(buckets)
    series = defaultdict(list)
    cumulative = defaultdict(float)
    for sec in range(last + 1):
        b = buckets.get(sec, {})
        series["t"].append(sec)
        for m, key in GAUGES_MAX.items():
            series[key].append(max(b[m]) if b.get(m) else None)
        lat = [v for m in LATENCY for v in b.get(m, [])]
        series["screenMs"].append(round(sum(lat) / len(lat), 1) if lat else None)
        series["screenMaxMs"].append(round(max(lat), 1) if lat else None)
        seen = set()
        for m, key in COUNTERS.items():
            if key in seen:
                n = sum(b.get(m, []))
                series[key][-1] += n
                cumulative[key] += n
                series[key + "Total"][-1] = cumulative[key]
                continue
            seen.add(key)
            n = sum(b.get(m, []))
            cumulative[key] += n
            series[key].append(n)
            series[key + "Total"].append(cumulative[key])
    # drop metrics that never occurred in this run
    result = {k: v for k, v in series.items() if k == "t" or any(x not in (None, 0) for x in v)}
    json.dump({"lab": lab, "variant": variant, "users": int(users), "series": result},
              open(out, "w"), separators=(",", ":"))


if __name__ == "__main__":
    main(*sys.argv[1:6])
