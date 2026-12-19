(ns bench.lib.enlive
  (:require [bench.core :refer [defbench checksum]] [bench.data :as data] [net.cgrand.enlive-html :as html])
  (:import [java.io StringReader]))

(def page
  (str "<html><body><h1>Title</h1><ul id='list'>"
       (apply str (for [p (take 50 data/people)] (str "<li class='" (:city p) "'><a href='/p/" (:id p) "'>" (:name p) "</a></li>")))
       "</ul></body></html>"))

(defbench select "Select 50 links by a CSS-like path"
  (let [nodes (html/html-resource (StringReader. page))]
    #(let [found (html/select nodes [:ul#list :li :a])] [(count found) (html/text (last found))])))

(defbench transform "Change a page of 50 items and write it"
  (let [nodes (html/html-resource (StringReader. page))]
    #(checksum (apply str (html/emit* (html/at nodes [:h1] (html/content "Changed") [:li] (html/add-class "item")))))))
