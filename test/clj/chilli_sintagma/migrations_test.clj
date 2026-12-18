(ns chilli-sintagma.migrations-test
  (:require [clojure.test :refer [deftest is testing use-fixtures]]
            [next.jdbc :as jdbc]
            [next.jdbc.result-set :as rs]
            [next.jdbc.sql :as sql]
            [ragtime.next-jdbc :as ragtime-jdbc]
            [chilli-sintagma.db :as db]
            [chilli-sintagma.test-db :as test-db])
  (:import [org.postgresql.util PSQLException]))

(use-fixtures :once test-db/with-test-db)

(defn- applied-ids [ds]
  (->> (jdbc/execute! ds ["SELECT id FROM ragtime_migrations ORDER BY id"]
                      {:builder-fn rs/as-unqualified-lower-maps})
       (mapv :id)))

(deftest migrate!-test
  (let [expected (mapv :id (ragtime-jdbc/load-resources "migrations"))]
    (testing "fixture has applied every migration"
      (is (= expected (applied-ids test-db/*ds*))))
    (testing "migrating again changes nothing"
      (db/migrate! test-db/*ds*)
      (is (= expected (applied-ids test-db/*ds*))))))

(deftest check-features-trigger-test
  (jdbc/with-transaction [tx test-db/*ds* {:rollback-only true}]
    (testing "value not in language_features is rejected"
      (is (thrown-with-msg? Exception #"Features not allowed in language es: gender: \"fem\""
            (jdbc/execute! tx ["INSERT INTO nouns (language, word, features)
                                VALUES ('es', 'perro', '{\"gender\": \"fem\"}')"]))))))

(def ^:private stats-row
  {:language "en_us" :first_word "red" :second_word "dog" :round_type "verbal"
   :times_played 1 :total_ms 1500 :skips 0})

(defn- sql-state
  "Calls (f tx) in a rolled-back transaction.
  Returns SQLState of the failure or nil"
  [f]
  (jdbc/with-transaction [tx test-db/*ds* {:rollback-only true}]
    (try
      (f tx)
      nil
      (catch PSQLException e
        (.getSQLState e)))))

(defn- insert-error
  "SQLState of inserting rows into combo_stats, or nil"
  [& rows]
  (sql-state (fn [tx] (doseq [row rows] (sql/insert! tx :combo_stats row)))))

(deftest combo-stats-table-test
  (testing "valid row is accepted"
    (is (nil? (insert-error stats-row))))
  (testing "unknown language is rejected"
    ;; 23503 - foreign key violation
    (is (= "23503" (insert-error (assoc stats-row :language "xx")))))
  (testing "negative numbers are rejected"
    (doseq [k [:times_played :total_ms :skips]]
      ;; 23514 - CHECK violation
      (is (= "23514" (insert-error (assoc stats-row k -1))) (name k))))
  (testing "one row per language, words and round type"
    ;; 23505 - duplicate key
    (is (= "23505" (insert-error stats-row stats-row))))
  (testing "the same words in another round type get their own row"
    (is (nil? (insert-error stats-row (assoc stats-row :round_type "charades"))))))

(def ^:private word-row
  "A valid row per table, without word"
  {:nouns           {:language "en_us"}
   :adjective_forms {:adjective_id 1 :position "before"}})

(defn- word-error
  "SQLState of inserting word into table, or nil"
  [table word]
  (sql-state (fn [tx] (sql/insert! tx table (assoc (word-row table) :word word)))))

(deftest word-format-test
  (doseq [table [:nouns :adjective_forms]]
    (testing (str (name table) " accepts")
      (doseq [word ["zorb" "zorb-zorb" "zo'rb" "z\u00f6rb"]]
        (is (nil? (word-error table word)) word)))
    (testing (str (name table) " rejects") ; 23514 - CHECK violation
      (doseq [word ["" "zo rb" "Zorb" "z0rb" "-zorb" "zorb-" "zo--rb" "zo’rb" "zo\u0308rb"]]
        (is (= "23514" (word-error table word)) word)))))

(deftest check-features-search-path-test
  ;; Restoring a pg_dump script runs the trigger with an empty search_path
  (doseq [table [:nouns :adjective_forms]]
    (testing (str (name table) " accepts rows with an empty search_path")
      (is (nil? (sql-state
                 (fn [tx]
                   (jdbc/execute! tx ["SET LOCAL search_path TO ''"])
                   (sql/insert! tx (keyword (str "public." (name table)))
                                (assoc (word-row table) :word "zorb")))))))))
