(ns chilli-sintagma.core
  (:require [reagent.dom.client :as rdom]
            [re-frame.core :as rf]
            [chilli-sintagma.events.core :as events]
            [chilli-sintagma.views.core :as views]))

(defonce root
  (delay (rdom/create-root (.getElementById js/document "app"))))

(defn ^:dev/after-load mount-root []
  (rf/clear-subscription-cache!)
  (rdom/render @root [views/main-panel]))

(defn init []
  (rf/dispatch-sync [::events/initialize-db])
  (mount-root))
