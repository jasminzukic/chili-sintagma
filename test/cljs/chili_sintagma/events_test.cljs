(ns chili-sintagma.events-test
  (:require [cljs.test :refer [deftest is testing use-fixtures]]
            [re-frame.core :as rf]
            [re-frame.db :refer [app-db]]
            [chili-sintagma.db :as db]
            [chili-sintagma.fx :as fx]
            [chili-sintagma.events.core :as events]
            [chili-sintagma.events.history :as history-events]
            [chili-sintagma.events.new-game :as new-game-events]
            [chili-sintagma.events.room :as room-events]
            [chili-sintagma.events.game :as game-events]
            [chili-sintagma.game :as game]
            [chili-sintagma.helpers :as h :refer [combos room-db]]
            [chili-sintagma.limits :refer [limits]]
            [chili-sintagma.rounds :refer [rounds]]
            [chili-sintagma.saved-game :as saved-game]
            [chili-sintagma.version :refer [game-format-version]]))

;; in browser console, re-frame warns on every subscribe outside of a component
;; turn it off during tests
(use-fixtures :once h/quiet-warnings)

(def ^:private effects
  "Effects the tested events asked for, as [fx-id value] pairs, instead of running them."
  (atom []))

(def ^:private now 1000)

(def ^:private stored-item (atom nil))

(def ^:private restore-handlers (atom nil))

(defn- stub-effects
  "Records the effects and fixes the ::now coeffect."
  []
  (reset! restore-handlers (rf/make-restore-fn))
  (reset! effects [])
  (reset! stored-item nil)
  (doseq [fx-id [:http-xhrio :dispatch ::fx/start-interval ::fx/stop-interval ::fx/reload-page
                 ::fx/push-history ::fx/replace-history ::fx/go-history
                 ::fx/store-item ::fx/remove-item]]
    (rf/reg-fx fx-id (fn [value] (swap! effects conj [fx-id value]))))
  (rf/reg-cofx ::fx/now #(assoc % :now now))
  (rf/reg-cofx ::fx/stored-item (fn [cofx _] (assoc cofx :stored-item @stored-item))))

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

(defn- effects-of
  "app-db and the effects after dispatching"
  [db event]
  (reset! effects [])
  [(dispatched db event) @effects])

;; ==== CORE ====
(deftest set-active-panel-test
  (is (= :room (:active-panel (dispatched db/default-db [::events/set-active-panel :room]))))
  (testing "no version check outside menu panel"
    (is (= [] @effects)))
  (testing "returning to menu panel checks version"
    (let [[db fx] (effects-of (assoc db/default-db :active-panel :new-game)
                              [::events/set-active-panel :menu])]
      (is (= :menu (:active-panel db)))
      (is (= [[:dispatch [::events/check-version]]] fx)))))

(deftest open-panel-test
  (is (= [[:dispatch [::events/set-active-panel :new-game]]
          [::fx/push-history :new-game]]
         (second (effects-of db/default-db [::events/open-panel :new-game])))))

(deftest go-back-test
  (is (= [[::fx/go-history -1]]
         (second (effects-of db/default-db [::events/go-back])))))

(deftest check-version-test
  (testing "fetch version from server in menu panel"
    (let [[_ [[fx-id request]]] (effects-of db/default-db [::events/check-version])]
      (is (= :http-xhrio fx-id))
      (is (= {:method      :get
              :uri         "/api/version"
              :on-success [::events/version-loaded]
              :on-failure [::events/version-failed]}
             (select-keys request [:method :uri :on-success :on-failure])))))
  (testing "no version check on other panels"
    (doseq [panel [:new-game :room :game]]
      (is (= [] (second (effects-of (assoc db/default-db :active-panel panel)
                                    [::events/check-version])))))))

(deftest version-response-test
  (is (= "9.9.9" (:server-version (dispatched db/default-db
                                           [::events/version-loaded {:version "9.9.9"}]))))
  (testing "failed check keeps old version"
    (let [db (assoc db/default-db :server-version "9.9.9")]
      (is (= db (dispatched db [::events/version-failed {:status 0}]))))))

(deftest reload-page-test
  (is (= [[::fx/reload-page nil]] (second (effects-of db/default-db [::events/reload-page])))))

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

(deftest set-custom-combos-open-test
  (doseq [open? [true false]]
    (is (= open? (get-in (dispatched db/default-db [::room-events/set-custom-combos-open open?])
                         [:ui :custom-combos-open?])))))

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
  (let [db (dispatched (assoc-in db/default-db [:ui :custom-combos-open?] true)
                       [::room-events/create-room])]
    (is (= :room (:active-panel db)))
    (testing "custom syntagmas start closed"
      (is (false? (get-in db [:ui :custom-combos-open?]))))
    (testing "fetching syntagmas"
      (is (= [[:dispatch [::room-events/fetch-combos]]
              [::fx/push-history :room]]
             @effects)))))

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
              :on-success [::room-events/combos-loaded 1]
              :on-failure [::room-events/combos-failed 1]}
             (select-keys request [:method :uri :params :on-success :on-failure]))))))

