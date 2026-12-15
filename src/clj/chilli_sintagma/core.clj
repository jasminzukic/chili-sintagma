(ns chilli-sintagma.core
  (:require [ring.adapter.jetty :as jetty]
            [chilli-sintagma.db :as db]
            [chilli-sintagma.handler :as handler])
  (:import [org.eclipse.jetty.server Server]))

(defonce server (atom nil))

(defn start!
  "Starts DB pool and Jetty unless server is already running. Returns the server."
  []
  (when-not @server
    (db/start!)
    (println "Starting server...")
    (reset! server (jetty/run-jetty #'handler/app {:port 3000 :join? false}))
    (println "Server started!"))
  @server)

(defn stop!
  "Stops Jetty, then closes DB pool."
  []
  (println "Stopping server...")
  (when-let [^Server s @server]
    (.stop s)
    (reset! server nil))
  (db/stop!)
  (println "Server stopped!"))

(defn -main []
  (start!))
