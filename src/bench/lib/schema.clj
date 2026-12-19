(ns bench.lib.schema
  (:require [bench.core :refer [defbench]] [bench.data :as data] [schema.core :as s]))

(def Order
  {:order/id s/Int
   :order/customer {:id s/Int :name s/Str :city s/Str}
   :order/status (s/enum :open :paid :shipped)
   :order/tags #{s/Keyword}
   :order/lines [{:line s/Int :sku s/Str :price s/Num :quantity (s/pred pos?)}]})

(defbench check "Check 100 valid orders"
  (let [check (s/checker [Order])] #(check data/orders)))

(defbench explain-errors "Describe what is wrong with an order"
  (let [check (s/checker Order) bad (assoc (first data/orders) :order/id "x" :order/status :lost)]
    #(pr-str (into (sorted-map) (check bad)))))
