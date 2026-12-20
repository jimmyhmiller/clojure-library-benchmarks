(ns bench.common
  (:require [bench.measure :as measure]
            [fib-naive :as fib]
            [primes :as primes]
            [tak :as tak]
            [mandelbrot :as mandelbrot]
            [collections :as collections]
            [seqs :as seqs]
            [atom-ops :as atom-ops]
            [transient-builds :as transient-builds]
            [sorted-set-build :as sorted-set-build]))

(defn -main [& args]
  (measure/run
    {"cljn/fib"             [832040 #(fib/fib fib/N)]
     "cljn/primes"          [3581 #(nth (primes/sieve (iterate inc 2)) primes/N)]
     "tak"                  [9 #(tak/run 24)]
     "mandelbrot"           [3288753 #(mandelbrot/run 200)]
     "collections"          [9077500 #(collections/run 30000)]
     "seqs"                 [30158715 #(seqs/run 20000)]
     "atom-ops"             [1100301000 #(atom-ops/run 200000)]
     "transient-builds"     [786432 #(transient-builds/run 32768)]
     "sorted-set-build"     [137501 #(sorted-set-build/run 50000)]}))
