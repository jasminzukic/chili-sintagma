(ns chili-sintagma.handler
  (:require [muuntaja.middleware :as muuntaja]
            [reitit.ring :as ring]
            [ring.middleware.params :as params]
            [chili-sintagma.api.combos :as combos-api]
            [chili-sintagma.api.combo-stats :as combo-stats-api]
            [chili-sintagma.body-limit :as body-limit]
            [chili-sintagma.rate-limit :as rate-limit]
            [chili-sintagma.real-ip :as real-ip]))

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
