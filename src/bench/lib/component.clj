(ns bench.lib.component
  (:require [bench.core :refer [defbench]] [com.stuartsierra.component :as component]))

(defrecord Database [url running]
  component/Lifecycle
  (start [this] (assoc this :running true))
  (stop [this] (assoc this :running false)))
(defrecord Cache [size database]
  component/Lifecycle
  (start [this] (assoc this :size (if (:running database) size 0)))
  (stop [this] this))
(defrecord Server [port database cache]
  component/Lifecycle
  (start [this] (assoc this :address (str (:url database) ":" port "/" (:size cache))))
  (stop [this] (dissoc this :address)))

(defbench lifecycle "Start and stop a system of 3 components"
  #(let [system (component/start
                 (component/system-map
                  :database (map->Database {:url "local"})
                  :cache (component/using (map->Cache {:size 10}) [:database])
                  :server (component/using (map->Server {:port 80}) [:database :cache])))
         stopped (component/stop system)]
     [(:address (:server system)) (:running (:database stopped))]))
