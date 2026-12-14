(ns chilli-sintagma.views.new-game
  (:require [re-frame.core :as rf]
            [chilli-sintagma.limits :refer [limits]]
            [chilli-sintagma.events.core :as events]
            [chilli-sintagma.events.new-game :as new-game-events]
            [chilli-sintagma.events.room :as room-events]
            [chilli-sintagma.subs.new-game :as new-game-subs]
            [chilli-sintagma.views.components :as components]))

(defn- number-setting-field
  "Number input for settings `field`, limited by its entry in `limits`"
  [{:keys [field label unit sub]}]
  (let [value @(rf/subscribe sub)
        {lo :min hi :max} (limits field)
        id (name field)]
    [:div.form-group
     [:label {:for id}
      (str label " (min " lo unit ", max " hi unit ")")]
     [:input {:id        id
              :type      "number"
              :min       lo
              :max       hi
              :step      1
              :value     (or value "")
              :on-change #(rf/dispatch [::new-game-events/set-settings-field field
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
     [number-setting-field {:field :combo-amount
                            :label "Total number of syntagmas"
                            :sub   [::new-game-subs/combo-amount]}]
     [number-setting-field {:field :turn-duration
                            :label "Time per turn"
                            :unit  "s"
                            :sub   [::new-game-subs/turn-duration]}]]]
   [create-room-button]
   [:button.menu-btn.menu-btn--ghost
    {:on-click #(rf/dispatch [::events/set-active-panel :menu])}
    "Back"]])
