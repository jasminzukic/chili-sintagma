(ns chilli-sintagma.views.lobby
  (:require [re-frame.core :as rf]
            [chilli-sintagma.events.core :as events]
            [chilli-sintagma.views.components :as components]))


(defn new-game-panel []
  [:div {:class "page"}
   [components/title]
   [:p "New-game"]
   [:button {:class "menu-btn menu-btn--ghost"
             :on-click #(rf/dispatch [::events/set-active-panel :menu])}
    "Back"]])
