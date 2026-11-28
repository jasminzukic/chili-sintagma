(ns chilli-sintagma.game-test
  (:require [cljs.test :refer [deftest is testing run-tests]]
            [chilli-sintagma.game :as game]))

(def combos ["a b" "c d" "e f" "g h" "i j"])

(defn- started-game []
  (-> (game/new-game {:turn-duration 60} ["Chillies" "Peppers"] combos)
      (game/act {:type :ready :now 0})))

(deftest start-game-test
  (let [game (started-game)]
    (is (= 0 (:team-idx game)))
    (is (= 0 (:round game)))
    (is (= :turn (:phase game)))
    (is (= 60 (:seconds-left game)))
    (is (= 60 (:turn-duration game)))
    (is (= 60000 (:turn-ends-at game)))
    (is (false? (:skip-used? game)))
    (is (= ["a b" "c d" "e f" "g h" "i j"] (:combos game)))
    (is (= ["a b" "c d" "e f" "g h" "i j"] (:remaining game)))
    (is (= [{:name "Chillies", :score 0} {:name "Peppers", :score 0}] (:teams game)))))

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

(deftest merge-combos-test
  (testing "fill up to combo-amount with api combos that aren't custom"
    (is (= ["x y" "a b" "c d"]
           (game/merge-combos 3 ["x y"] ["x y" "a b" "c d" "e f"]))))
  (testing "keep all custom combos even above combo-amount"
    (is (= ["a b" "c d"] (game/merge-combos 1 ["a b" "c d"] ["e f"]))))
  (testing "no api combos and no custom combos"
    (is (empty? (game/merge-combos 10 [] [])))))

(deftest next-team-test
  (testing "name of the second team from a freshly started game"
    (is (= "Peppers" (:name (game/next-team (started-game)))))))

(deftest can-skip-test
  (testing "can skip the first combo?"
    (is (game/can-skip? (started-game))))
  (testing "can skip when only one combo left?"
    (is (false? (game/can-skip? (assoc (started-game) :remaining ["a b"]))))))

(deftest leftover-time-test
  (testing "no leftover time at the beginning of turn"
    (is (false? (game/leftover-time? (started-game)))))
  (testing "leftover time after one second"
    (is (game/leftover-time? (assoc (started-game) :seconds-left 59)))))

;; ==== MORE COMPLEX TESTS USING `ACT` TO CHANGE GAME STATE ====
;; ==== TURN ====
(deftest tick-test
  (let [game (started-game)]
    (testing "60 - 10 = 50"
      (is (= 50 (:seconds-left (game/act game {:type :tick :now 10000})))))
    (testing "partial seconds round up"
      (is (= 50 (:seconds-left (game/act game {:type :tick :now 10500}))))
      (is (= 1 (:seconds-left (game/act game {:type :tick :now 59999})))))
    (testing "the turn still continues"
      (is (= :turn (:phase (game/act game {:type :tick :now 59999})))))))


(comment
  (run-tests)
  )
