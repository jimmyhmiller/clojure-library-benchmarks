(ns bench.lib.priority-map
  (:require [bench.core :refer [defbench]] [bench.data :as data] [clojure.data.priority-map :refer [priority-map]]))

(defbench queue "Put 500 items in order of priority, then take them all"
  (let [ps (data/numbers 500 10000)]
    #(loop [q (into (priority-map) (map vector (range) ps)) last-p -1 n 0]
       (if-let [[_ p] (peek q)] (do (assert (<= last-p p)) (recur (pop q) (long p) (inc n))) [n last-p]))))
