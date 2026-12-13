(ns chilli-sintagma.helpers
  (:require [re-frame.core :as rf]
            [chilli-sintagma.db :as db]))


(def combos ["a b" "c d" "e f" "g h" "i j"])

(def quiet-warnings
  "fixture - re-frame warns on every subscribe outside of component."
  {:before #(rf/set-loggers! {:warn (fn [& _])})
   :after  #(rf/set-loggers! {:warn (.bind js/console.warn js/console)})})

(defn room-db
  "Room with combo-amount 5 and fetched combos"
  [teams custom-combos combo-status]
  (-> db/default-db
      (assoc-in [:settings :combo-amount] 5)
      (update :room assoc
              :teams teams
              :custom-combos custom-combos
              :combos combos
              :combo-status combo-status)))
