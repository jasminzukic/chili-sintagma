(ns chilli-sintagma.combo-stats
  (:require [clojure.string :as str]
            [next.jdbc :as jdbc]
            [chilli-sintagma.combos :as combos]
            [chilli-sintagma.combo-format :as combo-format]
            [chilli-sintagma.limits :refer [limits]]
            [chilli-sintagma.rounds :refer [rounds]]))

(def max-ms-per-round (* 10 60 1000))
(def max-skips-per-round 10)

(def ^:private round-types (set (map (comp name :id) rounds)))
(def ^:private max-combos (get-in limits [:combo-amount :max]))

(defn- count? [n]
  (and (int? n) (<= 0 n)))

(defn- valid-row?
  "Shape only - any build of the frontend sends rows like this."
  [row]
  (and (map? row)
       (let [{:keys [combo round ms skips]} row]
         (and (string? combo)
              (string? round)
              (count? ms)
              (count? skips)))))

(defn- valid-request?
  "Checks that no build of the frontend can fail."
  [{:keys [language stats]}]
  (and (string? language)
       (vector? stats)
       (seq stats) ;; not empty
       (every? valid-row? stats)
       (apply distinct? (map (juxt :combo :round) stats))
       (->> (group-by :combo stats)
            vals
            (map #(set (map :round %)))
            (apply =))))

(defn- known-to-this-build?
  "These are checks whose answer can change between deploys: an older or newer
  frontend may know other languages, rounds, word rules or limits."
  [{:keys [language stats]}]
  (and (contains? combos/languages language)
       (every? #(contains? round-types (:round %)) stats)
       (every? #(combo-format/valid? (:combo %)) stats)
       (<= (count (distinct (map :combo stats))) max-combos)))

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
  through normal playing (but highly unlikely) or maybe it uses an old/new
  frontend version which has different limits and rules.
  `:invalid` should be handled more harshly than `:implausible`. (banning vs dropping package)"
  [body]
  (cond
    (not (valid-request? body))       {:error :invalid}
    (not (known-to-this-build? body)) {:error :implausible}
    (not (plausible? (:stats body)))  {:error :implausible}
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
