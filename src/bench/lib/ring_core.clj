(ns bench.lib.ring-core
  (:require [bench.core :refer [defbench]]
            [ring.middleware.cookies :refer [wrap-cookies]]
            [ring.middleware.keyword-params :refer [wrap-keyword-params]]
            [ring.middleware.nested-params :refer [wrap-nested-params]]
            [ring.middleware.params :refer [wrap-params]]
            [ring.util.response :as response]))

(def app
  (-> (fn [{:keys [params cookies]}]
        (-> (response/response (str (get-in params [:user :name]) ":" (:page params) ":" (get-in cookies ["theme" :value])))
            (response/content-type "text/plain")
            (response/set-cookie "seen" "yes" {:path "/" :http-only true})))
      wrap-keyword-params wrap-nested-params wrap-params wrap-cookies))

(def request
  {:request-method :get :uri "/search" :scheme :http :server-name "localhost" :server-port 80
   :query-string "user[name]=Amber+Cedar&user[role]=admin&page=3&tags[]=a&tags[]=b"
   :headers {"host" "localhost" "cookie" "theme=dark; session=abc123" "accept" "*/*"}})

(defbench middleware "One request through the params and cookies middleware"
  #(let [r (app request)] [(:status r) (:body r) (vec (get-in r [:headers "Set-Cookie"]))]))
