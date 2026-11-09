(ns chilli-sintagma.views.components)

(defn title []
  [:div.title-row
   [:h1.title "Chilli Sintagma"]
   [:img.mirrored {:src "/favicon.svg" :width "52" :height "52" :alt ""}]])
