(ns chilli-sintagma.events.game
  (:require [re-frame.core :as rf]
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

(rf/reg-event-fx
 ::action
 [(rf/inject-cofx ::now)]
 (fn [{:keys [db now]} [_ action]]
   (let [game (:game db)
         new-game (game/act game (assoc action :now now))]
     {:db (assoc db :game new-game)
      :fx [(when-let [effect (timer-effect game new-game)]
             [effect])]})))

(rf/reg-event-fx
 ::leave-game
 (fn [{:keys [db]} _]
   {:db (-> db
            (assoc :game nil :active-panel :menu)
            (update :room assoc
                    :combos []
                    :custom-combos []
                    :combo-status nil))}))
