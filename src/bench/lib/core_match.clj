(ns bench.lib.core-match
  (:require [bench.core :refer [defbench]] [clojure.core.match :refer [match]]))

(defn- area [shape]
  (match shape
    {:type :circle :r r} (* 3 r r)
    {:type :square :side s} (* s s)
    {:type :rect :size [w h]} (* w h)
    [:scaled n inner] (* n (area inner))
    [:group & more] (reduce + (map area more))
    :else 0))

(def shapes
  (vec (for [i (range 100)]
         (case (int (rem i 5))
           0 {:type :circle :r i} 1 {:type :square :side i} 2 {:type :rect :size [i 2]}
           3 [:scaled 2 {:type :square :side i}] 4 [:group {:type :circle :r 1} {:type :rect :size [i i]} :none]))))

(defbench shapes-area "Match 100 maps and vectors"
  #(reduce + (map area shapes)))
