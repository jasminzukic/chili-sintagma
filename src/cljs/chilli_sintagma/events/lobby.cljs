(ns chilli-sintagma.events.lobby
  (:require [clojure.string :as str]
            [re-frame.core :as rf]))

(rf/reg-event-db
 ::set-game-field
 (fn [db [_ field value]]
   (assoc-in db [:game field] value)))

(rf/reg-event-db
 ::set-combo-input
 (fn [db [_ value]]
   (assoc db :combo-form {:combo-input value :combo-error? false})))

(rf/reg-event-db
 ::add-custom-combo
 (fn [db _]
   (let [input (-> (get-in db [:combo-form :combo-input])
                   str/trim
                   (str/replace #"\s+" " ")
                   str/lower-case)
         valid-combo? (re-matches #"(?u)\p{L}+ \p{L}+" input)]
     (if valid-combo?
       (let [custom-combo-amount (inc (count (get-in db [:game :custom-combos])))]
         (-> (if (< (or (get-in db [:game :combo-amount]) 0)
                    custom-combo-amount)
               (assoc-in db [:game :combo-amount] custom-combo-amount)
               db)
             (update-in [:game :custom-combos] conj input)
             (assoc :combo-form {:combo-input "" :combo-error? false})))
       (assoc-in db [:combo-form :combo-error?] true)))))

(rf/reg-event-db
 ::remove-custom-combo
 (fn [db [_ idx]]
   (update-in db [:game :custom-combos]
              #(vec (keep-indexed (fn [i v] (when (not= i idx) v)) %)))))
