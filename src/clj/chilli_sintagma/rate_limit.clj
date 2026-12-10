(ns chilli-sintagma.rate-limit)

(def max-requests 30)
(def window-ms (* 60 1000))

(defonce requests (atom {}))

(defn register-request
  "Counts requests coming from ip at now (in ms).
  Each ip has a fixed window of time until it expires (window-ms)."
  [requests ip now]
  (let [active (->> requests
                    (filter (fn [[_ {:keys [start]}]] (< (- now start) window-ms)))
                    (into {}))]
    (if (contains? active ip)
      (update-in active [ip :count] inc)
      (assoc active ip {:start now :count 1}))))

(defn wrap-rate-limit
  "Answers 429 when an IP made more than max-requests in its time window"
  [handler]
  (fn [request]
    (let [ip   (:remote-addr request)
          state (swap! requests register-request ip (System/currentTimeMillis))]
      (if (< max-requests (get-in state [ip :count]))
        {:status 429 :headers {"Content-Type" "text/plain"} :body "Too many requests"}
        (handler request)))))