(deftest combos-response-test
  (let [db (assoc-in (room-db [] [] :loading) [:room :combo-request-id] 2)]
    (testing "combos-loaded"
      (let [db (dispatched db [::room-events/combos-loaded 2 {:combos ["x y" "z w"]}])]
        (is (= ["x y" "z w"] (get-in db [:room :combos])))
        (is (= :loaded (get-in db [:room :combo-status])))))
    (testing "combos-failed"
      (let [db (dispatched db [::room-events/combos-failed 2 {:status 0}])]
        (is (= :failed (get-in db [:room :combo-status])))
        (testing "custom syntagmas opens up"
          (is (true? (get-in db [:ui :custom-combos-open?]))))))
    (testing "ignore responses to older requests"
      (doseq [status [:loading :loaded :failed]
              event [[::room-events/combos-loaded 1 {:combos ["x y"]}]
                     [::room-events/combos-failed 1 {:status 0}]]]
        (let [db (assoc-in db [:room :combo-status] status)]
          (is (= db (dispatched db event))))))))

;; ==== START GAME ====
(deftest start-game-test
  (testing "enough teams and syntagmas"
    (let [db (dispatched (assoc (room-db ["A" "B"] [] :loaded) :saved-game {:phase :turn})
                         [::room-events/start-game])]
      (is (= :game (:active-panel db)))
      (is (nil? (:saved-game db)) "new game replaces the saved one")
      (is (= ["A" "B"] (map :name (get-in db [:game :teams]))))
      (is (= (set combos) (set (get-in db [:game :combos]))))
      (is (= now (get-in db [:game :started-at])))
      (testing "Back transitions to :leave-game instead of :room. Game is saved."
        (is (= [[::fx/replace-history :leave-game]
                [::fx/push-history :game]
                (saved-game/save-effect nil (:game db))]
               @effects)))))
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

(deftest action-now-test
  (testing "action gets time from ::now cofx"
    (is (= (+ now 60000)
           (get-in (dispatched (game-db) [::game-events/action {:type :ready}])
                   [:game :turn-ends-at])))))

(deftest action-timer-test
  (let [timer-effects (partial filterv (comp #{::fx/start-interval ::fx/stop-interval} first))
        [db ready-fx] (effects-of (game-db) [::game-events/action {:type :ready}])
        [db correct-fx] (effects-of db [::game-events/action {:type :correct}])
        [db tick-fx] (effects-of (assoc-in db [:game :turn-ends-at] now)
                                 [::game-events/action {:type :tick}])]
    (testing "pressing 'ready' starts the timer"
      (is (= [[::fx/start-interval {:id    :turn-timer
                                    :event [::game-events/action {:type :tick}]
                                    :ms    1000}]]
             (timer-effects ready-fx))))
    (testing "action during turn leaves timer alone"
      (is (= [] (timer-effects correct-fx))))
    (testing "time running out stops the timer"
      (is (= :next-team (get-in db [:game :phase])))
      (is (= [[::fx/stop-interval :turn-timer]] (timer-effects tick-fx))))))

(deftest action-saves-game-test
  (testing "changed game is saved"
    (let [[db fx] (effects-of (game-db) [::game-events/action {:type :ready}])]
      (is (some #{(saved-game/save-effect nil (:game db))} fx))
      (is (not-any? #{:http-xhrio} (map first fx)) "no stats before end"))))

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
    (testing "room reset, only teams stay"
      (is (= (assoc (:room db/default-db) :teams ["A" "B"]) (:room db))))
    (testing "check for new version"
      (is (= [[:dispatch [::events/check-version]]] @effects)))))

(deftest initialize-db-test
    (let [game (assoc (:game (game-db)) :started-at now)]
      (testing "saved game is resumable"
        (reset! stored-item {:format game-format-version :game game})
        (let [[db fx] (effects-of {} [::events/initialize-db])]
          (is (= :menu (:active-panel db)))
          (is (= game (:saved-game db)))
          (is (= [] fx))))
      (testing "unusable saved game is deleted"
        (reset! stored-item {:format 0 :game game})
        (let [[db fx] (effects-of {} [::events/initialize-db])]
          (is (nil? (:saved-game db)))
          (is (= [[::fx/remove-item saved-game/storage-key]] fx))))))

(deftest resume-game-test
  (let [turn (:game (dispatched (game-db) [::game-events/action {:type :ready}]))
        menu-db (assoc db/default-db :saved-game turn)]
    (testing "turn with leftover time continues"
      (let [[db fx] (effects-of menu-db [::game-events/resume-game])]
        (is (= turn (:game db)))
        (is (nil? (:saved-game db)))
        (is (= :game (:active-panel db)))
        (is (= ["A" "B"] (get-in db [:room :teams])))
        (is (= [::fx/start-interval ::fx/push-history ::fx/push-history] (map first fx)))
        (is (= [:leave-game :game] (map second (rest fx))))))
    (testing "timer finished. no timer"
      (let [[db fx] (effects-of (assoc-in menu-db [:saved-game :turn-ends-at] now)
                                [::game-events/resume-game])]
        (is (= :interrupted (get-in db [:game :phase])))
        (is (= [[::fx/push-history :leave-game] [::fx/push-history :game]] fx))))
    (testing "nothing happens when no saved game"
      (is (= [db/default-db []] (effects-of db/default-db [::game-events/resume-game]))))))

(deftest leave-game-saves-game-test
  (testing "resuming unfinished games"
    (is (= (:game (game-db))
           (:saved-game (dispatched (game-db) [::game-events/leave-game])))))
  (testing "no resuming on finished games"
    (is (nil? (:saved-game (dispatched (assoc-in (game-db) [:game :phase] :game-over)
                                       [::game-events/leave-game]))))))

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
      (is (some #{[::fx/remove-item saved-game/storage-key]} @effects) "saved game is removed")
      (is (= :post (:method request)))
      (is (= "/api/combo-stats" (:uri request)))
      (is (= (game/stats-request (:game db) "en_us") (:params request))))))

(deftest leave-game-during-turn-test
  (testing "stops turn timer"
    (is (= [[::fx/stop-interval :turn-timer]
            [:dispatch [::events/check-version]]]
           (second (effects-of (last-guess-db) [::game-events/leave-game]))))))

;; ==== HISTORY ====
(defn- moved
  "app-db and effects after browser moved to history entry of `panel`"
  [db panel]
  (effects-of db [::history-events/moved panel]))

(deftest back-outside-game-test
  (doseq [[from to] [[:new-game :menu] [:room :new-game] [:room :menu]]]
    (is (= [[:dispatch [::events/set-active-panel to]]]
           (second (moved (assoc db/default-db :active-panel from) to))))))

(deftest entry-of-active-panel-test
  (doseq [panel [:menu :new-game :room]]
    (let [db (assoc db/default-db :active-panel panel)]
      (is (= [db []] (moved db panel))))))

(deftest forward-and-reload-test
  (testing "entries that don't fit the active panel are left again"
    (doseq [[active-panel panel] [[:menu :new-game] [:menu :room] [:menu :leave-game]
                                  [:menu :game] [:new-game :room]]]
      (let [db (assoc db/default-db :active-panel active-panel)]
        (is (= [db [[::fx/go-history -1]]] (moved db panel)))))))

(deftest back-in-game-test
  (let [[db fx] (moved (game-db) :leave-game)]
    (testing "first Back only shows the message"
      (is (true? (get-in db [:ui :leaving-game?])))
      (is (= (:game (game-db)) (:game db)))
      (is (= [] fx)))
    (testing "second Back leaves the game"
      (is (= [[:dispatch [::game-events/leave-game]]
              [::fx/go-history -1]]
             (second (moved db :new-game)))))
    (testing "already at the menu entry, so not one more back"
      (is (= [[:dispatch [::game-events/leave-game]]]
             (second (moved db :menu)))))
    (testing "a tap hides the message and restores the entry"
      (is (= [(game-db) [[::fx/push-history :game]]]
             (effects-of db [::game-events/stay-in-game]))))
    (testing "Forward hides the message"
      (is (= [(game-db) []] (moved db :game))))
    (testing "leaving resets the message"
      (is (false? (get-in (dispatched db [::game-events/leave-game]) [:ui :leaving-game?]))))))

(deftest stay-in-game-test
  (testing "does nothing without the message"
    (is (= [(game-db) []] (effects-of (game-db) [::game-events/stay-in-game])))))

(deftest back-after-game-over-test
  (testing "leaves game without the message"
    (is (= [[:dispatch [::game-events/leave-game]]
            [::fx/go-history -1]]
           (second (moved (assoc-in (game-db) [:game :phase] :game-over) :leave-game))))))
