(ns bench.interop
  (:require [bench.measure :as measure])
  #?(:jolt (:require [jolt.ffi :as ffi])
     :default (:include "steps.h")))

;; Both bindings call the same separately linked C code. The dependency on
;; the previous result prevents hoisting calls out of the loop.
#?(:jolt
   (do
     (ffi/load-library "./libsteps.dylib")
     (ffi/defcfn step-one "step_one" [:long] :long)
     (ffi/defcfn step-eight "step_eight"
       [:long :long :long :long :long :long :long :long] :long)
     (ffi/defcfn step-batch "step_batch" [:long :long] :long)))

(defn one [seed n]
  (loop [i 0 x seed]
    (if (< i n)
      (recur (inc i) (#?(:jolt step-one :default cpp/step_one) x))
      x)))

(defn eight [seed n]
  (loop [i 0 x seed]
    (if (< i n)
      (recur (inc i) (#?(:jolt step-eight :default cpp/step_eight)
                      x 1664525 1013904203 2 3 4 5 6))
      x)))

(defn batched [seed n]
  (loop [i 0 x seed]
    (if (< i n)
      (recur (+ i 1024) (#?(:jolt step-batch :default cpp/step_batch) x 1024))
      x)))

(defn -main [& args]
  ;; Each variant calculates the same 65,536 transitions. The last one
  ;; makes only 64 foreign calls.
  (measure/run {"ffi/one"   [4274847786 #(one 42 65536)]
                "ffi/eight" [4274847786 #(eight 42 65536)]
                "ffi/batch" [4274847786 #(batched 42 65536)]}))
