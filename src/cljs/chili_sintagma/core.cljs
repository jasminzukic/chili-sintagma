(ns chili-sintagma.core
  (:require [reagent.dom.client :as rdom]
            [re-frame.core :as rf]
            [chili-sintagma.events.core :as events]
            [chili-sintagma.views.core :as views]))

(defonce root
  (delay (rdom/create-root (.getElementById js/document "app"))))

(defn ^:dev/after-load mount-root []
  (rf/clear-subscription-cache!)
  (rdom/render @root [views/main-panel]))

(defn init []
  (rf/dispatch-sync [::events/initialize-db])
  ;; phone waking up, or tab switching
  (.addEventListener js/document "visibilitychange"
                     #(when-not (.-hidden js/document)
                        (rf/dispatch [::events/check-version])))
  (mount-root))
