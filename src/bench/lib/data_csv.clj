(ns bench.lib.data-csv
  (:require [bench.core :refer [defbench checksum]] [bench.data :as data] [clojure.data.csv :as csv])
  (:import [java.io StringWriter]))

(def rows
  (mapv (fn [p] [(str (:id p)) (:name p) (:email p) (str "lives in \"" (:city p) "\", now") (str (:age p))]) data/people))

(defn- text [] (let [w (StringWriter.)] (csv/write-csv w rows) (str w)))

(defbench write "Write 500 rows, one column of which needs quotes"
  #(checksum (text)))

(defbench read "Read 500 rows"
  (let [s (text)] #(let [x (vec (csv/read-csv s))] [(count x) (peek x)])))
