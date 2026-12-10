(ns chilli-sintagma.combo-stats
  (:require [clojure.string :as str]
            [next.jdbc :as jdbc]
            [chilli-sintagma.combos :as combos]
            [chilli-sintagma.limits :refer [limits]]
            [chilli-sintagma.rounds :refer [rounds]])
  (:import [java.util Locale]))

(def max-ms-per-round (* 10 60 1000))
(def max-skips-per-round 10)

(def ^:private round-types (set (map (comp name :id) rounds)))
(def ^:private max-combos (get-in limits [:combo-amount :max]))

(defn- combo? [s]
  (and (string? s)
       (re-matches #"\p{L}+ \p{L}+" s)
       (= s (.toLowerCase ^String s Locale/ROOT)))) ;; Locale/ROOT takes care of e.g. Turkish "I"

(defn- count? [n]
  (and (int? n) (<= 0 n)))

(defn- valid-row? [row]
  (and (map? row)
       (let [{:keys [combo round ms skips]} row]
         (and (combo? combo)
              (contains? round-types round)
              (count? ms)
              (count? skips)))))

(defn- valid-request? [{:keys [language stats]}]
  (and (contains? combos/languages language)
       (vector? stats)
       (<= 1 (count stats) (* max-combos (count round-types)))
       (every? valid-row? stats)
       (apply distinct? (map (juxt :combo :round) stats))
       (let [round-sets (->> (group-by :combo stats)
                             vals
                             (map #(set (map :round %))))]
         (and (<= (count round-sets) max-combos)
              (apply = round-sets)))))

(defn- plausible? [stats]
  (every? (fn [{:keys [ms skips]}]
            (and (<= ms max-ms-per-round)
                 (<= skips max-skips-per-round)))
          stats))

(defn- ->row [{:keys [combo round ms skips]}]
  (let [[first-word second-word] (str/split combo #" ")]
    {:first-word first-word
     :second-word second-word
     :round-type round
     :ms ms
     :skips skips}))

(defn check-request
  "Checks POST /api/combo-stats body.
  Returns a map with either successfully marshalled data or with an error
  One error (`:invalid`) means someone is trying to tamper with the backend
  Other error (`:implausible`) also probably means someone is trying to
  give a fake request but this time the game state is possible to achieve
  through normal playing (but highly unlikely).
  `:invalid` should be handled more harshly than `:implausible`. (banning vs dropping package)"
  [body]
  (cond
    (not (valid-request? body))      {:error :invalid}
    (not (plausible? (:stats body))) {:error :implausible}
    :else {:language (:language body)
           :rows (mapv ->row (:stats body))}))

(def ^:private upsert-sql
  "INSERT INTO combo_stats
     (language, first_word, second_word, round_type, times_played, total_ms, skips)
   VALUES (?, ?, ?, ?, 1, ?, ?)
   ON CONFLICT (language, first_word, second_word, round_type) DO UPDATE SET
     times_played = combo_stats.times_played + EXCLUDED.times_played,
     total_ms     = combo_stats.total_ms     + EXCLUDED.total_ms,
     skips        = combo_stats.skips        + EXCLUDED.skips")

(defn add-stats!
  "Adds `rows` from `check-request` to `combo_stats` table in DB, in a transaction of its own.
  Not idempotent so each stats must be sent only once!"
  [ds language rows]
  (let [params (->> rows
                    (map (fn [{:keys [first-word second-word round-type ms skips]}]
                           [language first-word second-word (name round-type) ms skips]))
                    sort)] ;; sort to avoid deadlocks
    (jdbc/with-transaction [tx ds]
      (jdbc/execute-batch! tx upsert-sql params {}))))
