(ns bench.core
  "Defines and times benchmarks. It only needs clojure.core and
  System/nanoTime, so that any implementation of Clojure can run it.")

(def registry
  "Benchmarks in the order of their definition: {:id :doc :setup}."
  (atom []))

(defn register! [bench]
  (swap! registry (fn [all] (conj (vec (remove #(= (:id %) (:id bench)) all)) bench))))

(defmacro defbench
  "Define a benchmark, called after its namespace and itself.

  The body runs once, before any timing, and returns a function of no
  arguments, which is what gets timed. Each call of that function has to do
  all of its work and return the same small value, which is compared with the
  one in expected.edn."
  [name doc & body]
  (let [lib (last (.split (str (ns-name *ns*)) "\\."))]
    `(register! {:id ~(str lib "/" name) :doc ~doc :setup (fn [] ~@body)})))

(defn checksum
  "Stands for a long string in a result: its length and an order-sensitive sum."
  [s]
  (let [^String s s n (.length s)]
    (loop [i 0 h 7]
      (if (< i n)
        (recur (inc i) (rem (+ (* h 31) (long (int (.charAt s i)))) 1000000007))
        [n h]))))

;;; Timing

(defn- time-calls
  "Nanoseconds for n calls. Fails if a call returns anything unexpected."
  [f n expected id]
  (let [n (long n) start (System/nanoTime)]
    (loop [i 0]
      (when (< i n)
        (let [x (f)]
          (when-not (= x expected)
            (throw (ex-info (str id " returned something else this time") {:first expected :now x}))))
        (recur (inc i))))
    (- (System/nanoTime) start)))

(defn- calls-per-sample
  "How many calls take about 10 ms, so that the clock does not matter."
  [f expected id]
  (loop [n 1]
    (let [t (time-calls f n expected id)]
      (if (or (>= t 10000000) (>= n 100000000))
        n
        (recur (max (inc n) (min (* n 10) (long (/ (* n 12000000.0) (max t 1))))))))))

(defn- percentile [sorted p]
  (nth sorted (min (dec (count sorted)) (long (* p (count sorted))))))

(defn run
  "Time one benchmark for the given seconds, after warming it up."
  [{:keys [id setup]} {:keys [warm secs]}]
  (let [f (setup)
        expected (f)
        warm-end (+ (System/nanoTime) (long (* warm 1e9)))
        _ (loop [] (when (< (System/nanoTime) warm-end) (time-calls f 1 expected id) (recur)))
        n (calls-per-sample f expected id)
        end (+ (System/nanoTime) (long (* secs 1e9)))
        samples (loop [out []]
                  (if (and (>= (System/nanoTime) end) (>= (count out) 5))
                    out
                    (recur (conj out (/ (double (time-calls f n expected id)) n)))))
        sorted (vec (sort samples))]
    {:id id
     :value expected
     :ns (percentile sorted 0.5)
     :min-ns (first sorted)
     :p90-ns (percentile sorted 0.9)
     :calls n
     :samples (count sorted)}))
