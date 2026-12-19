(ns bench.lib.fipp
  (:require [bench.core :refer [defbench checksum]] [bench.data :as data] [fipp.edn :as fipp]))

(defbench pprint "Print 20 nested orders"
  (let [x (vec (take 20 data/document))] #(checksum (with-out-str (fipp/pprint x)))))
