(ns bench.lib.enlive
  (:require [bench.core :refer [defbench checksum]] [bench.data :as data] [net.cgrand.enlive-html :as html]))

(def nodes
  (html/html [:html [:body [:h1 "Title"]
                     [:ul {:id "list"} (for [p (take 50 data/people)] [:li {:class (:city p)} [:a {:href (str "/p/" (:id p))} (:name p)]])]]]))

(defbench select "Select 50 links by a CSS-like path"
  #(let [found (html/select nodes [:ul#list :li :a])] [(count found) (html/text (last found))]))

(defbench transform "Change a page of 50 items and write it"
  #(checksum (apply str (html/emit* (html/at nodes [:h1] (html/content "Changed") [:li] (html/add-class "item"))))))
