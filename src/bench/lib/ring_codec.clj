(ns bench.lib.ring-codec
  (:require [bench.core :refer [defbench checksum]] [bench.data :as data] [ring.util.codec :as codec]))

(def forms
  (mapv (fn [p] {"name" (:name p) "email" (:email p) "note" "50% off & free / été" "age" (str (:age p))}) (take 50 data/people)))

(defbench form-encode "Encode 50 forms"
  #(checksum (apply str (map codec/form-encode forms))))

(defbench form-decode "Decode 50 forms"
  (let [texts (mapv codec/form-encode forms)]
    (assert (= forms (mapv codec/form-decode texts)))
    #(peek (mapv codec/form-decode texts))))
