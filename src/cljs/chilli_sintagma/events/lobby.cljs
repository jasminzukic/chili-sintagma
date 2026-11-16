(ns chilli-sintagma.events.lobby
  (:require [clojure.string :as str]
            [re-frame.core :as rf]))

(rf/reg-event-db
 ::set-game-field
 (fn [db [_ field value]]
   (assoc-in db [:settings field] value)))

(rf/reg-event-db
 ::set-combo-input
 (fn [db [_ value]]
   (assoc db :combo-form {:combo-input value :combo-error nil})))

(defn- combo-error [combo-input custom-combos]
  (cond
    (not (re-matches #"(?u)\p{L}+ \p{L}+" combo-input))
    :invalid

    (some #{combo-input} custom-combos)
    :duplicate))

(rf/reg-event-db
 ::add-custom-combo
 (fn [db _]
   (let [input (-> (get-in db [:combo-form :combo-input])
                   str/trim
                   (str/replace #"\s+" " ")
                   str/lower-case)
         custom-combos (get-in db [:settings :custom-combos])]
     (if-let [error (combo-error input custom-combos)]
       (assoc-in db [:combo-form :combo-error] error)
       (let [custom-combo-amount (inc (count custom-combos))]
         (-> (if (< (or (get-in db [:settings :combo-amount]) 0)
                    custom-combo-amount)
               (assoc-in db [:settings :combo-amount] custom-combo-amount)
               db)
             (update-in [:settings :custom-combos] conj input)
             (assoc :combo-form {:combo-input "" :combo-error nil})))))))

(rf/reg-event-db
 ::remove-custom-combo
 (fn [db [_ idx]]
   (update-in db [:settings :custom-combos]
              #(vec (keep-indexed (fn [i v] (when (not= i idx) v)) %)))))
