(ns chilli-sintagma.views.new-game
  (:require [re-frame.core :as rf]
            [chilli-sintagma.limits :refer [limits]]
            [chilli-sintagma.events.core :as events]
            [chilli-sintagma.events.new-game :as new-game-events]
            [chilli-sintagma.events.room :as room-events]
            [chilli-sintagma.subs.new-game :as new-game-subs]
            [chilli-sintagma.views.components :as components]))

(defn- combo-amount-field []
  (let [combo-amount @(rf/subscribe [::new-game-subs/combo-amount])
        min-combo-amount (get-in limits [:combo-amount :min])
        max-combo-amount (get-in limits [:combo-amount :max])]
    [:div.form-group
     [:label {:for "combo-count"}
      (str "Total number of syntagmas (min " min-combo-amount ", max " max-combo-amount ")")]
     [:input {:id        "combo-count"
              :type      "number"
              :min       min-combo-amount
              :max       max-combo-amount
              :value     (or combo-amount "")
              :on-change #(rf/dispatch [::new-game-events/set-settings-field :combo-amount
                                        (parse-long (.. % -target -value))])}]]))

(defn- turn-duration-field []
  (let [turn-duration @(rf/subscribe [::new-game-subs/turn-duration])
        min-turn-duration (get-in limits [:turn-duration :min])
        max-turn-duration (get-in limits [:turn-duration :max])]
    [:div.form-group
     [:label {:for "turn-duration"}
      (str "Time per turn (min " min-turn-duration "s, max " max-turn-duration "s)")]
     [:input {:id "turn-duration"
              :type "number"
              :min min-turn-duration
              :max max-turn-duration
              :step 1
              :value (or turn-duration "")
              :on-change #(rf/dispatch [::new-game-events/set-settings-field :turn-duration
                                        (parse-long (.. % -target -value))])}]]))

(defn- create-room-button []
  [:button.menu-btn.menu-btn--primary
   {:disabled (not @(rf/subscribe [::new-game-subs/settings-valid?]))
    :on-click #(rf/dispatch [::room-events/create-room])}
   "Create room"])

(defn new-game-panel []
  [:div.page
   [components/title]
   [:div.panel-section
    [:h2.panel-label "Game options:"]
    [:div.panel-form
     [combo-amount-field]
     [turn-duration-field]]]
   [create-room-button]
   [:button.menu-btn.menu-btn--ghost
    {:on-click #(rf/dispatch [::events/set-active-panel :menu])}
    "Back"]])
