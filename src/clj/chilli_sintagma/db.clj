(ns chilli-sintagma.db
  (:require [environ.core :refer [env]]
            [next.jdbc :as jdbc]
            [next.jdbc.connection :as connection])
  (:import [com.zaxxer.hikari HikariDataSource]))

(defn- env! [k var-str]
  (or (env k)
      (throw (ex-info (str "Missing environment variable " var-str) {:key k}))))

(defn- db-config []
  {:jdbcUrl  (env! :database-url      "DATABASE_URL")
   :username (env! :database-user     "DATABASE_USER")
   :password (env! :database-password "DATABASE_PASSWORD")})

(defonce datasource (atom nil))

(defn start! []
  (when-not @datasource
    (let [new-datasource (connection/->pool HikariDataSource (db-config))]
      (.close (jdbc/get-connection new-datasource))
      (reset! datasource new-datasource)))
  @datasource)

(defn stop! []
  (when-let [^HikariDataSource ds @datasource]
    (.close ds)
    (reset! datasource nil)))

(defn query [sql-params]
  (jdbc/execute! @datasource sql-params))
