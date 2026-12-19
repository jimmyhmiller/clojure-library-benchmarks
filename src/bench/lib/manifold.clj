(ns bench.lib.manifold
  (:require [bench.core :refer [defbench]] [manifold.deferred :as d] [manifold.stream :as s]))

(defbench chain "100 chains of 4 steps, then wait for all"
  #(reduce + @(apply d/zip (map (fn [i] (d/chain (d/success-deferred i) inc (fn [x] (* x 2)) dec)) (range 100)))))

(defbench stream "500 items through a stream"
  #(let [out (s/stream 500)]
     (dotimes [i 500] (s/put! out i))
     (s/close! out)
     (reduce + (s/stream->seq (s/map inc out)))))
