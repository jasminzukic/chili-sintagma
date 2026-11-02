(ns chilli-sintagma.views
  (:require
   [re-frame.core :as rf]
   [chilli-sintagma.subs :as subs]))

(defn home-panel []
  [:div
   [:h1 "Chilli Sintagma"]
   [:p "Party game for smart people"]])

(defn main-panel []
  (let [active-panel @(rf/subscribe [::subs/active-panel])]
    (case active-panel
      :home [home-panel]
      [:div "Unknown panel"])))
