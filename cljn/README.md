# Coil Clojure vs ClojureNative

Run from the root of this repository on an Apple Silicon Mac. You need
Python 3.11 or later, the Xcode command-line tools, Java, the Clojure CLI,
[the ClojureNative toolchain](https://book.jank-lang.org/getting-started/01-installation.html),
a built Coil Clojure checkout, and the Jolt benchmark sources. The December 17
ClojureNative alpha still uses the name `jank` for the command and reader feature.

```sh
# These are the default sibling checkouts. Set the paths if they differ.
export COIL_CLOJURE_HOME="$PWD/../coil-clojure"
export JOLT_ROOT="$PWD/../jolt"
# Set CLJN to an executable if neither cljn nor jank is on PATH.
make -C "$COIL_CLOJURE_HOME" build/clj
bin/compare-cljn all --retry-clj
```

A full run writes `comparison.html` in the result directory it prints.
Keep the report, charts and exports to the latest Coil Clojure build and
the requested target, ClojureNative. The harness also runs JVM Clojure
to establish reference answers. The report publishes only the native pair.
To combine disjoint runs, pass the result directories as arguments to
`python3 cljn/report.py`. That command writes `results/coil-vs-clojurenative.html`
by default. Use `-o` to choose another name and `--coil-snapshot` if a
verified snapshot represents a dirty checkout.

For faster iteration, run one or more groups.

```sh
bin/compare-cljn ffi
bin/compare-cljn resources
bin/compare-cljn libraries probes --jobs 3 --retry-clj
bin/compare-cljn json common ray scale
bin/compare-cljn sorted
python3 -B -m unittest discover -s cljn
```

The last sorted-set workload at 50,000 elements takes about 15 minutes by
itself on this alpha. A complete run can take considerably longer. Run the
groups sequentially on a quiet machine. Only the untimed compatibility probes
use parallel processes. The checkout in `JOLT_ROOT` supplies source code only.

## Versions in the checked-in report

[The December 20 comparison](../reports/coil-vs-clojurenative.html) used
the following inputs on an M2 Max with 64 GiB of RAM.

- Coil Clojure runtime commit `020a52f19ebfd9870d17ff7a5cfd901da6879fa9`,
  built with `-O2 --single-module`. The reported executables support
  runtime compilation. Each file row also lists the size when compiled
  with `--no-jit`, which removes the compiler from that executable.
- [ClojureNative’s Apple Silicon release](https://cache.jank-lang.org/jank_0.1-1_aarch64.tar.gz)
  from December 17, 2026. The archive SHA-256 was
  `cd3af7aca7acd4bdfdbaeca028dd006af00a1b45c9cc9bcb7fae8301f9a07736`.
  Compare that digest before reusing the URL, which can change in place.
- Jolt kernel sources at `6a659debd94be71d91f1e3145d92c8247a985cd9`.
- Reference inputs from Clojure 1.12.8, data.json 2.5.2 and OpenJDK 21.0.1.

The checked-in report uses six fresh builds and three unchanged rebuilds
for Coil, and five of each for ClojureNative. Build counts differ because
the ClojureNative binaries and compile logs were available from the same
toolchain and sources. The fixed-workload measurements use those binaries
alongside freshly built Coil applications. The C interop programs load
the same shared library. The report includes three warm rounds with
0.5 seconds of warmup and a one-second target per case. The Mac was busy,
so interpret small differences in elapsed time cautiously.

## What is measured

- `resources` builds four applications from fresh directories five times each,
  repeating each build with no source changes. Installed toolchains and OS
  caches stay warm. The C dependency is prebuilt with clang. The binary size
  table includes the actual non-system libraries observed by the dynamic loader
  and a separately verified, stripped and re-signed executable. No dSYM, compiler
  cache, or fixture bytes count toward the executable or library total.
- For startup and peak memory the parent measures from `posix_spawnp` through
  `wait4`. The latter gives macOS peak RSS in bytes and CPU times. We discard one
  run per program and runtime, then measure 21 launches of the hello executable
  and five of each other workload. The JSON converter compares repeated output
  inside the child. The parent checks the entire file after exit.
- `ffi` builds the same C library once and compares one-argument, eight-argument
  and batched calls. The loops include C arithmetic and runtime conversions.
  Each run checks the final state after 65,536 updates.
- `json` uses a common JVM-generated document and the runtime's own
  `clojure.data.json`. The read and write operations have different correctness
  checks from the historical library suite. See [bench/json.cljc](bench/json.cljc).
- `common`, `sorted` and `scale` reuse the Jolt kernels without their outer
  timing loops. `common` adds the upstream Fibonacci and lazy prime sieve.
  `scale` repeats the sorted-set kernel at three smaller sizes.
- `ray` instruments the upstream ClojureNative ray tracer with a deterministic
  generator, explicit floating-point scene division and an RGB buffer. Every
  call must match the entire JVM frame. See [prepare.py](prepare.py) for the
  pinned URLs and required hashes. The first run fetches the upstream sources.
- `libraries` loads each benchmark in a fresh ClojureNative process using the
  same dependency jars as JVM Clojure. The benchmark namespaces are exposed as
  `.cljc` without changing their bodies. `--retry-clj` creates a separate jar of
  `.clj`-only dependency sources exposed as `.cljc` and records a second result
  for missing modules. It never changes the original library score.
- `probes` checks the answers of twenty single-input kernels before deciding
  which can be compared. Errors and differences are part of the inventory.

For warm timings the common harness rotates program order, verifies an untimed
run, warms for two seconds and measures for two seconds with a minimum of five
samples. Each call is checked. Reports use medians of per-process medians.
There are four processes per runtime for FFI and three for other warm timings.
Use `--warm`, `--secs` and `--rounds` for experiments. Use the defaults for the
full report. Each result directory contains commands, logs, versions, and raw
samples. Build outputs and the downloaded source cache live under `target/cljn`.
