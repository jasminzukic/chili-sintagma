(ns chilli-sintagma.views.game
  (:require [clojure.string :as str]
            [re-frame.core :as rf]
            [chilli-sintagma.events.game :as game-events]
            [chilli-sintagma.subs.game :as game-subs]
            [chilli-sintagma.views.components :as components]))

(defn- scoreboard [{:keys [mark-winners?]}]
  (let [scores @(rf/subscribe [::game-subs/scoreboard])
        top-score @(rf/subscribe [::game-subs/top-score])]
    [:ol.scoreboard
     (for [{:keys [name score]} scores]
       ^{:key name}
       [:li.scoreboard__row
        {:class (when (and mark-winners? (= score top-score))
                  "scoreboard__row--winner")}
        [:span name]
        [:span score]])]))

(defn- pass-button []
  (let [team @(rf/subscribe [::game-subs/next-team])]
    [:button.menu-btn.menu-btn--ghost
     {:on-click #(rf/dispatch [::game-events/action {:type :pass}])}
     (str "Give up the time, " (:name team) " plays")]))

(defn- team-ready-prompt []
  (let [team @(rf/subscribe [::game-subs/current-team])
        leftover? @(rf/subscribe [::game-subs/leftover-time?])
        can-pass? @(rf/subscribe [::game-subs/can-pass?])
        seconds @(rf/subscribe [::game-subs/seconds-left])]
    [:section.team-ready-prompt
     [:p.panel-label "Next team:"]
     [:p.next-team (:name team)]
     [:p.subtitle "Are you ready?"]
     (when leftover?
       [:p.leftover-time (str seconds " seconds left from the last round")])
     [:button.menu-btn.menu-btn--primary
      {:on-click #(rf/dispatch [::game-events/action {:type :ready}])}
      "Ready!"]
     (when can-pass?
       [pass-button])]))

(defn- round-intro []
  (let [round-number @(rf/subscribe [::game-subs/round-number])
        round @(rf/subscribe [::game-subs/current-round])]
    [:div.page
     [components/title]
     [:section.round-info
      [:h2.round-number (str "Round " round-number)]
      [:p.round-name (:name round)]
      [:p.round-rule (:rule round)]]
     [team-ready-prompt]
     [scoreboard]]))

(defn- turn []
  (let [seconds @(rf/subscribe [::game-subs/seconds-left])
        combo @(rf/subscribe [::game-subs/current-combo])
        can-skip? @(rf/subscribe [::game-subs/can-skip?])]
    [:div.page.page--centered.turn
     [:div.menu
      [:button.menu-btn.menu-btn--secondary
       {:disabled (not can-skip?)
        :on-click #(rf/dispatch [::game-events/action {:type :skip}])}
       (if  can-skip? "Skip" "No skip")]]
     [:div.turn__main
      [:p.turn-timer
       (for [[i digit] (map-indexed vector (str seconds))]
         ^{:key i}
         [:span.turn-timer__digit digit])]
      [:p.turn-combo combo]]
     [:div.menu
      [:button.menu-btn.menu-btn--primary
       {:on-click #(rf/dispatch [::game-events/action {:type :correct}])}
       "Correct"]]]))

(defn- next-team []
  [:div.page
   [components/title]
   [:section.round-info
    [:h2.round-number "Time's up!"]]
   [team-ready-prompt]])

(defn- game-over []
  (let [winners @(rf/subscribe [::game-subs/winners])]
    [:div.page
     [components/title]
     [:section.round-info
      [:h2.round-number "Game over"]
      [:p.panel-label (if (next winners) "Winners" "Winner")]
      [:p.next-team (str/join ", " (map :name winners))]]
     [scoreboard {:mark-winners? true}]
     [:button.menu-btn.menu-btn--primary
      {:on-click #(rf/dispatch [::game-events/leave-game])}
      "Main menu"]]))

(defn game-panel []
  (case @(rf/subscribe [::game-subs/phase])
    :round-intro [round-intro]
    :turn        [turn]
    :next-team   [next-team]
    :game-over   [game-over]
    [:div "Unknown phase"]))
