(ns chili-sintagma.subs.core
  (:require [re-frame.core :as rf]
            [chili-sintagma.version :refer [version]]))

(rf/reg-sub ::active-panel :-> :active-panel)
(rf/reg-sub ::server-version :-> :server-version)
(rf/reg-sub ::saved-game? :-> (comp some? :saved-game))

(rf/reg-sub
 ::different-version?
 :<- [::server-version]
 (fn [server-version _]
   (and (some? server-version)
        (not= version server-version))))
