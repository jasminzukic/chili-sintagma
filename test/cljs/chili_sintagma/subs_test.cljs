(ns chili-sintagma.subs-test
  (:require [cljs.test :refer [deftest is testing run-tests use-fixtures]]
            [re-frame.core :as rf]
            [re-frame.db :refer [app-db]]
            [chili-sintagma.db :as db]
            [chili-sintagma.game :as game]
            [chili-sintagma.helpers :as h :refer [combos room-db]]
            [chili-sintagma.subs.core :as subs]
            [chili-sintagma.subs.new-game :as new-game-subs]
            [chili-sintagma.subs.room :as room-subs]
            [chili-sintagma.subs.game :as game-subs]
            [chili-sintagma.version :refer [version]]))

;; in browser console, re-frame warns on every subscribe outside of a component
;; turn it off during tests
(use-fixtures :once h/quiet-warnings)

(defn- sub
  "Value of subscription `query` when app-db is `db`."
  [db query]
  (reset! app-db db)
  @(rf/subscribe query))

;; ==== CORE ====
(deftest different-version-test
  (testing "not checked yet"
    (is (false? (sub db/default-db [::subs/different-version?]))))
  (testing "same version"
    (is (false? (sub (assoc db/default-db :server-version version) [::subs/different-version?]))))
  (testing "server has different version"
    (is (true? (sub (assoc db/default-db :server-version "9.9.9") [::subs/different-version?])))))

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
    (is (= 3 (sub (room-db [] ["a b" "c d"] nil) [::room-subs/missing-combos])))))

(deftest can-start-test
  (testing "enough teams and syntagmas loaded"
    (is (true? (sub (room-db ["A" "B"] [] :loaded) [::room-subs/can-start?]))))
  (testing "not enough syntagmas"
    (is (false? (sub (room-db ["A" "B"] ["a b"] :failed) [::room-subs/can-start?]))))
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
