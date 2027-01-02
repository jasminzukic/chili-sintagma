(ns chili-sintagma.db)

(def default-db
  {:active-panel :menu
   :server-version nil
   :ui {:custom-combos-open? false
        :combo-input ""
        :combo-error nil
        :team-input ""
        :team-error nil
        :leaving-game? false}
   :settings {:combo-amount  20
              :turn-duration 60
              :language      "en_us"}
   :room {:custom-combos    []
          :teams            []
          :combos           []
          :combo-status     nil
          :combo-request-id 0}
   :saved-game nil
   :game nil})

(def dev-db
  {:room {:teams ["chillies" "peppers"]}
   :settings {:combo-amount 5
              :turn-duration 20}})
