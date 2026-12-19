(ns bench.lib.rewrite-clj
  (:require [bench.core :refer [defbench checksum]] [bench.data :as data]
            [rewrite-clj.node :as n] [rewrite-clj.parser :as p] [rewrite-clj.zip :as z]))

(defbench parse "Parse 25 functions, keeping spaces and comments"
  #(checksum (n/string (p/parse-string-all data/source-code))))

(defbench rename "Walk 25 functions and rename a symbol"
  #(checksum (z/root-string
              (z/prewalk (z/of-string data/source-code)
                         (fn [loc] (and (= :token (z/tag loc)) (= 'total (z/sexpr loc))))
                         (fn [loc] (z/replace loc 'the-sum))))))
