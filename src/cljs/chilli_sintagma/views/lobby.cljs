(ns chilli-sintagma.views.lobby
  (:require [chilli-sintagma.views.components :as components]))


(defn new-game-panel []
  [:div {:class "page"}
   [components/title]
   [:p "New-game"]])
