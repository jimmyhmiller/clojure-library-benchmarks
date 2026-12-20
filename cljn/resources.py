"""Measure native build, distribution, launch and fixed-workload costs on macOS."""

from contextlib import chdir
import csv
import gzip
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import time

from builds import c_library, compilation
from measure import options, record

APPS = ("hello", "orders", "common", "interop")
CHECKS = {"common": ["cljn/fib"], "interop": ["ffi/one", "ffi/eight", "ffi/batch"]}
HELLO = "Hello, Clojure!"


def spawn(argv, cwd, log):
    """Parent clock around spawn-through-exit. wait4 reports bytes on macOS."""
    log.parent.mkdir(parents=True, exist_ok=True)
    cmd = list(map(str, argv))
    with log.open("wb") as stream, chdir(cwd):
        actions = [(os.POSIX_SPAWN_DUP2, stream.fileno(), fd) for fd in (1, 2)]
        load = os.getloadavg()[0]
        start = time.perf_counter_ns()
        pid = os.posix_spawnp(cmd[0], cmd, os.environ, file_actions=actions)
        _, status, cpu = os.wait4(pid, 0)
        elapsed = time.perf_counter_ns() - start
    code = os.waitstatus_to_exitcode(status)
    stats = dict(load=load, wall_ns=elapsed, rss_bytes=cpu.ru_maxrss, user_s=cpu.ru_utime,
                 system_s=cpu.ru_stime, page_faults=cpu.ru_majflt)
    log.with_suffix(".json").write_text(json.dumps(
        dict(command=cmd, cwd=str(cwd), exit=code, **stats), indent=2) + "\n")
    if code or not cpu.ru_maxrss:
        raise RuntimeError(f"{log} (exit {code})\n{log.read_text(errors='replace')[-1200:]}")
    return stats


def configure(cwd, app, work=None):
    if app == "orders":
        (cwd / "repetitions.edn").write_text(str(work or 1) + "\n")
        (cwd / "roundtrip.json").unlink(missing_ok=True)
        return [f"PASS {work or 1}"]
    if app in CHECKS:
        cases = work or CHECKS[app]
        options(cwd, cases, check=True)
        return ["PASS " + name for name in cases]
    return [HELLO]


def validate(cwd, app, output, expected):
    if output.strip().splitlines() != expected:
        raise ValueError(f"{app} expected {expected}, got {output[-800:]}")
    if app == "orders":
        if json.loads((cwd / "orders.json").read_bytes()) != json.loads(
                (cwd / "roundtrip.json").read_bytes()):
            raise ValueError("JSON document changed on round trip")


def sizes(exe, cwd, app, out):
    """Use actual loader paths so transitive dependencies and dlopen count."""
    expected = configure(cwd, app)
    trace = subprocess.run([exe], cwd=cwd, capture_output=True, text=True, check=True,
                           env=dict(os.environ, DYLD_PRINT_LIBRARIES="1"))
    validate(cwd, app, trace.stdout, expected)
    out.write_text(trace.stderr)
    paths = {Path(p).resolve() for p in re.findall(r"^dyld\[\d+\]: (?:<[^>]+> )?(/.+)$",
                                                   trace.stderr, re.M)
             if not p.startswith(("/usr/lib/", "/System/"))}
    if exe.resolve() not in paths:
        raise ValueError(f"Missing loader trace in {out}")
    paths.remove(exe.resolve())
    if app == "interop" and (cwd / "libsteps.dylib").resolve() not in paths:
        raise ValueError("Missing C library in loader trace")
    libs = [{"name": p.name, "bytes": p.stat().st_size} for p in sorted(paths)]
    # Measure a copy after stripping local/debug symbols. Re-sign and run it,
    # leaving the exact timed compiler output alone.
    stripped = exe.with_name(exe.name + "-stripped")
    record(["strip", "-S", "-x", "-o", stripped, exe], cwd, out.with_suffix(".strip.log"))
    record(["codesign", "-f", "-s", "-", stripped], cwd, out.with_suffix(".sign.log"))
    expected = configure(cwd, app)
    output = subprocess.check_output([stripped], cwd=cwd, text=True)
    validate(cwd, app, output, expected)
    return dict(executable=exe.stat().st_size, libraries=libs,
                total=exe.stat().st_size + sum(p["bytes"] for p in libs),
                stripped=stripped.stat().st_size,
                gzip=sum(len(gzip.compress(p.read_bytes(), compresslevel=9, mtime=0))
                         for p in [exe, *paths]),
                sha256=hashlib.sha256(exe.read_bytes()).hexdigest())


