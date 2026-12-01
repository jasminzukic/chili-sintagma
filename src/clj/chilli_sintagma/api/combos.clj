(ns chilli-sintagma.api.combos
  (:require [chilli-sintagma.combos :as combos]))

(defn get-combos [{{:strs [language amount]} :query-params}]
  (let [n (some-> amount parse-long)]
    (if (and n
             (<= combos/min-combo-amount n combos/max-combo-amount)
             (contains? combos/languages language))
      {:status 200 :body {:combos (combos/random-combos language n)}}
      {:status 400 :body {:error (str "Expected language and amount ("
                                      combos/min-combo-amount "-"
                                      combos/max-combo-amount ")")}})))
