#!/usr/bin/env python3
"""Build an offline comparison from one full run or several disjoint suites."""

import argparse
import base64
import csv
import hashlib
import json
from pathlib import Path
from collections import defaultdict
import re
import statistics

HERE = Path(__file__).resolve().parent
TIMINGS = ("common", "json", "ffi", "ray", "sorted", "scale")


def read(path):
    return json.loads(path.read_bytes())


def table(path):
    with path.open() as stream:
        return [{k: value if k in {"app", "task", "runtime", "name"} else json.loads(value or "null")
                 for k, value in row.items()} for row in csv.DictReader(stream)]


def check_rounds(rows, expected):
    grouped = defaultdict(list)
    for row in rows:
        grouped[row["runtime"]].append(row["round"])
    if set(grouped) != expected:
        raise ValueError(f"Expected {expected}, got {set(grouped)}")
    wanted = list(range(1, max(map(len, grouped.values())) + 1))
    if any(sorted(rounds) != wanted for rounds in grouped.values()):
        raise ValueError(f"Missing or duplicate round in {grouped}")


def check_resources(rows, files):
    tasks = defaultdict(list)
    for row in rows:
        if min(row["wall_ns"], row["rss_bytes"]) <= 0:
            raise ValueError(f"Invalid process measurement {row}")
        tasks[row["task"], row["app"]].append(row)
    for (task, app), group in tasks.items():
        native = task in ("fresh", "rebuild") or app == "interop"
        check_rounds(group, {"coil", "cljn"} if native else {"coil", "cljn", "jvm"})
    if len(tasks) != 2 * len(files) + 8:
        raise ValueError("Incomplete resource suite")
    for app, binaries in files.items():
        for rt, binary in binaries.items():
            total = binary["executable"] + sum(p["bytes"] for p in binary["libraries"])
            if total != binary["total"]:
                raise ValueError(f"Incorrect library size total for {rt} / {app}")


def collect(dirs):
    def find(file):
        paths = [d / file for d in dirs if (d / file).is_file()]
        if len(paths) != 1:
            raise ValueError(f"Expected exactly one {file}, got {paths}")
        return paths[0]

    runs = [read(d / "run.json") for d in dirs if (d / "run.json").exists()]
    if not runs:
        raise ValueError("No run metadata")
    for key in ("cpu", "cljn_sha256", "coil_sha256", "platform", "java", "jolt"):
        if len({run[key] for run in runs if run.get(key)}) > 1:
            raise ValueError(f"Different {key} values in supplied runs")
    protocol = {(r["args"]["warm"], r["args"]["secs"]) for r in runs
                if set(r["args"]["suites"]) & {"all", *TIMINGS}}
    if len(protocol) != 1:
        raise ValueError("Expected a common timing protocol")
    info = {k: next((r.get(k) for r in runs if r.get(k)), None) for k in
            ("cpu", "macos", "memory", "cljn_sha256", "coil_sha256", "cljn_version", "cljn",
             "coil_head", "coil_dirty", "jolt", "java", "platform")}
    info["warm"], info["seconds"] = protocol.pop()
    info["utc"] = sorted(r["utc"] for r in runs)
    info["clojure"] = next(re.search(r"/clojure-([\d.]+)\.jar", run["classpath"])[1]
                            for run in runs if run["java"])
    times = {}
    samples = []
    for suite in TIMINGS:
        path = find(f"{suite}/samples.csv")
        rows = table(path)
        values = read(path.parent / "medians.json")
        if values.keys() & times.keys() or {r["name"] for r in rows} != values.keys():
            raise ValueError(f"Invalid timing names in {path}")
        for name, medians in values.items():
            expected_runtimes = {"coil", "cljn"} if suite == "ffi" else {"coil", "cljn", "jvm"}
            if medians.keys() != expected_runtimes:
                raise ValueError(f"Invalid runtime list for {name}")
            check_rounds([row for row in rows if row["name"] == name], expected_runtimes)
            for rt, med in medians.items():
                data = [row for row in rows if row["name"] == name and row["runtime"] == rt]
                if not data or med != statistics.median(row["ns"] for row in data):
                    raise ValueError(f"Median mismatch on {name} / {rt}")
        times.update(values)
        samples.extend(rows)
    pixels = bytes(map(int, find("ray/pixels.edn").read_text().strip()[1:-1].split()))
    if len(pixels) != 100 * 56 * 3:
        raise ValueError("Incomplete image")
    info["frame_sha256"] = hashlib.sha256(find("ray/pixels.edn").read_bytes()).hexdigest()
    info["rgb_sha256"] = hashlib.sha256(pixels).hexdigest()
    doc = find("resources/orders.json").read_bytes()
    for d in dirs:
        input_path = d / "json/orders.json"
        if input_path.exists() and input_path.read_bytes() != doc:
            raise ValueError("Different input documents for JSON workloads")
    info["orders_sha256"] = hashlib.sha256(doc).hexdigest()
    info["orders_bytes"] = len(doc)
    files = read(find("resources/sizes.json"))
    resources = table(find("resources/samples.csv"))
    check_resources(resources, files)
    return dict(info=info, times=times, samples=samples, resources=resources,
                files=files, probes=read(find("probes/probes.json")),
                libraries=read(find("libraries/libraries.json")),
                rgb=base64.b64encode(pixels).decode())


