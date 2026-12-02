(ns chilli-sintagma.events-test
  (:require [cljs.test :refer [deftest is testing use-fixtures]]
            [re-frame.core :as rf]
            [re-frame.db :refer [app-db]]
            [chilli-sintagma.db :as db]
            [chilli-sintagma.events.core :as events]
            [chilli-sintagma.events.new-game :as new-game-events]
            [chilli-sintagma.events.room :as room-events]
            [chilli-sintagma.events.game :as game-events]))

;; in browser console, re-frame warns on every subscribe outside of a component
;; turn it off during tests
(use-fixtures :once
  {:before #(rf/set-loggers! {:warn (fn [& _])})
   :after  #(rf/set-loggers! {:warn (.bind js/console.warn js/console)})})

(def ^:private effects
  "Effects the tested events asked for, as [fx-id value] pairs, instead of running them."
  (atom []))

(def ^:private now 1000)

(def ^:private restore-handlers (atom nil))

(defn- stub-effects
  "Records the effects and fixes the ::now coeffect."
  []
  (reset! restore-handlers (rf/make-restore-fn))
  (reset! effects [])
  (doseq [fx-id [:http-xhrio :dispatch ::game-events/start-timer ::game-events/stop-timer]]
    (rf/reg-fx fx-id (fn [value] (swap! effects conj [fx-id value]))))
  (rf/reg-cofx ::game-events/now #(assoc % :now now)))

(defn- restore-effects
  "Puts back the real handlers and app-db."
  []
  (@restore-handlers))

(use-fixtures :each
  {:before stub-effects
   :after  restore-effects})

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

;; ==== CORE ====
(deftest set-active-panel-test
  (is (= :room (:active-panel (dispatched db/default-db [::events/set-active-panel :room])))))

;; ==== NEW GAME ====
(deftest set-settings-field-test
  (testing "stores value"
    (is (= 30 (get-in (dispatched db/default-db [::new-game-events/set-settings-field :turn-duration 30])
                      [:settings :turn-duration]))))
  (testing "cleared input stores nil"
    (is (nil? (get-in (dispatched db/default-db [::new-game-events/set-settings-field :combo-amount nil])
                      [:settings :combo-amount])))))

;; ==== TEAMS ====
(deftest set-team-input-test
  (let [db (dispatched (assoc-in db/default-db [:ui :team-error] :too-short)
                       [::room-events/set-team-input "ab"])]
    (is (= "ab" (get-in db [:ui :team-input])))
    (testing "typing clears the error"
      (is (nil? (get-in db [:ui :team-error]))))))

;; ==== START GAME ====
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
