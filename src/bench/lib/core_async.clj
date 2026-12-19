(ns bench.lib.core-async
  (:require [bench.core :refer [defbench]] [clojure.core.async :as a]))

(defbench ping-pong "1000 messages each way between two go blocks"
  #(let [ping (a/chan) pong (a/chan)]
     (a/go-loop [] (if-some [x (a/<! ping)] (do (a/>! pong (inc x)) (recur)) (a/close! pong)))
     (a/<!! (a/go-loop [i 0 sum 0]
              (if (< i 1000) (do (a/>! ping i) (recur (inc i) (+ sum (a/<! pong)))) (do (a/close! ping) sum))))))

(defbench pipeline "1000 items through a buffered channel and a transducer"
  #(let [c (a/chan 32 (comp (filter odd?) (map inc)))]
     (a/onto-chan! c (range 1000))
     (a/<!! (a/reduce + 0 c))))

(defbench fan-in "Merge 10 channels of 100 items"
  #(a/<!! (a/reduce + 0 (a/merge (mapv (fn [k] (a/to-chan! (range k (+ k 100)))) (range 10))))))
