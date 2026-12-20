(ns bench.scale
  (:require [bench.measure :as measure]
            [sorted-set-build :as sorted-set-build]))

;; Repeat the most divergent kernel at smaller input sizes. For n divisible
;; by 4 and coprime to 7919 the four sets have n, n, n/4 and n/2 elements.
(defn -main [& args]
  (measure/run
    {"sorted/1000"  [2751  #(sorted-set-build/run 1000)]
     "sorted/5000"  [13751 #(sorted-set-build/run 5000)]
     "sorted/10000" [27501 #(sorted-set-build/run 10000)]}))
