(ns bench.lib.specter
  (:require [bench.core :refer [defbench]] [bench.data :as data] [com.rpl.specter :as sp]))

(defbench select "Collect a value from each line of 100 orders"
  #(reduce + (sp/select [sp/ALL :order/lines sp/ALL :quantity] data/orders)))

(defbench transform "Change a value in each line of 100 orders"
  #(let [x (sp/transform [sp/ALL :order/lines sp/ALL :quantity even?] inc data/orders)]
     (reduce + (mapcat (fn [o] (map :quantity (:order/lines o))) x))))
