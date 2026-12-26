(ns chili-sintagma.core
  (:require [environ.core :refer [env]]
            [ring.adapter.jetty :as jetty]
            [taoensso.telemere :as t]
            [chili-sintagma.db :as db]
            [chili-sintagma.handler :as handler]
            [chili-sintagma.version :refer [version]])
  (:import [org.eclipse.jetty.server Server])
  (:gen-class))

(defonce server (atom nil))

(defn- server-config []
  (let [port (env :port "3000")]
    {:port (or (parse-long port)
               (throw (ex-info (str "Invalid env var PORT: " port)
                               {:port port})))
     :host (env :host "127.0.0.1")}))

(defn start!
  "Starts DB pool and Jetty unless server is already running. Returns the server.
  Config is {:port :host} or if missing, read from PORT and HOST"
  ([] (start! (server-config)))
  ([{:keys [port host]}]
   (when-not @server
     (db/start!)
     (reset! server (jetty/run-jetty #'handler/app {:port port :host host :join? false}))
     (t/log! {:level :info :id ::server-started :data {:version version :host host :port port}}))
   @server))

(defn stop!
  "Stops Jetty, then closes DB pool."
  []
  (when-let [^Server s @server]
    (.stop s)
    (reset! server nil))
  (db/stop!)
  (t/log! {:level :info :id ::server-stopped}))

(defn -main [& _args]
  (.addShutdownHook (Runtime/getRuntime) (Thread. ^Runnable stop!))
  (start!))
