(ns chili-sintagma.api.combo-stats-test
  (:require [clojure.test :refer [deftest is testing use-fixtures]]
            [muuntaja.core :as m]
            [taoensso.telemere :as t]
            [chili-sintagma.api.combo-stats :as combo-stats-api]
            [chili-sintagma.bans :as bans]
            [chili-sintagma.body-limit :as body-limit]
            [chili-sintagma.combo-stats :as combo-stats]
            [chili-sintagma.handler :as handler]
            [chili-sintagma.rate-limit :as rate-limit])
  (:import [java.io ByteArrayInputStream]))

(use-fixtures :each (fn [test]
                      (reset! rate-limit/requests {})
                      (reset! bans/bans {})
                      (test)))

(def ^:private valid-body
  {:language "en_us"
   :stats [{:combo "red dog" :round "verbal" :ms 1500 :skips 1}]})

(defn- request
  "POST /api/combo-stats from ip, with body-stream as the JSON body"
  [ip body-stream]
  {:request-method :post
   :uri            "/api/combo-stats"
   :remote-addr    ip
   :headers        {"content-type" "application/json"}
   :body           body-stream})

(defn- post [ip body]
  (handler/app (request ip (m/encode "application/json" body))))

(defn- post-raw [ip ^String s]
  (handler/app (request ip (ByteArrayInputStream. (.getBytes s "UTF-8")))))

(deftest post-combo-stats-test
  (testing "valid stats are saved and answered with 204"
    (let [saved (atom nil)]
      (with-redefs [combo-stats/add-stats! (fn [_ language rows] (reset! saved [language rows]))]
        (is (= 204 (:status (post "1.1.1.1" valid-body))))
        (is (= ["en_us" [{:first-word "red" :second-word "dog" :round-type "verbal"
                          :ms 1500 :skips 1}]]
               @saved)))))
  (with-redefs [combo-stats/add-stats! (fn [& _])]
    (testing "invalid stats get 400 and ban the IP"
      (is (= 400 (:status (post "2.2.2.2" (assoc-in valid-body [:stats 0 :ms] -1)))))
      (is (= 403 (:status (post "2.2.2.2" valid-body))))
      (is (= 204 (:status (post "3.3.3.3" valid-body))) "other IPs are not banned"))
    (testing "implausible stats get 400 without a ban"
      (is (= 400 (:status (post "4.4.4.4" (assoc-in valid-body [:stats 0 :skips] 11)))))
      (is (= 204 (:status (post "4.4.4.4" valid-body))))
      (is (= 400 (:status (post "6.6.6.6" (assoc valid-body :language "xx"))))
          "unknown language, e.g. from another frontend version")
      (is (= 204 (:status (post "6.6.6.6" valid-body)))))
    (testing "malformed JSON gets 400 without a ban"
      (is (= 400 (:status (post-raw "5.5.5.5" "{not json"))))
      (is (= 204 (:status (post "5.5.5.5" valid-body)))))))

(defn- logged
  "Posts body and returns [id level data] for each logged event handler"
  [body]
  (->> (:signals (t/with-signals (post "9.9.9.9" body)))
       (filter #(= "chili-sintagma.api.combo-stats" (:ns %)))
       (map (juxt :id :level :data))))

(deftest log-rejected-stats-test
  (with-redefs [combo-stats/add-stats! (fn [& _])]
    (testing "valid stats = no logs"
      (is (empty? (logged valid-body))))
    (testing "implausible stats are logged with only the reason"
      (is (= [[::combo-stats-api/implausible-stats :warn {:reason :unknown-language}]]
             (logged (assoc valid-body :language "xx")))))
    (testing "bans are logged once with only the reason"
      (is (= [[::combo-stats-api/banned :warn {:reason :malformed-row}]]
             (logged (assoc-in valid-body [:stats 0 :ms] -1))))
      (is (empty? (logged valid-body)) "requests while banned are not logged"))))

(deftest body-limit-test
  (with-redefs [combo-stats/add-stats! (fn [& _])]
    (testing "body over limit gets 413 and doesn't ban the client"
      (is (= 413 (:status (post-raw "1.1.1.1" (apply str (repeat (inc body-limit/max-bytes) " "))))))
      (is (= 204 (:status (post "1.1.1.1" valid-body)))))))

(deftest behind-proxy-test
  (with-redefs [combo-stats/add-stats! (fn [& _])]
    (let [via-proxy (fn [ip body]
                      (handler/app (-> (request "127.0.0.1" (m/encode "application/json" body))
                                       (assoc-in [:headers "x-real-ip"] ip))))]
      (testing "ban behind the proxy hits only that client"
        (is (= 400 (:status (via-proxy "7.7.7.7" (assoc-in valid-body [:stats 0 :ms] -1)))))
        (is (= 403 (:status (via-proxy "7.7.7.7" valid-body))))
        (is (= 204 (:status (via-proxy "8.8.8.8" valid-body))))))))
