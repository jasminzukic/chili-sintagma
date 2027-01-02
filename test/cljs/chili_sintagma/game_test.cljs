(ns chili-sintagma.game-test
  (:require [cljs.test :refer [deftest is testing run-tests]]
            [chili-sintagma.limits :refer [limits]]
            [chili-sintagma.game :as game]
            [chili-sintagma.helpers :refer [combos]]))

(defn- new-game []
  (game/new-game {:turn-duration 60} ["Chillies" "Peppers"] combos))

(defn- started-game []
  (-> (new-game)
      (game/act {:type :ready :now 0})))

;;==== Finish game ====
(defn- guess-all
  "Guesses every remaining syntagma, all at `now`."
  [game now]
  (reduce game/act game (repeat (count (:remaining game)) {:type :correct :now now})))

(defn- round-ended-at
  "Plays through the whole round using `now` amount of time"
  [now]
  (guess-all (started-game) now))

(defn- finished-game
  "Plays all three rounds"
  []
  (-> (round-ended-at 50000)                ; 10 s left
      (game/act {:type :ready :now 100000}) ; ends at 110000
      (guess-all 105000)                    ; 5 s left
      (game/act {:type :ready :now 200000}) ; ends at 205000
      (guess-all 201000)))
;;=====================

;; ==== START RULES ====
(deftest enough-teams-test
  (testing "at least two teams"
    (is (false? (game/enough-teams? [])))
    (is (false? (game/enough-teams? ["A"])))
    (is (true? (game/enough-teams? ["A" "B"]))))
  (testing "team amount less than or equal to upper limit"
    (let [max-teams (get-in limits [:team-amount :max])]
      (is (true? (game/enough-teams? (map str (range max-teams)))))
      (is (false? (game/enough-teams? (map str (range (inc max-teams)))))))))

(deftest missing-combos-test
  (testing "combo-amount minus custom syntagmas"
    (is (= 3 (game/missing-combos 5 ["a b" "c d"]))))
  (testing "never below zero"
    (is (= 0 (game/missing-combos 5 (conj combos "k l"))))))

(deftest enough-combos-test
  (testing "fetched syntagmas are loaded"
    (is (true? (game/enough-combos? 5 [] :loaded))))
  (testing "custom syntagmas alone are enough, whatever the fetch status"
    (doseq [status [nil :loading :failed]]
      (is (true? (game/enough-combos? 5 combos status)) (str status))))
  (testing "fetch not done and syntagmas missing"
    (doseq [status [nil :loading :failed]]
      (is (false? (game/enough-combos? 5 ["a b"] status)) (str status)))))

(deftest start-game-test
  (let [game (started-game)]
    (is (= 0 (:team-idx game)))
    (is (= 0 (:round game)))
    (is (= :turn (:phase game)))
    (is (= 60 (:seconds-left game)))
    (is (= 60 (:turn-duration game)))
    (is (= 60000 (:turn-ends-at game)))
    (is (false? (:skip-used? game)))
    (is (= combos (:combos game)))
    (is (= combos (:remaining game)))
    (is (= [{:name "Chillies", :score 0, :skips 0}
            {:name "Peppers", :score 0, :skips 0}]
           (:teams game)))))

;; ===== SIMPLE TESTS =====
(deftest current-round-test
  (testing "id of the round from a freshly started game"
    (is (= :verbal (:id (game/current-round (started-game)))))))

(deftest current-team-test
  (testing "first team from a freshly started game"
    (is (= {:name "Chillies" :score 0 :skips 0} (game/current-team (started-game))))))

(deftest current-combo-test
  (testing "first syntagma from a freshly started game"
    (is (= "a b" (game/current-combo (started-game))))))

(deftest merge-combos-test
  (testing "fill up to combo-amount with api combos that aren't custom"
    (is (= ["x y" "a b" "c d"]
           (game/merge-combos 3 ["x y"] ["x y" "a b" "c d" "e f"]))))
  (testing "keep all custom combos even above combo-amount"
    (is (= ["a b" "c d"] (game/merge-combos 1 ["a b" "c d"] ["e f"]))))
  (testing "no api combos and no custom combos"
    (is (empty? (game/merge-combos 10 [] []))))
  (testing "api doesn't return enough combos"
    (is (= ["x y" "a b"] (game/merge-combos 4 ["x y"] ["a b" "x y"]))))
  (testing "amount 0 keeps only custom combos"
    (is (= [] (game/merge-combos 0 [] ["a b"])))
    (is (= ["x y"] (game/merge-combos 0 ["x y"] ["a b"])))))

