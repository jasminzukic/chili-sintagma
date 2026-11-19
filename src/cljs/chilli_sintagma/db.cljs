(ns chilli-sintagma.db)

(def min-combo-amount 5)
(def max-combo-amount 50)
(def min-team-amount 2)
(def max-team-name-length 30)
(def min-turn-duration 20)
(def max-turn-duration 120)

(def default-db
  {:active-panel :menu
   :ui {:combo-input ""
        :combo-error nil
        :team-input ""
        :team-error nil}
   :settings {:combo-amount  20
              :turn-duration 60
              :language      "en_us"}
   :room {:custom-combos []
          :teams         []}
   :game nil})

(def dev-db
  {:room {:teams ["chillies" "peppers"]
          :custom-combos ["red chilli" "bell peppers"]}
   :settings {:combo-amount 2
              :turn-duration 10}})
