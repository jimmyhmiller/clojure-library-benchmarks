(ns bench.lib.selmer
  (:require [bench.core :refer [defbench checksum]] [bench.data :as data] [selmer.parser :as selmer]))

(def template
  (str "<h1>{{title|upper}}</h1><ul>{% for p in people %}"
       "<li class=\"{% if p.active %}on{% else %}off{% endif %}\">{{forloop.counter}}. {{p.name|capitalize}} &lt;{{p.email}}&gt;</li>"
       "{% endfor %}</ul>"))

(defbench render "Parse a template and render 100 people"
  (let [m {:title "People <all>" :people (vec (take 100 data/people))}]
    #(checksum (selmer/render template m))))
