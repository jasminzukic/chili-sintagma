(ns chilli-sintagma.db-test
  (:require [clojure.test :refer [deftest is testing]]
            [environ.core :as environ]
            [chilli-sintagma.db :as db]
            [chilli-sintagma.test-db :as test-db])
  (:import [com.zaxxer.hikari HikariDataSource]))

(def ^:private full-env
  {:database-url "jdbc:x" :database-user "u" :database-password "p"})

(deftest db-config-test
  (testing "each missing env var is shown in the error"
    (doseq [[k var-name] {:database-url      "DATABASE_URL"
                          :database-user     "DATABASE_USER"
                          :database-password "DATABASE_PASSWORD"}]
      (with-redefs [environ/env (dissoc full-env k)]
        (is (thrown-with-msg? clojure.lang.ExceptionInfo (re-pattern var-name)
                              (#'db/db-config))
            var-name))))
  (testing "all env vars are set"
    (with-redefs [environ/env full-env]
      (is (= {:jdbcUrl "jdbc:x" :username "u" :password "p"}
             (#'db/db-config))))))

(deftest open-pool-test
  (testing "init is called with open pool, which is returned"
    (let [seen (atom nil)]
      (with-open [ds (db/open-pool (#'test-db/config) #(reset! seen %))]
        (is (identical? ds @seen))
        (is (not (.isClosed ds))))))
  (testing "when init throws, exception comes through and the pool is closed"
    (let [seen (atom nil)]
      (is (thrown-with-msg? clojure.lang.ExceptionInfo #"init failed"
            (db/open-pool (#'test-db/config)
                          (fn [ds]
                            (reset! seen ds)
                            (throw (ex-info "init failed" {}))))))
      (is (.isClosed ^HikariDataSource @seen)))))
