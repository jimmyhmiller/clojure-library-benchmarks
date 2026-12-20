(ns bench.orders
  (:require [clojure.data.json :as json]))

;; The runner checks the output against all the fields of the input, outside
;; the process. Verify every repetition here without retaining old documents.
(defn -main [& args]
  (let [n (read-string (slurp "repetitions.edn"))
        text (slurp "orders.json")
        ;; Preserve qualified JSON field names such as "order/id". The
        ;; default writer takes the local name of a keyword.
        convert #(json/write-str (json/read-str text))
        first-result (convert)]
    (loop [i 1]
      (when (< i n)
        (when-not (= first-result (convert))
          (throw (ex-info "Inconsistent JSON" {:iteration i})))
        (recur (inc i))))
    (spit "roundtrip.json" first-result)
    (println "PASS" n)))
