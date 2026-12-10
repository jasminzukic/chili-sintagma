(ns chilli-sintagma.api.combos
  (:require [chilli-sintagma.combos :as combos]
            [chilli-sintagma.db :as db]))

(defn get-combos [{{:strs [language amount]} :query-params}]
  (let [n (some-> amount parse-long)]
    (if (and n
             (<= combos/min-api-combo-amount n combos/max-api-combo-amount)
             (contains? combos/languages language))
      {:status 200 :body {:combos (combos/random-combos @db/datasource language n)}}
      {:status 400 :body {:error (str "Expected language and amount ("
                                      combos/min-api-combo-amount "-"
                                      combos/max-api-combo-amount ")")}})))
