(ns chilli-sintagma.events.new-game
  (:require [re-frame.core :as rf]))

(rf/reg-event-db
 ::set-settings-field
 (fn [db [_ field value]]
   (assoc-in db [:settings field] value)))
