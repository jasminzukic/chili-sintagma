(ns chilli-sintagma.combo-stats
  (:require [next.jdbc :as jdbc]))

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
