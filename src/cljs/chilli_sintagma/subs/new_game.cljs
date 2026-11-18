(ns chilli-sintagma.subs.new-game
  (:require [re-frame.core :as rf]))

(rf/reg-sub ::combo-amount  :-> #(get-in % [:settings :combo-amount]))
(rf/reg-sub ::turn-duration :-> #(get-in % [:settings :turn-duration]))
