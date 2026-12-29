(ns chili-sintagma.core
  (:require [reagent.dom.client :as rdom]
            [re-frame.core :as rf]
            [chili-sintagma.events.core :as events]
            [chili-sintagma.events.history :as history-events]
            [chili-sintagma.views.core :as views]))

(defn- history-moved []
  (rf/dispatch [::history-events/moved (or (keyword (.-state js/history)) :menu)]))

(defonce root
  (delay (rdom/create-root (.getElementById js/document "app"))))

(defn ^:dev/after-load mount-root []
  (rf/clear-subscription-cache!)
  (rdom/render @root [views/main-panel]))

(defn init []
  (rf/dispatch-sync [::events/initialize-db])
  (.addEventListener js/window "popstate" history-moved)
  (history-moved)                                 ;; after a reload, entry can be a later panel
  (.addEventListener js/document "visibilitychange"        ;; phone waking up, or tab switching
                     #(when-not (.-hidden js/document)
                        (rf/dispatch [::events/check-version])))
  (mount-root))
