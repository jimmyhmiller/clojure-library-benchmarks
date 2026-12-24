# Clojure library benchmarks

Simple benchmarks for 54 popular Clojure libraries. Each one does a small piece
of the work that people use the library for: parsing JSON, matching a route,
validating a map, querying a database. They measure implementations of Clojure,
and versions of the libraries, on code that real programs run.

They are not a contest between the libraries. `cheshire/parse` and
`data-json/read` do the same work, but `hiccup` and `selmer` do not render the
same page.

## Run

You need Java and the [Clojure CLI](https://clojure.org/guides/install_clojure).

```sh
clojure -M:bench                          # everything, about 8 minutes
clojure -M:bench medley datascript        # some libraries
clojure -M:bench datascript/query         # one benchmark
clojure -M:bench --list                   # what each benchmark does
clojure -M:check                          # run each once and only check its result
```

`--warm` and `--secs` set the seconds to warm up and to measure each benchmark
(both 2 by default). The times printed are for one call: the median, the
minimum and the 90th percentile of the samples.

To compare two runs:

```sh
clojure -M:bench --out results/before.edn
clojure -M:bench --out results/after.edn
clojure -M:compare results/before.edn results/after.edn
```

Run them on a quiet machine, and run twice before you believe a small
difference.

On Jolt, the `:jolt` alias adds the JDK classes that some of the libraries need:

```sh
jolt -M:jolt:bench
jolt -M:jolt:check
```

On [Spool](../spool), the `:spool` alias does the same. It expects the checkout
in `../spool`:

```sh
../spool/build/spool -M:spool:bench
../spool/build/spool -M:spool:check
```

## Compare Coil and ClojureNative

[Open the HTML comparison](reports/coil-vs-clojurenative.html) or
[reproduce it locally](cljn/README.md). The runner checks these libraries on
ClojureNative (formerly Jank), compares matching workloads with Coil and JVM
Clojure, and measures native builds, startup, peak memory, executable sizes
and C calls. It generates a self-contained HTML report.

## Libraries

| Area | Libraries |
|---|---|
| Data formats | cheshire, data.json, data.csv, clojure-msgpack, bencode |
| Web | ring-codec, ring-core, hiccup, selmer, clout, compojure, reitit, bidi, garden, markdown-clj, lambdaisland/uri, enlive, honeysql |
| Parsing and running code | instaparse, tools.reader, edamame, rewrite-clj, cljfmt, sci |
| Validation and testing | schema, malli, spec, spec-tools, expound, test.check |
| Collections and data transformation | medley, meander, core.match, plumbing, xforms, ordered, priority-map, core.cache, core.memoize, math.combinatorics, editscript |
| Text | camel-snake-kebab, cuerdas, inflections, clj-fuzzy |
| Graphs, logic and databases | dependency, loom, datascript, core.logic |
| Concurrency and systems | core.async, integrant, component, aero, tools.cli |

Every library here also runs on [Jolt](https://github.com/jolt-lang/jolt), a
Clojure without a JVM. That is the rule for what belongs. Most of the
libraries that Jolt cannot run need Java classes of their own or the insides of
the JVM's Clojure; others, in plain Clojure, take their place. So nippy, fipp, specter, manifold,
data.avl, data.finger-tree, core.rrb-vector, deep-diff2, odoyle-rules, clara-rules,
asami, zprint and slingshot are not here. DataScript is at 0.17.1, the last
release whose index is written in Clojure, and SCI at 0.13.53, the one Jolt is
tested with.

The choice started from the
[download counts of Clojars](https://repo.clojars.org/stats/all.edn). Also
left out are libraries that mostly talk to a network, a database or a build
tool, and those only for ClojureScript. Contrib libraries, which are on Maven Central and
have no counts there, and a few smaller libraries were added for the kinds of
work that the rest did not cover.

## How it works

- `src/bench/lib/NAME.clj` has the benchmarks of one library, and
  `src/bench/libraries.clj` lists them all.
- `src/bench/core.cljc` does the timing. It uses `System/nanoTime` on the JVM,
  Jolt and Coil, and the native runtime clock on ClojureNative.
- `src/bench/data.clj` makes the input from fixed seeds, so it is always the same.
- `expected.edn` has the result of each benchmark. Every call is compared with
  it, also while measuring, so a fast but wrong answer fails. The comparison is
  part of the time; results are kept small for that reason.
- Each library loads on its own. One that does not load or fails does not stop
  the others, and the exit code is 1 if any failed.

To add one, put a `defbench` in the library's namespace:

```clojure
(defbench index-by "Index 500 people"
  (let [people data/people]                 ; runs once, not timed
    #(count (m/index-by :id people))))      ; timed
```

Then run `clojure -M:bench --update`, and read the new lines of `expected.edn`
before you commit them.

Known limits: all benchmarks share one process, so earlier ones affect how later
ones are compiled. Run a benchmark by itself if that matters. There are no
benchmarks of startup time, memory or many threads.
