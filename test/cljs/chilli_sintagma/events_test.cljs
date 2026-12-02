(ns chilli-sintagma.events-test
  (:require [cljs.test :refer [deftest is testing use-fixtures]]
            [re-frame.core :as rf]
            [re-frame.db :refer [app-db]]
            [chilli-sintagma.db :as db]
            [chilli-sintagma.events.room :as room-events]))

;; in browser console, re-frame warns on every subscribe outside of a component
;; turn it off during tests
(use-fixtures :once
  {:before #(rf/set-loggers! {:warn (fn [& _])})
   :after  #(rf/set-loggers! {:warn (.bind js/console.warn js/console)})})

(defn- dispatched
  "app-db after dispatching `event` on `db`."
  [db event]
  (reset! app-db db)
  (rf/dispatch-sync event)
  @app-db)

(def combos ["a b" "c d" "e f" "g h" "i j"])

(defn- room-db
  [teams custom-combos combo-status]
  (-> db/default-db
      (assoc-in [:settings :combo-amount] 5)
      (update :room assoc
              :teams teams
              :custom-combos custom-combos
              :combos combos
              :combo-status combo-status)))

(deftest start-game-test
  (testing "enough teams and syntagmas"
    (let [db (dispatched (room-db ["A" "B"] [] :loaded) [::room-events/start-game])]
      (is (= :game (:active-panel db)))
      (is (= ["A" "B"] (map :name (get-in db [:game :teams]))))
      (is (= (set combos) (set (get-in db [:game :combos]))))))
  (testing "fetch failed but there is enough custom syntagmas"
    (let [db (dispatched (room-db ["A" "B"] ["k l" "m n" "o p" "q r" "s t"] :failed)
                         [::room-events/start-game])]
      (is (= :game (:active-panel db)))))
  (testing "db doesn't change when starting with invalid state"
    (doseq [db [(room-db ["A"] [] :loaded)
                (room-db ["A" "B"] ["a b"] :failed)
                (room-db ["A" "B"] [] :loading)]]
      (is (= db (dispatched db [::room-events/start-game]))))))
