(ns chilli-sintagma.db)

(def min-combo-amount 5)
(def max-combo-amount 50)

(def default-db
  {:active-panel :menu
   :ui {:combo-input ""
        :combo-error nil
        :team-input ""
        :team-error nil}
   :settings {:combo-amount  20
              :custom-combos []
              :turn-duration 60
              :language      "en_us"}
   :room {:teams         []}
   :game nil})
