(ns chili-sintagma.events.history
  "Keeps app in sync with browser history.
  :menu -> :new-game -> :room
  or during a game :menu -> :new-game -> :leave-game -> :game
  During a game Back shows a warning and transitions to :leave-game"
  (:require [re-frame.core :as rf]
            [chili-sintagma.events.core :as events]
            [chili-sintagma.events.game :as game-events]
            [chili-sintagma.fx :as fx]))

(def ^:private back-targets
  "Panels where the Back button can lead to (multiple with long press on Back)"
  {:new-game #{:menu}
   :room     #{:new-game :menu}})

(rf/reg-event-fx
 ::moved
 (fn [{:keys [db]} [_ panel]]
   (let [active-panel (:active-panel db)
         in-game? (= :game active-panel)
         game-over? (= :game-over (get-in db [:game :phase]))]
     (cond
       (= panel active-panel)
       {:db (assoc-in db [:ui :leaving-game?] false)}

       (and in-game? (= :leave-game panel) (not game-over?))
       {:db (assoc-in db [:ui :leaving-game?] true)}

       in-game?
       {:fx [[:dispatch [::game-events/leave-game]]
             (when (not= :menu panel)
               [::fx/go-history -1])]}

       (contains? (back-targets active-panel) panel)
       {:fx [[:dispatch [::events/set-active-panel panel]]]}

       :else
       {:fx [[::fx/go-history -1]]}))))
