(ns bench.lib.honeysql
  (:require [bench.core :refer [defbench checksum]] [honey.sql :as sql]))

(def queries
  [{:select [:id :name [:%count.* :n]] :from [[:users :u]] :where [:and [:= :u.active true] [:> :u.age 21]]
    :group-by [:id :name] :order-by [[:n :desc]] :limit 10}
   {:select [:u.id :o.total] :from [[:users :u]] :join [[:orders :o] [:= :u.id :o.user_id]]
    :left-join [[:cities :c] [:= :c.id :u.city_id]] :where [:or [:in :o.status ["open" "paid"]] [:like :u.name "A%"]]}
   {:insert-into :users :columns [:id :name :age] :values [[1 "a" 20] [2 "b" 30] [3 "c" 40]]}
   {:update :users :set {:name "z" :age [:+ :age 1]} :where [:= :id 7]}
   {:delete-from :orders :where [:and [:< :total 10] [:not= :status "paid"]]}])

(defbench format "Write 5 queries as SQL"
  #(checksum (pr-str (mapv sql/format queries))))
