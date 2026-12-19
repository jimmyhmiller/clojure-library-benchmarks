(ns bench.compare
  "Compares files written with --out."
  (:require [bench.main :refer [format-ns]]
            [clojure.edn :as edn]
            [clojure.string :as str]))

(defn- cell [s n] (str (apply str (repeat (- n (count s)) " ")) s))

(defn -main [& files]
  (if (< (count files) 2)
    (println "Usage: clojure -M:compare BASE.edn OTHER.edn ...\n\nShows median times, and how many times faster than BASE each other file is.")
    (let [runs (mapv #(into {} (map (juxt :id :ns)) (edn/read-string (slurp %))) files)
          base (first runs)
          label #(str/replace (last (str/split % #"/")) #"\.edn$" "")]
      (println (apply str (cell "" 34) (cell (label (first files)) 12)
                      (map #(str (cell (label %) 14) (cell "faster" 9)) (rest files))))
      (doseq [id (sort (distinct (mapcat keys runs)))]
        (println (apply str id (apply str (repeat (- 34 (count id)) " "))
                        (cell (if-let [t (base id)] (format-ns t) "-") 12)
                        (for [r (rest runs)]
                          (str (cell (if-let [t (r id)] (format-ns t) "-") 14)
                               (cell (if (and (base id) (r id)) (str (/ (Math/round (* 100.0 (/ (base id) (r id)))) 100.0) "x") "-") 9))))))
      (doseq [[file r] (map vector (rest files) (rest runs))
              :let [ratios (for [[id t] base :when (r id)] (/ t (r id)))]
              :when (seq ratios)]
        (println (str "\n" (label file) ": geometric mean "
                      (/ (Math/round (* 100.0 (Math/exp (/ (reduce + (map #(Math/log %) ratios)) (count ratios))))) 100.0)
                      "x over " (count ratios) " benchmarks")))))
  (flush))
