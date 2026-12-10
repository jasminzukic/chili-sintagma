(ns chilli-sintagma.subs.new-game
  (:require [re-frame.core :as rf]
            [chilli-sintagma.limits :as limits]))

(rf/reg-sub ::combo-amount  :-> #(get-in % [:settings :combo-amount]))
(rf/reg-sub ::turn-duration :-> #(get-in % [:settings :turn-duration]))

(rf/reg-sub ::settings-valid? :<- [::combo-amount] :<- [::turn-duration]
            :-> (fn [[combo-amount turn-duration]]
                  (and (limits/within-limits? :combo-amount combo-amount)
                       (limits/within-limits? :turn-duration turn-duration))))
