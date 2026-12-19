(ns bench.lib.plumbing
  (:require [bench.core :refer [defbench]] [bench.data :as data] [plumbing.core :as p]))

(defbench map-from-keys "Make a map of 500 keys and change its values"
  #(reduce + (vals (p/map-vals inc (p/map-from-keys (fn [x] (* x x)) (range 500))))))

(defbench grouped-map "Names of 500 people by city"
  #(into (sorted-map) (p/map-vals count (p/grouped-map :city :name data/people))))
