(ns bench.lib.test-check
  (:require [bench.core :refer [defbench]] [clojure.test.check :as tc]
            [clojure.test.check.generators :as gen] [clojure.test.check.properties :as prop]))

(defbench passing "100 trials of a property that holds"
  (let [p (prop/for-all [v (gen/vector gen/small-integer)] (= (sort v) (sort (reverse v))))]
    #(select-keys (tc/quick-check 100 p :seed 42) [:pass? :num-tests])))

(defbench shrinking "Find and shrink a counterexample"
  (let [p (prop/for-all [v (gen/vector gen/small-integer)] (not-any? (fn [x] (> x 10)) v))]
    #(get-in (tc/quick-check 200 p :seed 42) [:shrunk :smallest])))
