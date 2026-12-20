"""Run a fixed set of previously built benchmark commands, one at a time."""

import csv
import json
import math
import os
from pathlib import Path
import statistics
import subprocess
import time


def record(argv, cwd, path, *, timeout=1800, check=True):
    """Save the full output even when a compiler or workload fails."""
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    command = [str(s) for s in argv]
    start = time.perf_counter()
    with path.open("w") as log:
        try:
            code = subprocess.run(command, cwd=cwd, stdout=log, stderr=subprocess.STDOUT,
                                  timeout=timeout).returncode
        except subprocess.TimeoutExpired:
            print(f"Timed out after {timeout} seconds", file=log)
            code = 124
    info = dict(command=command, cwd=str(cwd), exit=code, seconds=time.perf_counter() - start)
    path.with_suffix(".json").write_text(json.dumps(info, indent=2) + "\n")
    output = path.read_text(errors="replace")
    if check and code:
        raise RuntimeError(f"{path} (exit {code})\n{output[-2200:]}")
    return code, output


def options(cwd, names, warm=2, secs=2, check=False):
    order = " ".join(json.dumps(name) for name in names)
    (cwd / "run.edn").write_text(
        f"{{:order [{order}] :warm {float(warm)} :secs {float(secs)} "
        f":check {str(check).lower()}}}\n"
    )


def parse(output, names):
    found = {}
    for line in output.splitlines():
        if not line.startswith("RESULT "):
            continue
        _, name, med, low, high, calls, samples = line.split()
        ns, minimum, p90 = map(float, (med, low, high))
        if name in found or not (0 < minimum <= ns <= p90 < math.inf):
            raise ValueError(f"Invalid measurement: {line}")
        if int(calls) < 1 or int(samples) < 5:
            raise ValueError(f"Too few samples: {line}")
        found[name] = dict(ns=ns, minimum=minimum, p90=p90,
                           calls=int(calls), samples=int(samples))
    if list(found) != list(names):
        raise ValueError(f"Expected {names}, got {list(found)}\n{output[-1600:]}")
    return found


def measure(commands, names, cwd, out, rounds, warm, secs):
    out.mkdir(parents=True, exist_ok=True)
    runtimes = list(commands)
    options(cwd, names, check=True)
    for runtime, cmd in commands.items():
        _, text = record(cmd, cwd, out / f"verify-{runtime}.log")
        if [s[5:] for s in text.splitlines() if s.startswith("PASS ")] != names:
            raise ValueError(f"{runtime} verification failed\n{text[-1600:]}")
    rows = []
    for i in range(rounds):
        order = names[i % len(names):] + names[:i % len(names)]
        options(cwd, order, warm, secs)
        for runtime in runtimes[i % len(runtimes):] + runtimes[:i % len(runtimes)]:
            path = out / f"round-{i + 1}-{runtime}.log"
            load = os.getloadavg()[0]
            print(f"{out.name} round {i + 1}/{rounds} {runtime}", flush=True)
            _, text = record(commands[runtime], cwd, path)
            for name, sample in parse(text, order).items():
                rows.append(dict(round=i + 1, runtime=runtime, name=name,
                                 load=load, **sample))
    with (out / "samples.csv").open("w") as f:
        writer = csv.DictWriter(f, fieldnames=list(rows[0]))
        writer.writeheader()
        writer.writerows(rows)
    medians = {}
    for name in names:
        times = {r: statistics.median(row["ns"] for row in rows
                                     if row["runtime"] == r and row["name"] == name)
                 for r in runtimes}
        medians[name] = times
        print(f"{name:26} " + " ".join(f"{r} {ns:,.0f} ns" for r, ns in times.items())
              + f"   CLJN / Coil {times['cljn'] / times['coil']:.3f}x", flush=True)
    (out / "medians.json").write_text(json.dumps(medians, indent=2) + "\n")
    return medians
