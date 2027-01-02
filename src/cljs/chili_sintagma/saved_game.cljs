(ns chili-sintagma.saved-game
  "Keeps the ongoing game in the browser so it will survive a page reload"
  (:require [chili-sintagma.fx :as fx]
            [chili-sintagma.version :refer [game-format-version]]))

(def storage-key "saved-game")
(def max-age-ms (* 24 60 60 1000))

(defn save-effect
  "Saves game when it changes meaningfully. Removes it when it's over."
  [old-game new-game]
  (cond
    ;; ignore if the only difference is time left
    (= (dissoc old-game :seconds-left) (dissoc new-game :seconds-left))
    nil

    (= :game-over (:phase new-game))
    [::fx/remove-item storage-key]

    :else
    [::fx/store-item {:key storage-key
                      :value {:format game-format-version :game new-game}}]))

(defn usable-game
  "Game from localStore only if it exists in current format"
  [{:keys [format game]} now]
  (when (and (= game-format-version format)
             (< (- now (:started-at game)) max-age-ms))
    game))
