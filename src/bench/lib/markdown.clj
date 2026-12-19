(ns bench.lib.markdown
  (:require [bench.core :refer [defbench checksum]] [bench.data :as data] [markdown.core :as markdown]))

(def text
  (apply str
         (for [i (range 8)]
           (str "## Part " i "\n\n" (data/sentence 20 i) " **" (data/sentence 2 (+ i 50)) "** and *this* `code`.\n\n"
                "* one [link](http://example.com/" i ")\n* two\n* three\n\n"
                "```clojure\n(+ 1 " i ")\n```\n\n> " (data/sentence 8 (+ i 90)) "\n\n"))))

(defbench to-html "Turn about 100 lines of Markdown into HTML"
  #(checksum (markdown/md-to-html-string text)))
