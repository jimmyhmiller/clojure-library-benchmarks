(ns bench.lib.spec-tools
  (:require [bench.core :refer [defbench]] [clojure.spec.alpha :as s] [spec-tools.core :as st]))

(s/def ::id int?) (s/def ::active boolean?) (s/def ::kind keyword?)
(s/def ::item (s/keys :req-un [::id ::active ::kind]))

(defbench coerce "Turn strings into the types of a spec, 20 times"
  #(last (mapv (fn [i] (st/coerce ::item {:id (str i) :active "true" :kind "a"} st/string-transformer)) (range 20))))
