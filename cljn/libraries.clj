(require '[clojure.edn :as edn] '[bench.libraries :as libs])

;; Expand namespaced-map syntax for readers without the #: shorthand.
(let [expected (edn/read-string (slurp "expected.edn"))
      file (first *command-line-args*)]
  (binding [*print-namespace-maps* false]
    (spit file (pr-str expected)))
  (doseq [lib libs/all
          id (sort (keys expected))
          :when (= (str lib) (namespace (symbol id)))]
    (println id)))
