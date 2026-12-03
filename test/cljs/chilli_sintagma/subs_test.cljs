(ns chilli-sintagma.subs-test
  (:require [cljs.test :refer [deftest is testing run-tests use-fixtures]]
            [re-frame.core :as rf]
            [re-frame.db :refer [app-db]]
            [chilli-sintagma.db :as db]
            [chilli-sintagma.game :as game]
            [chilli-sintagma.subs.new-game :as new-game-subs]
            [chilli-sintagma.subs.room :as room-subs]
            [chilli-sintagma.subs.game :as game-subs]))

;; in browser console, re-frame warns on every subscribe outside of a component
;; turn it off during tests
(use-fixtures :once
  {:before #(rf/set-loggers! {:warn (fn [& _])})
   :after  #(rf/set-loggers! {:warn (.bind js/console.warn js/console)})})

(defn- sub
  "Value of subscription `query` when app-db is `db`."
  [db query]
  (reset! app-db db)
  @(rf/subscribe query))

(def combos ["a b" "c d" "e f" "g h" "i j"])

(defn- room-db
  "Room with combo-amount 5."
  [teams custom-combos combo-status]
  (-> db/default-db
      (assoc-in [:settings :combo-amount] 5)
      (update :room assoc
              :teams teams
              :custom-combos custom-combos
              :combo-status combo-status)))

;; ==== NEW GAME ====
(deftest settings-valid-test
  (testing "default settings"
    (is (true? (sub db/default-db [::new-game-subs/settings-valid?]))))
  (testing "empty input"
    (is (false? (sub (assoc-in db/default-db [:settings :turn-duration] nil)
                     [::new-game-subs/settings-valid?]))))
  (testing "combo-amount above limit"
    (is (false? (sub (assoc-in db/default-db [:settings :combo-amount] 51)
                     [::new-game-subs/settings-valid?])))))

;; ==== ROOM ====
(deftest missing-combos-test
  (testing "combo-amount minus custom syntagmas"
    (is (= 3 (sub (room-db [] ["a b" "c d"] nil) [::room-subs/missing-combos]))))
  (testing "never below zero"
    (is (= 0 (sub (room-db [] (conj combos "k l") nil) [::room-subs/missing-combos])))))

(deftest can-start-test
  (testing "enough teams and syntagmas loaded"
    (is (true? (sub (room-db ["A" "B"] [] :loaded) [::room-subs/can-start?]))))
  (testing "fetch failed, but enough custom syntagmas"
    (is (true? (sub (room-db ["A" "B"] combos :failed) [::room-subs/can-start?]))))
  (testing "fetch failed and syntagmas missing"
    (is (false? (sub (room-db ["A" "B"] ["a b"] :failed) [::room-subs/can-start?]))))
  (testing "still loading"
    (is (false? (sub (room-db ["A" "B"] [] :loading) [::room-subs/can-start?]))))
  (testing "one team isn't enough"
    (is (false? (sub (room-db ["A"] [] :loaded) [::room-subs/can-start?])))))

;; ==== GAME ====
(deftest round-number-test
  (testing "rounds are shown starting from 1"
    (is (= 1 (sub {:game (game/new-game {:turn-duration 60} ["A" "B"] combos)}
                  [::game-subs/round-number])))))

(deftest combo-stats-rows-test
  (testing "one row per syntagma of the running game"
    (is (= 2 (count (sub {:game (game/new-game {:turn-duration 60} ["A" "B"] ["a b" "c d"])}
                         [::game-subs/combo-stats-rows]))))))

(comment
  (run-tests)
  )
