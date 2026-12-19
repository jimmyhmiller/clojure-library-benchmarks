(ns bench.data
  "Input for the benchmarks. All of it is made from a fixed seed, so it is the
  same on every run and on every implementation.")

(defn step ^long [^long seed]
  (rem (+ (* seed 48271) 11) 2147483647))

(defn numbers
  "n integers from 0 up to limit."
  ([n limit] (numbers n limit 42))
  ([n limit seed]
   (loop [i 0 s (step seed) out (transient [])]
     (if (< i n)
       (recur (inc i) (step s) (conj! out (rem (quot s 7) limit)))
       (persistent! out)))))

(def words
  ["amber" "basin" "cedar" "delta" "ember" "fjord" "grove" "harbor" "island" "jasper"
   "kelp" "lagoon" "meadow" "nectar" "orchid" "pebble" "quartz" "river" "summit" "tundra"
   "umber" "valley" "willow" "yarrow" "zephyr" "and" "the" "under" "over" "beside"])

(defn sentence [n seed]
  (apply str (interpose " " (map words (numbers n (count words) seed)))))

(def people
  "500 flat maps with keyword keys."
  (mapv (fn [i a b c]
          {:id i
           :name (str (words (rem a 25)) " " (words (rem b 25)))
           :email (str (words (rem a 25)) "." i "@example.com")
           :age (+ 18 (rem c 60))
           :city (words (rem b 12))
           :active (even? c)
           :score (/ (double (rem a 1000)) 8)})
        (range 500) (numbers 500 100000 1) (numbers 500 100000 2) (numbers 500 100000 3)))

(def orders
  "100 nested maps, each with a customer and some lines."
  (mapv (fn [i n]
          {:order/id i
           :order/customer (select-keys (people (rem (* i 37) 500)) [:id :name :city])
           :order/status ([:open :paid :shipped] (rem i 3))
           :order/tags (set (map keyword (map words (numbers 3 25 (+ i 9)))))
           :order/lines (mapv (fn [k p q] {:line k :sku (str "SKU-" p) :price (/ (double p) 4) :quantity (inc q)})
                              (range) (numbers (+ 2 n) 4000 (+ i 100)) (numbers (+ 2 n) 9 (+ i 200)))})
        (range 100) (numbers 100 6 5)))

(defn stringify
  "The same data with strings for keywords and vectors for sets."
  [x]
  (cond (map? x) (into {} (map (fn [[k v]] [(subs (str k) 1) (stringify v)])) x)
        (set? x) (mapv stringify (sort x))
        (vector? x) (mapv stringify x)
        (keyword? x) (name x)
        :else x))

(def document (stringify orders))

(defn summary
  "A small value that shows that all orders were read."
  [orders]
  [(count orders) (:sku (peek (:order/lines (nth orders (dec (count orders))))))])

(def edges
  "A directed graph without cycles: 1200 edges between 300 nodes."
  (vec (distinct (keep (fn [[a b]] (cond (< a b) [a b] (> a b) [b a]))
                       (map vector (numbers 1200 300 21) (numbers 1200 300 22))))))

(def source-code
  "About 300 lines of Clojure, as text."
  (apply str
         (for [i (range 25)]
           (str "(defn " (words (rem i 25)) "-" i "\n"
                "  \"" (sentence 8 i) "\"\n"
                "  [{:keys [id name] :as person} & more]\n"
                "  ;; " (sentence 6 (+ 50 i)) "\n"
                "  (let [total (reduce + 0 (map :score more))\n"
                "        label (str name \"-\" id)]\n"
                "    (cond\n"
                "      (nil? id) #{:missing :" (words (rem i 20)) "}\n"
                "      (> total " (* i 10) ") {:id id, :label label, :ratio " (/ i 4.0) "}\n"
                "      :else (->> more\n"
                "                 (filter #(= (:id %) id))\n"
                "                 (mapv (fn [x] (update x :score inc)))))))\n\n"))))
