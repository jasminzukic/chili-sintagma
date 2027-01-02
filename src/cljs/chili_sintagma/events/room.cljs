(ns chili-sintagma.events.room
  (:require [ajax.core :as ajax]
            [clojure.string :as str]
            [re-frame.core :as rf]
            [day8.re-frame.http-fx]
            [chili-sintagma.combo-format :as combo-format]
            [chili-sintagma.fx :as fx]
            [chili-sintagma.game :as game]
            [chili-sintagma.limits :refer [limits]]
            [chili-sintagma.saved-game :as saved-game]))

(defn- remove-at [v i]
  (into (subvec v 0 i) (subvec v (inc i))))

;; ==== TEAMS ====
(rf/reg-event-db
 ::set-team-input
 (fn [db [_ value]]
   (update db :ui assoc :team-input value :team-error nil)))

(defn- team-error [team-input teams]
  (cond
    (<= (get-in limits [:team-amount :max]) (count teams))
    :too-many

    (< (count team-input) (get-in limits [:team-name-length :min]))
    :too-short

    (< (get-in limits [:team-name-length :max]) (count team-input))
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
 ::set-custom-combos-open
 (fn [db [_ open?]]
   (assoc-in db [:ui :custom-combos-open?] open?)))

(rf/reg-event-db
 ::set-combo-input
 (fn [db [_ value]]
   (update db :ui assoc :combo-input value :combo-error nil)))

(defn- combo-error [combo-input custom-combos]
  (cond
    (<= (get-in limits [:combo-amount :max]) (count custom-combos))
    :too-many

    (not (combo-format/valid? combo-input))
    :invalid

    (some #{combo-input} custom-combos)
    :duplicate))

(rf/reg-event-db
 ::add-custom-combo
 (fn [db _]
   (let [input (combo-format/normalize (get-in db [:ui :combo-input]))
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
   (let [{:keys [combo-amount language]} (:settings db)
         request-id (inc (get-in db [:room :combo-request-id]))]
     {:db (update db :room assoc
                  :combos []
                  :combo-status :loading
                  :combo-request-id request-id)
      :http-xhrio {:method          :get
                   :uri             "/api/combos"
                   :params          {:language language :amount combo-amount}
                   :timeout         10000
                   :response-format (ajax/json-response-format {:keywords? true})
                   :on-success      [::combos-loaded request-id]
                   :on-failure      [::combos-failed request-id]}})))

(defn- latest-request? [db request-id]
  (= request-id (get-in db [:room :combo-request-id])))

(rf/reg-event-db
 ::combos-loaded
 (fn [db [_ request-id {:keys [combos]}]]
   (if (latest-request? db request-id)
     (update db :room assoc :combos combos :combo-status :loaded)
     db)))

(rf/reg-event-db
 ::combos-failed
 (fn [db [_ request-id]]
   (if (latest-request? db request-id)
     (-> db
         (assoc-in [:room :combo-status] :failed)
         (assoc-in [:ui :custom-combos-open?] true))
     db)))

(rf/reg-event-fx
 ::create-room
 (fn [{:keys [db]} _]
   {:db (-> db
            (assoc :active-panel :room)
            (assoc-in [:ui :custom-combos-open?] false))
    :fx [[:dispatch [::fetch-combos]]
         [::fx/push-history :room]]}))

;; ==== START GAME ====
(rf/reg-event-fx
 ::start-game
 [(rf/inject-cofx ::fx/now)]
 (fn [{:keys [db now]} _]
   (let [{:keys [teams custom-combos combos combo-status]} (:room db)
         combo-amount (get-in db [:settings :combo-amount])]
     (if (and (game/enough-teams? teams)
              (game/enough-combos? combo-amount custom-combos combo-status))
       (let [new-game (game/new-game (assoc (:settings db) :started-at now)
                                     teams
                                     (shuffle (game/merge-combos combo-amount custom-combos combos)))]
         {:db (assoc db
                     :game new-game
                     :saved-game nil
                     :active-panel :game)
          ;; Replace :room with :leave-game so Back button lands there instead
          :fx [[::fx/replace-history :leave-game]
               [::fx/push-history :game]
               (saved-game/save-effect nil new-game)]})
       {}))))
