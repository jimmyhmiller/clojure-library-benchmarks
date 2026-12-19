(ns bench.lib.tools-cli
  (:require [bench.core :refer [defbench checksum]] [clojure.tools.cli :as cli]))

(def options
  [["-p" "--port PORT" "Port number" :default 80 :parse-fn parse-long :validate [(fn [x] (< 0 x 65536)) "Must be a port"]]
   ["-H" "--host HOST" "Host name" :default "localhost"]
   ["-v" nil "Verbosity" :id :verbosity :default 0 :update-fn inc]
   ["-h" "--help"]])

(defbench parse-opts "Parse 9 arguments, one of them wrong"
  #(let [r (cli/parse-opts ["-vv" "--port" "8080" "-H" "example.com" "run" "--what" "-v" "file.txt"] options)]
     [(:options r) (:arguments r) (:errors r) (checksum (:summary r))]))
