(ns bench.lib.sci
  (:require [bench.core :refer [defbench]] [sci.core :as sci]))

(defbench fib "Interpret (fib 15)"
  #(sci/eval-string "(defn fib [n] (if (< n 2) n (+ (fib (- n 1)) (fib (- n 2))))) (fib 15)"))

(defbench collections "Interpret a small program over maps and sequences"
  #(sci/eval-string
    "(let [people (for [i (range 200)] {:id i :group (mod i 7) :score (* i 3)})]
       (->> people (filter (comp odd? :id)) (group-by :group)
            (map (fn [[g xs]] [g (reduce + (map :score xs))])) (into (sorted-map))))"))
