(ns bench.lib.xforms
  (:require [bench.core :refer [defbench]] [bench.data :as data] [net.cgrand.xforms :as x]))

(defbench by-key "Sum the ages of 500 people by city"
  #(into (sorted-map) (x/by-key :city :age (x/reduce +)) data/people))

(defbench window "A moving sum over 1000 numbers"
  (let [xs (data/numbers 1000 100)] #(transduce (x/window 10 + -) + 0 xs)))
