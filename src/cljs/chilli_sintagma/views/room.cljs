(ns chilli-sintagma.views.room
  (:require [clojure.string :as str]
            [re-frame.core :as rf]
            [chilli-sintagma.events.core :as events]
            [chilli-sintagma.events.room :as room-events]
            [chilli-sintagma.subs.core :as subs]
            [chilli-sintagma.views.components :as components]))

(defn- custom-combo-input [combo-input]
  [:form.input-button-row
   {:on-submit #(do (.preventDefault %)
                    (rf/dispatch [::room-events/add-custom-combo]))}
   [:input {:id          "custom-combo"
            :type        "text"
            :placeholder "e.g. chilli syntagma"
            :value       combo-input
            :on-change #(rf/dispatch [::room-events/set-combo-input (.. % -target -value)])}]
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
           :on-click #(rf/dispatch [::room-events/remove-custom-combo i])}
          "×"]])
      custom-combos)]))

(defn- custom-combo-field [combo-input combo-error custom-combos]
  [:div.form-group
   [custom-combo-field-label custom-combos]
   [custom-combo-input combo-input]
   (when combo-error
     [:p.form-error (combo-input-error->message combo-error)])
   [custom-combo-list custom-combos]])

(defn room-panel []
  (let [{:keys [custom-combos]}           @(rf/subscribe [::subs/room])
        {:keys [combo-input combo-error]} @(rf/subscribe [::subs/ui])]
    [:div.page
     [components/title]
     [:div.lobby-section
      [:h2.lobby-label "Add team names and (optionally) your own syntagmas:"]
      [:div.new-game-form
       [custom-combo-field combo-input combo-error custom-combos]]]
     [:button.menu-btn.menu-btn--primary
      {:on-click #(rf/dispatch [::room-events/start-game])}
      "Start game"]
     [:button.menu-btn.menu-btn--ghost
      {:on-click #(rf/dispatch [::events/set-active-panel :new-game])}
      "Back"]]))
