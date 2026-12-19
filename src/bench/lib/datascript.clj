(ns bench.lib.datascript
  (:require [bench.core :refer [defbench]] [bench.data :as data] [datascript.core :as d]))

(def entities (mapv (fn [p] (assoc p :db/id (inc (:id p)) :friend (inc (rem (* 7 (:id p)) 500)))) data/people))
(def schema {:friend {:db/valueType :db.type/ref} :city {:db/index true}})
(def db (delay (d/db-with (d/empty-db schema) entities)))

(defbench transact "Add 500 people to an empty database"
  #(count (d/datoms (d/db-with (d/empty-db schema) entities) :eavt)))

(defbench query "Join people with their friends of the same city"
  (let [db @db]
    #(count (d/q '[:find ?a ?b :where [?a :friend ?b] [?a :city ?c] [?b :city ?c]] db))))

(defbench aggregate "Sum ages by city, for those over 40"
  (let [db @db]
    #(into (sorted-map) (d/q '[:find ?c (sum ?age) :with ?e :in $ ?min :where [?e :age ?age] [(> ?age ?min)] [?e :city ?c]] db 40))))

(defbench pull "Pull 100 people with their friends"
  (let [db @db ids (range 1 101)]
    #(:friend (last (d/pull-many db [:name {:friend [:name :city]}] ids)))))
