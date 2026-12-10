(ns chilli-sintagma.api.combos-test
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [muuntaja.core :as m]
            [chilli-sintagma.combos :as combos]
            [chilli-sintagma.handler :as handler]
            [chilli-sintagma.rate-limit :as rate-limit]))

(def ^:private valid-params
  {:language "en_us"
   :amount 2})

(use-fixtures :each (fn [test] (reset! rate-limit/requests {}) (test)))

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
  [_ds language amount]
  (vec (repeat amount (str language " combo"))))

(deftest get-combos-ok-test
  (with-redefs [combos/random-combos fake-combos]
    (let [response (get-combos valid-params)]
      (is (= 200 (:status response)))
      (is (= {:combos ["en_us combo" "en_us combo"]} (m/decode-response-body response))))
    (testing "the minimum amount is valid"
      (is (= 200 (:status (get-combos (assoc valid-params :amount combos/min-api-combo-amount))))))
    (testing "the maximum amount is valid"
      (is (= 200 (:status (get-combos (assoc valid-params :amount combos/max-api-combo-amount))))))))

(deftest get-combos-bad-request-test
  (with-redefs [combos/random-combos (fn [& _] (throw (ex-info "must not be called" {})))]
    (doseq [bad-query-params [{}
                              (dissoc valid-params :amount)
                              (dissoc valid-params :language)
                              (assoc valid-params :language "xx")
                              (assoc valid-params :amount -1)
                              (assoc valid-params :amount (dec combos/min-api-combo-amount))
                              (assoc valid-params :amount (inc combos/max-api-combo-amount))
                              (assoc valid-params :amount "five")
                              (assoc valid-params :amount 2.5)]]
      (let [response (get-combos bad-query-params)]
        (is (= 400 (:status response)) (pr-str bad-query-params))
        (is (string? (:error (m/decode-response-body response))) (pr-str bad-query-params))))))

(deftest routes-test
  (testing "frontend at /"
    (is (= 200 (:status (handler/app {:request-method :get :uri "/"})))))
  (testing "/api/combos only accepts GET"
    (is (= 405 (:status (handler/app {:request-method :post :uri "/api/combos"})))))
  (testing "unknown paths are 404"
    (is (= 404 (:status (handler/app {:request-method :get :uri "/paprika"}))))))
