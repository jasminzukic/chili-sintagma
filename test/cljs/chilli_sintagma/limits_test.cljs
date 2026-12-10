(ns chilli-sintagma.limits-test
  (:require [cljs.test :refer [deftest is testing]]
            [chilli-sintagma.limits :as limits]))

(deftest within-limits-test
  (testing "inclusive bounds"
    (is (limits/within-limits? :turn-duration 20))
    (is (limits/within-limits? :turn-duration 120)))
  (testing "outside of bounds"
    (is (not (limits/within-limits? :turn-duration 19)))
    (is (not (limits/within-limits? :turn-duration 121))))
  (testing "nil (a cleared input) is not within limits"
    (is (not (limits/within-limits? :turn-duration nil)))))
