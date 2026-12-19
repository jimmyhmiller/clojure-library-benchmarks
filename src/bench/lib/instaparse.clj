(ns bench.lib.instaparse
  (:require [bench.core :refer [defbench]] [instaparse.core :as insta]))

(def grammar
  "<expr> = add
   <add> = mul | plus | minus
   plus = add <'+'> mul
   minus = add <'-'> mul
   <mul> = term | times | div
   times = mul <'*'> term
   div = mul <'/'> term
   <term> = number | <'('> add <')'>
   number = #'[0-9]+'")

(def text (apply str (interpose "+" (repeat 10 "(1+2)*3-40/(5-1)"))))

(defbench parse "Parse and evaluate an expression of 170 characters"
  (let [parser (insta/parser grammar)]
    #(insta/transform {:number parse-long :plus + :minus - :times * :div /} (parser text))))

(defbench create "Build the parser from its grammar"
  #(count (keys (:grammar (insta/parser grammar)))))