def cross_check(data, directory):
    """Compare independent Linux checks by outcome, never by elapsed time."""
    out = directory / "input/out"
    libs = read(out / "libraries/libraries.json")
    probes = read(out / "probes/probes.json")
    if libs.keys() != data["libraries"].keys() or probes.keys() != data["probes"].keys():
        raise ValueError("Different sets of libraries or kernels")
    failed = []
    for k, reference in data["libraries"].items():
        if any(libs[k][key] != reference[key] for key in ("loaded", "cases")):
            failed.append(k)
    for k, reference in data["probes"].items():
        if any(probes[k].get(key) != reference.get(key) for key in ("size", "cljn", "jvm")):
            failed.append(k)
    if failed:
        raise ValueError(f"Cross-platform results differ for {failed}")
    for runtime in ("jvm", "cljn"):
        for suffix, expected in [("image", ["PASS cljn/ray"]),
                                 ("scale", ["PASS sorted/1000", "PASS sorted/5000", "PASS sorted/10000"])]:
            log = directory / "frame" / f"{runtime}-{suffix}.log"
            if log.read_text().splitlines() != expected:
                raise ValueError(f"Unexpected result from {log}")
    hashes = {line.split()[1]: line.split()[0] for line in
              (directory / "check-hashes").read_text().splitlines()}
    if hashes["frame/pixels.edn"] != data["info"]["frame_sha256"]:
        raise ValueError("Different JVM ray-tracer references")
    return dict(cljn=(out / "version").read_text().splitlines()[0], deb_sha256=hashes["jank.deb"],
                libraries=libs, probes=probes, frame_sha256=hashes["frame/pixels.edn"])


def native_payload(data):
    """Publish one Coil snapshot and ClojureNative, including in the raw exports."""
    pair = ("coil", "cljn")
    info = {k: v for k, v in data["info"].items() if k not in {"java", "clojure"}}
    probes = {}
    for case, result in data["probes"].items():
        probe = result.copy()
        probe["expected"] = probe.pop("jvm")
        probes[case] = probe
    return dict(
        info=info, probes=probes, libraries=data["libraries"], rgb=data["rgb"],
        times={name: {rt: values[rt] for rt in pair} for name, values in data["times"].items()},
        files={app: {rt: values[rt] for rt in pair} for app, values in data["files"].items()},
        samples=[row for row in data["samples"] if row["runtime"] in pair],
        resources=[row for row in data["resources"] if row["runtime"] in pair],
        linux={k: v for k, v in data["linux"].items() if k not in {"probes", "libraries"}}
        if data.get("linux") else None,
    )


def write_report(dirs, output, snapshot=None, linux=None):
    data = collect(dirs)
    data["info"]["snapshot"] = snapshot
    if linux:
        data["linux"] = cross_check(data, linux)
    render(data, output)


def render(data, output):
    data = native_payload(data)
    page = (HERE / "comparison.html.in").read_text()
    if page.count("{{DATA}}") != 1:
        raise ValueError("Expected exactly one data slot")
    payload = json.dumps(data, separators=(",", ":"), allow_nan=False).replace("<", r"\u003c")
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(page.replace("{{DATA}}", payload))
    print(f"{output.resolve()} ({output.stat().st_size:,} bytes)")


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("dirs", nargs="+", type=Path)
    p.add_argument("--output", "-o", type=Path, default=Path("results/coil-vs-clojurenative.html"))
    p.add_argument("--coil-snapshot", help="Verified source snapshot of the local Coil build")
    p.add_argument("--linux-checks", type=Path, help="Optional independent Ubuntu correctness results")
    args = p.parse_args()
    write_report(args.dirs, args.output, args.coil_snapshot, args.linux_checks)


if __name__ == "__main__":
    main()
