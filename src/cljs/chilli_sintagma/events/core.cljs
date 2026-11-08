(ns chilli-sintagma.events.core
  (:require
   [re-frame.core :as re-frame]
   [chilli-sintagma.db :as db]))

(re-frame/reg-event-db
 ::initialize-db
 (fn [_ _]
   db/default-db))
