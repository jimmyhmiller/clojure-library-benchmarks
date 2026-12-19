(ns bench.lib.tools-reader
  (:require [bench.core :refer [defbench]] [bench.data :as data]
            [clojure.tools.reader :as reader] [clojure.tools.reader.edn :as edn]
            [clojure.tools.reader.reader-types :as types]))

(defbench read-code "Read 25 functions"
  #(let [r (types/string-push-back-reader data/source-code)]
     (loop [n 0 x nil]
       (let [form (reader/read {:eof ::end} r)]
         (if (= form ::end) [n (second x)] (recur (inc n) form))))))

(defbench read-edn "Read 100 nested orders from EDN"
  (let [text (pr-str data/orders)]
    (assert (= data/orders (edn/read-string text)))
    #(data/summary (edn/read-string text))))
