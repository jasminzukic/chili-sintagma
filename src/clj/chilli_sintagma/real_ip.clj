(ns chilli-sintagma.real-ip
  "Client IP behind the nginx reverse proxy, which reaches Jetty over loopback or,
  with Docker, from the bridge network's gateway (a private address)."
  (:require [clojure.string :as str])
  (:import [java.net InetAddress UnknownHostException]))

(defn- trusted-proxy?
  "True for loopback (127.0.0.0/8 and ::1) and private IPv4 addresses (10/8, 172.16/12, 192.168/16),
  in any notation Jetty might give. Safe only while Jetty can be reached just from the host and its
  Docker network (port published on 127.0.0.1)."
  [addr]
  (and (string? addr)
       (not (str/blank? addr))
       (try
         (let [ip (InetAddress/getByName addr)]
           (or (.isLoopbackAddress ip)
               (.isSiteLocalAddress ip)))
         (catch UnknownHostException _ false))))

(defn real-ip
  "Real client's IP. nginx overwrites X-Real-IP with the address it sees.
  Trust the header only when it comes from nginx (trusted-proxy?).
  Without that header it's :remote-addr."
  [{:keys [remote-addr headers]}]
  (let [header (some-> (get headers "x-real-ip") str/trim)]
    (if (and (not (str/blank? header)) (trusted-proxy? remote-addr))
      header
      remote-addr)))

(defn wrap-real-ip
  "Replaces :remote-addr with the 'real ip', so later middleware see the client,
  not the proxy (for bans and rate limiting)."
  [handler]
  (fn [request]
    (handler (assoc request :remote-addr (real-ip request)))))
