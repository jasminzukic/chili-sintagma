(ns chili-sintagma.game
  (:require [chili-sintagma.limits :as limits]
            [chili-sintagma.rounds :refer [rounds]]))

(def scoreboard-size 5)

(defn enough-teams? [teams]
  (limits/within-limits? :team-amount (count teams)))

(defn missing-combos
  "How many syntagmas the api has to add to custom-combos"
  [combo-amount custom-combos]
  (max 0 (- combo-amount (count custom-combos))))

(defn enough-combos? [combo-amount custom-combos combo-status]
  (or (= :loaded combo-status)
      (zero? (missing-combos combo-amount custom-combos))))

(defn- new-team [team-name]
  {:name team-name
   :score 0
   :skips 0})

(defn- per-round [n]
  (zipmap (map :id rounds) (repeat n)))

(defn- new-combo-stats [combos]
  (zipmap combos (repeat {:ms (per-round 0) :skips (per-round 0)})))

(defn new-game [{:keys [started-at turn-duration]} team-names combos]
  {:started-at    started-at
   :phase         :round-intro
   :round         0
   :teams         (mapv new-team team-names)
   :team-idx      0
   :combos        (vec combos)
   :remaining     (vec combos)
   :turn-duration turn-duration
   :seconds-left  turn-duration
   :turn-ends-at  nil
   :skip-used?    false
   :combo-stats   (new-combo-stats combos)
   :shown-at      nil})

(defn current-round [game]
  (get rounds (:round game)))

(defn- round-id [game]
  (:id (current-round game)))

(defn current-team [game]
  (get-in game [:teams (:team-idx game)]))

(defn current-combo [game]
  (get-in game [:remaining 0]))

(defn merge-combos [combo-amount custom-combos api-combos]
  (->> api-combos
       (remove (set custom-combos))
       (take (missing-combos combo-amount custom-combos))
       (into custom-combos)))

;; ==== TURNS ====
(defn- next-team-idx [game]
  (mod (inc (:team-idx game))
       (count (:teams game))))

(defn next-team [game]
  (get-in game [:teams (next-team-idx game)]))

(defn- seconds-until-end [game now]
  (max 0 (Math/ceil (/ (- (:turn-ends-at game) now) 1000))))

(defn- start-clock [game now]
  (assoc game
         :phase :turn
         :turn-ends-at (+ now (* 1000 (:seconds-left game)))
         :shown-at now))

(defn- start-turn [game now]
  (-> game
      (start-clock now)
      (assoc :skip-used? false)))

(defn can-skip? [game]
  (and (not (:skip-used? game))
       (< 1 (count (:remaining game)))))

(defn- pass-turn [game]
  (assoc game
         :team-idx (next-team-idx game)
         :seconds-left (:turn-duration game)))

(defn- end-turn [game]
  (-> game
      pass-turn
      (assoc :phase :next-team :turn-ends-at nil)
      (update :remaining shuffle)))

(defn- last-round? [game]
  (= (inc (:round game)) (count rounds)))

(defn- end-round [game now]
  (let [game (assoc game
                    :seconds-left (seconds-until-end game now)
                    :turn-ends-at nil)]
    (if (last-round? game)
      (assoc game :phase :game-over)
      (-> game
          (update :round inc)
          (assoc :phase :round-intro
                 :remaining (shuffle (:combos game)))))))

;; amount of time below which teams can pass their turn
(def max-pass-seconds 15)

(defn leftover-time? [game]
  (< (:seconds-left game) (:turn-duration game)))

;; so teams can give up their turn if they don't want to start the round with little time
(defn can-pass? [game]
  (and (leftover-time? game)
       (< (:seconds-left game) max-pass-seconds)))

;; higher score first, then fewer skips
(def rank-criteria (juxt (comp - :score) :skips))

(defn scoreboard [game]
  (->> game
       :teams
       (sort-by rank-criteria)
       (take scoreboard-size)))

