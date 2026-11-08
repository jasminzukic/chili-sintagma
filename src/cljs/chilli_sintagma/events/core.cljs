(ns chilli-sintagma.events.core
  (:require
   [re-frame.core :as rf]
   [chilli-sintagma.db :as db]))

(rf/reg-event-db
 ::initialize-db
 (fn [_ _]
   db/default-db))

(rf/reg-event-db
 ::set-active-panel
 (fn [db [_ panel]]
   (assoc db :active-panel panel)))
