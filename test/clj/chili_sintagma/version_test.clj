(ns chili-sintagma.version-test
  (:require [clojure.test :refer [deftest is]]
            [chili-sintagma.version :refer [version]]))

(deftest project-version-test
  (is (= version (System/getProperty "chili-sintagma.version"))))
