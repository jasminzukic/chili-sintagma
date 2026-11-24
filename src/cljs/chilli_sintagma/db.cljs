(ns chilli-sintagma.db)

(def limits
  {:combo-amount {:min 5 :max 50}
   :turn-duration {:min 20 :max 120}
   :team-amount {:min 2 :max 20}
   :team-name-length {:min 2 :max 30}})

(defn within-limits? [k num]
  (and (number? num)
       (<= (get-in limits [k :min]) num (get-in limits [k :max]))))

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
          :teams         []
          :combos        []
          :combo-status  nil}
   :game nil})

(def dev-db
  {:room {:teams ["chillies" "peppers"]
          :custom-combos ["red chilli" "bell peppers"]}
   :settings {:combo-amount 5
              :turn-duration 20}})
