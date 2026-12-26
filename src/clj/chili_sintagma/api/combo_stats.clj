(ns chili-sintagma.api.combo-stats
  (:require [taoensso.telemere :as t]
            [chili-sintagma.bans :as bans]
            [chili-sintagma.combo-stats :as combo-stats]
            [chili-sintagma.db :as db]))

(defn post-combo-stats [{:keys [remote-addr body-params]}]
  (let [now (System/currentTimeMillis)]
    (if (bans/banned? @bans/bans remote-addr now)
      {:status 403 :body {:error "Banned"}}
      (let [{:keys [error reason language rows]} (combo-stats/check-request body-params)]
        (case error
          :invalid
          (do (swap! bans/bans bans/ban remote-addr now)
              (t/log! {:level :warn :id ::banned :data {:reason reason}})
              {:status 400 :body {:error "Invalid stats"}})

          :implausible
          (do (t/log! {:level :warn :id ::implausible-stats :data {:reason reason}})
              {:status 400 :body {:error "Implausible stats"}})

          (do (combo-stats/add-stats! @db/datasource language rows)
              {:status 204}))))))
