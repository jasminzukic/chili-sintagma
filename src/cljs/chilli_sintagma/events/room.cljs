(ns chilli-sintagma.events.room
  (:require [ajax.core :as ajax]
            [clojure.string :as str]
            [re-frame.core :as rf]
            [day8.re-frame.http-fx]
            [chilli-sintagma.db :as db]
            [chilli-sintagma.game :as game]))

(defn- remove-at [v i]
  (into (subvec v 0 i) (subvec v (inc i))))

;; ==== TEAMS ====
(rf/reg-event-db
 ::set-team-input
 (fn [db [_ value]]
   (update db :ui assoc :team-input value :team-error nil)))

(defn- team-error [team-input teams]
  (cond
    (<= (get-in db/limits [:team-amount :max]) (count teams))
    :too-many

    (< (count team-input) (get-in db/limits [:team-name-length :min]))
    :too-short

    (< (get-in db/limits [:team-name-length :max]) (count team-input))
    :too-long

    (not (re-matches #"(?u)\p{L}+( \p{L}+)*" team-input))
    :invalid

    (some #(= (str/lower-case team-input) (str/lower-case %)) teams)
    :duplicate))

(rf/reg-event-db
 ::add-team
 (fn [db _]
   (let [input (-> (get-in db [:ui :team-input])
                   str/trim
                   (str/replace #"\s+" " "))
         teams (get-in db [:room :teams])]
     (if-let [error (team-error input teams)]
       (assoc-in db [:ui :team-error] error)
       (-> db
           (update-in [:room :teams] conj input)
           (update :ui assoc :team-input "" :team-error nil))))))

(rf/reg-event-db
 ::remove-team
 (fn [db [_ idx]]
   (update-in db [:room :teams] remove-at idx)))

;; ==== COMBOS ====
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
   (update-in db [:room :custom-combos] remove-at idx)))

;; ==== FETCHED COMBOS ====
(rf/reg-event-fx
 ::fetch-combos
 (fn [{:keys [db]} _]
   (let [{:keys [combo-amount language]} (:settings db)]
     {:db (update db :room assoc :combos [] :combo-status :loading)
      :http-xhrio {:method          :get
                   :uri             "/api/combos"
                   :params          {:language language :amount combo-amount}
                   :timeout         10000
                   :response-format (ajax/json-response-format {:keywords? true})
                   :on-success      [::combos-loaded]
                   :on-failure      [::combos-failed]}})))

(rf/reg-event-db
 ::combos-loaded
 (fn [db [_ {:keys [combos]}]]
   (update db :room assoc :combos combos :combo-status :loaded)))

(rf/reg-event-db
 ::combos-failed
 (fn [db _]
   (assoc-in db [:room :combo-status] :failed)))

(rf/reg-event-fx
 ::create-room
 (fn [{:keys [db]} _]
   {:db (assoc db :active-panel :room)
    :dispatch [::fetch-combos]}))

;; ==== START GAME ====
(rf/reg-event-db
 ::start-game
 (fn [db _]
   (let [{:keys [teams custom-combos combos]} (:room db)
         combo-amount (get-in db [:settings :combo-amount])
         all-combos (game/merge-combos combo-amount custom-combos combos)]
     (if-not (and (db/within-limits? :team-amount (count teams))
                  (or (= :loaded (get-in db [:room :combo-status]))
                      (<= combo-amount (count custom-combos))))
       db
       (assoc db
              :game (game/new-game (:settings db)
                                   teams
                                   (shuffle all-combos))
              :active-panel :game)))))
