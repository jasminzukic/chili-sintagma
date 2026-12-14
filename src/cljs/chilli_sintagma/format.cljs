(ns chilli-sintagma.format)

(defn ms->clock
  "Formats milliseconds as m:ss, rounded to whole seconds."
  [ms]
  (let [s (Math/round (/ ms 1000))]
    (str (quot s 60) 
         ":"
         (.padStart (str (mod s 60)) 2 "0"))))

(defn maybe-plural [n word]
  (str word (when (not= 1 n) "s")))

(defn skips [n]
  (str n " " (maybe-plural n "skip")))
