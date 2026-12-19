(ns bench.lib.combinatorics
  (:require [bench.core :refer [defbench]] [clojure.math.combinatorics :as combo]))

(defbench combinations "All 1820 ways to choose 4 of 16"
  #(reduce (fn [sum c] (+ sum (apply max c))) 0 (combo/combinations (range 16) 4)))

(defbench permutations "All 720 orders of 6 items"
  #(reduce (fn [sum p] (+ (rem (* sum 31) 1000003) (first p))) 0 (combo/permutations (range 6))))
