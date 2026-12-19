(ns bench.lib.finger-tree
  (:require [bench.core :refer [defbench]] [clojure.data.finger-tree :as ft]))

(defbench deque "Add 300 items at both ends, then take them from the left"
  #(loop [t (reduce (fn [t i] (conj (ft/conjl t (- i)) i)) (ft/double-list) (range 300)) n 0 sum 0]
     (if (seq t) (recur (rest t) (inc n) (+ sum (* n (first t)))) [n sum])))

(defbench split "Split and join a counted list 50 times"
  (let [t (apply ft/counted-double-list (range 500))]
    #(loop [i 0 t t] (if (< i 50) (let [[l x r] (ft/ft-split-at t (* i 7))] (recur (inc i) (conj (ft/ft-concat r l) x))) [(count t) (first t)]))))
