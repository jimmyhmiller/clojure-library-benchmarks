(ns bench.lib.hiccup
  (:require [bench.core :refer [defbench checksum]] [bench.data :as data] [hiccup2.core :as h]))

(defn- row [{:keys [id name email city active]}]
  [:tr {:id (str "p" id) :class (if active "on" "off")}
   [:td.name name] [:td [:a {:href (str "mailto:" email)} email]] [:td city]])

(defbench compiled "A table of 100 rows, with templates compiled by the macro"
  (let [people (vec (take 100 data/people))]
    #(checksum (str (h/html [:table.people {:border 1}
                             (for [{:keys [id name email city]} people]
                               (h/html [:tr {:id id} [:td.name name]
                                        [:td [:a {:href email} email]] [:td city]]))])))))

(defbench interpreted "A table of 100 rows, from vectors made at run time"
  (let [people (vec (take 100 data/people))]
    #(checksum (str (h/html (into [:table.people {:border 1}] (map row) people))))))
