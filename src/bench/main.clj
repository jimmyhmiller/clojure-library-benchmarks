(ns bench.main
  "The command line. See README.md."
  (:require [bench.core :as bench]
            [bench.libraries :as libraries]
            [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(def usage
  "Usage: clojure -M:bench [OPTIONS] [NAME ...]

A NAME is a library, such as medley, or a benchmark, such as medley/index-by.
Without names, everything runs.

  --warm S     seconds to warm up each benchmark (default 2)
  --secs S     seconds to measure each benchmark (default 2)
  --out FILE   write the results as EDN, for clojure -M:compare
  --check      run each benchmark once and only compare its result
  --update     like --check, but write the results to expected.edn
  --list       print the names and what each benchmark does")

(defn- parse [args]
  (loop [[a b :as args] args opts {:warm 2.0 :secs 2.0 :names []}]
    (cond (empty? args) opts
          (#{"--warm" "--secs"} a) (recur (nnext args) (assoc opts (keyword (subs a 2)) (Double/parseDouble b)))
          (= a "--out") (recur (nnext args) (assoc opts :out b))
          (#{"--check" "--update" "--list" "--help"} a) (recur (next args) (assoc opts (keyword (subs a 2)) true))
          (str/starts-with? a "-") (throw (ex-info (str "Unknown option " a "\n\n" usage) {}))
          :else (recur (next args) (update opts :names conj a)))))

(defn- library-of [name] (first (str/split name #"/")))

(defn format-ns [t]
  (let [[x unit] (cond (< t 1e3) [t "ns"] (< t 1e6) [(/ t 1e3) "us"] (< t 1e9) [(/ t 1e6) "ms"] :else [(/ t 1e9) "s"])]
    (str (/ (Math/round (* 100.0 (double x))) 100.0) " " unit)))

(defn- pad [s n] (apply str s (repeat (- n (count s)) " ")))
(defn- pad-left [s n] (str (apply str (repeat (- n (count s)) " ")) s))

(defn- problem [e]
  (let [root (loop [e e] (if-let [c (ex-cause e)] (recur c) e))]
    (str (.getName (class root)) ": " (first (str/split-lines (str (ex-message root)))))))

(defn- select [names]
  (let [known (set (map str libraries/all))
        libs (if (seq names) (distinct (map library-of names)) (map str libraries/all))]
    (when-let [unknown (seq (remove known libs))]
      (throw (ex-info (str "Unknown library: " (str/join " " unknown)) {})))
    libs))

(defn -main [& args]
  (let [{:keys [names out check update list help] :as opts} (parse args)
        file (io/file "expected.edn")
        expected (if (.exists file) (edn/read-string (slurp file)) {})
        failed (atom 0) results (atom [])
        fail! (fn [id text] (swap! failed inc) (println (str (pad id 34) "FAILED  " text)))]
    (if help
      (println usage)
      (do
        (doseq [lib (select names)]
          (try (libraries/load! lib)
               (doseq [{:keys [id doc setup] :as b} @bench/registry
                       :when (and (= lib (library-of id))
                                  (or (empty? names) (some #{lib id} names)))]
                 (if list
                   (println (str (pad id 34) doc))
                   (try
                     (let [r (if (or check update) {:id id :value ((setup))} (bench/run b opts))]
                       (swap! results conj r)
                       (cond (and (not update) (not= (:value r) (get expected id)))
                             (fail! id (str "expected " (pr-str (get expected id)) " but got " (pr-str (:value r))))
                             (or check update) (println (str (pad id 34) "ok"))
                             :else (println (str (pad id 34) (pad-left (format-ns (:ns r)) 12)
                                                 "   min " (pad-left (format-ns (:min-ns r)) 12)
                                                 "   p90 " (pad-left (format-ns (:p90-ns r)) 12))))
                       (flush))
                     (catch Throwable e (fail! id (problem e))))))
               (catch Throwable e (fail! lib (problem e)))))
        (when (and update (zero? @failed))
          (spit file (str ";; Written by clojure -M:bench --update\n{"
                          (str/join "\n " (for [[k v] (sort (into expected (map (juxt :id :value)) @results))]
                                            (str (pr-str k) " " (pr-str v))))
                          "}\n")))
        (when out
          (io/make-parents out)
          (spit out (str "[" (str/join "\n " (map pr-str @results)) "]\n")))
        (when-not list
          (println (str "\n" (count @results) " run, " @failed " failed")))))
    (shutdown-agents)
    (flush)
    (System/exit (if (pos? @failed) 1 0))))
