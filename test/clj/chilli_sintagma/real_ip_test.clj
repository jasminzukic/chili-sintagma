(ns chilli-sintagma.real-ip-test
  (:require [clojure.test :refer [deftest is testing]]
            [chilli-sintagma.real-ip :as real-ip]))

(defn- request [remote-addr real-ip-header]
  {:remote-addr remote-addr
   :headers (if real-ip-header {"x-real-ip" real-ip-header} {})})

(deftest real-ip-test
  (testing "header from trusted proxy (loopback or private address) is used"
    (doseq [proxy ["127.0.0.1" "::1" "0:0:0:0:0:0:0:1"
                   "172.18.0.1" "10.0.0.1" "192.168.1.1"]]
      (is (= "1.2.3.4" (real-ip/real-ip (request proxy "1.2.3.4"))) proxy)))
  (testing "header from anyone else is ignored (could be faked)"
    (doseq [addr ["5.6.7.8" "172.32.0.1"]]
      (is (= addr (real-ip/real-ip (request addr "1.2.3.4"))) addr)))
  (testing "without a header (dev, no nginx) it's the remote address"
    (is (= "127.0.0.1" (real-ip/real-ip (request "127.0.0.1" nil))))
    (is (= "127.0.0.1" (real-ip/real-ip (request "127.0.0.1" " ")))))
  (testing "missing remote address doesn't count as trusted proxy"
    (is (nil? (real-ip/real-ip (request nil "1.2.3.4"))))))

(deftest wrap-real-ip-test
  (let [app (real-ip/wrap-real-ip :remote-addr)]
    (is (= "1.2.3.4" (app (request "127.0.0.1" "1.2.3.4"))))))
