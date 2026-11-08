(ns chilli-sintagma.views.core
  (:require
   [re-frame.core :as rf]
   [chilli-sintagma.subs :as subs]))

(defn menu-panel []
  [:div {:class "page"}
   [:div {:class "title-row"}
    [:h1 {:class "title"} "Chilli Sintagma"]
    [:img {:src "/favicon.svg" :width "52" :height "52" :class "mirrored" :alt ""}]]
   [:p {:class "subtitle"} "Party game for smart people"]
   [:nav {:class "menu"}
    [:button {:class "menu-btn menu-btn--primary"}
     "Start new game"]
    [:button {:class "menu-btn menu-btn--secondary"}
     "Join game"]]])

(defn main-panel []
  (let [active-panel @(rf/subscribe [::subs/active-panel])]
    (case active-panel
      :menu [menu-panel]
      [:div "Unknown panel"])))
