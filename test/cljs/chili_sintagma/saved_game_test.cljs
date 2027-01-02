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
    (testing "time is saved"
      (let [ticked (game/act turn {:type :tick :now 5000})]
        (is (= 55 (:seconds-left ticked)))
        (is (= (saved ticked) (saved-game/save-effect turn ticked)))))
    (testing "unchanged game isn't saved"
      (is (nil? (saved-game/save-effect turn turn))))
    (testing "remove finished game"
      (is (= [::fx/remove-item saved-game/storage-key]
             (saved-game/save-effect turn (assoc turn :phase :game-over)))))))

(deftest usable-game-test
  (let [game (game/new-game {:turn-duration 60 :started-at 1000} ["A" "B"] combos)
        item {:format game-format-version :game game}
        too-late (+ 1000 saved-game/max-age-ms)]
    (testing "younger than 24 hours"
      (is (= game (saved-game/usable-game item (dec too-late)))))
    (testing "old game, older format, missing or improper format"
      (is (nil? (saved-game/usable-game item too-late)))
      (is (nil? (saved-game/usable-game (assoc item :format 0) 1000)))
      (is (nil? (saved-game/usable-game nil 1000)))
      (is (nil? (saved-game/usable-game "garbage" 1000))))))