(deftest next-team-test
  (testing "name of the second team from a freshly started game"
    (is (= "Peppers" (:name (game/next-team (started-game)))))))

(deftest can-skip-test
  (testing "can skip the first combo?"
    (is (game/can-skip? (started-game))))
  (testing "can skip when only one combo left?"
    (is (false? (game/can-skip? (assoc (started-game) :remaining ["a b"]))))))

(deftest leftover-time-test
  (testing "no leftover time at the beginning of turn"
    (is (false? (game/leftover-time? (started-game)))))
  (testing "leftover time after one second"
    (is (game/leftover-time? (assoc (started-game) :seconds-left 59)))))

;; ==== MORE COMPLEX TESTS USING `ACT` TO CHANGE GAME STATE ====
;; ==== TURN ====
(deftest tick-test
  (let [game (started-game)]
    (testing "60 - 10 = 50"
      (is (= 50 (:seconds-left (game/act game {:type :tick :now 10000})))))
    (testing "partial seconds round up"
      (is (= 50 (:seconds-left (game/act game {:type :tick :now 10500}))))
      (is (= 1 (:seconds-left (game/act game {:type :tick :now 59999})))))
    (testing "the turn still continues"
      (is (= :turn (:phase (game/act game {:type :tick :now 59999})))))
    (testing "only seconds-left changes"
      (is (= (assoc game :seconds-left 50) (game/act game {:type :tick :now 10000}))))))

(defn- time-is-up
  "Let the time run out without any other actions"
  [game]
  (game/act game {:type :tick :now (:turn-ends-at game)}))

(deftest time-is-up-test
  (let [game (time-is-up (started-game))]
    (is (= :next-team (:phase game)))
    (is (= "Peppers" (:name (game/current-team game))))
    (testing "the next team gets a full turn"
      (is (= 60 (:seconds-left game)))
      (is (nil? (:turn-ends-at game))))
    (testing "all combos are reshuffled"
      (is (= (count combos) (count (:remaining game))))
      (is (= (set combos) (set (:remaining game))))))
  (testing "only remaining combos are reshuffled"
    (let [game (-> (started-game)
                   (game/act {:type :correct :now 1000})
                   time-is-up)]
      (is (= (disj (set combos) "a b") (set (:remaining game))))))
  (testing "a very late tick (phone screen woke up) also ends turn"
    (is (= :next-team (:phase (game/act (started-game) {:type :tick :now 300000})))))
  (testing "teams wrap around"
    (let [game (-> (started-game)
                   time-is-up
                   (game/act {:type :ready :now 60000})
                   time-is-up)]
      (is (= "Chillies" (:name (game/current-team game)))))))

(deftest next-team-ready-test
  (let [game (-> (started-game)
                 (game/act {:type :skip :now 1000})
                 time-is-up
                 (game/act {:type :ready :now 70000}))]
    (is (= :turn (:phase game)))
    (is (= 130000 (:turn-ends-at game)))
    (testing "next team can also skip"
      (is (false? (:skip-used? game))))))

(deftest correct-test
  (let [game (game/act (started-game) {:type :correct :now 1000})]
    (testing "current team gets a point"
      (is (= 1 (:score (game/current-team game)))))
    (testing "next syntagma comes up"
      (is (= "c d" (game/current-combo game)))
      (is (= 4 (count (:remaining game)))))
    (is (= :turn (:phase game)))))

