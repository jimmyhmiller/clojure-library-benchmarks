"""Check library coverage and the overlap with the local microbenchmarks."""

from collections import Counter, defaultdict
from concurrent.futures import ThreadPoolExecutor
import json
import os
import re
import shutil
from zipfile import ZipFile

from measure import record
from prepare import HERE, ROOT, KERNELS, kernel


def describe(code, text):
    if code == 124:
        return "timeout"
    for pattern in (r'(?m)^ :data \{:msg "([^"]+)"', r'(?m)^ :cause "([^"]+)"',
                    r'(?m)^error: (.+)', r'(?m)^Exception (.+)'):
        if match := re.search(pattern, text):
            return re.sub("0x[0-9a-f]{6,}", "<address>", match[1])
    return f"exit {code}, missing output"


def expose_clj(jars, destination):
    """For the diagnostic retry only. Never overwrite a portable module."""
    modules = set()
    entries = {}
    for path in jars:
        if not path.endswith(".jar") or "/org/clojure/clojure/" in path:
            continue
        with ZipFile(path) as jar:
            for name in jar.namelist():
                if name.startswith("META-INF/") or name in {"project.clj", "data_readers.clj"}:
                    continue
                if name.endswith((".cljc", ".jank", ".cljn")):
                    modules.add(name.rsplit(".", 1)[0])
                elif name.endswith(".clj"):
                    entries.setdefault(name[:-4], jar.read(name))
    with ZipFile(destination, "w") as out:
        for stem in sorted(entries.keys() - modules):
            out.writestr(stem + ".cljc", entries[stem])


def libraries(cwd, out, native, coil, cp, jobs, retry):
    src = cwd / "src"
    (src / "bench/lib").mkdir(parents=True, exist_ok=True)
    for f in (ROOT / "src/bench/lib").glob("*.clj"):
        shutil.copyfile(f, src / "bench/lib" / f.with_suffix(".cljc").name)
    expected = cwd / "expected.edn"
    _, lines = record(["clojure", "-M", HERE / "libraries.clj", expected], ROOT,
                      out / "manifest.log")
    ids = defaultdict(list)
    for line in lines.splitlines():
        if re.fullmatch(r"[\w-]+/[\w-]+", line):
            ids[line.split("/")[0]].append(line)
    if set(ids) != {p.stem.replace("_", "-") for p in (src / "bench/lib").glob("*.cljc")}:
        raise ValueError("Library names disagree with benchmark sources")
    for runtime, argv in (("jvm", ["clojure", "-M:check"]), ("coil", [coil, "-M:jolt:check"])):
        _, text = record(argv, ROOT, out / f"{runtime}.log")
        passed = re.findall(r"(?m)^([\w-]+/[\w-]+)\s+ok$", text)
        if sorted(passed) != sorted(i for group in ids.values() for i in group):
            raise ValueError(f"Incomplete {runtime} reference check")

    native_libraries(cwd, out, native, cp, ids, jobs, retry)


def native_libraries(cwd, out, native, cp, ids, jobs, retry):
    src = cwd / "src"
    expected = cwd / "expected.edn"

    def check_lib(lib, suffix=""):
        work = cwd / ("libraries" + suffix) / lib
        work.mkdir(parents=True, exist_ok=True)
        (work / "lib.txt").write_text(lib)
        shutil.copyfile(expected, work / "expected.edn")
        log = out / (lib + suffix + ".log")
        modules = [str(src), *cp]
        if suffix:
            modules.append(str(cwd / "clj-sources.jar"))
        cmd = [*native, "--module-path", os.pathsep.join(modules), "run",
               HERE / "check-library.jank"]
        code, text = record(cmd, work, log, timeout=240, check=False)
        statuses = {name: status for status, name in
                    re.findall(r"(?m)^(PASS|MISMATCH) ([\w-]+/[\w-]+) ", text)}
        if set(statuses) - set(ids[lib]):
            raise ValueError(f"Unexpected benchmark from {lib}")
        complete = not code and set(statuses) == set(ids[lib])
        reason = "" if complete else describe(code, text)
        if not complete and not reason.startswith(("The module", "The symbol", "TODO")):
            print(f"{lib}{suffix} {reason[:130]}", flush=True)
        result = {"loaded": "LOADED" in text.splitlines(), "reason": reason,
                  "cases": {i: statuses.get(i, "ERROR") for i in ids[lib]}}
        return lib, result

    # Each failed namespace load must have its own process. Populate the
    # precompiled-header cache once before starting simultaneous compilers.
    first = next(iter(ids))
    results = dict([check_lib(first)])
    with ThreadPoolExecutor(max_workers=jobs) as pool:
        results.update(pool.map(check_lib, list(ids)[1:]))
        if retry:
            expose_clj(cp, cwd / "clj-sources.jar")
            missing = [n for n, row in results.items() if row["reason"].startswith("The module")]
            for lib, result in pool.map(lambda n: check_lib(n, "-exposed"), missing):
                results[lib]["retry"] = result
    (out / "libraries.json").write_text(json.dumps(results, indent=2) + "\n")
    counts = Counter(v for row in results.values() for v in row["cases"].values())
    print(f"CLJN loaded {sum(row['loaded'] for row in results.values())}/{len(ids)} libraries",
          dict(counts), flush=True)
    if not any(row["loaded"] for row in results.values()):
        raise RuntimeError("No library loaded. Check the toolchain and module paths.")


# Single-threaded kernels with one size argument and a scalar result. Include
# the failures in the inventory, even if a particular compiler can't load them.
PROBES = (*KERNELS, "loop-recur", "vecops", "apply-rest", "sorted-build",
          "transducers", "transients", "literals", "string-scan", "coll-dispatch",
          "metadata", "int-map-build", "transient-edits", "string-hash")


def probes(cwd, out, native, coil, jvm, bench, jobs):
    raw = re.search(r'^BENCHES="(.*)"$', (bench / "run.sh").read_text(), re.M)[1]
    sizes = {name: int(size) for name, size in (s.split(":") for s in raw.split())}
    src = cwd / "src"
    for name in PROBES:
        kernel(bench, src, name)

    def probe(name):
        script = cwd / (name + ".cljc")
        script.write_text(f"(require '{name})\n(println \"VALUE\" ({name}/run {sizes[name]}))\n")
        commands = [("jvm", [*jvm, script]), ("coil", [coil, script]),
                    ("cljn", [*native, "--module-path", src, "run", script])]
        values = {"size": sizes[name]}
        for rt, cmd in commands:
            status, text = record(cmd, cwd, out / f"{name}-{rt}.log", timeout=240, check=False)
            match = re.search(r"(?m)^VALUE (-?\d+)$", text)
            if status or not match:
                if rt != "cljn":
                    raise ValueError(f"{rt} failed {name}: {describe(status, text)}")
                values["error"] = describe(status, text)
            else:
                values[rt] = int(match[1])
        if values["jvm"] != values["coil"]:
            raise ValueError(f"Coil/JVM mismatch in {name}: {values}")
        print(name, values, flush=True)
        return name, values

    with ThreadPoolExecutor(max_workers=jobs) as pool:
        results = dict(pool.map(probe, PROBES))
    (out / "probes.json").write_text(json.dumps(results, indent=2) + "\n")
