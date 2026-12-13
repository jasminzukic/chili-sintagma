(ns chilli-sintagma.events.game
  (:require [ajax.core :as ajax]
            [re-frame.core :as rf]
            [day8.re-frame.http-fx]
            [chilli-sintagma.db :as db]
            [chilli-sintagma.game :as game]))

(rf/reg-cofx
 ::now
 (fn [cofx]
   (assoc cofx :now (js/Date.now))))

(defonce ^:private timer-id (atom nil))

(defn- clear-timer! []
  (some-> @timer-id js/clearInterval)
  (reset! timer-id nil))

(rf/reg-fx
 ::start-timer
 (fn [_]
   (clear-timer!)            ;; to not have two timers at once
   (reset! timer-id
           (js/setInterval #(rf/dispatch [::action {:type :tick}]) 1000))))

(rf/reg-fx ::stop-timer (fn [_] (clear-timer!)))

(defn- timer-effect [old-game new-game]
  (let [was-turn? (= :turn (:phase old-game))
        is-turn? (= :turn (:phase new-game))]
    (cond
      (and is-turn? (not was-turn?)) ::start-timer
      (and was-turn? (not is-turn?)) ::stop-timer)))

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
 [(rf/inject-cofx ::now)]
 (fn [{:keys [db now]} [_ action]]
   (let [game (:game db)
         new-game (game/act game (assoc action :now now))]
     {:db (assoc db :game new-game)
      :fx [(when-let [effect (timer-effect game new-game)]
             [effect])
           (stats-effect game new-game (get-in db [:settings :language]))]})))

(rf/reg-event-fx
 ::leave-game
 (fn [{:keys [db]} _]
   {:db (assoc db
               :game nil
               :active-panel :menu
               :room (assoc (:room db/default-db)
                            :teams (get-in db [:room :teams])))}))
