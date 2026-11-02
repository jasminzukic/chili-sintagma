(ns chilli-sintagma.core
  (:require [ring.adapter.jetty :as jetty]
            [chilli-sintagma.handler :as handler]))

(defn -main []
  (println "Starting server")
  (jetty/run-jetty #'handler/app {:port 3000 :join? false}))
