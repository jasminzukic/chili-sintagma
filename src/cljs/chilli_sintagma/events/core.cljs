(ns chilli-sintagma.events.core
  (:require
   [re-frame.core :as rf]
   [chilli-sintagma.config :as config]
   [chilli-sintagma.db :as db]))

(rf/reg-event-db
 ::initialize-db
 (fn [_ _]
   (if config/debug?
     (merge-with merge db/default-db db/dev-db)
     db/default-db)))

(rf/reg-event-db
 ::set-active-panel
 (fn [db [_ panel]]
   (assoc db :active-panel panel)))
