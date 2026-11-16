(ns chilli-sintagma.events.room
  (:require [clojure.string :as str]
            [re-frame.core :as rf]))

(rf/reg-event-db
 ::set-combo-input
 (fn [db [_ value]]
   (update db :ui assoc :combo-input value :combo-error nil)))

(defn- combo-error [combo-input custom-combos]
  (cond
    (not (re-matches #"(?u)\p{L}+ \p{L}+" combo-input))
    :invalid

    (some #{combo-input} custom-combos)
    :duplicate))

(rf/reg-event-db
 ::add-custom-combo
 (fn [db _]
   (let [input (-> (get-in db [:ui :combo-input])
                   str/trim
                   (str/replace #"\s+" " ")
                   str/lower-case)
         custom-combos (get-in db [:room :custom-combos])]
     (if-let [error (combo-error input custom-combos)]
       (assoc-in db [:ui :combo-error] error)
       (-> db
           (update-in [:room :custom-combos] conj input)
           (update :ui assoc :combo-input "" :combo-error nil))))))

(rf/reg-event-db
 ::remove-custom-combo
 (fn [db [_ idx]]
   (update-in db [:room :custom-combos]
              #(vec (keep-indexed (fn [i v] (when (not= i idx) v)) %)))))
