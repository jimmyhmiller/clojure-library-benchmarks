(ns bench.lib.ordered
  (:require [bench.core :refer [defbench]] [flatland.ordered.map :refer [ordered-map]] [flatland.ordered.set :refer [ordered-set]]))

(defbench map-build "Build a map of 500 and remove every third key"
  #(let [m (into (ordered-map) (map (fn [i] [(- 500 i) i])) (range 500))
         m (reduce dissoc m (range 0 500 3))]
     [(count m) (first m) (last (keys m)) (m 100)]))

(defbench set-build "Add 1000 items, half of them twice"
  #(let [s (into (ordered-set) (map (fn [i] (rem (* i 7) 500))) (range 1000))] [(count s) (vec (take 5 s))]))
