(ns chili-sintagma.views.game
  (:require [clojure.string :as str]
            [re-frame.core :as rf]
            [chili-sintagma.combo-format :refer [words]]
            [chili-sintagma.events.core :as events]
            [chili-sintagma.events.game :as game-events]
            [chili-sintagma.format :as format]
            [chili-sintagma.subs.game :as game-subs]
            [chili-sintagma.views.components :as components]))

(defn- scoreboard [{:keys [mark-winners?]}]
  (let [scores @(rf/subscribe [::game-subs/scoreboard])
        within-winner-set? (set (map :name @(rf/subscribe [::game-subs/winners])))]
    [:ol.scoreboard
     (for [{:keys [name score skips]} scores]
       ^{:key name}
       [:li.scoreboard__row
        {:class (when (and mark-winners? (within-winner-set? name))
                  "scoreboard__row--winner")}
        [:span.scoreboard__name name]
        [:span.scoreboard__score score]
        [:span.scoreboard__skips (format/skips skips)]])]))

(defn- team-info []
  (let [team @(rf/subscribe [::game-subs/current-team])
        leftover? @(rf/subscribe [::game-subs/leftover-time?])
        seconds @(rf/subscribe [::game-subs/seconds-left])]
    [:div.card-section
     [:p.panel-label "Next team to play"]
     [:p.next-team (:name team)]
     (when leftover?
       [:p.leftover-time (str seconds " seconds left from the last round")])]))

(defn- pass-button []
  (let [team @(rf/subscribe [::game-subs/next-team])]
    [:button.menu-btn.menu-btn--secondary
     {:on-click #(rf/dispatch [::game-events/action {:type :pass}])}
     (str "Let " (:name team) " start")]))

(defn- ready-actions []
  (let [can-pass? @(rf/subscribe [::game-subs/can-pass?])]
    [:div.menu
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
     [:section.card
      [:div.card-section
       [:h2.round-number (str "Round " round-number)]
       [:p.round-name (:name round)]
       [:p.round-rule (:rule round)]]
      [team-info]]
     [ready-actions]
     (when (> round-number 1)
       [:section.scores
        [:h3.panel-label "Scores"]
        [scoreboard]])]))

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
      [:p.turn-combo
       (for [[i word] (map-indexed vector (words combo))]
         ^{:key i}
         [:span.turn-combo__word word])]]
     [:div.menu
      [:button.menu-btn.menu-btn--primary
       {:on-click #(rf/dispatch [::game-events/action {:type :correct}])}
       "Correct"]]]))

(defn- next-team []
  [:div.page
   [components/title]
   [:section.card
    [:div.card-section
     [:h2.round-number "Time's up!"]]
    [team-info]]
   [ready-actions]])

(defn- interrupted []
  (let [team @(rf/subscribe [::game-subs/current-team])
        next-team @(rf/subscribe [::game-subs/next-team])
        seconds @(rf/subscribe [::game-subs/seconds-left])]
    [:div.page
     [components/title]
     [:section.card
      [:div.card-section
       [:h2.round-number "Time ran out while you were away"]]
      [:div.card-section
       [:p.panel-label "Current team"]
       [:p.next-team (:name team)]]]
     [:div.menu
      [:button.menu-btn.menu-btn--primary
       {:on-click #(rf/dispatch [::game-events/action {:type :continue}])}
       (str "Continue with " seconds " " (format/maybe-plural seconds "second"))]
      [:button.menu-btn.menu-btn--secondary
       {:on-click #(rf/dispatch [::game-events/action {:type :pass}])}
       (str "Pass to " (:name next-team))]]]))

(defn- combo-stats []
  (let [rows @(rf/subscribe [::game-subs/combo-stats-rows])]
    [:details.scores.expandable
     [:summary
      [:h3.panel-label.expandable__label "Game statistics"]]
     [:ol.combo-stats
      (for [{:keys [combo total-ms skips rounds]} rows]
        ^{:key combo}
        [:li.combo-stats__row
         [:div.combo-stats__main
          [:span.combo-stats__combo combo]
          [:span.combo-stats__total (format/ms->clock total-ms)]
          [:span.combo-stats__skips (format/skips skips)]]
         [:div.combo-stats__rounds
          (for [{:keys [id short-name ms]} rounds]
            ^{:key id}
            [:span (str short-name " " (format/ms->clock ms))])]])]]))

(defn- game-over []
  (let [winners @(rf/subscribe [::game-subs/winners])]
    [:div.page
     [components/title]
     [:section.card
      [:div.card-section
       [:h2.round-number "Game over"]]
      [:div.card-section
       [:p.panel-label (if (next winners) "Winners" "Winner")]
       [:p.next-team (str/join ", " (map :name winners))]]]
     [:section.scores
      [:h3.panel-label "Final scores"]
      [scoreboard {:mark-winners? true}]]
     [:button.menu-btn.menu-btn--primary
      {:on-click #(rf/dispatch [::events/go-back])}
      "Main menu"]
     [combo-stats]]))

(defn game-panel []
  (let [leaving? @(rf/subscribe [::game-subs/leaving-game?])]
    [:div.game {:on-click (when leaving? #(rf/dispatch [::game-events/stay-in-game]))}
     (when leaving?
       [:p.leave-message {:role "alert"}
        "Press Back one more time to leave the game. You can resume it from the main menu."])
     (case @(rf/subscribe [::game-subs/phase])
       :round-intro [round-intro]
       :turn        [turn]
       :next-team   [next-team]
       :game-over   [game-over]
       :interrupted [interrupted]
       [:div "Unknown phase"])]))
