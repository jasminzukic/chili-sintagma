(ns chili-sintagma.events.game
  (:require [ajax.core :as ajax]
            [re-frame.core :as rf]
            [day8.re-frame.http-fx]
            [chili-sintagma.db :as db]
            [chili-sintagma.fx :as fx]
            [chili-sintagma.game :as game]
            [chili-sintagma.events.core :as events]
            [chili-sintagma.saved-game :as saved-game]))

(def ^:private turn-timer
  {:id :turn-timer
   :event [::action {:type :tick}]
   :ms 1000})

(defn- timer-effect [old-game new-game]
  (let [was-turn? (= :turn (:phase old-game))
        is-turn? (= :turn (:phase new-game))]
    (cond
      (and is-turn? (not was-turn?)) [::fx/start-interval turn-timer]
      (and was-turn? (not is-turn?)) [::fx/stop-interval (:id turn-timer)])))

(defn- stats-effect [old-game new-game language]
  (when (and (= :game-over (:phase new-game))
             (not= :game-over (:phase old-game)))
    [:http-xhrio {:method          :post
                  :uri             "/api/combo-stats"
                  :params          (game/stats-request new-game language)
                  :format          (ajax/json-request-format)
                  :response-format (ajax/text-response-format) ;; 204 with and empty body
                  :timeout         10000
                  :on-success      [::stats-sent]
                  :on-failure      [::stats-failed]}]))

;; mandatory handlers. Needed only for http-fx to not complain
(rf/reg-event-fx ::stats-sent (fn [_ _] {}))
(rf/reg-event-fx ::stats-failed (fn [_ _] {}))

(rf/reg-event-fx
 ::action
 [(rf/inject-cofx ::fx/now)]
 (fn [{:keys [db now]} [_ action]]
   (let [game (:game db)
         new-game (game/act game (assoc action :now now))]
     {:db (assoc db :game new-game)
      :fx [(timer-effect game new-game)
           (saved-game/save-effect game new-game)
           (stats-effect game new-game (get-in db [:settings :language]))]})))

(rf/reg-event-fx
 ::stay-in-game
 (fn [{:keys [db]} _]
   (if (get-in db [:ui :leaving-game?])
     {:db (assoc-in db [:ui :leaving-game?] false)
      :fx [[::fx/push-history :game]]}
     {})))

(rf/reg-event-fx
 ::resume-game
 [(rf/inject-cofx ::fx/now)]
 (fn [{:keys [db now]} _]
   (if-let [saved-game (:saved-game db)]
     (let [game (game/resume saved-game now)]
       {:db (-> db
                (assoc :game game
                       :saved-game nil
                       :active-panel :game)
                (assoc-in [:room :teams] (mapv :name (:teams game))))
        :fx [(timer-effect nil game)
               ;; same as ::start-game, for Back to work the same
             [::fx/push-history :leave-game]
             [::fx/push-history :game]]})
     {})))

(rf/reg-event-fx
 ::leave-game
 (fn [{:keys [db]} _]
   {:db (-> db
            (assoc :game nil
                   :saved-game (when-not (= :game-over (get-in db [:game :phase]))
                                 (:game db))
                   :active-panel :menu
                   :room (assoc (:room db/default-db)
                                :teams (get-in db [:room :teams])))
            (assoc-in [:ui :leaving-game?] false))
    :fx [(timer-effect (:game db) nil)
         [:dispatch [::events/check-version]]]}))
