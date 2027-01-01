(ns chili-sintagma.fx
  "Generic effects and coeffects"
  (:require [clojure.edn :as edn]
            [re-frame.core :as rf]))

(rf/reg-cofx
 ::now
 (fn [cofx]
   (assoc cofx :now (js/Date.now))))

(defonce ^:private intervals
  (atom {})) ;; id -> js interval id

(defn- stop-interval! [id]
  (some-> (get @intervals id) js/clearInterval)
  (swap! intervals dissoc id))

(rf/reg-fx
 ::start-interval
 (fn [{:keys [id event ms]}]
   (stop-interval! id) ;; starting a running id replaces it
   (swap! intervals assoc id (js/setInterval #(rf/dispatch event) ms))))

(rf/reg-fx ::stop-interval stop-interval!)

(rf/reg-fx ::reload-page (fn [_] (.reload js/location)))

(rf/reg-fx ::push-history    #(.pushState js/history (name %) ""))
(rf/reg-fx ::replace-history #(.replaceState js/history (name %) ""))
(rf/reg-fx ::go-history      #(.go js/history %))


;; ==== LOCAL STORAGE ====
;; EDN format
;; Browsers can be full or block storage. Then there will be no game saving.
(rf/reg-fx
 ::store-item
 (fn [{:keys [key value]}]
   (try
     (.setItem js/localStorage key (pr-str value))
     (catch :default _ nil))))

(rf/reg-fx
 ::remove-item
 (fn [key]
   (try
     (.removeItem js/localStorage key)
     (catch :default _ nil))))

(rf/reg-cofx
 ::stored-item
 (fn [cofx key]
   (assoc cofx :stored-item
          (try
            (some-> (.getItem js/localStorage key) edn/read-string)
            (catch :default _ nil)))))
