(ns chili-sintagma.views.room
  (:require [clojure.string :as str]
            [re-frame.core :as rf]
            [chili-sintagma.format :as format]
            [chili-sintagma.limits :refer [limits]]
            [chili-sintagma.events.core :as events]
            [chili-sintagma.events.room :as room-events]
            [chili-sintagma.subs.room :as room-subs]
            [chili-sintagma.views.components :as components]))

;; ==== COMMON LIST FIELD FNs ====
(defn- list-field-input [{:keys [id aria-label hint placeholder input-sub on-add on-change]}]
  (let [value @(rf/subscribe input-sub)]
    [:form.input-button-row
     {:on-submit #(do (.preventDefault %)
                      (rf/dispatch on-add))}
     [:input {:id          id
              :type        "text"
              :placeholder placeholder
              :aria-label  aria-label
              :aria-describedby (when hint (str id "-hint"))
              :value       value
              :on-change #(rf/dispatch (conj on-change (.. % -target -value)))}]
     [:button.menu-btn.menu-btn--secondary.menu-btn--small {:type "submit"} "Add"]]))

(defn- list-field-error [{:keys [error-sub error->message]}]
  (when-let [error @(rf/subscribe error-sub)]
    [:p.form-error (error->message error)]))

(defn- list-field-items [{:keys [item-name show-item items-sub on-remove]
                          :or   {show-item identity}}]
  (let [items @(rf/subscribe items-sub)]
    (when (seq items)
      [:ul.entry-list
       (map-indexed
        (fn [i item]
          ^{:key item}
          [:li.entry-list-item
           [:span (show-item item)]
           [:button.entry-list-item__remove
            {:type       "button"
             :aria-label (str "Remove " item-name " " (inc i))
             :on-click   #(rf/dispatch (conj on-remove i))}
            "×"]])
        items)])))

(defn- list-field [{:keys [id label hint] :as opts}]
  [:div.form-group
   (when label
     [:label {:for id} label])
   (when hint
     [:p.form-hint {:id (str id "-hint")} hint])
   [list-field-input opts]
   [list-field-error opts]
   [list-field-items opts]])

;; ==== TEAMS ====
(def ^:private team-error->message
  {:too-many (str "Up to " (get-in limits [:team-amount :max]) " teams")
   :too-short (str "Team name too short. At least "
                   (get-in limits [:team-name-length :min])
                   " characters")
   :too-long (str "Team name too long. Only up to "
                  (get-in limits [:team-name-length :max])
                  " characters")
   :invalid "Only letters and spaces allowed"
   :duplicate "This team name already exists"})

(defn- team-name-field []
  (let [min-team-amount (get-in limits [:team-amount :min])]
    [list-field
     {:id             "teams"
      :label          (str "Add at least " min-team-amount " teams")
      :placeholder    "Team name"
      :item-name      "team"
      :error->message team-error->message
      :input-sub      [::room-subs/team-input]
      :error-sub      [::room-subs/team-error]
      :items-sub      [::room-subs/teams]
      :on-add         [::room-events/add-team]
      :on-change      [::room-events/set-team-input]
      :on-remove      [::room-events/remove-team]}]))

;; ==== COMBOS ====
(def ^:private combo-input-error->message
  {:too-many (str "Up to " (get-in limits [:combo-amount :max]) " syntagmas")
   :invalid "Two words separated by space (letters, - and ' only)"
   :duplicate "This syntagma already exists"})

(defn- mask-combo [combo]
  (str/replace combo #"\S" "•"))

(defn- custom-combo-field-label []
  (let [custom-combo-count @(rf/subscribe [::room-subs/custom-combo-count])]
    (if (pos? custom-combo-count)
      (str "Custom syntagmas (" custom-combo-count " added)")
      "Add your own devious syntagmas (optional)")))

(defn- custom-combo-field []
  [:details.expandable
   {:open      @(rf/subscribe [::room-subs/custom-combos-open?])
    :on-toggle #(rf/dispatch [::room-events/set-custom-combos-open (.. % -target -open)])}
   [:summary [:span.expandable__label [custom-combo-field-label]]]
   [list-field
    {:id             "custom-combo"
     :aria-label     "Custom syntagma"
     :hint           "These words are saved on our server after the game, so don't enter personal data if you care about your privacy."
     :placeholder    "e.g. chilli syntagma"
     :item-name      "syntagma"
     :show-item      mask-combo
     :error->message combo-input-error->message
     :input-sub      [::room-subs/combo-input]
     :error-sub      [::room-subs/combo-error]
     :items-sub      [::room-subs/custom-combos]
     :on-add         [::room-events/add-custom-combo]
     :on-change      [::room-events/set-combo-input]
     :on-remove      [::room-events/remove-custom-combo]}]])

;; ==== ROOM ====
(defn- combo-failed-message []
  (let [missing @(rf/subscribe [::room-subs/missing-combos])
        combo-status @(rf/subscribe [::room-subs/combo-status])]
    (when (and (= :failed combo-status)
               (pos? missing))
      [:div.status-row
       [:p.form-error (str "Couldn't load syntagmas. Try again or add "
                           missing " more custom "
                           (format/maybe-plural missing "syntagma") ".")]
       [:button.menu-btn.menu-btn--secondary.menu-btn--small
        {:type "button"
         :on-click #(rf/dispatch [::room-events/fetch-combos])}
        "Try again"]])))

(defn- start-game-button []
  [:button.menu-btn.menu-btn--primary
   {:disabled (not @(rf/subscribe [::room-subs/can-start?]))
    :on-click #(rf/dispatch [::room-events/start-game])}
   "Start game"])

(defn room-panel []
  [:div.page
   [components/title]
   [:div.panel-section
    [:div.panel-form
     [team-name-field]
     [custom-combo-field]
     [combo-failed-message]]]
   [:div.menu
    [start-game-button]
    [:button.menu-btn.menu-btn--ghost
     {:on-click #(rf/dispatch [::events/go-back])}
     "Back"]]])
