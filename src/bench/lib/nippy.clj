(ns bench.lib.nippy
  (:require [bench.core :refer [defbench]] [bench.data :as data] [taoensso.nippy :as nippy]))

(defbench freeze "Serialize 100 nested orders, without compression"
  #(alength ^bytes (nippy/freeze data/orders {:compressor nil})))

(defbench thaw "Read 100 nested orders back"
  (let [b (nippy/freeze data/orders {:compressor nil})]
    (assert (= data/orders (nippy/thaw b)))
    #(data/summary (nippy/thaw b))))
