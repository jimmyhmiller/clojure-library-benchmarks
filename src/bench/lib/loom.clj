(ns bench.lib.loom
  (:require [bench.core :refer [defbench]] [bench.data :as data] [loom.alg :as alg] [loom.graph :as graph]))

(def weighted-edges (map (fn [[a b]] [a b (inc (rem (* a b) 13))]) data/edges))
(def directed (apply graph/weighted-digraph weighted-edges))
(def undirected (apply graph/weighted-graph weighted-edges))

(defbench build "Build a directed graph of 1200 edges"
  #(count (graph/nodes (apply graph/digraph data/edges))))

(defbench dijkstra "Shortest paths from one node to the other 299"
  #(let [distances (mapcat vals (vals (alg/dijkstra-span undirected 0)))] [(count distances) (reduce + distances)]))

(defbench topsort "Sort a graph of 300 nodes"
  #(let [at (zipmap (alg/topsort directed) (range))] (every? (fn [[a b]] (< (at a) (at b))) data/edges)))
