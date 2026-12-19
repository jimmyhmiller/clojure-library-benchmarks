(ns bench.lib.msgpack
  (:require [bench.core :refer [defbench]] [bench.data :as data] [msgpack.core :as msgpack]))

(defbench pack "Serialize 100 nested orders"
  #(alength ^bytes (msgpack/pack data/document)))

(defbench unpack "Read 100 nested orders back"
  (let [b (msgpack/pack data/document)]
    (assert (= data/document (msgpack/unpack b)))
    #(let [x (msgpack/unpack b)] [(count x) (get (last (get (last x) "order/lines")) "sku")])))
