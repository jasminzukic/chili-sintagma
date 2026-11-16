(ns chilli-sintagma.api.combos
  (:require [chilli-sintagma.combos :as combos]))

(defn get-combos [{{:strs [language amount]} :query-params}]
  (let [n (some-> amount parse-long)]
    (if (and n (<= 0 n combos/max-combo-amount) (contains? combos/languages language))
      {:status 200 :body {:combos (combos/random-combos language n)}}
      {:status 400 :body {:error (str "Expected language and amount (0-" combos/max-combo-amount ")")}})))
