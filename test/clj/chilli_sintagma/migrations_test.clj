(ns chilli-sintagma.migrations-test
  (:require [clojure.test :refer [deftest is testing use-fixtures]]
            [next.jdbc :as jdbc]
            [next.jdbc.result-set :as rs]
            [ragtime.next-jdbc :as ragtime-jdbc]
            [chilli-sintagma.db :as db]
            [chilli-sintagma.test-db :as test-db]))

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
