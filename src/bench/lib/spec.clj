(ns bench.lib.spec
  (:require [bench.core :refer [defbench]] [bench.data :as data] [clojure.spec.alpha :as s]))

(s/def ::id int?) (s/def ::name string?) (s/def ::city string?)
(s/def ::line nat-int?) (s/def ::sku string?) (s/def ::price number?) (s/def ::quantity pos-int?)
(s/def :order/id int?)
(s/def :order/customer (s/keys :req-un [::id ::name ::city]))
(s/def :order/status #{:open :paid :shipped})
(s/def :order/tags (s/coll-of keyword? :kind set?))
(s/def :order/lines (s/coll-of (s/keys :req-un [::line ::sku ::price ::quantity]) :kind vector?))
(s/def ::order (s/keys :req [:order/id :order/customer :order/status :order/tags :order/lines]))
(s/def ::args (s/cat :name symbol? :doc (s/? string?) :pairs (s/* (s/cat :k keyword? :v any?))))

(defbench valid "Check 100 orders"
  #(every? (fn [o] (s/valid? ::order o)) data/orders))

(defbench conform "Conform a sequence to a regular expression"
  #(s/conform ::args '[thing "About it" :a 1 :b 2 :c [3]]))

(defbench explain "Describe what is wrong with an order"
  (let [bad (assoc (first data/orders) :order/id "x" :order/status :lost)]
    #(mapv (juxt :path :val) (sort-by (comp pr-str :path) (::s/problems (s/explain-data ::order bad))))))
