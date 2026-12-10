(ns chilli-sintagma.rate-limit-test
  (:require [clojure.test :refer [deftest is testing use-fixtures]]
            [chilli-sintagma.rate-limit :as rate-limit]))

(use-fixtures :each (fn [test] (reset! rate-limit/requests {}) (test)))

(deftest register-request-test
  (testing "first request opens a window"
    (is (= {"1.1.1.1" {:start 0 :count 1}}
           (rate-limit/register-request {} "1.1.1.1" 0))))
  (testing "requests within the window are counted"
    (is (= 2 (get-in (rate-limit/register-request {"1.1.1.1" {:start 0 :count 1}}
                                                  "1.1.1.1" (dec rate-limit/window-ms))
                     ["1.1.1.1" :count]))))
  (testing "request after window opens a new one"
    (is (= {"1.1.1.1" {:start rate-limit/window-ms :count 1}}
           (rate-limit/register-request {"1.1.1.1" {:start 0 :count 30}}
                                        "1.1.1.1" rate-limit/window-ms))))
  (testing "expired windows of other IPs are dropped"
    (is (= #{"2.2.2.2"}
           (set (keys (rate-limit/register-request {"1.1.1.1" {:start 0 :count 5}}
                                                   "2.2.2.2" rate-limit/window-ms)))))))

(deftest wrap-rate-limit-test
  (let [app       (rate-limit/wrap-rate-limit (fn [_] {:status 200}))
        statuses  (fn [ip n] (mapv (fn [_] (:status (app {:remote-addr ip}))) (range n)))]
    (testing "up to max-requests pass, the next one gets 429"
      (is (= (conj (vec (repeat rate-limit/max-requests 200)) 429)
             (statuses "1.1.1.1" (inc rate-limit/max-requests)))))
    (testing "other IPs are not affected"
      (is (= [200] (statuses "2.2.2.2" 1))))))
