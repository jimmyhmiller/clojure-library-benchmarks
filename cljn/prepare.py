"""Prepare unchanged kernels and reproducibly instrument the upstream ray tracer."""

import hashlib
from pathlib import Path
import re
import shutil
import subprocess

ROOT = Path(__file__).resolve().parents[1]
HERE = ROOT / "cljn"
PERF = ("https://raw.githubusercontent.com/clojurenative/is-jank-fast-yet/"
        "b5e45811604fd5f9c1840d71ea5d5dbc29172153/benches/")
RAY = ("https://gist.githubusercontent.com/jeaye/6312e8f951c9564866a246fdd4dca835/"
       "raw/8be749c3da1060d28e431cca1878e0f426d0ff7c/ray.cljc")
DIGESTS = {
    "fib_naive.cljc": "9d62b428ab1c2f2806e45a95ebc61692840b74c97504be75600bc4cbbd72adff",
    "primes.cljc": "b41b9bef3216f4a27834dc01667adcba2fb6573d93914ba8104b4df0c1ec865b",
    "ray.cljc": "6f0e860e98aa45046c9a5898f88d85dad9130c5605db5e9d451b0649cfcff7e5",
}

KERNELS = ("tak", "mandelbrot", "collections", "seqs", "atom-ops",
           "transient-builds", "sorted-set-build")


def upstream(name):
    cache = ROOT / "target" / "cljn" / "sources" / name
    if not cache.is_file():
        url = RAY if name == "ray.cljc" else PERF + name
        raw = subprocess.check_output(["curl", "-fsSL", "--retry", "3", url])
    else:
        raw = cache.read_bytes()
    if hashlib.sha256(raw).hexdigest() != DIGESTS[name]:
        raise ValueError(f"Unexpected upstream contents for {name}")
    cache.parent.mkdir(parents=True, exist_ok=True)
    cache.write_bytes(raw)
    return raw.decode()


def kernel(bench, src, name):
    filename = name.replace("-", "_")
    code = (bench / (filename + ".clj")).read_text()
    # Retain everything before the command line / JVM timing functions.
    body, tail = re.split(r"^\(defn-? (?:-main|ms-since|run-bench) ", code, 1, flags=re.M)
    if "(defn run " not in body or not tail:
        raise ValueError(f"No kernel in {name}")
    (src / (filename + ".cljc")).write_text(body)


def stage(cwd, bench, suites):
    src = cwd / "src"
    src.mkdir(parents=True, exist_ok=True)
    shutil.copytree(HERE / "bench", src / "bench", dirs_exist_ok=True)
    shutil.copy(ROOT / "src/bench/core.cljc", src / "bench")
    shutil.copy(ROOT / "src/bench/data.clj", src / "bench/data.cljc")
    (cwd / "deps.edn").write_text('{:paths ["src"]}\n')
    if set(suites) & {"common", "sorted", "resources"}:
        for name in KERNELS:
            kernel(bench, src, name)
        for name in ("fib_naive.cljc", "primes.cljc"):
            source = upstream(name)
            body = source[source.index("(def N"):source.index("(harness/bench")]
            ns = Path(name).stem.replace("_", "-")
            (src / name).write_text(f"(ns {ns})\n\n" + body)
    elif "scale" in suites:
        kernel(bench, src, "sorted-set-build")
    if "ray" in suites:
        source = upstream("ray.cljc")
        body = source[source.index("(defn rand-real"):source.index("(defn bench ")]
        # With two integer operands the alpha truncates the quotient,
        # shifting sphere centers. Use one explicit real divisor everywhere.
        if body.count("(/ i 21)") != 1:
            raise ValueError("Upstream ray-tracer scene changed")
        body = body.replace("(/ i 21)", "(/ i 21.0)")
        (src / "ray.cljc").write_text((HERE / "ray-input.cljc").read_text() + "\n" + body + """
(defn render []
  (reset! state 42.0)
  (reset! pixels [])
  (ray)
  @pixels)
""")
