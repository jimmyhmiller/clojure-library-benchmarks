(ns bench.lib.cheshire
  (:require [bench.core :refer [defbench checksum]] [bench.data :as data] [cheshire.core :as json]))

(defbench generate "Write 100 nested orders as JSON"
  #(checksum (json/generate-string data/document)))

(defbench parse "Read 100 nested orders with keyword keys"
  (let [text (json/generate-string data/document)]
    #(data/summary (json/parse-string text true))))
