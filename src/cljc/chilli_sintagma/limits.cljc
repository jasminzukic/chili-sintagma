(ns chilli-sintagma.limits)

(def limits
  {:combo-amount {:min 5 :max 50}
   :turn-duration {:min 20 :max 120}
   :team-amount {:min 2 :max 20}
   :team-name-length {:min 2 :max 30}})

(defn within-limits? [k num]
  (and (number? num)
       (<= (get-in limits [k :min]) num (get-in limits [k :max]))))
