(ns chili-sintagma.events.core
  (:require [ajax.core :as ajax]
            [re-frame.core :as rf]
            [day8.re-frame.http-fx]
            [chili-sintagma.config :as config]
            [chili-sintagma.db :as db]
            [chili-sintagma.fx :as fx]))

(rf/reg-event-db
 ::initialize-db
 (fn [_ _]
   (if config/debug?
     (merge-with merge db/default-db db/dev-db)
     db/default-db)))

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

(def ^:private back-targets
  "Where the Back button leads to on each panel"
  {:new-game :menu
   :room :new-game})

(rf/reg-event-fx
 ::go-back
 (fn [{:keys [db]} _]
   {:fx [(when-let [target (back-targets (:active-panel db))]
           [:dispatch [::set-active-panel target]])]}))
