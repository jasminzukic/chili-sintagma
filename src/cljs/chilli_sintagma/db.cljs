(ns chilli-sintagma.db)

(def min-combo-amount 5)
(def max-combo-amount 50)

(def default-db
  {:active-panel :menu
   :combo-form {:combo-input ""
                :combo-error nil}
   :settings {:combo-amount  20
              :custom-combos []
              :turn-duration 60
              :language      "en_us"}})
