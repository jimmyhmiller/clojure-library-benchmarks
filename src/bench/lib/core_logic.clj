(ns bench.lib.core-logic
  (:refer-clojure :exclude [==])
  (:require [bench.core :refer [defbench]] [clojure.core.logic :as l] [clojure.core.logic.fd :as fd]))

(defbench append "All 41 ways to split a list of 40"
  #(count (l/run* [q] (l/fresh [a b] (l/appendo a b (range 40)) (l/== q [a b])))))

(defbench money "SEND + MORE = MONEY, over finite domains"
  #(first
    (l/run 1 [q]
      (l/fresh [s e n d m o r y]
        (l/== q [s e n d m o r y])
        (fd/in s m (fd/interval 1 9))
        (fd/in e n d o r y (fd/interval 0 9))
        (fd/distinct q)
        (fd/eq (= (+ (* 1000 s) (* 100 e) (* 10 n) d (* 1000 m) (* 100 o) (* 10 r) e)
                  (+ (* 10000 m) (* 1000 o) (* 100 n) (* 10 e) y)))))))
