(ns chilli-sintagma.handler
  (:require [muuntaja.middleware :as muuntaja]
            [reitit.ring :as ring]
            [ring.middleware.params :as params]
            [chilli-sintagma.api.combos :as combos-api]
            [chilli-sintagma.rate-limit :as rate-limit]))

(def api-routes
  ["/api" {:middleware [rate-limit/wrap-rate-limit params/wrap-params muuntaja/wrap-format]}
   ["/combos" {:get #'combos-api/get-combos}]])

(def app
  (ring/ring-handler
   (ring/router api-routes)
   (ring/routes
    (ring/create-resource-handler {:path "/" :root "public"})
    (ring/create-default-handler))))
