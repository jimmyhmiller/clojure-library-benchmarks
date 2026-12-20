(ns ray
  (:refer-clojure :exclude [rand rand-nth]))

;; The published ray tracer uses each runtime's unseeded rand and discards
;; the computed pixels. Replay the same sequence and retain every channel.
;; State and product are integral and below 2^53 in this generator.
(def state (atom 42.0))
(def pixels (atom []))

(defn rand []
  (/ (swap! state (fn [x] (rem (* 48271.0 x) 2147483647.0))) 2147483647.0))

(defn rand-nth [v] (nth v (int (* (rand) (count v)))))
(defn print+space [x] (swap! pixels conj x))
