(ns bench.lib.integrant
  (:require [bench.core :refer [defbench]] [integrant.core :as ig]))

(defmethod ig/init-key ::server [_ {:keys [handler port]}] {:port port :handler handler})
(defmethod ig/init-key ::handler [_ {:keys [db cache]}] (str db "/" cache))
(defmethod ig/init-key ::db [_ {:keys [url]}] (str "db:" url))
(defmethod ig/init-key ::cache [_ {:keys [db size]}] (str db "#" size))
(defmethod ig/halt-key! ::server [_ _] nil)

(def config
  {::server {:port 8080 :handler (ig/ref ::handler)}
   ::handler {:db (ig/ref ::db) :cache (ig/ref ::cache)}
   ::cache {:db (ig/ref ::db) :size 10}
   ::db {:url "local"}})

(defbench init "Start and stop a system of 4 parts"
  #(let [s (ig/init config)] (ig/halt! s) (::server s)))
