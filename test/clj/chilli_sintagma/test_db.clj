(ns chilli-sintagma.test-db
  (:require [clojure.string :as str]
            [next.jdbc :as jdbc]
            [next.jdbc.sql :as sql]
            [chilli-sintagma.db :as db])
  (:import [org.postgresql.util PGobject]))

(def ^:dynamic *ds*
  "Test DB's pool while `with-test-db` runs"
  nil)

(defn- jsonb [s]
  (doto (PGobject.)
    (.setType "jsonb")
    (.setValue s)))

(def seed
  "The reset restarts ids at 1, so :adjective_forms refers to adjectives
  by their position in :adjectives."
  [[:languages         {:cols [:code :name]
                        :rows [["en_us" "English (US)"]
                               ["es"    "Español"]]}]
   [:language_features {:cols [:language :feature :value]
                        :rows [["en_us" "number" (jsonb "\"sg\"")]
                               ["en_us" "number" (jsonb "\"pl\"")]
                               ["es"    "gender" (jsonb "\"m\"")]
                               ["es"    "gender" (jsonb "\"f\"")]
                               ["es"    "number" (jsonb "\"sg\"")]
                               ["es"    "number" (jsonb "\"pl\"")]]}]
   [:nouns           {:cols [:language :word :features]
                      :rows [["en_us" "chilli"  (jsonb "{\"number\": \"sg\"}")]
                             ["en_us" "peppers" (jsonb "{\"number\": \"pl\"}")]
                             ["es"    "chile"   (jsonb "{\"gender\": \"m\", \"number\": \"sg\"}")]
                             ["es"    "salsa"   (jsonb "{\"gender\": \"f\", \"number\": \"sg\"}")]]}]
   [:adjectives      {:cols [:language :lemma]
                      :rows [["en_us" "red"]        ; 1
                             ["en_us" "hot"]        ; 2
                             ["en_us" "tiny"]       ; 3
                             ["en_us" "many"]       ; 4
                             ["es"    "picante"]    ; 5
                             ["es"    "rojo"]]}]    ; 6
   [:adjective_forms {:cols [:adjective_id :word :requires :position]
                      :rows [[1 "red"      (jsonb "{}")                                    "before"]
                             [2 "hot"      (jsonb "{}")                                    "before"]
                             [3 "tiny"     (jsonb "{\"number\": \"sg\"}")                  "before"]
                             [4 "many"     (jsonb "{\"number\": \"pl\"}")                  "before"]
                             [5 "picante"  (jsonb "{\"number\": \"sg\"}")                  "after"]
                             [5 "picantes" (jsonb "{\"number\": \"pl\"}")                  "after"]
                             [6 "rojo"     (jsonb "{\"gender\": \"m\", \"number\": \"sg\"}") "after"]
                             [6 "roja"     (jsonb "{\"gender\": \"f\", \"number\": \"sg\"}") "after"]
                             [6 "rojos"    (jsonb "{\"gender\": \"m\", \"number\": \"pl\"}") "after"]
                             [6 "rojas"    (jsonb "{\"gender\": \"f\", \"number\": \"pl\"}") "after"]]}]])

(defn- config []
  {:jdbcUrl  (db/env! :test-database-url      "TEST_DATABASE_URL")
   :username (db/env! :test-database-user     "TEST_DATABASE_USER")
   :password (db/env! :test-database-password "TEST_DATABASE_PASSWORD")})

(defn- check-test-db!
  "Throws unless ds is a database whose name ends in _test, so a wrong URL doesn't wipe the real DB."
  [ds]
  (let [{:keys [name]} (jdbc/execute-one! ds ["SELECT current_database() AS name"])]
    (when-not (str/ends-with? name "_test")
      (throw (ex-info (str "Refusing to reset " name ": not a _test database")
                      {:database name})))))

(defn- reset-db! [ds]
  (jdbc/with-transaction [tx ds]
    (jdbc/execute! tx ["TRUNCATE languages, language_features, nouns, adjectives, adjective_forms,
                        combo_stats RESTART IDENTITY"])
    (doseq [[table {:keys [cols rows]}] seed]
      (sql/insert-multi! tx table cols rows))))

(defn with-test-db
  "Fixture: opens a pool on the test DB, resets it to `seed`, runs the tests with *ds* bound,
  then closes the pool."
  [f]
  (with-open [ds (db/open-pool (config))]
    (check-test-db! ds)
    (db/migrate! ds)
    (reset-db! ds)
    (binding [*ds* ds]
      (f))))
