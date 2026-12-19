(ns bench.lib.edamame
  (:require [bench.core :refer [defbench]] [bench.data :as data] [edamame.core :as e]))

(defbench parse "Parse 25 functions, with the location of each form"
  #(let [forms (e/parse-string-all data/source-code {:all true})]
     [(count forms) (second (peek (vec forms))) (:row (meta (peek (vec forms))))]))
