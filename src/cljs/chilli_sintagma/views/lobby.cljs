(ns chilli-sintagma.views.lobby
  (:require [clojure.string :as str]
            [re-frame.core :as rf]
            [chilli-sintagma.db :as db]
            [chilli-sintagma.events.core :as events]
            [chilli-sintagma.events.lobby :as lobby-events]
            [chilli-sintagma.subs.core :as subs]
            [chilli-sintagma.views.components :as components]))

(defn- combo-amount-field [{:keys [combo-amount custom-combos]}]
  (let [min-val (max db/min-combo-amount (count custom-combos))]
    [:div.form-group
     [:label {:for "combo-count"} "Total number of syntagmas"]
     [:input {:id        "combo-count"
              :type      "number"
              :min       min-val
              :max       db/max-combo-amount
              :value     (or combo-amount "")
              :on-change #(rf/dispatch [::lobby-events/set-game-field :combo-amount
                                        (parse-long (.. % -target -value))])}]]))

(defn- custom-combo-input [combo-input]
  [:form.input-button-row
   {:on-submit #(do (.preventDefault %)
                    (rf/dispatch [::lobby-events/add-custom-combo]))}
   [:input {:id          "custom-combo"
            :type        "text"
            :placeholder "e.g. chilli syntagma"
            :value       combo-input
            :on-change #(rf/dispatch [::lobby-events/set-combo-input (.. % -target -value)])}]
   [:button.menu-btn.menu-btn--secondary {:type "submit"} "Add"]])

(defn- custom-combo-field-label [custom-combos]
  [:label {:for "custom-combo"}
   (let [added (count custom-combos)]
     (if (pos? added)
       (str "Custom syntagmas (" added " added)")
       "Add your own custom syntagmas"))])

(def ^:private combo-input-error->message
  {:invalid "Two words separated by space"
   :duplicate "This syntagma already exists"})

(defn- custom-combo-list [custom-combos]
  (when (seq custom-combos)
    [:ul.combo-list
     (map-indexed
      (fn [i combo]
        ^{:key i}
        [:li.combo-list-item
         [:span (str/replace combo #"\S" "•")]
         [:button.combo-list-item__remove
          {:type "button"
           :aria-label (str "Remove syntagma " (inc i))
           :on-click #(rf/dispatch [::lobby-events/remove-custom-combo i])}
          "×"]])
      custom-combos)]))

(defn- custom-combo-field [combo-input combo-error custom-combos]
  [:div.form-group
   [custom-combo-field-label custom-combos]
   [custom-combo-input combo-input]
   (when combo-error
     [:p.form-error (combo-input-error->message combo-error)])
   [custom-combo-list custom-combos]])

(defn- turn-duration-field [{:keys [turn-duration]}]
  [:div.form-group
   [:label {:for "turn-duration"} "Time per round (seconds)"]
   [:input {:id "turn-duration"
            :type "number"
            :min "20"
            :max "120"
            :step 1
            :value turn-duration
            :on-change #(rf/dispatch [::lobby-events/set-game-field :turn-duration
                                      (parse-long (.. % -target -value))])}]])

(defn new-game-panel []
  (let [settings   @(rf/subscribe [::subs/settings])
        {:keys [combo-input combo-error]} @(rf/subscribe [::subs/ui])]
    [:div.page
     [components/title]
     [:div.lobby-section
      [:h2.lobby-label "Game options:"]
      [:div.new-game-form
       [combo-amount-field  settings]
       [custom-combo-field  combo-input combo-error (:custom-combos settings)]
       [turn-duration-field settings]]]
     [:button.menu-btn.menu-btn--primary
      {:on-click #(rf/dispatch [::events/create-room])}
      "Create room"]
     [:button.menu-btn.menu-btn--ghost
      {:on-click #(rf/dispatch [::events/set-active-panel :menu])}
      "Back"]]))
