(ns chilli-sintagma.views.core
  (:require
   [re-frame.core :as rf]
   [chilli-sintagma.events.core :as events]
   [chilli-sintagma.subs.core :as subs]
   [chilli-sintagma.views.components :as components]
   [chilli-sintagma.views.lobby :as lobby]))

(defn menu-panel []
  [:div {:class "page"}
   [components/title]
   [:p {:class "subtitle"} "Party game for smart people"]
   [:nav {:class "menu"}
    [:button {:class "menu-btn menu-btn--primary"
              :on-click #(rf/dispatch [::events/set-active-panel :new-game])}
     "Start new game"]
    [:button {:class "menu-btn menu-btn--secondary"}
     "Join game"]]])

(defn main-panel []
  (let [active-panel @(rf/subscribe [::subs/active-panel])]
    (case active-panel
      :menu     [menu-panel]
      :new-game [lobby/new-game-panel]
      [:div "Unknown panel"])))

