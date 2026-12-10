(ns chilli-sintagma.combos
  (:require [chilli-sintagma.db :as db]
            [chilli-sintagma.limits :refer [limits]]))

(def min-api-combo-amount 1) ;; can be less than (get-in limits [:combo-amount :min])
(def max-api-combo-amount (get-in limits [:combo-amount :max]))
(def languages
  #{"en_us"})

(defn random-combos [datasource language amount]
  (let [query-str
        "SELECT CASE p.position
                  WHEN 'before' THEN p.adjective || ' ' || p.noun
                  ELSE p.noun || ' ' || p.adjective
                END AS combo
         FROM (SELECT id, language
               FROM adjectives
               WHERE language = ?
               ORDER BY random()
               LIMIT ?) a
         CROSS JOIN LATERAL (
           SELECT af.word AS adjective, af.position, n.word AS noun
           FROM adjective_forms af
           JOIN nouns n ON n.language = a.language
                       AND n.features @> af.requires
           WHERE af.adjective_id = a.id
           ORDER BY random()
           LIMIT 1) p"]
    (mapv :combo (db/query datasource [query-str language amount]))))

(comment
  (random-combos @db/datasource "en_us" 10)
  )
