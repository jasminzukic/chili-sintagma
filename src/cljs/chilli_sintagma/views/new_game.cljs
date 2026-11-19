(ns chilli-sintagma.views.new-game
  (:require [re-frame.core :as rf]
            [chilli-sintagma.db :as db]
            [chilli-sintagma.events.core :as events]
            [chilli-sintagma.events.new-game :as new-game-events]
            [chilli-sintagma.subs.new-game :as new-game-subs]
            [chilli-sintagma.views.components :as components]))

(defn- combo-amount-field []
  (let [combo-amount @(rf/subscribe [::new-game-subs/combo-amount])]
    [:div.form-group
     [:label {:for "combo-count"} "Total number of syntagmas"]
     [:input {:id        "combo-count"
              :type      "number"
              :min       db/min-combo-amount
              :max       db/max-combo-amount
              :value     (or combo-amount "")
              :on-change #(rf/dispatch [::new-game-events/set-settings-field :combo-amount
                                        (parse-long (.. % -target -value))])}]]))

(defn- turn-duration-field []
  (let [turn-duration @(rf/subscribe [::new-game-subs/turn-duration])]
    [:div.form-group
     [:label {:for "turn-duration"} "Time per round (seconds)"]
     [:input {:id "turn-duration"
              :type "number"
              :min db/min-turn-duration
              :max db/max-turn-duration
              :step 1
              :value (or turn-duration "")
              :on-change #(rf/dispatch [::new-game-events/set-settings-field :turn-duration
                                        (parse-long (.. % -target -value))])}]]))

(defn new-game-panel []
  [:div.page
   [components/title]
   [:div.panel-section
    [:h2.panel-label "Game options:"]
    [:div.panel-form
     [combo-amount-field]
     [turn-duration-field]]]
   [:button.menu-btn.menu-btn--primary
    {:on-click #(rf/dispatch [::events/set-active-panel :room])}
    "Create room"]
   [:button.menu-btn.menu-btn--ghost
    {:on-click #(rf/dispatch [::events/set-active-panel :menu])}
    "Back"]])
