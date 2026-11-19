(ns chilli-sintagma.subs.room
  (:require [re-frame.core :as rf]
            [chilli-sintagma.db :as db]))

(rf/reg-sub ::teams         :-> #(get-in % [:room :teams]))
(rf/reg-sub ::custom-combos :-> #(get-in % [:room :custom-combos]))
(rf/reg-sub ::team-input    :-> #(get-in % [:ui :team-input]))
(rf/reg-sub ::team-error    :-> #(get-in % [:ui :team-error]))
(rf/reg-sub ::combo-input   :-> #(get-in % [:ui :combo-input]))
(rf/reg-sub ::combo-error   :-> #(get-in % [:ui :combo-error]))

(rf/reg-sub ::custom-combo-count :<- [::custom-combos] :-> count)
(rf/reg-sub ::enough-teams?      :<- [::teams] :-> #(db/within-limits? :team-amount (count %)))
