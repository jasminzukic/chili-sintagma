(ns chilli-sintagma.game)

(def rounds
  [{:name "Verbal Explanation"
    :rule "Explain by talking. You cannot say either word shown on screen."}
   {:name "Silent Charades"
    :rule "No sounds. Body language and gestures only."}
   {:name "One Word"
    :rule "Say only one word related to the syntagma. You cannot say either word shown on screen."}])

(def scoreboard-size 5)

(defn new-game [{:keys [turn-duration]} team-names combos]
  {:phase         :round-intro
   :round         0
   :teams         (mapv (fn [s] {:name s :score 0}) team-names)
   :team-idx      0
   :combos        combos
   :remaining     combos
   :turn-duration turn-duration
   :seconds-left  turn-duration})

(defn current-round [game]
  (get rounds (:round game)))

(defn current-team [game]
  (get-in game [:teams (:team-idx game)]))

(defn scoreboard [game]
  (->> game
       :teams
       (sort-by :score >)
       (take scoreboard-size)))

;; ==== MULTIMETHODS ====
(defmulti apply-action
  (fn [game action] [(:phase game) (:type action)]))

(defmethod apply-action [:round-intro :ready] [game _]
  (assoc game :phase :turn))

(defmethod apply-action :default [game _]
  game)
