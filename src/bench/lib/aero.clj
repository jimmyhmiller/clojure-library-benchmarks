(ns bench.lib.aero
  (:require [aero.core :as aero] [bench.core :refer [defbench]])
  (:import [java.io StringReader]))

(def text
  "{:profile #profile {:dev \"local\" :prod \"cloud\"}
    :port #long #or [nil \"8080\"]
    :db {:host \"db.example.com\" :name \"shop\"}
    :url #join [\"jdbc://\" #ref [:db :host] \"/\" #ref [:db :name]]
    :limits {:users 100 :orders #ref [:limits :users]}}")

(defbench read-config "Read a configuration with references and profiles"
  #(aero/read-config (StringReader. text) {:profile :prod}))
