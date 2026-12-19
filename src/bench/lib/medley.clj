(ns bench.lib.medley
  (:require [bench.core :refer [defbench]] [bench.data :as data] [medley.core :as m]))

(defbench index-by "Index 500 people"
  #(let [x (m/index-by :id data/people)] [(count x) (:name (x 42))]))

(defbench map-vals "Change the values of a map of 500"
  (let [x (m/index-by :id data/people)] #(reduce + (vals (m/map-vals :age x)))))

(defbench deep-merge "Merge 100 nested maps"
  (let [xs (mapv (fn [i] {:a {:b {(rem i 10) i} :c i} (rem i 7) {:d i}}) (range 100))]
    #(get-in (apply m/deep-merge xs) [:a :b])))

(defbench distinct-by "Keep one person of each city"
  #(mapv :id (m/distinct-by :city data/people)))
