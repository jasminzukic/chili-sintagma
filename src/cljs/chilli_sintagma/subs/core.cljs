(ns chilli-sintagma.subs.core
  (:require [re-frame.core :as rf]))

(rf/reg-sub ::active-panel :-> :active-panel)
(rf/reg-sub ::game         :-> :game)
