(ns chili-sintagma.handler-test
  (:require [clojure.test :refer [deftest is testing]]
            [ring.util.response :as response]
            [chili-sintagma.handler :as handler]))

(defn- get-file
  ([uri] (get-file uri {}))
  ([uri headers]
   (handler/app {:request-method :get
                 :uri            uri
                 :headers        headers})))

(deftest static-files-no-cache-test
  (doseq [uri ["/index.html" "/style.css"]]
    (testing uri
      (let [response (get-file uri)]
        (is (= 200 (:status response)))
        (is (= "no-cache" (response/get-header response "Cache-Control")))))))

(deftest static-files-not-modified-test
  (let [last-modified (response/get-header (get-file "/style.css") "Last-Modified")]
    (testing "unchanged since browser's copy"
      (let [response (get-file "/style.css" {"if-modified-since" last-modified})]
        (is (= 304 (:status response)))
        (is (nil? (:body response)))
        (is (= "no-cache" (response/get-header response "Cache-Control")))))
    (testing "changed since browser's copy"
      (let [response (get-file "/style.css" {"if-modified-since" "Tue, 11 Sep 2001 00:00:00 GMT"})]
        (is (= 200 (:status response)))
        (is (some? (:body response)))))))

(deftest unknown-path-test
  (is (= 404 (:status (get-file "/wololo.js")))))

(deftest fonts-self-hosted-test
  (let [html  (slurp (:body (get-file "/index.html")))
        css   (slurp (:body (get-file "/style.css")))
        fonts (map second (re-seq #"url\(\"(/fonts/[^\"]+)\"\)" css))]
    (testing "nothing is loaded from google"
      (is (not (re-find #"googleapis|gstatic" (str html css)))))
    (testing "every font is served"
      (is (seq fonts))
      (doseq [uri fonts]
        (testing uri
          (let [response (get-file uri)]
            (is (= 200 (:status response)))
            (is (= "font/woff2" (response/get-header response "Content-Type")))))))))