(deftest skip-test
  (let [game (game/act (started-game) {:type :skip :now 1000})]
    (testing "move skipped syntagma to the end"
      (is (= ["c d" "e f" "g h" "i j" "a b"] (:remaining game))))
    (testing "one skip per turn"
      (is (false? (game/can-skip? game)))
      (is (= game (game/act game {:type :skip :now 1000}))))
    (testing "skip count increments"
      (is (= 1 (:skips (game/current-team game)))))
    (testing "next team's skips count doesn't change"
      (is (= 0 (:skips (game/next-team game))))))

  (testing "skip resets after next team is ready"
    (let [game (-> (started-game)
                   (game/act {:type :skip :now 1000})
                   time-is-up
                   (game/act {:type :ready :now 100000}))]
      (is (false? (:skip-used? game)))))

  (testing "skip resets after next round starts"
    (let [game (-> (started-game)
                   (game/act {:type :skip :now 1000})
                   (guess-all 2000)
                   (game/act {:type :ready :now 10000}))]
      (is (= 1 (:round game)))
      (is (= "Chillies" (:name (game/current-team game))))
      (is (game/can-skip? game))))

  (testing "last syntagma can't be skipped"
    (let [game (reduce game/act (started-game) (repeat 4 {:type :correct :now 1000}))]
      (is (= ["i j"] (:remaining game)))
      (is (false? (game/can-skip? game)))
      (is (= game (game/act game {:type :skip :now 1000})))))

  (testing "skipped syntagma has to be guessed when it appears again"
    (let [skipped-combo (game/act (started-game) {:type :skip :now 1000})
          game (reduce game/act skipped-combo (repeat 4 {:type :correct :now 1000}))]
      (is (= ["a b"] (:remaining game)))
      (is (:skip-used? game))
      (is (= :round-intro (:phase (game/act game {:type :correct :now 10000}))))))

  (testing "skips add up across turns"
    (let [game (-> (started-game)
                   (game/act {:type :skip :now 1000})   ; Chillies
                   time-is-up
                   (game/act {:type :ready :now 70000})
                   (game/act {:type :skip :now 71000})  ; Peppers
                   time-is-up
                   (game/act {:type :ready :now 140000})
                   (game/act {:type :skip :now 141000}))] ; Chillies
      (is (= [2 1] (mapv :skips (:teams game))))))

  (testing "a refused skip doesn't count"
    (let [game (-> (started-game)
                   (game/act {:type :skip :now 1000})
                   (game/act {:type :skip :now 2000}))]
      (is (= 1 (:skips (game/current-team game)))))))

(deftest late-action-test
  (testing "guessing after deadline doesn't count"
    (let [game (game/act (started-game) {:type :correct :now 60000})]
      (is (= :next-team (:phase game)))
      (is (every? zero? (map :score (:teams game))))))
  (testing "skipping too late ends turn instead"
    (let [game (game/act (started-game) {:type :skip :now 60000})]
      (is (= :next-team (:phase game)))
      (is (= "Peppers" (:name (game/current-team game))))
      (is (game/can-skip? game))
      (is (every? zero? (map :skips (:teams game))))))
  (testing "a late last guess doesn't end round"
    (let [game (-> (reduce game/act (started-game) (repeat 4 {:type :correct :now 1000}))
                   (game/act {:type :correct :now 60000}))]
      (is (= :next-team (:phase game)))
      (is (= 0 (:round game)))
      (is (= ["i j"] (:remaining game)))
      (is (= 4 (:score (first (:teams game))))))))

(deftest action-phase-mismatch-test
  (let [game (new-game)]
    (testing "round intro: only :ready and :pass do something"
      (doseq [type [:correct :skip :pass :tick :unknown]]
        (is (= game (game/act game {:type type :now 0})) (str type)))))
  (let [game (started-game)]
    (testing "turn: no :ready or :pass"
      (doseq [type [:ready :pass :unknown]]
        (is (= game (game/act game {:type type :now 0})) (str type)))))
  (let [game (time-is-up (started-game))]
    (testing "next team: only :ready does something"
      (doseq [type [:correct :skip :pass :tick :unknown]]
        (is (= game (game/act game {:type type :now 61000})) (str type)))))
  (let [game (finished-game)]
    (testing "game over: nothing does anything"
      (doseq [type [:ready :correct :skip :pass :tick :unknown]]
        (is (= game (game/act game {:type type :now 300000})) (str type))))))

