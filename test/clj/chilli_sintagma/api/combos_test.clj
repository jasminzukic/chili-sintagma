(ns chilli-sintagma.api.combos-test
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]
            [muuntaja.core :as m]
            [chilli-sintagma.combos :as combos]
            [chilli-sintagma.handler :as handler]))

(def ^:private valid-params
  {:language "en_us"
   :amount 2})

(defn- params->str [m]
  (->> m
       (mapv (fn [[k v]] (str (name k) "=" v)))
       (str/join "&")))

(defn- get-combos [query-params]
  (handler/app {:request-method :get
                :uri            "/api/combos"
                :query-string   (params->str query-params)}))

(defn- fake-combos
  "Replacement function for random-combos"
  [language amount]
  (vec (repeat amount (str language " combo"))))

(deftest get-combos-ok-test
  (with-redefs [combos/random-combos fake-combos]
    (let [response (get-combos valid-params)]
      (is (= 200 (:status response)))
      (is (= {:combos ["en_us combo" "en_us combo"]} (m/decode-response-body response))))
    (testing "the minimum amount is valid"
      (is (= 200 (:status (get-combos (assoc valid-params :amount combos/min-combo-amount))))))
    (testing "the maximum amount is valid"
      (is (= 200 (:status (get-combos (assoc valid-params :amount combos/max-combo-amount))))))))
