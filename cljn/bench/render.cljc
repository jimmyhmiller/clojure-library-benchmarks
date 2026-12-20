(ns bench.render
  (:require [bench.measure :as measure] [ray :as ray]))

(defn -main [& args]
  ;; The reference holds all 100 × 56 × 3 channel values, in scan order.
  (let [expected (read-string (slurp "pixels.edn"))]
    (when-not (= 16800 (count expected))
      (throw (ex-info "Incomplete reference image" {})))
    (measure/run {"cljn/ray" [expected ray/render]})))