(deftest resume-test
  (testing "nothing changes outside of turn phase"
    (is (= (new-game) (game/resume (new-game) 999999))))
  (testing "turn phase with time left continues on"
    (is (= (assoc (started-game) :seconds-left 20)
           (game/resume (started-game) 40000))))
  (testing "time ran out while game wasn't on"
    (let [game (game/resume (started-game) 999999)]
      (is (= :interrupted (:phase game)))
      (is (= 0 (:team-idx game)))
      (is (= combos (:remaining game)))
      (is (= 60000 (get-in game [:combo-stats "a b" :ms :verbal]))
          "only time until turn end counts")
      (is (= game (game/resume game 1999999))
          "resuming more times doesn't change anything"))))

(deftest continue-seconds-test
  (testing "continue with 15 seconds or less"
    (doseq [[now seconds] [[10000 15] [45000 15] [46000 14] [58000 2]]]
      (let [game (-> (started-game)
                     (game/act {:type :tick :now now})
                     (game/resume 999999))]
        (is (= seconds (:seconds-left game)))
        (is (= (+ 1000000 (* 1000 seconds))
               (:turn-ends-at (game/act game {:type :continue :now 1000000}))))))))

(deftest interrupted-test
  (let [game (-> (started-game)
                 (game/act {:type :skip :now 1000})
                 (game/resume 999999))]
    (testing "continue with same team and syntagma but with 15 seconds left, skip stays used"
      (let [continued (game/act game {:type :continue :now 1000000})]
        (is (= :turn (:phase continued)))
        (is (= 15 (:seconds-left continued)))
        (is (= 1015000 (:turn-ends-at continued)))
        (is (= 0 (:team-idx continued)))
        (is (= (:remaining game) (:remaining continued)))
        (is (true? (:skip-used? continued)))))
    (testing "passing to next team gets full turn"
      (let [passed (game/act game {:type :pass :now 1000000})]
        (is (= :next-team (:phase passed)))
        (is (= 1 (:team-idx passed)))
        (is (= 60 (:seconds-left passed)))
        (is (= (set combos) (set (:remaining passed))))))))

(deftest can-pass-test
  (testing "new game. team not ready yet"
    (is (false? (game/can-pass? (new-game)))))
  (testing "under 15 seconds leftover"
    (is (true? (game/can-pass? (round-ended-at 46000)))))
  (testing "15 seconds leftover"
    (is (false? (game/can-pass? (round-ended-at 45000)))))
  (testing "full turn is always longer than max-pass-seconds"
    (is (< game/max-pass-seconds (get-in limits [:turn-duration :min])))))

(deftest pass-test
  (let [game (round-ended-at 50000)]
    (is (= :round-intro (:phase game)))
    (is (= 10 (:seconds-left game)))
    (let [passed (game/act game {:type :pass :now 51000})]
      (is (= "Peppers" (:name (game/current-team passed))))
      (is (= 60 (:seconds-left passed)))
      (is (= :round-intro (:phase passed)))
      (is (= 111000 (:turn-ends-at (game/act passed {:type :ready :now 51000}))))))
  (testing "pass doesn't work with 15 seconds or more"
    (let [game (round-ended-at 45000)]
      (is (= game (game/act game {:type :pass :now 45000}))))))

;; ==== ROUNDS ====
(deftest round-end-test
  (let [game (round-ended-at 50000)]
    (testing "next round starts with round-intro"
      (is (= :round-intro (:phase game)))
      (is (= 1 (:round game)))
      (is (= "Silent Charades" (:name (game/current-round game)))))
    (testing "team that ended the round, starts the next one with leftover time"
      (is (= "Chillies" (:name (game/current-team game))))
      (is (= 10 (:seconds-left game)))
      (is (nil? (:turn-ends-at game))))
    (testing "syntagmas are reshuffled"
      (is (= (set combos) (set (:remaining game))))
      (is (= (count combos) (count (:remaining game)))))
    (is (= 5 (:score (game/current-team game))))
    (testing "leftover time sets the new deadline"
      (is (= 110000 (:turn-ends-at (game/act game {:type :ready :now 100000}))))))
  (testing "round up partial seconds of leftover time"
    (is (= 10 (:seconds-left (round-ended-at 50001)))))
  (let [game (-> (started-game)
                 time-is-up
                 (game/act {:type :ready :now 100000})
                 (guess-all 110000))]
    (testing "second team starts second round"
      (is (= 1 (:team-idx game)))
      (is (= 50 (:seconds-left game))))))

