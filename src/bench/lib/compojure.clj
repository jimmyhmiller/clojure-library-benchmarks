(ns bench.lib.compojure
  (:require [bench.core :refer [defbench]] [compojure.core :refer [GET POST context routes]] [compojure.route :as route]))

(def app
  (routes
   (GET "/" [] "home")
   (GET "/users/:id" [id] (str "user " id))
   (context "/orders/:order" [order]
     (GET "/" [] (str "order " order))
     (POST "/lines" [] {:status 201 :headers {} :body order}))
   (route/not-found "nothing")))

(defbench handle "Route 5 requests and call their handlers"
  (let [requests [{:request-method :get :uri "/"} {:request-method :get :uri "/users/42"} {:request-method :get :uri "/orders/7/"}
                  {:request-method :post :uri "/orders/7/lines"} {:request-method :get :uri "/what"}]]
    #(mapv (fn [r] (let [x (app r)] [(:status x) (:body x)])) requests)))
