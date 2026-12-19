(ns bench.lib.core-cache
  (:require [bench.core :refer [defbench]] [bench.data :as data] [clojure.core.cache :as cache] [clojure.core.cache.wrapped :as wrapped]))

(def asked (data/numbers 1000 150))

(defbench lru "1000 lookups through a least-recently-used cache of 100"
  #(let [misses (volatile! 0) c (wrapped/lru-cache-factory {} :threshold 100)]
     (doseq [k asked] (wrapped/lookup-or-miss c k (fn [k] (vswap! misses inc) (* k k))))
     [@misses (count @c)]))

(defbench fifo "1000 lookups through a first-in-first-out cache of 100"
  #(let [c (reduce (fn [c k] (cache/through (fn [k] (* k k)) c k)) (cache/fifo-cache-factory {} :threshold 100) asked)]
     (count c)))