(defn winners [game]
  (let [teams (:teams game)
        best (first (sort (map rank-criteria teams)))]
    (filterv #(= best (rank-criteria %)) teams)))

(defn- record-time
  "Adds current syntagma's time to stats.
  Never negative, even when the clock goes backwards for some reason. (e.g. NTP corrections)"
  [game now]
  (let [until (min now (:turn-ends-at game))]
    (-> game
        (update-in [:combo-stats (current-combo game) :ms (round-id game)]
                   + (max 0 (- until (:shown-at game))))
        (assoc :shown-at now))))

(defn combo-stats-rows
  "List of syntagmas and their stats.
  Sorted by time then, if ties, skips, then alphabetically"
  [game]
  (->> (:combo-stats game)
       (map (fn [[combo {:keys [ms skips]}]]
              {:combo combo
               :total-ms (reduce + (vals ms))
               :skips    (reduce + (vals skips))
               :rounds   (vec (for [{:keys [id short-name]} rounds
                                    :when (contains? ms id)]
                                {:id id :short-name short-name :ms (get ms id)}))}))
       (sort-by (juxt (comp - :total-ms) (comp - :skips) :combo))))

(defn stats-request
  "Body for /api/combo-stats POST request"
  [game language]
  {:language language
   :stats    (vec (for [[combo {:keys [ms skips]}] (:combo-stats game)
                        [round-id round-ms] ms]
                    {:combo combo
                     :round (name round-id)
                     :ms    round-ms
                     :skips (get skips round-id 0)}))})

;; ==== MULTIMETHODS ====
(defmulti apply-action
  (fn [game action] [(:phase game) (:type action)]))

(defmethod apply-action [:round-intro :ready] [game {:keys [now]}]
  (start-turn game now))

(defmethod apply-action [:round-intro :pass] [game _]
  (if (can-pass? game)
    (pass-turn game)
    game))

(defmethod apply-action [:next-team :ready] [game {:keys [now]}]
  (start-turn game now))

(defmethod apply-action [:turn :tick] [game {:keys [now]}]
  (let [seconds (seconds-until-end game now)]
    (if (pos? seconds)
      (assoc game :seconds-left seconds)
      (end-turn (record-time game now)))))

(defmethod apply-action [:turn :correct] [game {:keys [now]}]
  (let [game (-> game
                 (record-time now)
                 (update-in [:teams (:team-idx game) :score] inc)
                 (update :remaining subvec 1))]
    (if (empty? (:remaining game))
      (end-round game now)
      game)))

(defmethod apply-action [:turn :skip] [game {:keys [now]}]
  (if (can-skip? game)
    (-> game
        (record-time now)
        (update-in [:teams (:team-idx game) :skips] inc)
        (update-in [:combo-stats (current-combo game) :skips (round-id game)] inc)
        (update :remaining #(conj (subvec % 1) (first %)))
        (assoc :skip-used? true))
    game))

;; most time a team gets when time ran out while game was closed
(def max-continue-seconds 15)

(defmethod apply-action [:interrupted :continue] [game {:keys [now]}]
  (start-clock game now))

(defmethod apply-action [:interrupted :pass] [game _]
  (end-turn game))

(defmethod apply-action :default [game _]
  game)
;; =====================

;; First tick, then if time didn't run out, apply action
(defn act [game action]
  (-> game
      (apply-action {:type :tick :now (:now action)})
      (apply-action action)))

(defn resume
  "Brings saved game up to date.
  If time ran out in the meantime, current team decides how to go on"
  [game now]
  (cond
    (not= :turn (:phase game))
    game

    (pos? (seconds-until-end game now))
    (apply-action game {:type :tick :now now})

    :else
    (-> game
        (record-time now)
        (assoc :phase :interrupted
               :turn-ends-at nil)
        ;; to stop reload abuse that wins time (e.g. from 2s reload to 15s)
        (update :seconds-left min max-continue-seconds))))
