(ns chilli-sintagma.db-test
  (:require [clojure.test :refer [deftest is testing]]
            [environ.core :as environ]
            [chilli-sintagma.db :as db]))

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
