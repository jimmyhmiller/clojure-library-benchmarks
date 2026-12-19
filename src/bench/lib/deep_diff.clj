(ns bench.lib.deep-diff
  (:require [bench.core :refer [defbench]] [bench.data :as data] [lambdaisland.deep-diff2 :as ddiff]))

(defbench diff "Compare two versions of 20 orders"
  (let [a (vec (take 20 data/orders))
        b (-> a (assoc-in [3 :order/status] :lost) (update 7 dissoc :order/tags) (assoc-in [11 :order/lines 0 :quantity] 99) (conj (data/orders 30)))]
    #(let [d (ddiff/diff a b)] [(count d) (get-in (nth d 11) [:order/lines 0 :quantity :+])])))
