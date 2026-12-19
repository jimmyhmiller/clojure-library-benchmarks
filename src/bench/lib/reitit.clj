(ns bench.lib.reitit
  (:require [bench.core :refer [defbench]] [reitit.core :as r]))

(def routes
  [["/" ::home] ["/about" ::about]
   ["/api" ["/users" ["" ::users] ["/:id" ::user] ["/:id/posts" ::posts] ["/:id/posts/:post" ::post]]
    ["/orders" ["" ::orders] ["/:id" ::order]] ["/files/*path" ::file]]])

(def uris ["/" "/about" "/api/users/42" "/api/users/42/posts/7" "/api/orders/9" "/api/files/a/b/c.txt" "/nothing/here"])

(defbench match "Find the route of 7 paths"
  (let [router (r/router routes)]
    #(mapv (fn [u] (let [m (r/match-by-path router u)] [(:name (:data m)) (:path-params m)])) uris)))

(defbench create "Build the router"
  #(count (r/routes (r/router routes))))
