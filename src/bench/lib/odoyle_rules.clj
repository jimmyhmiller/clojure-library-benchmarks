(ns bench.lib.odoyle-rules
  (:require [bench.core :refer [defbench]] [odoyle.rules :as o]))

(def rules
  (o/ruleset
   {::big-spender [:what [id ::spent spent] [id ::limit limit] :when (> spent limit)
                   :then (o/insert! id ::flag true)]
    ::flagged [:what [id ::flag flag] [id ::spent spent]]}))

(defbench fire "Insert 400 facts and run 2 rules"
  #(let [s (reduce o/add-rule (o/->session) rules)
         s (reduce (fn [s i] (o/insert s i {::spent (rem (* i 37) 100) ::limit 50})) s (range 200))
         found (o/query-all (o/fire-rules s) ::flagged)]
     [(count found) (reduce + (map :spent found))]))
