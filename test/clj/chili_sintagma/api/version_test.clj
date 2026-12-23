(ns chili-sintagma.api.version-test
  (:require [clojure.test :refer [deftest is testing use-fixtures]]
            [muuntaja.core :as m]
            [ring.util.response :as response]
            [chili-sintagma.handler :as handler]
            [chili-sintagma.rate-limit :as rate-limit]
            [chili-sintagma.version :refer [version]]))

(use-fixtures :each (fn [test] (reset! rate-limit/requests {}) (test)))

(deftest get-version-test
  (let [response (handler/app {:request-method :get :uri "/api/version"})]
    (is (= 200 (:status response)))
    (is (= {:version version} (m/decode-response-body response)))
    (testing "browsers should not answer from cache"
      (is (= "no-store" (response/get-header response "Cache-Control"))))))
