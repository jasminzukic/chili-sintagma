(ns chilli-sintagma.core
  (:require
   [reagent.dom.client :as rdom]
   [re-frame.core :as re-frame]
   [chilli-sintagma.events.core :as events]
   [chilli-sintagma.views.core :as views]
   [chilli-sintagma.config :as config]))

(defn dev-setup []
  (when config/debug?
    (println "dev mode")))

(defonce root 
  (delay (rdom/create-root (.getElementById js/document "app"))))

(defn ^:dev/after-load mount-root []
  (re-frame/clear-subscription-cache!)
  (rdom/render @root [views/main-panel]))

(defn init []
  (re-frame/dispatch-sync [::events/initialize-db])
  (dev-setup)
  (mount-root))
