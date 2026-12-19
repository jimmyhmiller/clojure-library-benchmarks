(ns bench.lib.uri
  (:require [bench.core :refer [defbench]] [lambdaisland.uri :as uri]))

(defbench parse "Parse 4 URIs and their queries"
  #(mapv (fn [s] (let [u (uri/uri s)] [(:scheme u) (:host u) (:port u) (:path u) (uri/query-map u)]))
         ["https://user:pass@example.com:8080/a/b?x=1&y=two%20words#top" "/relative/path?q=z"
          "http://example.com" "mailto:someone@example.com"]))

(defbench join "Resolve 4 relative references"
  #(mapv (fn [s] (str (uri/join "http://example.com/a/b/c?d=e" s))) ["../x" "/y?z=1" "//other.com/k" "./../../q"]))
