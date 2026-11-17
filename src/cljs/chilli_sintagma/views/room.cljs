(ns chilli-sintagma.views.room
  (:require [clojure.string :as str]
            [re-frame.core :as rf]
            [chilli-sintagma.events.core :as events]
            [chilli-sintagma.events.room :as room-events]
            [chilli-sintagma.subs.core :as subs]
            [chilli-sintagma.views.components :as components]))

;; ==== TEAMS ====
(def ^:private team-error->message
  {:blank "Empty team name"
   :too-long "Team name too long. Only up to 30 characters"
   :invalid "Only letters and spaces allowed"
   :duplicate "This team name already exists"})

(defn- team-name-input [team-input]
  [:form.input-button-row
   {:on-submit #(do (.preventDefault %)
                    (rf/dispatch [::room-events/add-team]))}
   [:input {:id          "teams"
            :type        "text"
            :value       team-input
            :on-change #(rf/dispatch [::room-events/set-team-input (.. % -target -value)])}]
   [:button.menu-btn.menu-btn--secondary {:type "submit"} "Add"]])

(defn- team-list [teams]
  (when (seq teams)
    [:ul.entry-list
     (map-indexed
      (fn [i team]
        ^{:key i}
        [:li.entry-list-item
         [:span team]
         [:button.entry-list-item__remove
          {:type "button"
           :aria-label (str "Remove team " (inc i))
           :on-click #(rf/dispatch [::room-events/remove-team i])}
          "×"]])
      teams)]))

(defn- team-name-field [{:keys [team-input team-error]} {:keys [teams]}]
  [:div.form-group
   [:label {:for "teams"} "Add teams"]
   [team-name-input team-input]
   (when team-error
     [:p.form-error (team-error->message team-error)])
   [team-list teams]])

;; ==== COMBOS ====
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
    [:ul.entry-list
     (map-indexed
      (fn [i combo]
        ^{:key i}
        [:li.entry-list-item
         [:span (str/replace combo #"\S" "•")]
         [:button.entry-list-item__remove
          {:type "button"
           :aria-label (str "Remove syntagma " (inc i))
           :on-click #(rf/dispatch [::room-events/remove-custom-combo i])}
          "×"]])
      custom-combos)]))

(defn- custom-combo-field [{:keys [combo-input combo-error]} {:keys [custom-combos]}]
  [:div.form-group
   [custom-combo-field-label custom-combos]
   [custom-combo-input combo-input]
   (when combo-error
     [:p.form-error (combo-input-error->message combo-error)])
   [custom-combo-list custom-combos]])


;; ==== ROOM ====
(defn room-panel []
  (let [room @(rf/subscribe [::subs/room])
        ui   @(rf/subscribe [::subs/ui])]
    [:div.page
     [components/title]
     [:div.lobby-section
      [:h2.lobby-label "Add team names and (optionally) your own syntagmas:"]
      [:div.new-game-form
       [team-name-field ui room]
       [custom-combo-field ui room]]]
     [:button.menu-btn.menu-btn--primary
      {:on-click #(rf/dispatch [::room-events/start-game])}
      "Start game"]
     [:button.menu-btn.menu-btn--ghost
      {:on-click #(rf/dispatch [::events/set-active-panel :new-game])}
      "Back"]]))
