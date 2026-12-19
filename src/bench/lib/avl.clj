(ns bench.lib.avl
  (:require [bench.core :refer [defbench]] [bench.data :as data] [clojure.data.avl :as avl]))

(def items (distinct (data/numbers 1000 100000)))

(defbench build "Sort 1000 numbers into a set"
  #(let [s (into (avl/sorted-set) items)] [(count s) (first s)]))

(defbench ranks "Look up 200 items by rank, and the nearest to 200 numbers"
  (let [s (into (avl/sorted-set) items)]
    #(loop [i 0 sum 0] (if (< i 200) (recur (inc i) (+ sum (nth s i) (or (avl/nearest s <= (* i 500)) 0))) sum))))