def rotated(keys, index):
    keys = list(keys)
    start = index % len(keys)
    return keys[start:] + keys[:start]


def build_app(app, stage, out, native, coil, rounds):
    print(f"Building {app} ({rounds} fresh + {rounds} unchanged)", flush=True)
    rows, sizes_by_runtime = [], {}
    for i in range(rounds):
        cwd = stage / f"{app}-{i+1}"
        logs = out / app / str(i+1)
        shutil.copytree(stage / "src", cwd / "src")
        shutil.copy(stage / "deps.edn", cwd)
        if app == "orders":
            shutil.copy(stage / "orders.json", cwd)
        if app == "interop":
            record(c_library(cwd), cwd, logs / "clang.log")
        builds = compilation(app, cwd, native, coil)
        for mode in ("fresh", "rebuild"):
            for rt in rotated(builds, i):
                cmd, exe = builds[rt]
                if mode == "fresh" and exe.exists():
                    raise ValueError(f"Expected an empty build directory for {exe}")
                info = spawn(cmd, cwd, logs / f"{mode}-{rt}.log")
                if not exe.is_file():
                    raise ValueError(f"Missing executable {exe}")
                rows.append(dict(task=mode, app=app, runtime=rt, round=i+1,
                                 executable_bytes=exe.stat().st_size, **info))
                expected = configure(cwd, app)
                text = subprocess.check_output([exe], cwd=cwd, text=True)
                validate(cwd, app, text, expected)
                if mode == "fresh" and i == 0:
                    sizes_by_runtime[rt] = sizes(exe, cwd, app, logs / f"dyld-{rt}.txt")
    return rows, sizes_by_runtime


def measure_programs(stage, out, native, coil, jvm, rounds):
    rows, compiled = [], {}
    for app in APPS:
        cwd = stage / f"{app}-{rounds}"
        compiled[app] = {rt: ([exe], cwd)
                         for rt, (_, exe) in compilation(app, cwd, native, coil).items()}
        if app != "interop":
            compiled[app]["jvm"] = ([*jvm, "-m", "bench." + app], cwd)

    script = stage / "hello.cljc"
    script.write_text('(println "Hello, Clojure!")\n')
    compiled["script"] = {"coil": ([coil, script], stage),
                          "cljn": ([*native, "run", script], stage),
                          "jvm": ([*jvm, script], stage)}
    tasks = [
        ("launch", "hello", None, 21),
        ("source", "script", None, rounds),
        ("json1", "orders", 1, rounds),
        ("json1000", "orders", 1000, rounds),
        ("compute", "common", ["cljn/fib", "cljn/primes", "tak", "mandelbrot"], rounds),
        ("collections", "common", ["collections", "atom-ops", "transient-builds"], rounds),
        ("seqs", "common", ["seqs"], rounds),
        ("foreign", "interop", None, rounds),
    ]
    for task, app, work, count in tasks:
        print(f"Measuring {task} ({count} fresh processes per runtime)", flush=True)
        for i in range(-1, count):  # Discard the first process per task and runtime.
            for rt in rotated(compiled[app], i):
                cmd, cwd = compiled[app][rt]
                expected = configure(cwd, app, work)
                log = out / "run" / f"{task}-{rt}-{i+1}.log"
                info = spawn(cmd, cwd, log)
                validate(cwd, app, log.read_text(), expected)
                if i >= 0:
                    rows.append(dict(task=task, app=app, runtime=rt, round=i+1, **info))
    return rows


def save_resources(out, files, rows):
    (out / "sizes.json").write_text(json.dumps(files, indent=2) + "\n")
    with (out / "samples.csv").open("w") as f:
        writer = csv.DictWriter(f, fieldnames=list(dict.fromkeys(k for row in rows for k in row)))
        writer.writeheader()
        writer.writerows(rows)


def resources(stage, out, native, coil, jvm, rounds):
    if sys.platform != "darwin":
        raise ValueError("The loader trace and byte units in this suite require macOS")
    rows, files = [], {}
    for app in APPS:
        results, files[app] = build_app(app, stage, out, native, coil, rounds)
        rows.extend(results)
    rows.extend(measure_programs(stage, out, native, coil, jvm, rounds))
    save_resources(out, files, rows)
