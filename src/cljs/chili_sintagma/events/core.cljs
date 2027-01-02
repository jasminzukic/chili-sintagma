(ns chili-sintagma.events.core
  (:require [ajax.core :as ajax]
            [re-frame.core :as rf]
            [day8.re-frame.http-fx]
            [chili-sintagma.config :as config]
            [chili-sintagma.db :as db]
            [chili-sintagma.fx :as fx]
            [chili-sintagma.saved-game :as saved-game]))

(rf/reg-event-fx
 ::initialize-db
 [(rf/inject-cofx ::fx/now)
  (rf/inject-cofx ::fx/stored-item saved-game/storage-key)]
 (fn [{:keys [now stored-item]} _]
   (let [game (saved-game/usable-game stored-item now)
         initial-db (if config/debug?
                      (merge-with merge db/default-db db/dev-db)
                      db/default-db)]
     {:db (assoc initial-db :saved-game game)
      :fx [(when-not game [::fx/remove-item saved-game/storage-key])]})))

(rf/reg-event-fx
 ::check-version
 (fn [{:keys [db]} _]
   (when (= :menu (:active-panel db))
     {:http-xhrio {:method          :get
                   :uri             "/api/version"
                   :timeout         10000
                   :response-format (ajax/json-response-format {:keywords? true})
                   :on-success      [::version-loaded]
                   :on-failure      [::version-failed]}})))

(rf/reg-event-db
 ::version-loaded
 (fn [db [_ {:keys [version]}]]
   (assoc db :server-version version)))

(rf/reg-event-fx
 ::version-failed
 (fn [_ _] {}))

(rf/reg-event-fx ::reload-page (fn [_ _] {:fx [[::fx/reload-page]]}))

(rf/reg-event-fx
 ::set-active-panel
 (fn [{:keys [db]} [_ panel]]
   {:db (assoc db :active-panel panel)
    :fx [(when (= :menu panel) [:dispatch [::check-version]])]}))

(rf/reg-event-fx
 ::open-panel
 (fn [_ [_ panel]]
   {:fx [[:dispatch [::set-active-panel panel]]
         [::fx/push-history panel]]}))

(rf/reg-event-fx
 ::go-back
 (fn [_ _]
   {:fx [[::fx/go-history -1]]}))
