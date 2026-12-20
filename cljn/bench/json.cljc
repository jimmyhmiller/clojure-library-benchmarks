(ns bench.json
  (:require [bench.measure :as measure]
            [bench.data :as data]
            [clojure.data.json :as json]))

(defn -main [& args]
  (let [text (slurp "orders.json")
        encoded (json/write-str data/document)
        decode #(json/read-str text :key-fn keyword)]
    ;; Check the entire document before starting the timer. Slash escaping
    ;; and map order vary, so compare the decoded trees across runtimes.
    (when-not (= data/document
                 (json/read-str text)
                 (json/read-str encoded)
                 (data/stringify (decode)))
      (throw (ex-info "JSON round trip failed" {})))
    (spit "encoded.json" encoded)
    (measure/run
      {"json/read"  [[100 "SKU-1455"] #(data/summary (decode))]
       "json/write" [encoded #(json/write-str data/document)]})))
