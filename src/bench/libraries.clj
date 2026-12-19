(ns bench.libraries
  "All libraries, by area. Each has a namespace bench.lib.NAME.")

(def areas
  [["Data formats"
    '[cheshire data-json data-csv msgpack bencode]]
   ["Web"
    '[ring-codec ring-core hiccup selmer clout compojure reitit bidi garden markdown uri enlive honeysql]]
   ["Parsing and running code"
    '[instaparse tools-reader edamame rewrite-clj cljfmt sci]]
   ["Validation and testing"
    '[schema malli spec spec-tools expound test-check]]
   ["Collections and data transformation"
    '[medley meander core-match plumbing xforms ordered priority-map core-cache core-memoize
      combinatorics editscript]]
   ["Text"
    '[camel-snake-kebab cuerdas inflections clj-fuzzy]]
   ["Graphs, logic and databases"
    '[dependency loom datascript core-logic]]
   ["Concurrency and systems"
    '[core-async integrant component aero tools-cli]]])

(def all (vec (mapcat second areas)))

(defn load! [lib]
  (require (symbol (str "bench.lib." lib))))
