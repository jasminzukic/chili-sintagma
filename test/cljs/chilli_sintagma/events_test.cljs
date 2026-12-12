(ns chilli-sintagma.events-test
  (:require [cljs.test :refer [deftest is testing use-fixtures]]
            [re-frame.core :as rf]
            [re-frame.db :refer [app-db]]
            [chilli-sintagma.db :as db]
            [chilli-sintagma.game :as game]
            [chilli-sintagma.events.core :as events]
            [chilli-sintagma.events.new-game :as new-game-events]
            [chilli-sintagma.events.room :as room-events]
            [chilli-sintagma.events.game :as game-events]
            [chilli-sintagma.limits :refer [limits]]
            [chilli-sintagma.rounds :refer [rounds]]))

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
(defn- add-team
  "app-db after typing `input` and adding it to a room with `teams`."
  [teams input]
  (-> db/default-db
      (assoc-in [:room :teams] teams)
      (dispatched [::room-events/set-team-input input])
      (dispatched [::room-events/add-team])))

(deftest set-team-input-test
  (let [db (dispatched (assoc-in db/default-db [:ui :team-error] :too-short)
                       [::room-events/set-team-input "ab"])]
    (is (= "ab" (get-in db [:ui :team-input])))
    (testing "typing clears the error"
      (is (nil? (get-in db [:ui :team-error]))))))

