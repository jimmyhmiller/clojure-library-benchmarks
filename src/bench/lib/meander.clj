(ns bench.lib.meander
  (:require [bench.core :refer [defbench]] [bench.data :as data] [meander.epsilon :as m]))

(defn- simplify [x]
  (m/match x
    (+ 0 ?x) (simplify ?x)
    (+ ?x 0) (simplify ?x)
    (* 1 ?x) (simplify ?x)
    (* ?x 1) (simplify ?x)
    (* 0 _) 0
    (?op ?a ?b) (list ?op (simplify ?a) (simplify ?b))
    ?x ?x))

(defbench match "Simplify an expression by its patterns"
  #(simplify '(+ (* 1 (+ a 0)) (* (+ 0 b) (+ (* 1 c) (* 0 d))))))

(defbench search "Find each line with its customer in 100 orders"
  #(let [found (m/search data/orders
                 (m/scan {:order/customer {:name ?name} :order/lines (m/scan {:quantity 9 :sku ?sku})})
                 [?name ?sku])]
     [(count found) (first found)]))
