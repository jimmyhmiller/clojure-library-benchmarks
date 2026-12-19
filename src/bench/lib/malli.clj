(ns bench.lib.malli
  (:require [bench.core :refer [defbench]] [bench.data :as data] [malli.core :as m] [malli.error :as me] [malli.transform :as mt]))

(def Order
  [:map
   [:order/id :int]
   [:order/customer [:map [:id :int] [:name :string] [:city :string]]]
   [:order/status [:enum :open :paid :shipped]]
   [:order/tags [:set :keyword]]
   [:order/lines [:vector [:map [:line :int] [:sku [:re #"SKU-\d+"]] [:price number?] [:quantity pos-int?]]]]])

(defbench validate "Validate 100 orders"
  (let [valid? (m/validator [:vector Order])] #(valid? data/orders)))

(defbench explain-errors "Describe what is wrong with an order"
  (let [explain (m/explainer Order) bad (assoc (first data/orders) :order/id "x" :order/status :lost)]
    #(me/humanize (explain bad))))

(defbench decode "Turn strings into the types of a schema, 100 times"
  (let [decode (m/decoder [:map [:id :int] [:kind :keyword] [:ok :boolean]] mt/string-transformer)
        xs (mapv (fn [i] {:id (str i) :kind "a" :ok "true"}) (range 100))]
    #(peek (mapv decode xs))))
