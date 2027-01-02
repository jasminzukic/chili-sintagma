(ns chili-sintagma.saved-game-test
  (:require [cljs.test :refer [deftest is testing]]
            [chili-sintagma.fx :as fx]
            [chili-sintagma.game :as game]
            [chili-sintagma.helpers :refer [combos]]
            [chili-sintagma.saved-game :as saved-game]
            [chili-sintagma.version :refer [game-format-version]]))

(deftest save-effect-test
  (let [new-game (game/new-game {:turn-duration 60 :started-at 0} ["A" "B"] combos)
        turn (game/act new-game {:type :ready :now 0})
        saved (fn [game]
                [::fx/store-item {:key saved-game/storage-key
                                  :value {:format game-format-version :game game}}])]
    (testing "new game is saved. changed game is saved"
      (is (= (saved new-game) (saved-game/save-effect nil new-game)))
      (is (= (saved turn) (saved-game/save-effect new-game turn))))
    (testing "time passing doesn't save game"
      (let [ticked (game/act turn {:type :tick :now 5000})]
        (is (= 55 (:seconds-left ticked)))
        (is (nil? (saved-game/save-effect turn ticked)))))
    (testing "remove finished game"
      (is (= [::fx/remove-item saved-game/storage-key]
             (saved-game/save-effect turn (assoc turn :phase :game-over)))))))
