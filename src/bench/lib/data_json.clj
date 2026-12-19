(ns bench.lib.data-json
  (:require [bench.core :refer [defbench checksum]] [bench.data :as data] [clojure.data.json :as json]))

(defbench write "Write 100 nested orders as JSON"
  #(checksum (json/write-str data/document)))

(defbench read "Read 100 nested orders with keyword keys"
  (let [text (json/write-str data/document)]
    #(data/summary (json/read-str text :key-fn keyword))))
