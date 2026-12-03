(ns chilli-sintagma.db
  (:require [environ.core :refer [env]]
            [next.jdbc :as jdbc]
            [next.jdbc.connection :as connection])
  (:import [com.zaxxer.hikari HikariDataSource]))

(defn env! [k var-str]
  (or (env k)
      (throw (ex-info (str "Missing environment variable " var-str) {:key k}))))

(defn- db-config []
  {:jdbcUrl  (env! :database-url      "DATABASE_URL")
   :username (env! :database-user     "DATABASE_USER")
   :password (env! :database-password "DATABASE_PASSWORD")})

(defonce datasource (atom nil))

(defn open-pool ^HikariDataSource [config]
  (let [^HikariDataSource ds (connection/->pool HikariDataSource config)]
    (try
      (.close (jdbc/get-connection ds))
      ds
      (catch Exception e
        (.close ds)
        (throw e)))))

(defn start! []
  (when-not @datasource
    (reset! datasource (open-pool (db-config))))
  @datasource)

(defn stop! []
  (when-let [^HikariDataSource ds @datasource]
    (.close ds)
    (reset! datasource nil)))

(defn query [ds sql-params]
  (jdbc/execute! ds sql-params))
