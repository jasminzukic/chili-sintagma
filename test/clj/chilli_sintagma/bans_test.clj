(ns chilli-sintagma.bans-test
  (:require [clojure.test :refer [deftest is testing]]
            [chilli-sintagma.bans :as bans]))

(deftest ban-test
  (let [banned (bans/ban {} "1.1.1.1" 0)]
    (testing "banned right away, until ban-ms has passed"
      (is (bans/banned? banned "1.1.1.1" 0))
      (is (bans/banned? banned "1.1.1.1" (dec bans/ban-ms)))
      (is (not (bans/banned? banned "1.1.1.1" bans/ban-ms))))
    (testing "other IPs are not banned"
      (is (not (bans/banned? banned "2.2.2.2" 0))))
    (testing "a new ban drops expired ones"
      (is (= #{"2.2.2.2"} ;; no 1.1.1.1
             (set (keys (bans/ban banned "2.2.2.2" bans/ban-ms))))))))
