(ns chili-sintagma.combo-stats
  (:require [next.jdbc :as jdbc]
            [chili-sintagma.combos :as combos]
            [chili-sintagma.combo-format :as combo-format :refer [words]]
            [chili-sintagma.limits :refer [limits]]
            [chili-sintagma.rounds :refer [rounds]]))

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

(defn- same-rounds? [stats]
  (->> (group-by :combo stats)
       vals
       (map #(set (map :round %)))
       (apply =)))

(defn- invalid-reason
  "First failed check no build of frontend can fail, or nil"
  [{:keys [language stats]}]
  (cond
    (not (string? language))                                 :malformed-language
    (not (and (vector? stats) (seq stats)))                  :missing-stats
    (not-every? valid-row? stats)                            :malformed-row
    (not (apply distinct? (map (juxt :combo :round) stats))) :duplicate-row
    (not (same-rounds? stats))                               :mismatched-rounds))

(defn- implausible-reason
  "First reason whose answer can change between deploys, or nil: an older or newer
  frontend may know other languages, rounds, word rules or limits."
  [{:keys [language stats]}]
  (cond
    (not (contains? combos/languages language))            :unknown-language
    (not-every? #(contains? round-types (:round %)) stats) :unknown-round
    (not-every? #(combo-format/valid? (:combo %)) stats)   :malformed-combo
    (< max-combos (count (distinct (map :combo stats))))   :too-many-combos
    (some #(< max-ms-per-round (:ms %)) stats)             :too-much-time
    (some #(< max-skips-per-round (:skips %)) stats)       :too-many-skips))

(defn- ->row [{:keys [combo round ms skips]}]
  (let [[first-word second-word] (words combo)]
    {:first-word first-word
     :second-word second-word
     :round-type round
     :ms ms
     :skips skips}))

(defn check-request
  "Checks POST /api/combo-stats body.
  Returns a map with either successfully marshalled data or with an error
  and the `:reason` for it (only info on which check failed).
  One error (`:invalid`) means someone is trying to tamper with the backend
  Other error (`:implausible`) also probably means someone is trying to
  give a fake request but this time the game state is possible to achieve
  through normal playing (but highly unlikely) or maybe it uses an old/new
  frontend version which has different limits and rules.
  `:invalid` should be handled more harshly than `:implausible`. (banning vs dropping package)"
  [body]
  (if-let [reason (invalid-reason body)]
    {:error :invalid :reason reason}
    (if-let [reason (implausible-reason body)]
      {:error :implausible :reason reason}
      {:language (:language body)
       :rows (mapv ->row (:stats body))})))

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
                           [language first-word second-word round-type ms skips]))
                    sort)] ;; sort to avoid deadlocks
    (jdbc/with-transaction [tx ds]
      (jdbc/execute-batch! tx upsert-sql params {}))))
