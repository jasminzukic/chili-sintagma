(ns chilli-sintagma.format-test
  (:require [cljs.test :refer [deftest is testing]]
            [chilli-sintagma.format :as format]))

(deftest ms->clock-test
  (is (= "0:00" (format/ms->clock 0)))
  (is (= "1:14" (format/ms->clock 74300)))
  (is (= "10:00" (format/ms->clock 600000)))
  (testing "rounds to the nearest second"
    (is (= "0:00" (format/ms->clock 499)))
    (is (= "0:01" (format/ms->clock 500)))
    (is (= "1:00" (format/ms->clock 59600)))))

(deftest maybe-plural-test
  (is (= "dogs" (format/maybe-plural 0 "dog")))
  (is (= "dog" (format/maybe-plural 1 "dog")))
  (is (= "dogs" (format/maybe-plural 2 "dog"))))

(deftest skips-test
  (is (= "0 skips" (format/skips 0)))
  (is (= "1 skip" (format/skips 1)))
  (is (= "2 skips" (format/skips 2))))
