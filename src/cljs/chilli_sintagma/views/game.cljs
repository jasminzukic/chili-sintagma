(ns chilli-sintagma.views.game
  (:require [re-frame.core :as rf]
            [chilli-sintagma.events.game :as game-events]
            [chilli-sintagma.subs.game :as game-subs]
            [chilli-sintagma.views.components :as components]))

(defn- scoreboard []
  (let [scores @(rf/subscribe [::game-subs/scoreboard])]
    [:ol.scoreboard
     (for [{:keys [name score]} scores]
       ^{:key name}
       [:li.scoreboard__row 
        [:span name]
        [:span score]])]))

(defn- team-ready-prompt []
  (let [team @(rf/subscribe [::game-subs/current-team])]
    [:section.team-ready-prompt
     [:p.panel-label "Next team:"]
     [:p.next-team (:name team)]
     [:p.subtitle "Are you ready?"]
     [:button.menu-btn.menu-btn--primary
      {:on-click #(rf/dispatch [::game-events/action {:type :ready}])}
      "Ready!"]]))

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

(defn game-panel []
  (case @(rf/subscribe [::game-subs/phase])
    :round-intro [round-intro]
    :turn        [turn]
    :next-team   [next-team]
    [:div "Unknown phase"]))
