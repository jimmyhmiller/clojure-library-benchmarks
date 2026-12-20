(ns bench.measure
  (:require [bench.core :as b]))

(defn run [cases]
  ;; Use the same order on every runtime in a round. All input preparation,
  ;; initial compilation, and printing stay outside the timed section.
  (let [{:keys [order check] :as options} (read-string (slurp "run.edn"))]
    (doseq [id order]
      (let [[expected f] (get cases id)
            sample (if check
                     {:value (f)}
                     (b/run {:id id :setup (fn [] f)} options))]
        (when-not (= expected (:value sample))
          (throw (ex-info (str id " failed verification")
                          {:expected expected :actual (:value sample)})))
        (if check
          (println "PASS" id)
          (println "RESULT" id (:ns sample) (:min-ns sample) (:p90-ns sample)
                   (:calls sample) (:samples sample)))))))
