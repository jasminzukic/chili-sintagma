(ns chilli-sintagma.views.lobby
  (:require [re-frame.core :as rf]
            [chilli-sintagma.events.core :as events]
            [chilli-sintagma.events.lobby :as lobby-events]
            [chilli-sintagma.subs.core :as subs]
            [chilli-sintagma.views.components :as components]))

(defn- combo-field [{:keys [combo-amount custom-combos]}]
  (let [min-val (max 1 (count custom-combos))]
    [:div.form-group
     [:label {:for "combo-count"} "Total number of syntagmas"]
     [:input {:id        "combo-count"
              :type      "number"
              :min       min-val
              :max       50
              :value     (or combo-amount "")
              :on-change #(rf/dispatch [::lobby-events/set-game-field :combo-amount
                                        (parse-long (.. % -target -value))])}]]))

(defn new-game-panel []
  (let [game @(rf/subscribe [::subs/game])]
    [:div.page
     [components/title]
     [:div.lobby-section
      [:h2.lobby-label "Game options:"]
      [:div.new-game-form
       [combo-field game]]]
     [:button.menu-btn.menu-btn--ghost
      {:on-click #(rf/dispatch [::events/set-active-panel :menu])}
      "Back"]]))
