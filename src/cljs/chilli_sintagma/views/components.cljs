(ns chilli-sintagma.views.components)

(defn chilli-header []
  [:div {:class "title-row"}
   [:h1 {:class "title"} "Chilli Sintagma"]
   [:img {:src "/favicon.svg" :width "52" :height "52" :class "mirrored" :alt ""}]])
