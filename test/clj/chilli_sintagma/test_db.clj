(ns chilli-sintagma.test-db
  (:require [clojure.string :as str]
            [next.jdbc :as jdbc]
            [next.jdbc.sql :as sql]
            [chilli-sintagma.db :as db]))

(def ^:dynamic *ds*
  "Test DB's pool while `with-test-db` runs"
  nil)

(def seed
  {:adjectives {:cols [:word :language :noun_number]
                :rows [["red"     "en_us" "any"]
                       ["hot"     "en_us" "any"]
                       ["tiny"    "en_us" "singular"]
                       ["many"    "en_us" "plural"]
                       ["picante" "es"    "any"]]}
   :nouns      {:cols [:word :language :is_plural]
                :rows [["chilli"  "en_us" false]
                       ["peppers" "en_us" true]
                       ["chile"   "es"    false]]}})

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
    (jdbc/execute! tx ["TRUNCATE nouns, adjectives, combos, custom_nouns, custom_adjectives
                        RESTART IDENTITY"])
    (doseq [[table {:keys [cols rows]}] seed]
      (sql/insert-multi! tx table cols rows))))

(defn with-test-db
  "Fixture: opens a pool on the test DB, resets it to `seed`, runs the tests with *ds* bound,
  then closes the pool."
  [f]
  (with-open [ds (db/open-pool (config))]
    (check-test-db! ds)
    (reset-db! ds)
    (binding [*ds* ds]
      (f))))
