(ns bench.lib.plumbing
  (:require [bench.core :refer [defbench]] [plumbing.core :as p] [plumbing.graph :as graph]))

(def stats-graph
  {:n (p/fnk [xs] (count xs))
   :mean (p/fnk [xs n] (/ (reduce + xs) n))
   :mean-square (p/fnk [xs n] (/ (reduce + (map #(* % %) xs)) n))
   :variance (p/fnk [mean mean-square] (- mean-square (* mean mean)))})

(defbench graph "Run a compiled graph of 4 functions over 100 numbers"
  (let [stats (graph/compile stats-graph) xs (vec (range 1 101))]
    #(:variance (stats {:xs xs}))))

(defbench map-from-keys "Make a map of 500 keys and change its values"
  #(reduce + (vals (p/map-vals inc (p/map-from-keys (fn [x] (* x x)) (range 500))))))
