(ns chilli-sintagma.format)

(defn millis->clock
  "Formats milliseconds as m:ss, rounded to whole seconds."
  [ms]
  (let [s (Math/round (/ ms 1000))]
    (str (quot s 60) 
         ":"
         (.padStart (str (mod s 60)) 2 "0"))))

(defn skips [n]
  (str n (if (= 1 n) " skip" " skips")))
