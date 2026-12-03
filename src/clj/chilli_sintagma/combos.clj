(ns chilli-sintagma.combos
  (:require [chilli-sintagma.db :as db]))

(def min-combo-amount 1)
(def max-combo-amount 50)
(def languages
  #{"en_us"})

(defn random-combos [datasource language amount]
  (let [query-str
        "SELECT a.word || ' ' || n.word AS combo
         FROM (SELECT id, word, noun_number
               FROM adjectives
               WHERE language = ?
               ORDER BY random()
               LIMIT ?) a
         CROSS JOIN LATERAL (
           SELECT word FROM nouns
           WHERE language = ?
             AND (a.noun_number = 'any'
                  OR (a.noun_number = 'plural'   AND is_plural = true)
                  OR (a.noun_number = 'singular' AND is_plural = false))
           ORDER BY random() + 0 * a.id
           LIMIT 1) n"]
    (mapv :combo (db/query datasource [query-str language amount language]))))

(comment
  (random-combos @db/datasource "en_us" 10)
  )