(deftest game-over-test
  (let [game (finished-game)]
    (is (= :game-over (:phase game)))
    (is (= ["Chillies"] (map :name (game/winners game))))
    (is (= [15 0] (mapv :score (:teams game))))
    (is (= 2 (:round game)))
    (is (nil? (:turn-ends-at game)))
    (is (empty? (:remaining game)))
    (is (nil? (game/current-combo game)))))

;; ==== SCOREBOARD ====
(defn- with-results
  [& results]
  {:teams (into [] (map-indexed
                    (fn [i [score skips]] {:name (str "Team " i) :score score :skips skips})
                    results))})

(defn- with-scores
  [& scores]
  (apply with-results (map (fn [score] [score 0]) scores)))

(defn- names [teams]
  (mapv :name teams))

(deftest scoreboard-test
  (testing "sort teams by score descending"
    (is (= [3 2 1] (map :score (game/scoreboard (with-scores 1 3 2))))))
  (testing "show only top 5"
    (is (= [7 6 5 4 3]
           (map :score (game/scoreboard (with-scores 1 2 3 4 5 6 7))))))
  (testing "equal scores so fewer skips first"
    (is (= ["Team 1" "Team 2" "Team 0"]
           (names (game/scoreboard (with-results [3 2] [3 0] [3 1]))))))
  (testing "score beats skips"
    (is (= ["Team 1" "Team 0"]
           (names (game/scoreboard (with-results [2 0] [3 5])))))))

(deftest winners-test
  (testing "highest score wins"
    (is (= ["Team 1"] (names (game/winners (with-results [3 0] [5 2] [4 0]))))))
  (testing "equal top scores: fewer skips wins"
    (is (= ["Team 1"] (names (game/winners (with-results [5 2] [5 1] [4 0]))))))
  (testing "equal score and skips: all of them win"
    (is (= ["Team 0" "Team 2"] (names (game/winners (with-results [5 1] [5 2] [5 1]))))))
  (testing "a lower score with fewer skips doesn't win"
    (is (= ["Team 0"] (names (game/winners (with-results [5 3] [4 0]))))))
  (testing "winners are a vector"
    (is (vector? (game/winners (with-results [5 1] [5 1]))))))

;; ==== STATS ====
(defn- stats [game combo]
  (get-in game [:combo-stats combo]))

(def ^:private no-stats {:verbal 0 :charades 0 :one-word 0})

(defn- round-ms
  "Time of all syntagmas added up per round"
  [game]
  (apply merge-with + (map :ms (vals (:combo-stats game)))))

