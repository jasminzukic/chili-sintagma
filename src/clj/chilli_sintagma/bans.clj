(ns chilli-sintagma.bans)

(def ban-ms (* 24 60 60 1000))

(defonce bans (atom {}))

(defn banned? [bans ip now]
  (< now (get bans ip 0)))

(defn ban
  "Bans IP for ban-ms amount of time from now. Expired bans are removed.
  Returns a map of current IPs that are banned"
  [bans ip now]
  (-> (into {} (filter (fn [[_ until]] (< now until)) bans))
      (assoc ip (+ now ban-ms))))
