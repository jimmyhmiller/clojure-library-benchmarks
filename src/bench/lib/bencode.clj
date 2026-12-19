(ns bench.lib.bencode
  (:require [bench.core :refer [defbench]] [bench.data :as data] [bencode.core :as bencode])
  (:import [java.io ByteArrayInputStream ByteArrayOutputStream PushbackInputStream]))

(def messages
  (mapv (fn [p] {"op" "eval" "id" (str (:id p)) "line" (:age p) "code" (str "(hello \"" (:name p) "\")") "status" ["done" (:city p)]})
        (take 100 data/people)))

(defn- write-all ^bytes []
  (let [out (ByteArrayOutputStream.)]
    (doseq [m messages] (bencode/write-bencode out m))
    (.toByteArray out)))

(defbench write "Write 100 messages"
  #(alength (write-all)))

(defbench read "Read 100 messages"
  (let [b (write-all)]
    #(let [in (PushbackInputStream. (ByteArrayInputStream. b))]
       (loop [i 0 sum 0] (if (< i 100) (recur (inc i) (+ sum (long (get (bencode/read-bencode in) "line")))) sum)))))
