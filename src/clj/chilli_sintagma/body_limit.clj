(ns chilli-sintagma.body-limit
  "Caps the size of request bodies.
  A backup for nginx's limit (client_max_body_size)"
  (:import [java.io ByteArrayInputStream InputStream]))

(def max-bytes (* 64 1024))

(defn wrap-body-limit
  "Responds with 413 when request body is longer than max-bytes.
  Reads at most max-bytes + 1 byte and passes the body on as a new stream."
  [handler]
  (fn [{:keys [body] :as request}]
    (if (nil? body)
      (handler request)
      (let [bytes (.readNBytes ^InputStream body (inc max-bytes))]
        (if (< max-bytes (alength bytes))
          {:status 413 :headers {"Content-Type" "text/plain"} :body "Request body too large"}
          (handler (assoc request :body (ByteArrayInputStream. bytes))))))))
