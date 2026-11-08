(ns chilli-sintagma.subs.core
  (:require
   [re-frame.core :as re-frame]))

(re-frame/reg-sub
 ::active-panel :-> :active-panel)
