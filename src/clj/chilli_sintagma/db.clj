(ns chilli-sintagma.db
  (:require [environ.core :refer [env]]
            [next.jdbc :as jdbc]
            [next.jdbc.connection :as connection]
            [ragtime.next-jdbc :as ragtime-jdbc]
            [ragtime.repl :as ragtime])
  (:import [com.zaxxer.hikari HikariDataSource]))

(defn env! [k var-str]
  (or (env k)
      (throw (ex-info (str "Missing environment variable " var-str) {:key k}))))

(defn- db-config []
  {:jdbcUrl  (env! :database-url      "DATABASE_URL")
   :username (env! :database-user     "DATABASE_USER")
   :password (env! :database-password "DATABASE_PASSWORD")})

(defn- ragtime-config [ds]
  {:datastore (ragtime-jdbc/sql-database ds)
   :migrations (ragtime-jdbc/load-resources "migrations")})

(defn migrate!
  "Runs resources/migrations that are not in ds yet"
  [ds]
  (ragtime/migrate (ragtime-config ds)))

(defn rollback!
  "REPL function for rolling back last migration"
  [ds]
  (ragtime/rollback (ragtime-config ds)))

(defonce datasource (atom nil))

(defn open-pool
  "Opens HikariCP pool for config, checks that a connection works, calls (init ds) if exists.
  Returns the pool.
  If the connection or init throws, closes the pool and rethrows."
  (^HikariDataSource [config]
   (open-pool config (fn [_])))
  (^HikariDataSource [config init]
   (let [^HikariDataSource ds (connection/->pool HikariDataSource config)]
     (try
       (.close (jdbc/get-connection ds))
       (init ds) ;; init is usually the migrate! function
       ds
       (catch Exception e
         (.close ds)
         (throw e))))))

(defn start! []
  (when-not @datasource
    (reset! datasource (open-pool (db-config) migrate!)))
  @datasource)

(defn stop! []
  (when-let [^HikariDataSource ds @datasource]
    (.close ds)
    (reset! datasource nil)))

(defn query [ds sql-params]
  (jdbc/execute! ds sql-params))
