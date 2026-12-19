(ns bench.lib.garden
  (:require [bench.core :refer [defbench checksum]] [garden.core :as garden] [garden.units :refer [px em]]))

(def rules
  (vec (for [i (range 40)]
         [(keyword (str ".box-" i))
          {:margin [[(px i) (px 4)]] :font {:size (em 1.5) :weight :bold} :color "#336699"}
          [:a {:text-decoration "none"} [:&:hover {:color "red"}]]
          [:h1 :h2 {:padding (px (* 2 i))}]])))

(defbench css "Write 40 nested rules as CSS"
  #(checksum (garden/css {:pretty-print? false} rules)))
