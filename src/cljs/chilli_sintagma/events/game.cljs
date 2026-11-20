(ns chilli-sintagma.events.game
  (:require [re-frame.core :as rf]
            [chilli-sintagma.game :as game]))

(rf/reg-event-db
(rf/reg-cofx
 ::now
 (fn [cofx]
   (assoc cofx :now (js/Date.now))))

 ::action
 (fn [db [_ action]]
   (update db :game game/apply-action action)))
