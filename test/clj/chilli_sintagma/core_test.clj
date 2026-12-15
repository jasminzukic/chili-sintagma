(ns chilli-sintagma.core-test
  (:require [clojure.test :refer [deftest is testing]]
            [environ.core :as environ]
            [chilli-sintagma.core :as core]
            [chilli-sintagma.db :as db])
  (:import [org.eclipse.jetty.server Server]))

(deftest server-config-test
  (testing "defaults when PORT and HOST are missing"
    (with-redefs [environ/env {}]
      (is (= {:port 3000 :host "127.0.0.1"} (#'core/server-config)))))
  (testing "PORT and HOST from env"
    (with-redefs [environ/env {:port "8080" :host "0.0.0.0"}]
      (is (= {:port 8080 :host "0.0.0.0"} (#'core/server-config)))))
  (testing "invalid PORT throws"
    (with-redefs [environ/env {:port "abc"}]
      (is (thrown-with-msg? clojure.lang.ExceptionInfo #"PORT"
                            (#'core/server-config))))))

(deftest start-stop-test
  (let [db-calls (atom [])
        config   {:port 0 :host "127.0.0.1"}]
    (with-redefs [db/start!   #(swap! db-calls conj :start)
                  db/stop!    #(swap! db-calls conj :stop)
                  core/server (atom nil)]
      (let [^Server s (core/start! config)]
        (try
          (testing "start! starts the DB, then Jetty"
            (is (.isStarted s))
            (is (= [:start] @db-calls)))
          (testing "second start! returns the running server"
            (is (identical? s (core/start! config)))
            (is (= [:start] @db-calls)))
          (testing "stop! stops Jetty and the DB"
            (core/stop!)
            (is (.isStopped s))
            (is (nil? @core/server))
            (is (= [:start :stop] @db-calls)))
          (finally
            (.stop s)))))))
