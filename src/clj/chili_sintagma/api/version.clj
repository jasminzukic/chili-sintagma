(ns chili-sintagma.api.version
  (:require [chili-sintagma.version :refer [version]]))

(defn get-version [_request]
  {:status  200
   :headers {"Cache-Control" "no-store"}
   :body    {:version version}})
