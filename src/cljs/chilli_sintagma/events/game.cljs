(ns chilli-sintagma.events.game
  (:require [re-frame.core :as rf]
            [chilli-sintagma.game :as game]))

(rf/reg-event-db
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

 ::action
 (fn [db [_ action]]
   (update db :game game/apply-action action)))
