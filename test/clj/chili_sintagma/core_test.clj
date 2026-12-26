(ns chili-sintagma.core-test
  (:require [clojure.test :refer [deftest is testing]]
            [environ.core :as environ]
            [taoensso.telemere :as t]
            [chili-sintagma.core :as core]
            [chili-sintagma.db :as db]
            [chili-sintagma.version :refer [version]])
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

(deftest lifecycle-log-test
  (with-redefs [db/start!   (constantly nil)
                db/stop!    (constantly nil)
                core/server (atom nil)]
    (let [{:keys [signals]} (t/with-signals
                              (do (core/start! {:port 0 :host "127.0.0.1"})
                                  (core/stop!)))
          own-signals (filter #(= "chili-sintagma.core" (:ns %)) signals)]
      (is (= [::core/server-started ::core/server-stopped] (mapv :id own-signals)))
      (is (= {:version version :host "127.0.0.1" :port 0} (:data (first own-signals)))))))
