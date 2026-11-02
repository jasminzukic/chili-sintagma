(ns chilli-sintagma.handler
  (:require [reitit.ring :as ring])
  )

(def api-routes [])

(def app
  (ring/ring-handler
   (ring/router api-routes)
   (ring/routes
    (ring/create-resource-handler {:path "/" :root "public"})
    (ring/create-default-handler))))
