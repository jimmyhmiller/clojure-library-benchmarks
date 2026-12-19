(ns bench.lib.expound
  (:require [bench.core :refer [defbench checksum]] [clojure.spec.alpha :as s] [expound.alpha :as expound]))

(s/def ::name string?) (s/def ::age pos-int?) (s/def ::role #{:admin :guest})
(s/def ::user (s/keys :req-un [::name ::age ::role]))

(defbench explain "Explain 3 problems in a nested value"
  #(checksum (expound/expound-str (s/coll-of ::user) [{:name "a" :age 3 :role :admin} {:name :b :age 0 :role :boss}] {:print-specs? false :theme :none})))
