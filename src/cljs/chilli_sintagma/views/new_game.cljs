(ns chilli-sintagma.views.new-game
  (:require [re-frame.core :as rf]
            [chilli-sintagma.db :as db]
            [chilli-sintagma.events.core :as events]
            [chilli-sintagma.events.new-game :as new-game-events]
            [chilli-sintagma.subs.core :as subs]
            [chilli-sintagma.views.components :as components]))

(defn- combo-amount-field [{:keys [combo-amount]}]
  [:div.form-group
   [:label {:for "combo-count"} "Total number of syntagmas"]
   [:input {:id        "combo-count"
            :type      "number"
            :min       db/min-combo-amount
            :max       db/max-combo-amount
            :value     (or combo-amount "")
            :on-change #(rf/dispatch [::new-game-events/set-settings-field :combo-amount
                                      (parse-long (.. % -target -value))])}]])

(defn- turn-duration-field [{:keys [turn-duration]}]
  [:div.form-group
   [:label {:for "turn-duration"} "Time per round (seconds)"]
   [:input {:id "turn-duration"
            :type "number"
            :min "20"
            :max "120"
            :step 1
            :value turn-duration
            :on-change #(rf/dispatch [::new-game-events/set-settings-field :turn-duration
                                      (parse-long (.. % -target -value))])}]])

(defn new-game-panel []
  (let [settings @(rf/subscribe [::subs/settings])]
    [:div.page
     [components/title]
     [:div.lobby-section
      [:h2.lobby-label "Game options:"]
      [:div.new-game-form
       [combo-amount-field settings]
       [turn-duration-field settings]]]
     [:button.menu-btn.menu-btn--primary
      {:on-click #(rf/dispatch [::events/set-active-panel :room])}
      "Create room"]
     [:button.menu-btn.menu-btn--ghost
      {:on-click #(rf/dispatch [::events/set-active-panel :menu])}
      "Back"]]))