(deftest add-team-test
  (testing "valid name is added and input is cleared"
    (let [db (add-team ["Peppers"] "Chillies")]
      (is (= ["Peppers" "Chillies"] (get-in db [:room :teams])))
      (is (= "" (get-in db [:ui :team-input])))
      (is (nil? (get-in db [:ui :team-error])))))
  (testing "whitespace is cleaned up"
    (is (= ["Hot Chillies"] (get-in (add-team [] "  Hot   Chillies ") [:room :teams]))))
  (testing "accept all kinds of letters"
    (is (= ["Čili Paprike"] (get-in (add-team [] "Čili Paprike") [:room :teams]))))
  (testing "errors"
    (let [max-teams (get-in limits [:team-amount :max])
          max-length (get-in limits [:team-name-length :max])
          full-teams (mapv #(str "Team " %) (range max-teams))]
      (doseq [[error teams input] [[:too-short [] "A"]
                                   [:too-long [] (apply str (repeat (inc max-length) "a"))]
                                   [:invalid [] "Team 7"]
                                   [:invalid [] "Chillies!"]
                                   [:duplicate ["Chillies"] "chillies"]
                                   [:too-many full-teams "Peppers"]]]
        (let [db (add-team teams input)]
          (is (= error (get-in db [:ui :team-error])) (str error " " input))
          (testing "teams and input stay"
            (is (= teams (get-in db [:room :teams])))
            (is (= input (get-in db [:ui :team-input])))))))))

(deftest remove-team-test
  (is (= ["A" "C"] (get-in (dispatched (assoc-in db/default-db [:room :teams] ["A" "B" "C"])
                                       [::room-events/remove-team 1])
                           [:room :teams]))))

;; ==== CUSTOM COMBOS ====
(defn- add-combo
  "app-db after typing `input` and adding it to a room with `custom-combos`."
  [custom-combos input]
  (-> db/default-db
      (assoc-in [:room :custom-combos] custom-combos)
      (dispatched [::room-events/set-combo-input input])
      (dispatched [::room-events/add-custom-combo])))

(deftest add-custom-combo-test
  (testing "valid syntagma is added and input is cleared"
    (let [db (add-combo ["a b"] "red chilli")]
      (is (= ["a b" "red chilli"] (get-in db [:room :custom-combos])))
      (is (= "" (get-in db [:ui :combo-input])))))
  (testing "syntagma is cleaned up"
    (is (= ["red chilli"] (get-in (add-combo [] "  Red   CHILLI ") [:room :custom-combos]))))
  (testing "hyphen and apostrophe are allowed, ’ becomes '"
    (is (= ["well-known chilli"]
           (get-in (add-combo [] "Well-known chilli") [:room :custom-combos])))
    (is (= ["l'eau froide"]
           (get-in (add-combo [] "L’eau Froide") [:room :custom-combos]))))
  (testing "errors"
    (let [max-combos (get-in limits [:combo-amount :max])
          full-custom-combos (mapv #(str "combo " %) (range max-combos))]
      (doseq [[error custom-combos input] [[:invalid [] "chilli"]
                                           [:invalid [] "very red chilli"]
                                           [:invalid [] "red chilli2"]
                                           [:invalid [] "red -chilli"]
                                           [:duplicate ["red chilli"] "Red Chilli"]
                                           [:too-many full-custom-combos "new combo"]]]
        (let [db (add-combo custom-combos input)]
          (is (= error (get-in db [:ui :combo-error])) (str error " " input))
          (is (= custom-combos (get-in db [:room :custom-combos]))))))))

(deftest remove-custom-combo-test
  (is (= ["a b" "e f"] (get-in (dispatched (assoc-in db/default-db [:room :custom-combos] ["a b" "c d" "e f"])
                                           [::room-events/remove-custom-combo 1])
                               [:room :custom-combos]))))

;; ==== FETCHED COMBOS ====
(deftest create-room-test
  (let [db (dispatched db/default-db [::room-events/create-room])]
    (is (= :room (:active-panel db)))
    (testing "fetching syntagmas"
      (is (= [[:dispatch [::room-events/fetch-combos]]] @effects)))))

(deftest fetch-combos-test
  (let [db (dispatched (assoc-in (room-db [] [] :failed) [:room :combos] ["old syntagma"])
                       [::room-events/fetch-combos])
        [[fx-id request]] @effects]
    (testing "old syntagmas are dropped while loading"
      (is (= :loading (get-in db [:room :combo-status])))
      (is (= [] (get-in db [:room :combos]))))
    (testing "requests the amount and language from the settings"
      (is (= :http-xhrio fx-id))
      (is (= {:method :get
              :uri "/api/combos"
              :params {:language "en_us" :amount 5}
              :on-success [::room-events/combos-loaded]
              :on-failure [::room-events/combos-failed]}
             (select-keys request [:method :uri :params :on-success :on-failure]))))))

(deftest combos-response-test
  (testing "combos-loaded"
    (let [db (dispatched (room-db [] [] :loading) [::room-events/combos-loaded {:combos ["x y" "z w"]}])]
      (is (= ["x y" "z w"] (get-in db [:room :combos])))
      (is (= :loaded (get-in db [:room :combo-status])))))
  (testing "combos-failed"
    (is (= :failed (get-in (dispatched (room-db [] [] :loading) [::room-events/combos-failed {:status 0}])
                           [:room :combo-status])))))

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

;; ==== GAME ====
(defn- game-db
  "app-db with a new game (60 s turns) in its first round intro."
  []
  (assoc db/default-db
         :active-panel :game
         :game (game/new-game {:turn-duration 60} ["A" "B"] combos)))

;; effects fixture runs once per deftest, so each timer case is its own deftest
(deftest action-now-test
  (testing "action gets time from ::now cofx"
    (is (= (+ now 60000)
           (get-in (dispatched (game-db) [::game-events/action {:type :ready}])
                   [:game :turn-ends-at])))))

(deftest action-start-timer-test
  (testing "pressing 'ready' starts the timer"
    (dispatched (game-db) [::game-events/action {:type :ready}])
    (is (= [[::game-events/start-timer nil]] @effects))))

(deftest action-keep-timer-test
  (testing "action during turn leaves timer alone"
    (let [db (dispatched (game-db) [::game-events/action {:type :ready}])]
      (reset! effects [])
      (dispatched db [::game-events/action {:type :correct}])
      (is (= [] @effects)))))

(deftest action-stop-timer-test
  (testing "time running out stops the timer"
    (let [db (-> (game-db)
                 (assoc-in [:game :phase] :turn)
                 (assoc-in [:game :turn-ends-at] now))]
      (is (= :next-team (get-in (dispatched db [::game-events/action {:type :tick}])
                                [:game :phase])))
      (is (= [[::game-events/stop-timer nil]] @effects)))))

(deftest action-wrong-phase-test
  (testing "wrong-phase action does nothing"
    (let [db (game-db)]
      (is (= db (dispatched db [::game-events/action {:type :correct}])))
      (is (= [] @effects)))))

(deftest leave-game-test
  (let [db (dispatched (assoc (room-db ["A" "B"] ["k l"] :loaded)
                              :active-panel :game
                              :game (game/new-game {:turn-duration 60} ["A" "B"] combos))
                       [::game-events/leave-game])]
    (is (nil? (:game db)))
    (is (= :menu (:active-panel db)))
    (testing "fetched and custom syntagmas are cleared"
      (is (= [] (get-in db [:room :combos])))
      (is (= [] (get-in db [:room :custom-combos])))
      (is (nil? (get-in db [:room :combo-status]))))
    (testing "teams are kept"
      (is (= ["A" "B"] (get-in db [:room :teams]))))))

(defn- last-guess-db
  "app-db has one syntagma left in last round's turn."
  []
  (update (game-db) :game assoc
          :phase :turn
          :round (dec (count rounds))
          :remaining ["a b"]
          :turn-ends-at (+ now 60000)
          :shown-at now))

(deftest action-sends-stats-test
  (testing "last correct guess ends the game and posts the stats"
    (let [db (dispatched (last-guess-db) [::game-events/action {:type :correct}])
          [_ request] (some #(when (= :http-xhrio (first %)) %) @effects)]
      (is (= :game-over (get-in db [:game :phase])))
      (is (= :post (:method request)))
      (is (= "/api/combo-stats" (:uri request)))
      (is (= (game/stats-request (:game db) "en_us") (:params request))))))

(deftest action-no-stats-test
  (testing "actions that don't end the game send nothing"
    (dispatched (game-db) [::game-events/action {:type :ready}])
    (is (not-any? #(= :http-xhrio (first %)) @effects))))
