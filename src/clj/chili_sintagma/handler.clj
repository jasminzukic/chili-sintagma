(ns chili-sintagma.handler
  (:require [muuntaja.middleware :as muuntaja]
            [reitit.ring :as ring]
            [ring.middleware.not-modified :as not-modified]
            [ring.middleware.params :as params]
            [ring.util.response :as response]
            [chili-sintagma.api.combos :as combos-api]
            [chili-sintagma.api.combo-stats :as combo-stats-api]
            [chili-sintagma.api.version :as version-api]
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
   ["/combo-stats" {:post #'combo-stats-api/post-combo-stats}]
   ["/version" {:get #'version-api/get-version}]])

(defn- wrap-no-cache
  "Makes browser check the server for changes before using cached copy"
  [handler]
  (fn [request]
    (some-> (handler request)
            (response/header "Cache-Control" "no-cache"))))

(def ^:private static-handler
  (-> (ring/create-resource-handler {:path "/" :root "public"})
      wrap-no-cache
      not-modified/wrap-not-modified))

(def app
  (ring/ring-handler
   (ring/router api-routes)
   (ring/routes
    static-handler
    (ring/create-default-handler))))
