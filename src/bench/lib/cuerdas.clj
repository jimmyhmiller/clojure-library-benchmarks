(ns bench.lib.cuerdas
  (:require [bench.core :refer [defbench]] [bench.data :as data] [cuerdas.core :as str]))

(defbench transform "Change 20 sentences in 5 ways"
  (let [xs (mapv (fn [i] (data/sentence 6 i)) (range 20))]
    #(peek (mapv (juxt str/kebab str/camel str/capital str/slug (fn [s] (str/pad s {:length 50 :padding "."}))) xs))))
