(ns chili-sintagma.views.core
  (:require
   [re-frame.core :as rf]
   [chili-sintagma.events.core :as events]
   [chili-sintagma.events.game :as game-events]
   [chili-sintagma.subs.core :as subs]
   [chili-sintagma.version :refer [version]]
   [chili-sintagma.views.components :as components]
   [chili-sintagma.views.new-game :as new-game]
   [chili-sintagma.views.room :as room]
   [chili-sintagma.views.game :as game]))

(def ^:private source-url "https://github.com/jasminzukic/chili-sintagma")

(defn- footer []
  [:footer.app-footer
   "v" version " · © 2026 jasminzukic · "
   [:a {:href source-url :target "_blank" :rel "noopener noreferrer"}
    "Source code"]])

(defn- new-version-message []
  (when @(rf/subscribe [::subs/different-version?])
    [:div.status-row.new-version {:role "status"}
     [:p "A new version is available"]
     [:button.menu-btn.menu-btn--secondary.menu-btn--small
      {:on-click #(rf/dispatch [::events/reload-page])}
      "Reload"]]))

(defn- resume-button []
  (when @(rf/subscribe [::subs/saved-game?])
    [:button.menu-btn.menu-btn--secondary
     {:on-click #(rf/dispatch [::game-events/resume-game])}
     "Resume game"]))

(defn menu-panel []
  [:div.page.page--with-footer
   [components/title]
   [:p.subtitle "Party game for smart people"]
   [new-version-message]
   [:nav.menu
    [:button.menu-btn.menu-btn--primary
     {:on-click #(rf/dispatch [::events/open-panel :new-game])}
     "Start new game"]
    [resume-button]
    [:button.menu-btn.menu-btn--secondary
     "Join game (SOON!)"]]
   [footer]])

(defn main-panel []
  (let [active-panel @(rf/subscribe [::subs/active-panel])]
    (case active-panel
      :menu     [menu-panel]
      :new-game [new-game/new-game-panel]
      :room     [room/room-panel]
      :game     [game/game-panel]
      [:div "Unknown panel"])))

