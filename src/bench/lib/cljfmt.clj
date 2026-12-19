(ns bench.lib.cljfmt
  (:require [bench.core :refer [defbench checksum]] [bench.data :as data] [cljfmt.core :as cljfmt] [clojure.string :as str]))

(defbench reformat "Indent 25 functions that have lost their indentation"
  (let [flat (str/replace data/source-code #"(?m)^ +" "")]
    #(checksum (cljfmt/reformat-string flat))))
