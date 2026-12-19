(ns bench.libraries
  "All libraries, by area. Each has a namespace bench.lib.NAME.")

(def areas
  [["Data formats"
    '[cheshire data-json data-csv nippy]]
   ["Web"
    '[ring-codec ring-core hiccup selmer clout reitit bidi garden markdown uri enlive honeysql]]
   ["Parsing, printing and running code"
    '[instaparse tools-reader edamame rewrite-clj cljfmt fipp sci]]
   ["Validation and testing"
    '[schema malli spec test-check]]
   ["Collections and data transformation"
    '[medley specter meander core-match plumbing xforms ordered priority-map avl finger-tree
      rrb-vector core-cache combinatorics camel-snake-kebab deep-diff]]
   ["Graphs, logic and databases"
    '[dependency loom datascript core-logic odoyle-rules]]
   ["Concurrency and systems"
    '[core-async manifold integrant]]])

(def all (vec (mapcat second areas)))

(defn load! [lib]
  (require (symbol (str "bench.lib." lib))))
