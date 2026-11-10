(ns chilli-sintagma.db)

(def default-db
  {:active-panel :menu
   :combo-form {:combo-input ""
                :combo-error nil}
   :game {:combo-amount  20
          :custom-combos []
          :turn-duration 60
          :language      "en_us"}})
