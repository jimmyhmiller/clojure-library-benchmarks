(ns bench.lib.bidi
  (:require [bench.core :refer [defbench]] [bidi.bidi :as bidi]))

(def routes
  ["/" {"" :home "about" :about
        "users/" {"" :users [:id ""] :user [:id "/posts"] :posts [:id "/posts/" :post] :post}
        "orders/" {"" :orders [:id ""] :order}}])

(defbench match-route "Find the route of 6 paths"
  #(mapv (fn [u] (bidi/match-route routes u)) ["/" "/about" "/users/42" "/users/42/posts/7" "/orders/9" "/nothing"]))

(defbench path-for "Make 3 paths from their routes"
  #(vector (bidi/path-for routes :home) (bidi/path-for routes :user :id 42) (bidi/path-for routes :post :id 42 :post 7)))
