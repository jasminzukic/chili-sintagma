(ns chilli-sintagma.subs.room
  (:require [re-frame.core :as rf]
            [chilli-sintagma.db :as db]
            [chilli-sintagma.subs.new-game :as new-game-subs]))

(rf/reg-sub ::teams         :-> #(get-in % [:room :teams]))
(rf/reg-sub ::custom-combos :-> #(get-in % [:room :custom-combos]))
(rf/reg-sub ::combo-status  :-> #(get-in % [:room :combo-status]))
(rf/reg-sub ::team-input    :-> #(get-in % [:ui :team-input]))
(rf/reg-sub ::team-error    :-> #(get-in % [:ui :team-error]))
(rf/reg-sub ::combo-input   :-> #(get-in % [:ui :combo-input]))
(rf/reg-sub ::combo-error   :-> #(get-in % [:ui :combo-error]))

(rf/reg-sub ::custom-combo-count :<- [::custom-combos] :-> count)
(rf/reg-sub ::enough-teams?      :<- [::teams] :-> #(db/within-limits? :team-amount (count %)))
(rf/reg-sub ::missing-combos
            :<- [::custom-combos]
            :<- [::new-game-subs/combo-amount]
            (fn [[custom-combos combo-amount] _]
              (max 0 (- combo-amount (count custom-combos)))))

(rf/reg-sub ::can-start?
            :<- [::enough-teams?]
            :<- [::combo-status]
            :<- [::missing-combos]
            (fn [[enough-teams? status missing] _]
              (and enough-teams?
                   (or (= :loaded status)
                       (zero? missing)))))
