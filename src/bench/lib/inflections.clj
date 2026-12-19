(ns bench.lib.inflections
  (:require [bench.core :refer [defbench]] [inflections.core :as inflections]))

(defbench plural "Make 8 words plural, and singular again"
  #(let [xs (mapv inflections/plural ["person" "city" "box" "mouse" "order" "bus" "sheep" "leaf"])]
     [xs (mapv inflections/singular xs)]))
