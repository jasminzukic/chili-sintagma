(ns chili-sintagma.subs.game
  (:require [re-frame.core :as rf]
            [chili-sintagma.game :as game]))

(rf/reg-sub ::game :-> :game)

(rf/reg-sub ::phase            :<- [::game] :-> :phase)
(rf/reg-sub ::seconds-left     :<- [::game] :-> :seconds-left)
(rf/reg-sub ::round-number     :<- [::game] :-> (comp inc :round))
(rf/reg-sub ::current-round    :<- [::game] :-> game/current-round)
(rf/reg-sub ::current-team     :<- [::game] :-> game/current-team)
(rf/reg-sub ::current-combo    :<- [::game] :-> game/current-combo)
(rf/reg-sub ::scoreboard       :<- [::game] :-> game/scoreboard)
(rf/reg-sub ::can-skip?        :<- [::game] :-> game/can-skip?)
(rf/reg-sub ::leftover-time?   :<- [::game] :-> game/leftover-time?)
(rf/reg-sub ::can-pass?        :<- [::game] :-> game/can-pass?)
(rf/reg-sub ::next-team        :<- [::game] :-> game/next-team)
(rf/reg-sub ::winners          :<- [::game] :-> game/winners)
(rf/reg-sub ::combo-stats-rows :<- [::game] :-> game/combo-stats-rows)

(rf/reg-sub ::leaving-game?    :-> #(get-in % [:ui :leaving-game?]))
