(ns chilli-sintagma.handler
  (:require [muuntaja.middleware :as muuntaja]
            [reitit.ring :as ring]
            [ring.middleware.params :as params]
            [chilli-sintagma.api.combos :as combos-api]
            [chilli-sintagma.api.combo-stats :as combo-stats-api]
            [chilli-sintagma.body-limit :as body-limit]
            [chilli-sintagma.rate-limit :as rate-limit]
            [chilli-sintagma.real-ip :as real-ip]))

(def api-routes
  ["/api" {:middleware [real-ip/wrap-real-ip
                        rate-limit/wrap-rate-limit
                        body-limit/wrap-body-limit
                        params/wrap-params
                        muuntaja/wrap-exception
                        muuntaja/wrap-format]}
   ["/combos" {:get #'combos-api/get-combos}]
   ["/combo-stats" {:post #'combo-stats-api/post-combo-stats}]])

(def app
  (ring/ring-handler
   (ring/router api-routes)
   (ring/routes
    (ring/create-resource-handler {:path "/" :root "public"})
    (ring/create-default-handler))))
