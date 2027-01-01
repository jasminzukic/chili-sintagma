(ns chili-sintagma.subs.room
  (:require [re-frame.core :as rf]
            [chili-sintagma.game :as game]
            [chili-sintagma.subs.new-game :as new-game-subs]))

(rf/reg-sub ::teams               :-> #(get-in % [:room :teams]))
(rf/reg-sub ::custom-combos       :-> #(get-in % [:room :custom-combos]))
(rf/reg-sub ::combo-status        :-> #(get-in % [:room :combo-status]))
(rf/reg-sub ::team-input          :-> #(get-in % [:ui :team-input]))
(rf/reg-sub ::team-error          :-> #(get-in % [:ui :team-error]))
(rf/reg-sub ::custom-combos-open? :-> #(get-in % [:ui :custom-combos-open?]))
(rf/reg-sub ::combo-input         :-> #(get-in % [:ui :combo-input]))
(rf/reg-sub ::combo-error         :-> #(get-in % [:ui :combo-error]))

(rf/reg-sub ::custom-combo-count :<- [::custom-combos] :-> count)
(rf/reg-sub ::enough-teams?      :<- [::teams] :-> game/enough-teams?)
(rf/reg-sub ::missing-combos
            :<- [::custom-combos]
            :<- [::new-game-subs/combo-amount]
            (fn [[custom-combos combo-amount] _]
              (game/missing-combos combo-amount custom-combos)))
(rf/reg-sub ::enough-combos?
            :<- [::custom-combos]
            :<- [::new-game-subs/combo-amount]
            :<- [::combo-status]
            (fn [[custom-combos combo-amount combo-status] _]
              (game/enough-combos? combo-amount custom-combos combo-status)))

(rf/reg-sub ::can-start?
            :<- [::enough-teams?]
            :<- [::enough-combos?]
            (fn [[enough-teams? enough-combos?] _]
              (and enough-teams? enough-combos?)))
