(ns chilli-sintagma.body-limit-test
  (:require [clojure.test :refer [deftest is testing]]
            [chilli-sintagma.body-limit :as body-limit])
  (:import [java.io ByteArrayInputStream]))

(defn- body-of-size [n]
  (ByteArrayInputStream. (byte-array n (byte 97))))

(deftest wrap-body-limit-test
  (let [app (body-limit/wrap-body-limit
             (fn [{:keys [body]}] {:status 200 :body (some-> body slurp)}))]
    (testing "body up to max-bytes passes"
      (let [response (app {:body (body-of-size body-limit/max-bytes)})]
        (is (= 200 (:status response)))
        (is (= body-limit/max-bytes (count (:body response))))))
    (testing "longer body gets 413"
      (is (= 413 (:status (app {:body (body-of-size (inc body-limit/max-bytes))})))))
    (testing "request without a body passes"
      (is (= {:status 200 :body nil} (app {}))))))
