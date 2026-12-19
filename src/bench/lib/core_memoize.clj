(ns bench.lib.core-memoize
  (:require [bench.core :refer [defbench]] [bench.data :as data] [clojure.core.memoize :as memo]))

(def asked (data/numbers 1000 150))

(defbench lru "1000 calls of a function that remembers 100 results"
  #(let [calls (atom 0) f (memo/lru (fn [x] (swap! calls inc) (* x x)) {} :lru/threshold 100)]
     [(reduce + (map f asked)) @calls]))
