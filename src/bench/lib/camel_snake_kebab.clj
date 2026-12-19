(ns bench.lib.camel-snake-kebab
  (:require [bench.core :refer [defbench]] [camel-snake-kebab.core :as csk] [camel-snake-kebab.extras :as extras]))

(defbench convert "Change the case of 5 names in 3 ways"
  #(mapv (juxt csk/->kebab-case csk/->snake_case csk/->PascalCase) ["firstName" "HTTPServer" "last-updated-at" "user_id" "Some words here"]))

(defbench transform-keys "Change the keys of 50 maps"
  (let [xs (vec (repeat 50 {"firstName" 1 "lastName" 2 "homeAddress" {"streetName" 3 "postCode" 4}}))]
    #(peek (extras/transform-keys csk/->kebab-case-keyword xs))))
