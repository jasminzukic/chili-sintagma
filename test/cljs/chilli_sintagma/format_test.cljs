(ns chilli-sintagma.format-test
  (:require [cljs.test :refer [deftest is testing]]
            [chilli-sintagma.format :as format]))

(deftest millis->clock-test
  (is (= "0:00" (format/millis->clock 0)))
  (is (= "1:14" (format/millis->clock 74300)))
  (is (= "10:00" (format/millis->clock 600000)))
  (testing "rounds to the nearest second"
    (is (= "0:00" (format/millis->clock 499)))
    (is (= "0:01" (format/millis->clock 500)))
    (is (= "1:00" (format/millis->clock 59600)))))

(deftest skips-test
  (is (= "0 skips" (format/skips 0)))
  (is (= "1 skip" (format/skips 1)))
  (is (= "2 skips" (format/skips 2))))
