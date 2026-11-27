(ns chilli-sintagma.views.room
  (:require [clojure.string :as str]
            [re-frame.core :as rf]
            [chilli-sintagma.db :as db]
            [chilli-sintagma.events.core :as events]
            [chilli-sintagma.events.room :as room-events]
            [chilli-sintagma.subs.room :as room-subs]
            [chilli-sintagma.views.components :as components]))

;; ==== COMMON LIST FIELD FNs ====
(defn- list-field-input [{:keys [id placeholder input-sub on-add on-change]}]
  (let [value @(rf/subscribe input-sub)]
    [:form.input-button-row
     {:on-submit #(do (.preventDefault %)
                      (rf/dispatch on-add))}
     [:input {:id          id
              :type        "text"
              :placeholder placeholder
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

(defn- list-field [{:keys [id label] :as opts}]
  [:div.form-group
   [:label {:for id} label]
   [list-field-input opts]
   [list-field-error opts]
   [list-field-items opts]])

;; ==== TEAMS ====
(def ^:private team-error->message
  {:too-many (str "Up to " (get-in db/limits [:team-amount :max]) " teams")
   :too-short (str "Team name too short. At least "
                   (get-in db/limits [:team-name-length :min])
                   " characters")
   :too-long (str "Team name too long. Only up to "
                  (get-in db/limits [:team-name-length :max])
                  " characters")
   :invalid "Only letters and spaces allowed"
   :duplicate "This team name already exists"})

(defn- team-name-input []
  (let [team-input @(rf/subscribe [::room-subs/team-input])]
    [:form.input-button-row
     {:on-submit #(do (.preventDefault %)
                      (rf/dispatch [::room-events/add-team]))}
     [:input {:id          "teams"
              :type        "text"
              :value       team-input
              :on-change #(rf/dispatch [::room-events/set-team-input (.. % -target -value)])}]
     [:button.menu-btn.menu-btn--secondary.menu-btn--small {:type "submit"} "Add"]]))

(defn- team-input-error-message []
  (let [team-error @(rf/subscribe [::room-subs/team-error])]
    (when team-error
      [:p.form-error (team-error->message team-error)])))

(defn- team-name-field-label []
  (let [min-team-amount (get-in db/limits [:team-amount :min])
        max-team-amount (get-in db/limits [:team-amount :max])]
    [:label {:for "teams"}
     (str "Add teams (min " min-team-amount ", max " max-team-amount ")")]))

(defn- team-list []
  (let [teams @(rf/subscribe [::room-subs/teams])]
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
        teams)])))

(defn- team-name-field []
  [:div.form-group
   [team-name-field-label]
   [team-name-input]
   [team-input-error-message]
   [team-list]])

;; ==== COMBOS ====
(def ^:private combo-input-error->message
  {:invalid "Two words separated by space"
   :duplicate "This syntagma already exists"})

(defn- custom-combo-input []
  (let [combo-input @(rf/subscribe [::room-subs/combo-input])]
    [:form.input-button-row
     {:on-submit #(do (.preventDefault %)
                      (rf/dispatch [::room-events/add-custom-combo]))}
     [:input {:id          "custom-combo"
              :type        "text"
              :placeholder "e.g. chilli syntagma"
              :value       combo-input
              :on-change #(rf/dispatch [::room-events/set-combo-input (.. % -target -value)])}]
     [:button.menu-btn.menu-btn--secondary.menu-btn--small {:type "submit"} "Add"]]))

(defn- custom-combo-field-label []
  (let [custom-combo-count @(rf/subscribe [::room-subs/custom-combo-count])]
    [:label {:for "custom-combo"}
     (if (pos? custom-combo-count)
       (str "Custom syntagmas (" custom-combo-count " added)")
       "Add your own custom syntagmas")]))

(defn- custom-combo-input-error-message []
  (let [combo-error @(rf/subscribe [::room-subs/combo-error])]
    (when combo-error
      [:p.form-error (combo-input-error->message combo-error)])))

(defn- custom-combo-list []
  (let [custom-combos @(rf/subscribe [::room-subs/custom-combos])]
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
        custom-combos)])))

(defn- custom-combo-field []
  [:div.form-group
   [custom-combo-field-label]
   [custom-combo-input]
   [custom-combo-input-error-message]
   [custom-combo-list]])

;; ==== ROOM ====
(defn- combo-failed-message []
  (let [missing @(rf/subscribe [::room-subs/missing-combos])
        combo-status @(rf/subscribe [::room-subs/combo-status])]
    (when (and (= :failed combo-status)
               (pos? missing))
      [:div.status-row
       [:p.form-error (str "Couldn't load syntagmas. Try again or add "
                           missing
                           " more custom syntagma"
                           (when (<= 2 missing) "s") ".")]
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
    [:h2.panel-label "Add team names and (optionally) your own syntagmas:"]
    [:div.panel-form
     [team-name-field]
     [custom-combo-field]
     [combo-failed-message]]]
   [:div.menu
    [start-game-button]
    [:button.menu-btn.menu-btn--ghost
     {:on-click #(rf/dispatch [::events/set-active-panel :new-game])}
     "Back"]]])
