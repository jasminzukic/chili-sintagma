(ns chilli-sintagma.events.lobby
  (:require [re-frame.core :as rf]))

(rf/reg-event-db
 ::set-game-field
 (fn [db [_ field value]]
   (assoc-in db [:game field] value)))
