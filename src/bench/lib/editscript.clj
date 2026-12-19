(ns bench.lib.editscript
  (:require [bench.core :refer [defbench]] [bench.data :as data] [editscript.core :as e]))

(def before (vec (take 20 data/orders)))
(def after
  (-> before (assoc-in [3 :order/status] :lost) (update 7 dissoc :order/tags)
      (assoc-in [11 :order/lines 0 :quantity] 99) (conj (data/orders 30))))

(defbench diff "Find the changes between two versions of 20 orders"
  #(count (e/get-edits (e/diff before after {:algo :quick}))))

(defbench patch "Apply those changes"
  (let [edits (e/diff before after {:algo :quick})]
    (assert (= after (e/patch before edits)))
    #(let [x (e/patch before edits)] [(count x) (get-in x [11 :order/lines 0 :quantity])])))
