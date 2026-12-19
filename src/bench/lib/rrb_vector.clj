(ns bench.lib.rrb-vector
  (:require [bench.core :refer [defbench]] [clojure.core.rrb-vector :as rrb]))

(defbench slices "Cut a vector of 10000 and join the parts, 50 times"
  (let [v (rrb/vec (range 10000))]
    #(loop [i 0 v v]
       (if (< i 50)
         (let [k (+ 100 (* i 137))] (recur (inc i) (rrb/catvec (rrb/subvec v k) (rrb/subvec v 0 k))))
         [(count v) (nth v 0) (nth v 5000)]))))
