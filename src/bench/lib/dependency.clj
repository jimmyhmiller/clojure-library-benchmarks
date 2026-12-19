(ns bench.lib.dependency
  (:require [bench.core :refer [defbench]] [bench.data :as data] [com.stuartsierra.dependency :as dep]))

(defn- build [edges] (reduce (fn [g [a b]] (dep/depend g b a)) (dep/graph) edges))

(defbench build-graph "Build a graph of 300 edges, checking for cycles"
  (let [edges (vec (take 300 data/edges))] #(count (dep/nodes (build edges)))))

(defbench topo-sort "Sort a graph of 300 edges"
  (let [edges (vec (take 300 data/edges)) g (build edges)]
    #(let [at (zipmap (dep/topo-sort g) (range))] [(count at) (every? (fn [[a b]] (< (at a) (at b))) edges)])))