(deftest combo-stats-test
  (testing "no times and no skips in the beginning"
    (is (= (zipmap combos (repeat {:ms no-stats :skips no-stats}))
           (:combo-stats (new-game)))))
  (testing "skip is counted only for the skipped syntagma from the current round"
    (let [game (game/act (started-game) {:type :skip :now 4000})]
      (is (= (assoc no-stats :verbal 1) (:skips (stats game "a b"))))
      (is (= no-stats (:skips (stats game "c d"))))))
  (testing "late skip isn't counted"
    (is (= no-stats (:skips (stats (game/act (started-game) {:type :skip :now 60000}) "a b")))))
  (testing "a skip in a later round counts for that round"
    (let [game  (-> (round-ended-at 50000) (game/act {:type :ready :now 100000}))
          combo (game/current-combo game)]
      (is (= (assoc no-stats :charades 1)
             (:skips (stats (game/act game {:type :skip :now 101000}) combo))))))

  (testing "time on screen until guessed"
    (let [game (-> (started-game)
                   (game/act {:type :correct :now 3000})
                   (game/act {:type :correct :now 5000}))]
      (is (= (assoc no-stats :verbal 3000) (:ms (stats game "a b"))))
      (is (= (assoc no-stats :verbal 2000) (:ms (stats game "c d"))))
      (is (= no-stats (:ms (stats game "e f"))))))
  (testing "time before a skip stays with the skipped syntagma"
    (let [game (-> (started-game)
                   (game/act {:type :skip :now 4000})
                   (game/act {:type :correct :now 5000}))]
      (is (= (assoc no-stats :verbal 4000) (:ms (stats game "a b"))))
      (is (= (assoc no-stats :verbal 1000) (:ms (stats game "c d"))))))
  (testing "time-up counts until the deadline, even on a late tick"
    (let [game (-> (started-game)
                   (game/act {:type :correct :now 10000})
                   (game/act {:type :tick :now 300000}))]
      (is (= (assoc no-stats :verbal 50000) (:ms (stats game "c d"))))))
  (testing "clock going backwards counts as 0, the next syntagma counts normally"
    (let [game (-> (started-game)
                   (game/act {:type :correct :now 3000})
                   (game/act {:type :correct :now 1000})   ; clock went back 2 s
                   (game/act {:type :correct :now 2500}))]
      (is (= (assoc no-stats :verbal 3000) (:ms (stats game "a b"))))
      (is (= (assoc no-stats :verbal 0) (:ms (stats game "c d"))))
      (is (= (assoc no-stats :verbal 1500) (:ms (stats game "e f"))))))
  (testing "time adds up over turns, separately per round"
    (is (= (assoc no-stats :verbal 62000)
           (round-ms (-> (started-game)
                         time-is-up
                         (game/act {:type :ready :now 70000})
                         (game/act {:type :correct :now 72000})))))
    (is (= {:verbal 50000 :charades 5000 :one-word 1000}
           (round-ms (finished-game))))))

(defn- combo-stat [ms skips]
  {:ms (merge no-stats ms)
   :skips (merge no-stats skips)})

(deftest combo-stats-rows-test
  (let [rows (game/combo-stats-rows
              {:combo-stats {"a b" (combo-stat {:verbal 1000 :charades 2000} {:verbal 1 :one-word 1})
                             "c d" (combo-stat {:verbal 9000} {})
                             "g h" (combo-stat {:verbal 3000} {})
                             "e f" (combo-stat {:verbal 3000} {})}})]
    (testing "longest total time first, then more skips, then alphabetical"
      (is (= ["c d" "a b" "e f" "g h"] (map :combo rows))))
    (testing "totals over all rounds"
      (is (= {:combo "a b" :total-ms 3000 :skips 2}
             (select-keys (second rows) [:combo :total-ms :skips]))))
    (testing "rounds in round order, with names"
      (is (= [["Verbal" 1000] ["Charades" 2000] ["One word" 0]]
             (map (juxt :short-name :ms) (:rounds (second rows)))))))
  (testing "only rounds that are in the stats"
    (is (= [:verbal :one-word]
           (->> {:combo-stats {"a b" {:ms {:verbal 1 :one-word 2}
                                      :skips  {:verbal 0 :one-word 0}}}}
                game/combo-stats-rows
                first
                :rounds
                (map :id)))))
  (testing "a finished game has a row per syntagma"
    (let [rows (game/combo-stats-rows (finished-game))]
      (is (= (set combos) (set (map :combo rows))))
      (is (= 56000 (reduce + (map :total-ms rows)))))))

(deftest stats-request-test
  (testing "one row per syntagma and round, round ids as strings"
    (is (= {:language "en_us"
            :stats #{{:combo "a b" :round "verbal" :ms 1000 :skips 1}
                     {:combo "a b" :round "charades" :ms 2000 :skips 0}}}
           (update (game/stats-request
                    {:combo-stats {"a b" {:ms {:verbal 1000 :charades 2000}
                                          :skips  {:verbal 1 :charades 0}}}}
                    "en_us")
                   :stats set))))
  (testing "finished game sends every syntagma in every round"
    (let [{:keys [stats]} (game/stats-request (finished-game) "en_us")]
      (is (= (* (count combos) 3) (count stats)))
      (is (every? #(int? (:ms %)) stats)))))

(comment
  (run-tests)
  )
