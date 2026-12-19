(ns bench.lib.clout
  (:require [bench.core :refer [defbench]] [clout.core :as clout]))

(def routes
  (mapv clout/route-compile
        ["/" "/about" "/users" "/users/:id" "/users/:id/posts" "/users/:id/posts/:post" "/files/*" "/search/:term"]))

(def uris ["/" "/users/42" "/users/42/posts/7" "/files/a/b/c.txt" "/search/blue%20whale" "/nothing/here"])

(defbench matches "Find the route of 6 requests among 8 routes"
  (let [requests (mapv (fn [u] {:request-method :get :uri u}) uris)]
    #(mapv (fn [r] (some (fn [route] (clout/route-matches route r)) routes)) requests)))
