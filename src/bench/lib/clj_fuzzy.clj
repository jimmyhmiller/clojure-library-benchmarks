(ns bench.lib.clj-fuzzy
  (:require [bench.core :refer [defbench]] [bench.data :as data] [clj-fuzzy.metrics :as fuzzy]))

(defbench levenshtein "The nearest of 30 words to 5 misspelled ones"
  #(mapv (fn [w] (first (sort-by (juxt (partial fuzzy/levenshtein w) identity) data/words))) ["ambre" "fjrod" "medow" "quarts" "wilow"]))
