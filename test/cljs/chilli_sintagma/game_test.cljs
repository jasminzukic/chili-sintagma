(ns chilli-sintagma.game-test
  (:require [cljs.test :refer [deftest is testing run-tests]]
            [chilli-sintagma.game :as game]))

(def combos ["a b" "c d" "e f" "g h" "i j"])

(defn- started-game []
  (-> (game/new-game {:turn-duration 60} ["Chillies" "Peppers"] combos)
      (game/act {:type :ready :now 0})))

;; ===== SIMPLE TESTS =====
(deftest current-round-test
  (testing "name of the round from a freshly started game"
    (is (= "Verbal Explanation" (:name (game/current-round (started-game)))))))

(deftest current-team-test
  (testing "name of the first team from a freshly started game"
    (is (= "Chillies" (:name (game/current-team (started-game))))))
  (testing "score of the team from a freshly started game"
    (is (= 0 (:score (game/current-team (started-game)))))))

(deftest current-combo-test
  (testing "first syntagma from a freshly started game"
    (is (= "a b" (game/current-combo (started-game))))))


(comment
  (run-tests)
  )
